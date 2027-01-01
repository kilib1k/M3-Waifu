package com.m3waifu.app.data

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import java.util.UUID

/**
 * Typed, high-level access to the Hi Waifu API. Every call returns decoded models or throws
 * [ApiException] with a human-readable (Russian) message.
 */
class HiWaifuRepository(val api: ApiClient, val store: SessionStore) {

    private val _authExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val authExpired: SharedFlow<Unit> = _authExpired

    // ------------------------------------------------------------ helpers

    private fun errorText(resp: ApiResponse, authFailed: Boolean = false): String = when {
        resp.status == 0 -> resp.message.ifBlank { "Нет соединения с сервером" }
        resp.status == 411 -> "Неверный код с картинки. Обновите капчу и попробуйте снова."
        resp.isAuthError -> "Сессия истекла. Войдите снова."
        authFailed -> "Не удалось авторизоваться. Попробуйте ещё раз."
        else -> resp.message.ifBlank { "Ошибка сервера (${resp.status})" }
    }

    private fun <T> decodeOrThrow(resp: ApiResponse, block: (JsonElement) -> T): T {
        if (!resp.isSuccess) {
            if (resp.isAuthError) _authExpired.tryEmit(Unit)
            throw ApiException(resp.status, errorText(resp))
        }
        val d = resp.data
        if (d == null || d is JsonNull) throw ApiException(resp.status, "Сервер вернул пустой ответ")
        return try {
            block(d)
        } catch (e: ApiException) {
            throw e
        } catch (e: Exception) {
            throw ApiException(500, "Не удалось разобрать ответ сервера")
        }
    }

    private fun req(
        resp: ApiResponse,
        block: (JsonElement) -> Unit,
    ) {
        if (!resp.isSuccess) {
            if (resp.isAuthError) _authExpired.tryEmit(Unit)
            throw ApiException(resp.status, errorText(resp))
        }
        block(resp.data ?: JsonNull)
    }

    // ------------------------------------------------------------ auth

    private fun newGuestOpenId(): String =
        "m3waifu_" + UUID.randomUUID().toString().replace("-", "").take(16)

    suspend fun loginAsGuest(): UserProfile {
        var openId = store.guestOpenId?.takeIf { it.isNotBlank() } ?: newGuestOpenId()
        var resp = api.postAnon(
            "/client/user/login",
            mapOf("login_type" to JsonPrimitive("guest"), "open_id" to JsonPrimitive(openId)),
        )
        if (!resp.isSuccess && store.guestOpenId != null) {
            openId = newGuestOpenId()
            resp = api.postAnon(
                "/client/user/login",
                mapOf("login_type" to JsonPrimitive("guest"), "open_id" to JsonPrimitive(openId)),
            )
        }
        val obj = payloadObjectOf(resp.data)
        if (!resp.isSuccess || obj == null) {
            throw ApiException(resp.status, errorText(resp, authFailed = true))
        }
        val token = obj["token"].asString().orEmpty()
        val uid = obj["user_id"].asLong() ?: 0L
        if (token.isEmpty() || uid <= 0L) throw ApiException(resp.status, "Не удалось войти как гость")
        return finishLogin(obj, token, uid, guest = true, guestOpenId = openId)
    }

    suspend fun fetchCaptcha(): CaptchaData {
        val resp = api.rawLegacy("/Api/Passport/captcha", emptyMap(), null)
        return decodeOrThrow(resp) { api.json.decodeFromJsonElement(CaptchaData.serializer(), it) }
    }

    suspend fun loginWithEmail(email: String, password: String, key: String, code: String): UserProfile {
        val resp = api.rawLegacy(
            "/Api/Passport/login/password",
            mapOf(
                "email" to JsonPrimitive(email.trim()),
                "password" to JsonPrimitive(password),
                "key" to JsonPrimitive(key),
                "code" to JsonPrimitive(code.trim()),
            ),
            null,
        )
        val obj = payloadObjectOf(resp.data)
        if (!resp.isSuccess || obj == null) throw ApiException(resp.status, errorText(resp))
        val token = obj["token"].asString().orEmpty()
        val uid = obj["user_id"].asLong() ?: 0L
        if (token.isEmpty() || uid <= 0L) throw ApiException(resp.status, "Не удалось войти. Проверьте email и пароль")
        return finishLogin(obj, token, uid, guest = false, guestOpenId = null)
    }

    private suspend fun finishLogin(
        data: JsonObject,
        loginToken: String,
        uid: Long,
        guest: Boolean,
        guestOpenId: String?,
    ): UserProfile {
        val adapterToken = adapterLogin(loginToken)
        val parsed = runCatching {
            api.json.decodeFromJsonElement(UserProfile.serializer(), data)
        }.getOrDefault(UserProfile())
        val profile = parsed.copy(user_id = uid, token = "")
        store.guestOpenId = guestOpenId
        store.saveSession(
            loginToken = loginToken,
            adapterToken = adapterToken,
            uid = uid,
            profileJson = api.json.encodeToString(UserProfile.serializer(), profile),
            guest = guest,
        )
        store.lastCoins = profile.coin
        return profile
    }

    private suspend fun adapterLogin(loginToken: String): String {
        val r = api.postAs(
            "/client/common/adapter/login",
            mapOf("authorization" to JsonPrimitive(loginToken)),
            AuthHeaders(authorization = loginToken),
        )
        val t = adapterTokenOf(r.data)
        if (r.status == 200 && !t.isNullOrBlank()) return t
        throw ApiException(r.status, errorText(r, authFailed = true))
    }

    /** Reloads the full user profile (legacy endpoint) and persists it. */
    suspend fun refreshProfile(): UserProfile {
        val resp = api.legacy("/Api/User/detail", mapOf("user_id" to JsonPrimitive(store.uid)))
        val profile = decodeOrThrow(resp) {
            api.json.decodeFromJsonElement(UserProfile.serializer(), it)
        }.let { it.copy(user_id = store.uid, token = "") }
        store.userJson = api.json.encodeToString(UserProfile.serializer(), profile)
        store.lastCoins = profile.coin
        return profile
    }

    suspend fun coinBalance(): CoinBalance {
        val resp = api.get("/client/user/coin-balance")
        val balance = decodeOrThrow(resp) { api.json.decodeFromJsonElement(CoinBalance.serializer(), it) }
        store.lastCoins = balance.energy_coin
        return balance
    }

    suspend fun updateNsfw(status: Int) {
        val resp = api.post("/client/user/update-nsfw", mapOf("status" to JsonPrimitive(status)))
        if (!resp.isSuccess) {
            if (resp.isAuthError) _authExpired.tryEmit(Unit)
            throw ApiException(resp.status, errorText(resp))
        }
    }

