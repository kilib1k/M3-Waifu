package com.m3waifu.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

data class AuthHeaders(
    val uid: String? = null,
    val token: String? = null,
    val authorization: String? = null,
)

data class ApiResponse(
    val status: Int,
    val message: String,
    val data: JsonElement?,
    val root: JsonObject? = null,
) {
    val isSuccess: Boolean get() = status == 200
    val isAuthError: Boolean get() = status == 102 || status == -102

    fun dataOrThrow(): JsonElement {
        val d = data
        if (status == 200 && d != null && d !is JsonNull) return d
        throw ApiException(status, message)
    }
}

class ApiException(val status: Int, message: String) : Exception(message) {
    val isAuthError: Boolean get() = status == 102 || status == -102
}

/**
 * Low-level HTTP client for the Hi Waifu API.
 *
 * Re-implements the request signing of the official client from scratch:
 *  - GET: query string (insertion order, RFC3986-style encoding) + timestamp + secret -> MD5 in REQUEST-ID
 *  - POST/DELETE: compact JSON body (+ raw query if present) + timestamp + secret -> MD5
 *  - Legacy (/Api/... endpoints): sorted "k=v" pairs + legacy secret -> MD5 in body `sign`
 */
class ApiClient(private val store: SessionStore) {

    companion object {
        const val BASE = "https://api.hiwaifu.com"
        const val WS_URL = "wss://wss.hiwaifu.com/app/workbunny"
        private const val WS_AUTH_PATH = "/subscribe/auth"
        private const val SECRET = "qdiuk35mu492rkxja9spf9zrko6nyi3m"
        private const val LEGACY_SECRET = "z7irubtdbkev0sdx96xx4nchs6ovqu2q"
        private const val APP_VER = "3.12.0"
        private const val PACKAGE = "com.hiwaifu.app"
        private const val UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private const val HEX = "0123456789abcdef"

        fun md5(input: String): String {
            val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(digest.size * 2)
            for (b in digest) {
                val v = b.toInt() and 0xFF
                sb.append(HEX[v ushr 4]).append(HEX[v and 0x0F])
            }
            return sb.toString()
        }

        /** Same escaping as JavaScript encodeURIComponent / Python quote(safe="-_.!~*'()"). */
        fun encodeURIComponent(s: String): String {
            val bytes = s.toByteArray(Charsets.UTF_8)
            val sb = StringBuilder(bytes.size + 16)
            for (b in bytes) {
                val c = b.toInt() and 0xFF
                val ch = c.toChar()
                if (c in 0x30..0x39 || c in 0x41..0x5A || c in 0x61..0x7A || ch in "-_.!~*'()") {
                    sb.append(ch)
                } else {
                    sb.append('%')
                    sb.append("0123456789ABCDEF"[c ushr 4])
                    sb.append("0123456789ABCDEF"[c and 0x0F])
                }
            }
            return sb.toString()
        }

        /** Signature for legacy /Api/... POST bodies. */
        fun legacySign(params: Map<String, JsonElement>): String {
            val parts = ArrayList<String>()
            for (key in params.keys.sorted()) {
                if (key == "sign" || key == "attributes") continue
                val value = params[key] ?: continue
                when (value) {
                    is JsonNull -> continue
                    is JsonObject -> continue
                    is JsonArray -> {
                        if (key == "chat_id") {
                            val joined = value.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p !== JsonNull }?.content }
                                .joinToString(",")
                            if (joined.isNotEmpty()) parts.add("$key=$joined")
                        }
                    }
                    is JsonPrimitive -> {
                        if (value.isString) {
                            val s = value.content
                            if (s.isEmpty()) continue
                            parts.add("$key=$s")
                        } else {
                            val bool = value.booleanOrNull
                            if (bool != null) {
                                if (!bool) continue
                                parts.add("$key=" + if (key == "next") "true" else "1")
                            } else {
                                parts.add("$key=${value.content}")
                            }
                        }
                    }
                }
            }
            return md5(parts.joinToString("&") + LEGACY_SECRET)
        }
    }

    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        explicitNulls = false
        encodeDefaults = false
    }

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val refreshMutex = Mutex()
    private val deviceId: String get() = store.deviceId

    // ---------------------------------------------------------------- headers

    private fun baseHeaders(l: Long, rid: String, extra: Map<String, String> = emptyMap()): Headers.Builder {
        val b = Headers.Builder()
            .add("REQUEST-TIMESTAMP", l.toString())
            .add("DEVICE-ID", deviceId)
            .add("APP-VER", APP_VER)
            .add("PACKAGE", PACKAGE)
            .add("PHONE-PLATFORM", "web-client")
            .add("channel", "web")
            .add("PHONE-BRAND", "chrome")
            .add("PHONE-MODEL", "windows")
            .add("Lang", store.effectiveLang)
            .add("REQUEST-ID", rid)
            .add("Accept", "application/json")
            .add("User-Agent", UA)
        for ((k, v) in extra) b.set(k, v)
        return b
    }

    private fun Headers.Builder.withAuth(auth: AuthHeaders?): Headers.Builder {
        if (auth != null) {
            auth.uid?.takeIf { it.isNotBlank() }?.let { set("uid", it) }
            auth.token?.takeIf { it.isNotBlank() }?.let { set("token", it) }
            auth.authorization?.takeIf { it.isNotBlank() }?.let { set("authorization", it) }
        }
        return this
    }

    // ---------------------------------------------------------------- parsing

    private fun parseEnvelope(httpCode: Int, text: String): ApiResponse {
        val obj = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()
            ?: return ApiResponse(
                status = if (httpCode in 200..299) 500 else httpCode,
                message = "Ошибка сервера (HTTP $httpCode)",
                data = null,
            )
        val status = obj["status"].asContent()?.toIntOrNull() ?: httpCode
        val dataObj = obj["data"] as? JsonObject
        val info = dataObj?.get("info").asString()?.trim().orEmpty()
        val message = obj["message"].asString()?.trim().orEmpty()
        val legacyMsg = obj["msg"].asString()?.trim().orEmpty()
        var textMessage = when {
            info.isNotEmpty() && (message.isEmpty() || message.startsWith("Client error")) -> info
            message.isNotEmpty() -> message
            legacyMsg.isNotEmpty() -> legacyMsg
            else -> ""
        }
        if (textMessage.isEmpty()) textMessage = if (status == 200) "success" else "Ошибка сервера ($status)"
        return ApiResponse(status = status, message = textMessage, data = obj["data"], root = obj)
    }

    private suspend fun execute(request: Request): ApiResponse = withContext(Dispatchers.IO) {
        try {
            http.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                parseEnvelope(resp.code, body)
            }
        } catch (e: java.io.IOException) {
            ApiResponse(status = 0, message = "Нет соединения с сервером. Проверьте интернет и попробуйте снова.", data = null)
        }
    }

    // ---------------------------------------------------------------- raw requests

    private fun queryString(l: Long, params: Map<String, Any?>): String {
        val merged = LinkedHashMap<String, Any?>()
        merged["timestamp"] = l
        merged["group_scene"] = ""
        merged["content"] = ""
        merged["facility"] = "h5"
        merged["device_id"] = deviceId
        merged.putAll(params)
        return merged.entries
            .filter { (_, v) -> v != null && v !is Iterable<*> && v !is Array<*> }
            .joinToString("&") { (k, v) ->
                val s = v.toString()
                if (s.isEmpty()) k else "$k=${encodeURIComponent(s)}"
            }
    }

    suspend fun rawGet(path: String, params: Map<String, Any?> = emptyMap(), auth: AuthHeaders? = null): ApiResponse {
        val l = System.currentTimeMillis()
        val qs = queryString(l, params)
        val rid = md5(qs + l + SECRET)
        val url = BASE + path + if (qs.isNotEmpty()) "?$qs" else ""
        val req = Request.Builder()
            .url(url)
            .headers(baseHeaders(l, rid).withAuth(auth).build())
            .get()
            .build()
        return execute(req)
    }

    /** Signed DELETE with query parameters, as used by `/client/robot/comment-delete`. */
    suspend fun rawDeleteQuery(path: String, params: Map<String, Any?> = emptyMap(), auth: AuthHeaders? = null): ApiResponse {
        val l = System.currentTimeMillis()
        val qs = queryString(l, params)
        val rid = md5(qs + l + SECRET)
        val url = BASE + path + if (qs.isNotEmpty()) "?$qs" else ""
        val req = Request.Builder()
            .url(url)
            .headers(baseHeaders(l, rid).withAuth(auth).build())
            .delete()
            .build()
        return execute(req)
    }

    private fun bodyMap(l: Long, data: Map<String, JsonElement>): LinkedHashMap<String, JsonElement> {
        val m = LinkedHashMap<String, JsonElement>()
        m["timestamp"] = JsonPrimitive(l)
        m["group_scene"] = JsonPrimitive("")
        m["content"] = JsonPrimitive("")
        m["facility"] = JsonPrimitive("h5")
        m["device_id"] = JsonPrimitive(deviceId)
        m.putAll(data)
        return m
    }

    suspend fun rawPost(
        path: String,
        data: Map<String, JsonElement> = emptyMap(),
        auth: AuthHeaders? = null,
        extraHeaders: Map<String, String> = emptyMap(),
    ): ApiResponse {
        val l = System.currentTimeMillis()
        val body = JsonObject(bodyMap(l, data)).toString()
        val rid = md5(body + l + SECRET)
        val req = Request.Builder()
            .url(BASE + path)
            .headers(baseHeaders(l, rid, extraHeaders).withAuth(auth).add("Content-Type", "application/json").build())
            .post(body.toRequestBody(JSON_MEDIA))
            .build()
        return execute(req)
    }

    suspend fun rawDelete(
        path: String,
        data: Map<String, JsonElement> = emptyMap(),
        auth: AuthHeaders? = null,
    ): ApiResponse {
        val l = System.currentTimeMillis()
        val body = JsonObject(bodyMap(l, data)).toString()
        val rid = md5(body + l + SECRET)
        val req = Request.Builder()
            .url(BASE + path)
            .headers(baseHeaders(l, rid).withAuth(auth).add("Content-Type", "application/json").build())
            .delete(body.toRequestBody(JSON_MEDIA))
            .build()
        return execute(req)
    }

    suspend fun rawLegacy(
        path: String,
        data: Map<String, JsonElement> = emptyMap(),
        auth: AuthHeaders? = null,
    ): ApiResponse {
        val l = System.currentTimeMillis()
        val m = LinkedHashMap<String, JsonElement>()
        m["facility"] = JsonPrimitive("h5")
        m["device_id"] = JsonPrimitive(deviceId)
        m["deviceid"] = JsonPrimitive(deviceId)
        m["timestamp"] = JsonPrimitive(l)
        m["app_ver"] = JsonPrimitive(APP_VER)
        m["package"] = JsonPrimitive(PACKAGE)
        m["phone_brand"] = JsonPrimitive("chrome")
        m["phone_model"] = JsonPrimitive("windows")
        m["lang"] = JsonPrimitive(store.effectiveLang)
        m.putAll(data)
        m["sign"] = JsonPrimitive(legacySign(m))
        val body = JsonObject(m).toString()
        val headers = Headers.Builder()
            .add("PHONE-PLATFORM", "web-client")
            .add("APP-Ver", APP_VER)
            .add("DEVICE-ID", deviceId)
            .add("APP-VER", APP_VER)
            .add("PACKAGE", PACKAGE)
            .add("Lang", store.effectiveLang)
            .add("Content-Type", "application/json")
            .add("User-Agent", UA)
            .add("Accept", "application/json")
            .add("REQUEST-TIMESTAMP", l.toString())
            .add("REQUEST-ID", UUID.randomUUID().toString())
            .withAuth(auth)
            .build()
        val req = Request.Builder()
            .url(BASE + path)
            .headers(headers)
            .post(body.toRequestBody(JSON_MEDIA))
            .build()
        return execute(req)
    }

    // ---------------------------------------------------------------- authenticated requests

    suspend fun get(path: String, params: Map<String, Any?> = emptyMap()): ApiResponse =
        withAuthRetry { rawGet(path, params, it) }

    suspend fun post(path: String, data: Map<String, JsonElement> = emptyMap()): ApiResponse =
        withAuthRetry { rawPost(path, data, it) }

    suspend fun delete(path: String, data: Map<String, JsonElement> = emptyMap()): ApiResponse =
        withAuthRetry { rawDelete(path, data, it) }

    suspend fun deleteQuery(path: String, params: Map<String, Any?> = emptyMap()): ApiResponse =
        withAuthRetry { rawDeleteQuery(path, params, it) }

    suspend fun legacy(path: String, data: Map<String, JsonElement> = emptyMap()): ApiResponse =
        withAuthRetry { rawLegacy(path, data, it) }

    /** Signed POST with explicit auth headers (used for login/adapter endpoints and WS channel auth). */
    suspend fun postAs(
        path: String,
        data: Map<String, JsonElement>,
        auth: AuthHeaders?,
        extraHeaders: Map<String, String> = emptyMap(),
    ): ApiResponse = rawPost(path, data, auth, extraHeaders)

    /** Signed POST without any auth headers (for /client/user/login). */
    suspend fun postAnon(path: String, data: Map<String, JsonElement>): ApiResponse = rawPost(path, data, null)

    /** Uploads bytes to a pre-signed OSS URL (PUT). No signing / auth headers are sent. */
    suspend fun uploadPut(url: String, bytes: ByteArray, mime: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val type = mime.toMediaType()
            val req = Request.Builder()
                .url(url)
                .put(bytes.toRequestBody(type))
                .build()
            http.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun subscribeAuth(channelName: String, socketId: String): ApiResponse =
        rawPost(
            WS_AUTH_PATH,
            mapOf("channel_name" to JsonPrimitive(channelName), "socket_id" to JsonPrimitive(socketId)),
            store.authHeaders(),
        )

    private suspend fun withAuthRetry(call: suspend (AuthHeaders?) -> ApiResponse): ApiResponse {
        var resp = call(store.authHeaders())
        if (resp.isAuthError) {
            if (refreshAuth(resp.status)) {
                resp = call(store.authHeaders())
            }
        }
        return resp
    }

    /** Tries to obtain a fresh gateway token. Returns true when a retry makes sense. */
    private suspend fun refreshAuth(failedStatus: Int): Boolean = refreshMutex.withLock {
        val loginToken = store.loginToken?.takeIf { it.isNotBlank() } ?: return false

        // 1) If the gateway token expired, ask /client/common/adapter/retoken for a new one.
        if (failedStatus == -102) {
            val r = rawPost(
                "/client/common/adapter/retoken",
                emptyMap(),
                AuthHeaders(authorization = loginToken),
                mapOf("device_id" to deviceId),
            )
            val token = adapterTokenOf(r.data)
            if (r.status == 200 && !token.isNullOrBlank()) {
                store.updateAdapterToken(token)
                return true
            }
        }

        // 2) Fall back to a fresh adapter login with the account token.
        val adapter = rawPost(
            "/client/common/adapter/login",
            mapOf("authorization" to JsonPrimitive(loginToken)),
            AuthHeaders(authorization = loginToken),
        )
        val token = adapterTokenOf(adapter.data)
        if (adapter.status == 200 && !token.isNullOrBlank()) {
            store.updateAdapterToken(token)
            return true
        }
        false
    }
}

internal fun String.lowerNoLocale(): String = lowercase(Locale.ROOT)

/**
 * The gateway returns tokens in `data.token` (web/app adapter login and retoken); some legacy
 * endpoints wrap payloads in `data.obj`. Accept both shapes.
 */
internal fun adapterTokenOf(data: JsonElement?): String? {
    val obj = data as? JsonObject ?: return null
    return obj["token"].asString() ?: (obj["obj"] as? JsonObject)?.get("token").asString()
}

internal fun payloadObjectOf(data: JsonElement?): JsonObject? {
    val obj = data as? JsonObject ?: return null
    return (obj["obj"] as? JsonObject) ?: obj
}