    /**
     * Updates the current user's own profile.
     *
     * - `name`, `gender` (1 — male, 2 — female, 3 — non-binary) and `avatar` are saved through the
     *   legacy `/Api/User/update` endpoint. It requires a non-empty `name` and `user_id`.
     * - `avatar` must be the temporary URL returned by [uploadImage] with `dir = "user_avatar"`;
     *   the server converts it to the final `/uploads/Api/user_avatar/...webp` URL.
     * - the bio (`author_note`) is stored separately by `/Api/Follower/author_note`.
     *
     * Returns the refreshed profile with the final avatar URL and all server-side fields.
     */
    suspend fun updateProfile(
        name: String,
        gender: Int? = null,
        avatar: String? = null,
        authorNote: String? = null,
    ): UserProfile {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) throw ApiException(411, "Имя не может быть пустым")
        val previousAvatar = runCatching {
            api.json.decodeFromString(UserProfile.serializer(), store.userJson.orEmpty()).avatar
        }.getOrDefault("")
        val payload = LinkedHashMap<String, JsonElement>()
        payload["user_id"] = JsonPrimitive(store.uid)
        payload["name"] = JsonPrimitive(cleanName)
        if (gender != null) payload["gender"] = JsonPrimitive(gender)
        if (!avatar.isNullOrBlank()) payload["avatar"] = JsonPrimitive(avatar)
        val resp = api.legacy("/Api/User/update", payload)
        if (!resp.isSuccess) {
            if (resp.isAuthError) _authExpired.tryEmit(Unit)
            throw ApiException(resp.status, errorText(resp))
        }
        val updated = (resp.data as? JsonObject)?.let { obj ->
            runCatching {
                api.json.decodeFromJsonElement(UserProfile.serializer(), obj)
                    .copy(user_id = store.uid, token = "")
            }.getOrNull()
        }
        if (authorNote != null) {
            val noteResp = api.legacy(
                "/Api/Follower/author_note",
                mapOf("author_note" to JsonPrimitive(authorNote)),
            )
            if (!noteResp.isSuccess) {
                if (noteResp.isAuthError) _authExpired.tryEmit(Unit)
                throw ApiException(noteResp.status, errorText(noteResp))
            }
        }
        val refreshed = runCatching { refreshProfile() }.getOrNull()
        val base = refreshed ?: updated ?: runCatching {
            api.json.decodeFromString(UserProfile.serializer(), store.userJson.orEmpty())
        }.getOrNull() ?: throw ApiException(500, "Профиль сохранён, но не удалось загрузить его данные")
        // `/Api/User/detail` may briefly return the cached previous avatar right after an update:
        // prefer the final URL returned by `/Api/User/update` in that case.
        val resolvedAvatar = when {
            avatar.isNullOrBlank() -> updated?.avatar?.ifBlank { base.avatar } ?: base.avatar
            !updated?.avatar.isNullOrBlank() -> updated.avatar
            refreshed != null && refreshed.avatar.isNotBlank() && refreshed.avatar != previousAvatar ->
                refreshed.avatar
            else -> base.avatar.ifBlank { avatar }
        }
        return base.copy(
            user_id = store.uid,
            token = "",
            name = updated?.name?.ifBlank { cleanName } ?: cleanName,
            gender = gender ?: base.gender,
            avatar = resolvedAvatar,
            author_note = authorNote ?: base.author_note,
        )
    }

    // ------------------------------------------------------------ robots

    /**
     * The server-composed main feed used by the official Hi Waifu app
     * (`/client/common/home/app-home`): editor picks, collections, rankings and banners.
     */
    suspend fun appHome(): List<HomeSection> {
        val resp = api.get("/client/common/home/app-home")
        return decodeOrThrow(resp) { el ->
            val arr = when (el) {
                is JsonArray -> el
                is JsonObject -> (el["list"] ?: el["data"] ?: el["items"]) as? JsonArray ?: JsonArray(emptyList())
                else -> JsonArray(emptyList())
            }
            runCatching {
                api.json.decodeFromJsonElement(ListSerializer(HomeSection.serializer()), arr)
            }.getOrElse {
                // One malformed block must not hide the rest of the feed.
                arr.mapNotNull { item ->
                    runCatching { api.json.decodeFromJsonElement(HomeSection.serializer(), item) }.getOrNull()
                }
            }
        }
    }

    /**
     * Infinite personalized feed used by the official «Для вас» tab
     * (`/client/common/recommend/categories` with `page` + `page_size` + `slim`).
     * Passing [categoryId] loads the same feed filtered by one category tab.
     */
    suspend fun recommendRobots(
        page: Int,
        pageSize: Int = 30,
        categoryId: Int? = null,
    ): List<RobotCard> {
        val params = LinkedHashMap<String, Any?>()
        params["page"] = page
        if (categoryId != null && categoryId > 0) params["categories"] = categoryId
        params["page_size"] = pageSize
        params["slim"] = 1
        val resp = api.get("/client/common/recommend/categories", params)
        return decodeListFlexible(resp, RobotCard.serializer())
    }

    /** Category tabs shown in the official home top bar (`/Api/Categories/index`). */
    suspend fun homeCategoryTabs(): List<HomeCategory> {
        val resp = api.legacy(
            "/Api/Categories/index",
            mapOf(
                "status" to JsonPrimitive(1),
                "order" to JsonPrimitive("asc"),
                "sort" to JsonPrimitive("sequence"),
            ),
        )
        return decodeOrThrow(resp) { el ->
            val arr = when (el) {
                is JsonArray -> el
                is JsonObject -> (el["data"] as? JsonArray) ?: (el["list"] as? JsonArray) ?: JsonArray(emptyList())
                else -> JsonArray(emptyList())
            }
            api.json.decodeFromJsonElement(ListSerializer(HomeCategory.serializer()), arr)
        }.filter { it.cid > 0 && it.name.isNotBlank() }
            .sortedBy { it.sequence }
    }

    suspend fun search(keyword: String, page: Int, limit: Int = 30): SearchData {
        val resp = api.post(
            "/client/common/robot/search",
            mapOf(
                "keyword" to JsonPrimitive(keyword),
                "page" to JsonPrimitive(page),
                "limit" to JsonPrimitive(limit),
            ),
        )
        return decodeOrThrow(resp) { api.json.decodeFromJsonElement(SearchData.serializer(), it) }
    }

    suspend fun robotDetail(robotsId: Long): RobotDetail {
        val resp = api.legacy("/Api/Robots/detail", mapOf("robots_id" to JsonPrimitive(robotsId)))
        return decodeOrThrow(resp) { el ->
            RobotDetailParser.parse(el, api.json)
                ?: throw ApiException(500, "Не удалось разобрать ответ сервера")
        }
    }

    // ------------------------------------------------------------ sessions & chat

    suspend fun createSession(robotId: Long): SingleSession {
        val resp = api.post("/client/session/single", mapOf("robot_id" to JsonPrimitive(robotId)))
        return decodeOrThrow(resp) { api.json.decodeFromJsonElement(SingleSession.serializer(), it) }
    }

    suspend fun sessionInfo(sessionId: Long): SessionInfo {
        val resp = api.get("/client/session/info", mapOf("session_id" to sessionId))
        return decodeOrThrow(resp) { api.json.decodeFromJsonElement(SessionInfo.serializer(), it) }
    }

    /**
     * Loads one page of the chat list. The server paginates by `page` + `page_size`
     * (and returns pinned sessions first, newest first).
     */
    suspend fun sessionPage(page: Int, pageSize: Int = 30): List<SessionListItem> {
        val resp = api.get(
            "/client/session/singleList",
            mapOf("page" to page, "page_size" to pageSize, "detail" to "true"),
        )
        return decodeOrThrow(resp) { el ->
            val arr = when (el) {
                is JsonArray -> el
                is JsonObject -> (el["list"] ?: el["data"] ?: el["items"]) as? JsonArray ?: JsonArray(emptyList())
                else -> JsonArray(emptyList())
            }
            api.json.decodeFromJsonElement(ListSerializer(SessionListItem.serializer()), arr)
        }
    }

    /**
     * Loads chat history. The server returns newest-first; this method returns messages sorted
     * oldest-first. Pass [lastId] (id of the oldest loaded message) to fetch older messages.
     */
    suspend fun history(sessionId: Long, chatId: String, lastId: Long? = null): HistoryData {
        val params = LinkedHashMap<String, Any?>()
        params["session_id"] = sessionId
        params["chat_id"] = chatId
        if (lastId != null) params["last_id"] = lastId
        val resp = api.get("/client/session/history/messages", params)
        val data = decodeOrThrow(resp) { api.json.decodeFromJsonElement(HistoryData.serializer(), it) }
        return data.copy(chat_record = data.chat_record.sortedBy { it.id })
    }

    /**
     * Sends a message. Pass [imageUrl] (already uploaded) to send a photo; pass a blank [content]
     * with no image to "skip" — the character then continues the scene on its own.
     */
    suspend fun sendMessage(
        sessionId: Long,
        chatId: String,
        content: String,
        imageUrl: String? = null,
        stream: Boolean = true,
    ): SendResult {
        val body = LinkedHashMap<String, JsonElement>()
        body["session_id"] = JsonPrimitive(sessionId)
        body["chat_id"] = JsonPrimitive(chatId)
        body["content"] = JsonPrimitive(content)
        if (!imageUrl.isNullOrBlank()) body["image_url"] = JsonPrimitive(imageUrl)
        body["stream"] = JsonPrimitive(stream)
        body["ab_support"] = JsonPrimitive(stream)
        val resp = api.post("/client/session/send", body)
        return decodeOrThrow(resp) { api.json.decodeFromJsonElement(SendResult.serializer(), it) }
    }

    /**
     * Loads the whole chat history (all pages) — needed to start the chat over.
     * Returns the messages (oldest first) and whether the very beginning of the conversation
     * was reached (false when the history is longer than [maxPages] pages).
     */
    suspend fun allHistory(sessionId: Long, chatId: String, maxPages: Int = 60): Pair<List<ChatMessage>, Boolean> {
        val map = LinkedHashMap<Long, ChatMessage>()
        var lastId: Long? = null
        var pages = 0
        var complete = false
        while (pages < maxPages) {
            val h = history(sessionId, chatId, lastId)
            h.chat_record.forEach { if (it.id > 0) map[it.id] = it }
            pages++
            if (!h.has_more || h.chat_record.isEmpty()) {
                complete = true
                break
            }
            val oldest = h.chat_record.minOf { it.id }
            if (lastId != null && oldest >= lastId) {
                complete = true
                break
            }
            lastId = oldest
        }
        return map.values.sortedBy { it.id } to complete
    }

    /** Deletes the given messages from the chat history. */
    suspend fun deleteHistory(sessionId: Long, items: List<Pair<Long, Long>>) {
        if (items.isEmpty()) return
        val payload = LinkedHashMap<String, JsonElement>()
        payload["session_id"] = JsonPrimitive(sessionId)
        payload["historys"] = JsonArray(
            items.map { (id, tag) ->
                buildJsonObject {
                    put("id", JsonPrimitive(id))
                    put("tag", JsonPrimitive(tag))
                }
            },
        )
        val resp = api.delete("/client/session/history/delete", payload)
        req(resp) { _ -> }
    }

    /**
     * «Новый чат»: removes the conversation but keeps the character's opening greeting — the
     * leading character messages at the very start of the history. The original app leaves the
     * greeting in the server history, so it stays visible to every client and remains in the
     * model context. Returns the kept greeting messages (with their server ids), oldest first.
     * When the start of the history was not reached (extremely long chat) nothing is kept and
     * the whole loaded history is removed.
     */
    suspend fun resetHistory(sessionId: Long, chatId: String): List<ChatMessage> {
        val (all, complete) = allHistory(sessionId, chatId)
        if (all.isEmpty()) return emptyList()
        var keep = 0
        if (complete) {
            while (keep < all.size && all[keep].type == 1) keep++
        }
        val greeting = all.subList(0, keep).toList()
        all.subList(keep, all.size).chunked(50).forEach { batch ->
            deleteHistory(sessionId, batch.map { it.id to it.tag })
        }
        return greeting
    }

    suspend fun renameSession(sessionId: Long, name: String): Long {
        val resp = api.post(
            "/client/session/set-name",
            mapOf("session_id" to JsonPrimitive(sessionId), "session_name" to JsonPrimitive(name)),
        )
        var newTime = 0L
        req(resp) { d -> newTime = d.obj?.get("session_update_time").asLong() ?: 0L }
        return newTime
    }

    suspend fun deleteSessions(ids: List<Long>) {
        val resp = api.delete(
            "/client/session/delete",
            mapOf("session_ids" to JsonArray(ids.map { JsonPrimitive(it) })),
        )
        req(resp) { _ -> }
    }

    // ============================================================ v2 additions

    private fun <T> decodeListFlexible(
        resp: ApiResponse,
        serializer: kotlinx.serialization.KSerializer<T>,
    ): List<T> = decodeOrThrow(resp) { el ->
        val arr = when (el) {
            is JsonArray -> el
            is JsonObject -> (el["list"] ?: el["data"] ?: el["items"]) as? JsonArray ?: JsonArray(emptyList())
            else -> JsonArray(emptyList())
        }
        api.json.decodeFromJsonElement(ListSerializer(serializer), arr)
    }

    // ------------------------------------------------------------ language / translation

    /**
     * Saves the language + translation preferences on the account. The server stores `lang_code`
     * (the language bots speak and messages are translated to) and `is_translate`
     * (auto-translate incoming messages). Both must be sent together and `name` is required.
     */
    suspend fun updateLanguage(
        name: String,
        langCode: String,
        translate: Boolean,
        translateCharacters: Boolean = false,
    ): UserProfile? {
        val payload = LinkedHashMap<String, JsonElement>()
        payload["name"] = JsonPrimitive(name)
        payload["lang_code"] = JsonPrimitive(langCode)
        payload["is_translate"] = JsonPrimitive(if (translate) 1 else 0)
        payload["is_robot_translation"] = JsonPrimitive(if (translateCharacters) 1 else 0)
        val resp = api.legacy("/Api/User/update", payload)
        if (!resp.isSuccess) {
            if (resp.isAuthError) _authExpired.tryEmit(Unit)
            throw ApiException(resp.status, errorText(resp))
        }
        val updated = (resp.data as? JsonObject)?.let { obj ->
            runCatching {
                api.json.decodeFromJsonElement(UserProfile.serializer(), obj).copy(user_id = store.uid, token = "")
            }.getOrNull()
        }
        return updated ?: refreshProfile()
    }

    /**
     * Turns on automatic server-side translation of character content (name, scene/description,
     * greeting) and of the recommendation feed into the account language. The legacy
     * `/Api/User/update` does not store these flags — they live behind `/client/user/set-config`.
     */
    suspend fun enableCharacterTranslation() {
        val payload = linkedMapOf<String, JsonElement>(
            "is_robot_translation" to JsonPrimitive(1),
            "character_translation" to buildJsonObject {
                put("profile", JsonPrimitive(1))
                put("greeting", JsonPrimitive(1))
                put("robot_name", JsonPrimitive(1))
            },
        )
        val resp = api.post("/client/user/set-config", payload)
        if (!resp.isSuccess) {
            if (resp.isAuthError) _authExpired.tryEmit(Unit)
            throw ApiException(resp.status, errorText(resp))
        }
    }

    // ------------------------------------------------------------ uploads

    /** Uploads an image through a pre-signed OSS URL and returns its public URL. */
    suspend fun uploadImage(bytes: ByteArray, mime: String, dir: String = "chat"): String {
        val cleanMime = mime.lowercase().substringBefore(';').trim().ifBlank { "image/jpeg" }
        val ext = when (cleanMime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            else -> "jpg"
        }
        val resp = api.post(
            "/client/upload/presign",
            mapOf(
                "ext" to JsonPrimitive(ext),
                "size" to JsonPrimitive(bytes.size),
                "dir" to JsonPrimitive(dir),
            ),
        )
        val ticket = decodeOrThrow(resp) { api.json.decodeFromJsonElement(UploadTicket.serializer(), it) }
        if (ticket.upload_url.isBlank()) throw ApiException(500, "Сервер не выдал ссылку для загрузки")
        val ok = api.uploadPut(ticket.upload_url, bytes, cleanMime)
        if (!ok) throw ApiException(500, "Не удалось загрузить изображение на сервер")
        if (ticket.url.isBlank()) throw ApiException(500, "Сервер не вернул ссылку на изображение")
        return ticket.url
    }

    // ------------------------------------------------------------ models

    suspend fun models(): List<ModelInfo> {
        val resp = api.get("/client/config/models")
        return decodeListFlexible(resp, ModelInfo.serializer())
    }

    /** Only models that require neither coins/energy nor VIP. */
    suspend fun freeModels(): List<ModelInfo> = models().filter { it.isFree }

    suspend fun setSessionModel(sessionId: Long, modelId: Int) {
        val resp = api.post(
            "/client/session/set-model",
            mapOf("session_id" to JsonPrimitive(sessionId), "model_id" to JsonPrimitive(modelId)),
        )
        req(resp) { _ -> }
    }

    // ------------------------------------------------------------ personas

    suspend fun personas(page: Int = 1, limit: Int = 50): List<UserCharacter> {
        val resp = api.legacy(
            "/Api/UserCharacter/index",
            mapOf("page" to JsonPrimitive(page), "limit" to JsonPrimitive(limit)),
        )
        return decodeOrThrow(resp) { el ->
            val arr = when (el) {
                is JsonObject -> (el["data"] ?: el["list"]) as? JsonArray ?: JsonArray(emptyList())
                is JsonArray -> el
                else -> JsonArray(emptyList())
            }
            api.json.decodeFromJsonElement(ListSerializer(UserCharacter.serializer()), arr)
        }
    }

    suspend fun createPersona(name: String, avatarUrl: String, description: String) {
        val avatar = avatarUrl.ifBlank { DEFAULT_AVATAR }
        val resp = api.legacy(
            "/Api/UserCharacter/createCharacter",
            mapOf(
                "character_name" to JsonPrimitive(name),
                "character_avatar" to JsonPrimitive(avatar),
                "character_description" to JsonPrimitive(description),
            ),
        )
        req(resp) { _ -> }
    }

    suspend fun updatePersona(id: Long, name: String, avatarUrl: String, description: String) {
        val avatar = avatarUrl.ifBlank { DEFAULT_AVATAR }
        val resp = api.legacy(
            "/Api/UserCharacter/updateCharacter",
            mapOf(
                "character_id" to JsonPrimitive(id),
                "character_name" to JsonPrimitive(name),
                "character_avatar" to JsonPrimitive(avatar),
                "character_description" to JsonPrimitive(description),
            ),
        )
        req(resp) { _ -> }
    }

    suspend fun deletePersona(id: Long) {
        val resp = api.legacy("/Api/UserCharacter/deleteCharacter", mapOf("character_id" to JsonPrimitive(id)))
        req(resp) { _ -> }
    }

    /** Sets (or clears, with [characterId] = 0) the persona used in a chat session. */
    suspend fun setSessionPersona(sessionId: Long, characterId: Long) {
        val resp = api.post(
            "/client/session/persona/set",
            mapOf("session_id" to JsonPrimitive(sessionId), "user_character_id" to JsonPrimitive(characterId)),
        )
        req(resp) { _ -> }
    }

    // ------------------------------------------------------------ profile: my bots & favorites

    private fun decodeRobotPage(el: JsonElement, page: Int, limit: Int): PagedResult<RobotCard> {
        val obj = el as? JsonObject
        val arr = when {
            obj != null -> (obj["data"] ?: obj["list"]) as? JsonArray ?: JsonArray(emptyList())
            el is JsonArray -> el
            else -> JsonArray(emptyList())
        }
        val items = api.json.decodeFromJsonElement(ListSerializer(RobotCard.serializer()), arr)
        val lastPage = obj?.get("last_page").asInt() ?: page
        val current = obj?.get("current_page").asInt() ?: page
        val total = obj?.get("total").asInt() ?: items.size
        val hasMore = items.isNotEmpty() && if (lastPage > 0) current < lastPage else items.size >= limit
        return PagedResult(items = items, page = page, hasMore = hasMore, total = total)
    }

    suspend fun myRobots(page: Int, limit: Int = 20): PagedResult<RobotCard> {
        val resp = api.legacy(
            "/Api/v1.0/Robots/userRobots",
            mapOf("page" to JsonPrimitive(page), "limit" to JsonPrimitive(limit)),
        )
        return decodeOrThrow(resp) { decodeRobotPage(it, page, limit) }
    }

    /** Public robots of any user (works for the logged-in user too). */
    suspend fun otherUserRobots(userId: Long, page: Int, limit: Int = 20): PagedResult<RobotCard> {
        val resp = api.legacy(
            "/Api/v1.0/Robots/otherUserRobots",
            mapOf(
                "find_user_id" to JsonPrimitive(userId),
                "page" to JsonPrimitive(page),
                "limit" to JsonPrimitive(limit),
            ),
        )
        return decodeOrThrow(resp) { decodeRobotPage(it, page, limit) }
    }

    // ------------------------------------------------------------ public profiles, followers, follow

    /** Public profile data of [userId] (`/Api/Follower/userInformation`). */
    suspend fun userProfileInfo(userId: Long): UserProfileInfo {
        if (userId <= 0L) throw ApiException(400, "Пользователь не найден")
        val resp = api.legacy(
            "/Api/Follower/userInformation",
            mapOf("find_user_id" to JsonPrimitive(userId)),
        )
        if (!resp.isSuccess) {
            if (resp.isAuthError) _authExpired.tryEmit(Unit)
            if (resp.isAuthError) throw ApiException(resp.status, errorText(resp))
            // Missing users come back as legacy status 0 with `msg: "success"`.
            if (resp.status == 0 && (resp.message.isBlank() || resp.message.equals("success", ignoreCase = true))) {
                throw ApiException(404, "Пользователь не найден")
            }
            throw ApiException(resp.status, errorText(resp))
        }
        val data = resp.data
        if (data == null || data is JsonNull) throw ApiException(404, "Пользователь не найден")
        return runCatching {
            api.json.decodeFromJsonElement(UserProfileInfo.serializer(), data)
        }.getOrElse {
            throw ApiException(500, "Не удалось разобрать профиль пользователя")
        }
    }

    /** Counters of the current account (`/Api/Follower/count`). */
    suspend fun selfCounts(): FollowerCount {
        val resp = api.legacy("/Api/Follower/count")
        return decodeOrThrow(resp) { api.json.decodeFromJsonElement(FollowerCount.serializer(), it) }
    }

    private fun decodeFollowPage(resp: ApiResponse, limit: Int): FollowListPage {
        return decodeOrThrow(resp) { el ->
            val arr = when (el) {
                is JsonArray -> el
                is JsonObject -> (el["data"] ?: el["list"] ?: el["items"]) as? JsonArray ?: JsonArray(emptyList())
                else -> JsonArray(emptyList())
            }
            val items = runCatching {
                api.json.decodeFromJsonElement(ListSerializer(FollowUser.serializer()), arr)
            }.getOrElse {
                arr.mapNotNull { item ->
                    runCatching { api.json.decodeFromJsonElement(FollowUser.serializer(), item) }.getOrNull()
                }
            }
            val lastCursor = items.lastOrNull()?.id?.takeIf { it > 0L }
            FollowListPage(
                items = items,
                nextCursor = lastCursor,
                hasMore = items.size >= limit && lastCursor != null,
            )
        }
    }

    /**
     * Followers (fans) list of [targetUserId]. On the server this endpoint is called
     * `/Api/Follower/attentions`; pagination is cursor-based via `last_id` (row relation id).
     */
    suspend fun fanUsers(
        targetUserId: Long,
        page: Int = 1,
        limit: Int = 15,
        lastId: Long? = null,
    ): FollowListPage {
        val m = LinkedHashMap<String, JsonElement>()
        if (targetUserId != store.uid) m["find_user_id"] = JsonPrimitive(targetUserId)
        m["page"] = JsonPrimitive(page)
        m["limit"] = JsonPrimitive(limit)
        if (lastId != null && lastId > 0L) m["last_id"] = JsonPrimitive(lastId)
        val resp = api.legacy("/Api/Follower/attentions", m)
        return decodeFollowPage(resp, limit)
    }

    /**
     * Following list of [targetUserId] (`/Api/Follower/followers`). Pagination is cursor-based
     * via `last_id`; for another user the request also carries the current viewer id.
     */
    suspend fun followingList(
        targetUserId: Long,
        page: Int = 1,
        limit: Int = 15,
        lastId: Long? = null,
    ): FollowListPage {
        val m = LinkedHashMap<String, JsonElement>()
        if (targetUserId != store.uid) m["find_user_id"] = JsonPrimitive(targetUserId)
        if (store.uid > 0L) m["user_id"] = JsonPrimitive(store.uid)
        m["page"] = JsonPrimitive(page)
        m["limit"] = JsonPrimitive(limit)
        if (lastId != null && lastId > 0L) m["last_id"] = JsonPrimitive(lastId)
        val resp = api.legacy("/Api/Follower/followers", m)
        return decodeFollowPage(resp, limit)
    }

    suspend fun followUser(userId: Long) {
        if (userId <= 0L) throw ApiException(400, "Пользователь не найден")
        val resp = api.legacy("/Api/Follower/follower", mapOf("follower_user_id" to JsonPrimitive(userId)))
        if (!resp.isSuccess) {
            if (resp.isAuthError) _authExpired.tryEmit(Unit)
            val raw = resp.message
            val friendly = when {
                raw.contains("frequent operations", ignoreCase = true) ->
                    "Слишком частые действия. Подождите немного и попробуйте снова."
                resp.isAuthError -> "Сессия истекла. Войдите снова."
                else -> errorText(resp)
            }
            throw ApiException(resp.status, friendly)
        }
    }

    suspend fun unfollowUser(userId: Long) {
        if (userId <= 0L) throw ApiException(400, "Пользователь не найден")
        val resp = api.legacy("/Api/Follower/cancelFollower", mapOf("follower_user_id" to JsonPrimitive(userId)))
        if (!resp.isSuccess) {
            if (resp.isAuthError) _authExpired.tryEmit(Unit)
            val raw = resp.message
            val friendly = when {
                raw.contains("frequent operations", ignoreCase = true) ->
                    "Слишком частые действия. Подождите немного и попробуйте снова."
                resp.isAuthError -> "Сессия истекла. Войдите снова."
                else -> errorText(resp)
            }
            throw ApiException(resp.status, friendly)
        }
    }

    /** Comments written by the current account (`/client/robot/user-comments`). */
    suspend fun myComments(page: Int = 1, limit: Int = 15): List<UserCommentItem> {
        val resp = api.get(
            "/client/robot/user-comments",
            mapOf("page" to page, "limit" to limit),
        )
        return decodeOrThrow(resp) { el ->
            val arr = when (el) {
                is JsonArray -> el
                is JsonObject -> (el["data"] ?: el["list"] ?: el["items"]) as? JsonArray ?: JsonArray(emptyList())
                else -> JsonArray(emptyList())
            }
            runCatching {
                api.json.decodeFromJsonElement(ListSerializer(UserCommentItem.serializer()), arr)
            }.getOrElse {
                arr.mapNotNull { item ->
                    runCatching { api.json.decodeFromJsonElement(UserCommentItem.serializer(), item) }.getOrNull()
                }
            }
        }
    }

    suspend fun favoriteRobots(page: Int, pageSize: Int = 20): PagedResult<RobotCard> {
        val resp = api.get("/client/robot/collects", mapOf("page" to page, "page_size" to pageSize))
        return decodeOrThrow(resp) { el ->
            val obj = el as? JsonObject
            val raw = when {
                obj != null -> obj["list"] ?: obj["data"] ?: obj["data_list"]
                else -> el
            }
            val arr = raw as? JsonArray
                ?: (raw as? JsonObject)?.let { (it["list"] ?: it["data"]) as? JsonArray }
                ?: JsonArray(emptyList())
            val items = api.json.decodeFromJsonElement(ListSerializer(RobotCard.serializer()), arr)
            val count = obj?.get("count").asInt() ?: items.size
            PagedResult(
                items = items,
                page = page,
                hasMore = items.isNotEmpty() && page * pageSize < maxOf(count, items.size),
                total = count,
            )
        }
    }

    /** Toggles "favorite" on a robot. Returns true when the robot is now collected. */
    suspend fun toggleCollect(robotId: Long): Boolean {
        val resp = api.get("/client/robot/collect", mapOf("robot_id" to robotId))
        var collected = false
        req(resp) { d ->
            collected = (d.obj?.get("action").asInt() ?: 0) == 1
        }
        return collected
    }

    /**
     * Likes a robot. The server only accepts a like once per account and reports the new
     * total as `data.count` (it has no endpoint to remove a robot like).
     */
    suspend fun upvoteRobot(robotId: Long): Int {
        if (robotId <= 0L) throw ApiException(400, "Персонаж не найден")
        val resp = api.get("/client/robot/upvote", mapOf("robot_id" to robotId))
        if (!resp.isSuccess) {
            if (resp.isAuthError) _authExpired.tryEmit(Unit)
            val raw = resp.message
            val friendly = when {
                raw.contains("You have liked", ignoreCase = true) ->
                    "Вы уже поставили лайк этому персонажу"
                raw.contains("frequent operations", ignoreCase = true) ->
                    "Слишком частые действия. Подождите немного и попробуйте снова."
                resp.isAuthError -> "Сессия истекла. Войдите снова."
                else -> errorText(resp)
            }
            throw ApiException(resp.status, friendly)
        }
        return resp.data?.obj?.get("count").asInt() ?: 0
    }

    // ------------------------------------------------------------ robot create / update / clone

    suspend fun categoryOptions(): List<CategoryOption> {
        val resp = api.get("/client/common/recommend/categories")
        val cards = decodeListFlexible(resp, RobotCard.serializer())
        val map = LinkedHashMap<Int, String>()
        for (card in cards) {
            for (c in card.category_list) {
                val id = c.id
                if (id > 0 && c.name.isNotBlank() && c.name.lowercase() != "all") map[id] = c.name
            }
        }
        return map.map { CategoryOption(it.key, it.value) }.sortedBy { it.name }
    }

    private fun robotPayloadJson(p: RobotPayload): Map<String, JsonElement> {
        val m = LinkedHashMap<String, JsonElement>()
        if (p.robotsId != null && p.robotsId > 0) m["robots_id"] = JsonPrimitive(p.robotsId)
        m["avatar"] = JsonPrimitive(p.avatar)
        m["robot_name"] = JsonPrimitive(p.robotName)
        m["gender"] = JsonPrimitive(p.gender)
        m["greeting"] = JsonPrimitive(p.greeting)
        m["scene"] = JsonPrimitive(p.scene)
        m["robot_description"] = JsonPrimitive(p.robotDescription)
        m["conversations"] = JsonPrimitive(p.conversations)
        m["attributes"] = JsonArray(
            p.attributes.filter { it.key.isNotBlank() || it.value.isNotBlank() }.map {
                buildJsonObject {
                    put("key", JsonPrimitive(it.key))
                    put("val", JsonPrimitive(it.value))
                }
            },
        )
        m["categories"] = JsonArray(p.categories.map { JsonPrimitive(it) })
        m["tags"] = JsonArray(
            p.tags.map { it.trim() }.filter { it.isNotEmpty() }.map {
                buildJsonObject {
                    put("id", JsonNull)
                    put("name", JsonPrimitive(it))
                }
            },
        )
        m["visibility"] = JsonPrimitive(p.visibility)
        m["definition_visibility"] = JsonPrimitive(p.definitionVisibility)
        m["guide_for_use"] = JsonPrimitive(p.guideForUse)
        m["guide_use_state"] = JsonPrimitive(p.guideUseState)
        m["voice_id"] = JsonPrimitive(p.voiceId)
        m["user_id"] = JsonPrimitive(0)
        if (p.backgroundMusicId != null && p.backgroundMusicId > 0) {
            m["background_music_id"] = JsonPrimitive(p.backgroundMusicId)
        }
        m["lorebook_ids"] = JsonArray(p.lorebookIds.map { JsonPrimitive(it) })
        if (p.sceneImages.isNotEmpty()) {
            m["scene_images"] = api.json.encodeToJsonElement(ListSerializer(SceneImage.serializer()), p.sceneImages)
        }
        if (!p.backgroundImage.isNullOrBlank()) {
            m["background_image"] = JsonPrimitive(p.backgroundImage)
            m["bg_image_source"] = JsonPrimitive(1)
        }
        return m
    }

    suspend fun createRobot(p: RobotPayload): Long {
        val resp = api.legacy("/Api/v1.0/Robots/create", robotPayloadJson(p))
        var robotId = 0L
        req(resp) { d -> robotId = d.obj?.get("robot_id").asLong() ?: 0L }
        if (robotId <= 0L) throw ApiException(500, "Сервер не вернул ID созданного персонажа")
        return robotId
    }

    suspend fun updateRobot(p: RobotPayload): Long {
        val resp = api.legacy("/Api/v1.0/Robots/update", robotPayloadJson(p))
        var robotId = p.robotsId ?: 0L
        req(resp) { d -> robotId = d.obj?.get("robot_id").asLong() ?: robotId }
        return robotId
    }

    /**
     * Loads everything needed to prefill the create/edit form. Uses the public detail endpoint
     * (also works for other users' robots when the author opened the definition) and merges the
     * legacy own-robot detail when it is available.
     */
    suspend fun robotEditSource(robotId: Long, forEdit: Boolean): RobotEditSource {
        val pubResp = api.legacy("/Api/Robots/detail", mapOf("robots_id" to JsonPrimitive(robotId)))
        if (!pubResp.isSuccess) {
            if (pubResp.isAuthError) _authExpired.tryEmit(Unit)
            throw ApiException(pubResp.status, errorText(pubResp))
        }
        val pub = runCatching {
            RobotDetailParser.parse(pubResp.data, api.json)
        }.getOrNull() ?: throw ApiException(pubResp.status, "Не удалось разобрать данные персонажа")

        val v1Resp = runCatching {
            api.legacy("/Api/v1.0/Robots/detail", mapOf("robot_id" to JsonPrimitive(robotId)))
        }.getOrNull()
        val v1 = if (v1Resp != null && v1Resp.isSuccess) v1Resp.data as? JsonObject else null

        // Some definition fields may only come inside `pre_fields` (a JSON string).
        val pre: JsonObject? = pub.pre_fields.asString()?.let { raw ->
            runCatching { api.json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
        }
        fun preStr(vararg keys: String): String {
            for (k in keys) pre?.get(k).asString()?.takeIf { it.isNotBlank() }?.let { return it }
            return ""
        }
        fun v1Str(key: String): String = v1?.get(key).asString().orEmpty()
        fun v1Int(key: String): Int? = v1?.get(key).asInt()

        val conversations = v1Str("conversations")
            .ifBlank { pub.conversations }
            .ifBlank { preStr("conversations", "prompt") }
        val attrs: List<RobotAttribute> = v1?.get("attributes")?.let { el ->
            runCatching { api.json.decodeFromJsonElement(ListSerializer(RobotAttribute.serializer()), el) }.getOrNull()
        } ?: pub.attributes

        val categoryIds: List<Int> = v1?.get("categories")?.let { el ->
            when (el) {
                is JsonArray -> el.mapNotNull { item ->
                    when (item) {
                        is JsonPrimitive -> item.content.toIntOrNull()
                            ?: pub.categories.firstOrNull { it.name == item.content }?.id
                        else -> null
                    }
                }
                else -> null
            }
        } ?: pub.categories.map { it.id }.filter { it > 0 }

        val guide = v1Str("guide_for_use").ifBlank { pub.guide_for_use }.ifBlank { preStr("guide_for_use") }
        val gender = v1Int("gender")?.takeIf { it in 1..3 } ?: pub.gender.takeIf { it in 1..3 } ?: 3
        val visibility = v1Int("visibility") ?: pub.visibility
        val definitionVisibility = v1Int("definition_visibility") ?: pub.definition_visibility
        val guideState = v1Int("guide_use_state") ?: pub.guide_use_state
        val voiceId = v1?.get("voice_id").asInt() ?: pub.voiceIdInt()

        return RobotEditSource(
            robotId = if (forEdit) robotId else null,
            name = v1Str("robot_name").ifBlank { pub.robot_name }.ifBlank { preStr("robot_name") },
            avatar = v1Str("avatar").ifBlank { pub.avatar },
            gender = gender,
            greeting = v1Str("greeting").ifBlank { pub.greeting }.ifBlank { preStr("greeting") },
            scene = v1Str("scene").ifBlank { pub.scene }.ifBlank { preStr("scene") },
            description = v1Str("robot_description").ifBlank { pub.robot_description }.ifBlank { preStr("robot_description", "description") },
            conversations = conversations,
            attributes = attrs,
            categoryIds = categoryIds,
            tags = pub.tags.map { it.name }.filter { it.isNotBlank() },
            visibility = visibility,
            definitionVisibility = definitionVisibility,
            guideForUse = guide,
            guideUseState = guideState,
            voiceId = voiceId,
            backgroundMusicId = pub.background_music_id,
            lorebookIds = pub.lorebooks.map { it.id }.filter { it > 0 },
            sceneImages = pub.scene_images.map {
                SceneImage(
                    id = it.id,
                    image_url = it.image_url,
                    trigger_desc = it.trigger_desc.ifBlank { it.trigger },
                    emotion = it.emotion,
                )
            },
            backgroundImage = pub.background_image,
        )
    }

    /** Deletes one of the user's own robots. */
    suspend fun deleteRobot(robotId: Long) {
        val resp = api.legacy("/Api/v1.0/Robots/delete", mapOf("robot_id" to JsonPrimitive(robotId)))
        req(resp) { _ -> }
    }

    // ------------------------------------------------------------ comments (read-only)

    /** Comments come either as a bare array or wrapped into `{list|data|items: [...]}`. */
    private fun decodeCommentList(el: JsonElement): List<RobotComment> {
        val arr = when (el) {
            is JsonArray -> el
            is JsonObject -> (el["list"] ?: el["data"] ?: el["items"]) as? JsonArray ?: JsonArray(emptyList())
            else -> JsonArray(emptyList())
        }
        return runCatching {
            api.json.decodeFromJsonElement(ListSerializer(RobotComment.serializer()), arr)
        }.getOrElse {
            // One malformed entry must not hide all the other comments.
            arr.mapNotNull { item ->
                runCatching { api.json.decodeFromJsonElement(RobotComment.serializer(), item) }.getOrNull()
            }
        }
    }

    /**
     * Top-level comments people left on a robot. [order] `1` = popular, `2` = newest;
     * the server returns 15 per page and an empty list past the last page.
     */
    suspend fun robotComments(robotId: Long, page: Int, order: Int = 1): List<RobotComment> {
        // The POST endpoint is the one the current clients use: unlike the legacy GET
        // `/client/robot/comments`, it returns freshly posted comments as well.
        val resp = api.post(
            "/client/robot/comment/list",
            mapOf(
                "robot_id" to JsonPrimitive(robotId),
                "page" to JsonPrimitive(page),
                "order" to JsonPrimitive(order),
            ),
        )
        return decodeOrThrow(resp) { decodeCommentList(it) }
    }

    /** Replies to one comment; same paging as [robotComments]. */
    suspend fun commentReplies(commentId: Long, robotId: Long, page: Int, order: Int = 1): List<RobotComment> {
        val resp = api.get(
            "/client/robot/comment/reply-list",
            mapOf("comment_id" to commentId, "robot_id" to robotId, "page" to page, "order" to order),
        )
        return decodeOrThrow(resp) { decodeCommentList(it) }
    }

    /**
     * Publishes a comment on a robot, or a reply when [replyToCommentId] is set.
     * For a reply to another reply, pass that reply's author as [atUserId]; when replying
     * directly to a top-level comment the server infers the recipient, so `0` is expected.
     */
    suspend fun sendRobotComment(
        robotId: Long,
        comment: String,
        replyToCommentId: Long = 0L,
        atUserId: Long = 0L,
        visible: Int = 1,
    ): RobotComment {
        val payload = LinkedHashMap<String, JsonElement>()
        payload["robot_id"] = JsonPrimitive(robotId)
        payload["comment"] = JsonPrimitive(comment)
        payload["visible"] = JsonPrimitive(visible)
        if (replyToCommentId > 0L) payload["comment_id"] = JsonPrimitive(replyToCommentId)
        if (atUserId > 0L) payload["at_user_id"] = JsonPrimitive(atUserId)
        val resp = api.post("/client/robot/comment/send", payload)
        if (!resp.isSuccess) {
            if (resp.isAuthError) _authExpired.tryEmit(Unit)
            val raw = resp.message
            val friendly = when {
                raw.contains("comment cannot be empty", ignoreCase = true) ->
                    "Введите текст комментария"
                raw.contains("frequent operations", ignoreCase = true) ->
                    "Слишком частые действия. Подождите немного и попробуйте снова."
                raw.contains("verification failed", ignoreCase = true) ->
                    "Сервер не смог подтвердить действие. Попробуйте позже."
                resp.isAuthError -> "Сессия истекла. Войдите снова."
                else -> errorText(resp)
            }
            throw ApiException(resp.status, friendly)
        }
        return decodeOrThrow(resp) { el ->
            api.json.decodeFromJsonElement(RobotComment.serializer(), el)
        }
    }

    /**
     * Toggles the current user's like on a robot comment or reply (the server flips the
     * existing like on/off). Returns the authoritative state and updated counter.
     */
    suspend fun toggleCommentUpvote(commentId: Long): CommentLikeState {
        if (commentId <= 0L) throw ApiException(400, "Комментарий ещё не сохранён на сервере")
        val resp = api.get("/client/robot/comment-upvote", mapOf("comment_id" to commentId))
        if (!resp.isSuccess) {
            if (resp.isAuthError) _authExpired.tryEmit(Unit)
            val raw = resp.message
            val friendly = when {
                raw.contains("frequent operations", ignoreCase = true) ->
                    "Слишком частые действия. Подождите немного и попробуйте снова."
                resp.isAuthError -> "Сессия истекла. Войдите снова."
                else -> errorText(resp)
            }
            throw ApiException(resp.status, friendly)
        }
        val obj = resp.data?.obj
        return CommentLikeState(
            liked = (obj?.get("is_upvote").asInt() ?: 0) > 0,
            count = obj?.get("upvote_count").asInt() ?: 0,
        )
    }

    /**
     * Asks the server to translate a comment or reply into the account language.
     * Returns the translated text (the server also stores it as `tr_content`).
     */
    suspend fun translateComment(commentId: Long): String {
        if (commentId <= 0L) throw ApiException(400, "Комментарий ещё не сохранён на сервере")
        val resp = api.get("/client/robot/comment-translation", mapOf("comment_id" to commentId))
        return decodeOrThrow(resp) { el ->
            val text = (el as? JsonObject)?.get("content").asString().orEmpty().trim()
            if (text.isEmpty()) throw ApiException(resp.status, "Сервер не вернул перевод")
            text
        }
    }

    /** Deletes the current user's own robot comment or reply. */
    suspend fun deleteRobotComment(commentId: Long) {
        if (commentId <= 0L) throw ApiException(400, "Комментарий ещё не сохранён на сервере")
        val resp = api.deleteQuery("/client/robot/comment-delete", mapOf("id" to commentId))
        if (!resp.isSuccess) {
            if (resp.isAuthError) _authExpired.tryEmit(Unit)
            val raw = resp.message
            val friendly = when {
                raw.contains("not found", ignoreCase = true) || raw.contains("not exist", ignoreCase = true) ->
                    "Комментарий уже удалён"
                raw.contains("frequent operations", ignoreCase = true) ->
                    "Слишком частые действия. Подождите немного и попробуйте снова."
                resp.isAuthError -> "Сессия истекла. Войдите снова."
                else -> errorText(resp)
            }
            throw ApiException(resp.status, friendly)
        }
    }

    // ------------------------------------------------------------ lorebooks

    suspend fun myLorebooks(page: Int = 1, pageSize: Int = 50): PagedResult<LorebookItem> {
        val resp = api.get("/client/lorebook/owned", mapOf("page" to page, "page_size" to pageSize))
        return decodeOrThrow(resp) { el ->
            val obj = el as? JsonObject
            val arr = when (el) {
                is JsonObject -> (el["list"] ?: el["data"]) as? JsonArray ?: JsonArray(emptyList())
                is JsonArray -> el
                else -> JsonArray(emptyList())
            }
            val items = api.json.decodeFromJsonElement(ListSerializer(LorebookItem.serializer()), arr)
            val total = obj?.get("total").asInt() ?: items.size
            val hasMore = obj?.get("has_more")?.let { (it as? JsonPrimitive)?.content == "true" || (it as? JsonPrimitive)?.content == "1" }
                ?: (items.size >= pageSize)
            PagedResult(items, page, hasMore, total)
        }
    }

    suspend fun lorebookDetail(id: Long): LorebookDetail {
        val resp = api.get("/client/lorebook/detail", mapOf("id" to id))
        return decodeOrThrow(resp) { api.json.decodeFromJsonElement(LorebookDetail.serializer(), it) }
    }

    suspend fun saveLorebook(
        id: Long?,
        title: String,
        description: String,
        entries: List<LorebookEntry>,
    ): LorebookItem? {
        val payload = LinkedHashMap<String, JsonElement>()
        if (id != null && id > 0) payload["id"] = JsonPrimitive(id)
        payload["title"] = JsonPrimitive(title)
        payload["description"] = JsonPrimitive(description)
        payload["entries"] = JsonArray(
            entries.mapIndexed { index, e ->
                buildJsonObject {
                    if (e.id > 0) put("id", JsonPrimitive(e.id))
                    put("title", JsonPrimitive(e.title))
                    put("content", JsonPrimitive(e.content))
                    put("keywords", JsonArray(e.keywords.filter { it.isNotBlank() }.map { JsonPrimitive(it.trim()) }))
                    put("sort", JsonPrimitive(if (e.sort != 0) e.sort else index))
                }
            },
        )
        val resp = api.post("/client/lorebook/save", payload)
        return decodeOrThrow(resp) { el ->
            runCatching { api.json.decodeFromJsonElement(LorebookItem.serializer(), el) }.getOrNull()
        }
    }

    suspend fun deleteLorebook(id: Long) {
        val resp = api.post("/client/lorebook/delete", mapOf("id" to JsonPrimitive(id)))
        req(resp) { _ -> }
    }

    // ------------------------------------------------------------ catalog: music, voices, scene templates

    suspend fun musicTracks(): List<MusicTrack> {
        val resp = api.get("/client/common/music")
        return decodeListFlexible(resp, MusicTrack.serializer())
    }

    suspend fun systemVoices(): List<VoiceItem> {
        val resp = api.get("/client/voice/system")
        return decodeListFlexible(resp, VoiceItem.serializer())
    }

    suspend fun sceneTemplates(): List<SceneTemplate> {
        val resp = api.get("/client/scene-image/templates")
        return decodeListFlexible(resp, SceneTemplate.serializer())
    }

    companion object {
        const val DEFAULT_AVATAR = "https://images.hiwaifu.com/static/images/default-avatar.png"
    }
}
