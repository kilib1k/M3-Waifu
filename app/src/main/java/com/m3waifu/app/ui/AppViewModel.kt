package com.m3waifu.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m3waifu.app.data.CoinBalance
import com.m3waifu.app.data.HiWaifuRepository
import com.m3waifu.app.data.SessionStore
import com.m3waifu.app.data.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

/** App-wide state: session, profile, coins and settings. */
class AppViewModel(
    private val repo: HiWaifuRepository,
    private val store: SessionStore,
) : ViewModel() {

    private val _loggedIn = MutableStateFlow(store.isLoggedIn)
    val loggedIn: StateFlow<Boolean> = _loggedIn

    private val _profile = MutableStateFlow(loadProfile())
    val profile: StateFlow<UserProfile?> = _profile

    private val _coins = MutableStateFlow<CoinBalance?>(null)
    val coins: StateFlow<CoinBalance?> = _coins

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    val darkMode: StateFlow<Int> = store.darkMode
    val dynamicColor: StateFlow<Boolean> = store.dynamicColor

    /** 0 = follow the system language, 1 = use [langCode]. */
    val langMode: StateFlow<Int> = store.langMode
    val langCode: StateFlow<String> = store.langCode

    /**
     * Language for which the server-side language + character-translation settings are
     * confirmed to be applied. `null` while the initial sync is still in flight; screens that
     * show server-translated content (home feed) wait for it and reload when it changes.
     */
    private val _contentLang = MutableStateFlow<String?>(null)
    val contentLang: StateFlow<String?> = _contentLang

    private var langSyncJob: Job? = null

    private fun characterTranslationOn(p: UserProfile): Boolean {
        if (p.is_robot_translation == 0) return false
        val obj = p.character_translation as? JsonObject ?: return false
        return listOf("profile", "greeting", "robot_name").all { key ->
            (obj[key] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() == 1
        }
    }

    private val allTranslationsOn = buildJsonObject {
        put("profile", JsonPrimitive(1))
        put("greeting", JsonPrimitive(1))
        put("robot_name", JsonPrimitive(1))
    }

    private val json get() = repo.api.json

    init {
        viewModelScope.launch {
            repo.authExpired.collect {
                if (_loggedIn.value) {
                    clearLocalSession()
                    _message.value = "Сессия истекла. Войдите снова."
                }
            }
        }
        if (store.isLoggedIn) syncLanguage(force = false)
    }

    private fun loadProfile(): UserProfile? {
        val raw = store.userJson ?: return null
        return runCatching { json.decodeFromString(UserProfile.serializer(), raw) }.getOrNull()
    }

    private fun saveProfile(profile: UserProfile) {
        store.userJson = json.encodeToString(UserProfile.serializer(), profile)
    }

    fun onLoggedIn(profile: UserProfile) {
        _profile.value = profile
        _loggedIn.value = true
        _coins.value = CoinBalance(energy_coin = profile.coin, start_coin = profile.star_coin)
        refreshProfile()
        refreshCoins()
        syncLanguage(force = false)
    }

    fun consumeMessage() {
        _message.value = null
    }

    fun refreshProfile() {
        if (!store.isLoggedIn) return
        viewModelScope.launch {
            runCatching { repo.refreshProfile() }.onSuccess { p ->
                val updated = _profile.value?.copy(
                    name = p.name,
                    avatar = p.avatar,
                    gender = p.gender,
                    author_note = p.author_note,
                    email = p.email,
                    vip = p.vip,
                    ad_free = p.ad_free,
                    coin = p.coin,
                    star_coin = p.star_coin,
                    nsfw = p.nsfw,
                    is_bind_email = p.is_bind_email,
                    login_type = p.login_type,
                    reg_time = p.reg_time,
                    lang_code = p.lang_code,
                    is_translate = p.is_translate,
                    is_robot_translation = p.is_robot_translation,
                    character_translation = p.character_translation,
                ) ?: p
                _profile.value = updated
                saveProfile(updated)
                _coins.update { c ->
                    c?.copy(energy_coin = p.coin, start_coin = p.star_coin)
                        ?: CoinBalance(energy_coin = p.coin, start_coin = p.star_coin)
                }
            }
        }
    }

    /** Applies a profile returned by [HiWaifuRepository.updateProfile] to the app-wide state. */
    fun onProfileEdited(p: UserProfile) {
        val updated = _profile.value?.copy(
            name = p.name,
            avatar = p.avatar,
            gender = p.gender,
            author_note = p.author_note,
            coin = p.coin,
            star_coin = p.star_coin,
            nsfw = p.nsfw,
            email = p.email,
            vip = p.vip,
            ad_free = p.ad_free,
            is_bind_email = p.is_bind_email,
            login_type = p.login_type,
            reg_time = p.reg_time,
            lang_code = p.lang_code,
            is_translate = p.is_translate,
            is_robot_translation = p.is_robot_translation,
            character_translation = p.character_translation,
        ) ?: p
        _profile.value = updated
        saveProfile(updated)
        _coins.update { c ->
            c?.copy(energy_coin = p.coin, start_coin = p.star_coin)
                ?: CoinBalance(energy_coin = p.coin, start_coin = p.star_coin)
        }
    }

    fun refreshCoins() {
        if (!store.isLoggedIn) return
        viewModelScope.launch {
            runCatching { repo.coinBalance() }.onSuccess { _coins.value = it }
        }
    }

    fun setNsfw(value: Int) {
        val prev = _profile.value ?: return
        if (prev.nsfw == value) return
        _profile.value = prev.copy(nsfw = value)
        viewModelScope.launch {
            runCatching { repo.updateNsfw(value) }.onSuccess {
                _profile.value?.let { saveProfile(it) }
            }.onFailure { e ->
                _profile.value = prev
                _message.value = e.message ?: "Не удалось изменить настройку"
            }
        }
    }

    fun setDarkMode(value: Int) = store.setDarkMode(value)

    fun setDynamicColor(value: Boolean) = store.setDynamicColor(value)

    // ---- language & translation ----

    /** Language derived from the device locale, restricted to languages supported by Hi Waifu. */
    fun systemLang(): String = store.systemLang()

    /** Language code that is currently applied (header `Lang`, legacy `lang`, account `lang_code`). */
    fun effectiveLang(): String = store.effectiveLang

    /**
     * Changes the language used by the app and stored on the account. When [mode] is 0 the
     * device language is used; otherwise [code] is applied. The server-side setting makes bots
     * reply and translate messages into this language.
     */
    fun setLanguage(mode: Int, code: String) {
        store.setLangMode(if (mode == 0) 0 else 1)
        if (code.isNotBlank()) store.setLangCode(code)
        viewModelScope.launch {
            langSyncJob?.cancel()
            syncLanguage(force = true)
        }
    }

    private fun syncLanguage(force: Boolean) {
        if (!store.isLoggedIn) return
        val lang = store.effectiveLang
        val current = _profile.value
        if (current == null) {
            _contentLang.value = lang
            return
        }
        val needsSync = force || current.lang_code != lang || current.is_translate == 0 ||
            !characterTranslationOn(current)
        if (!needsSync) {
            _contentLang.value = lang
            return
        }
        langSyncJob?.cancel()
        langSyncJob = viewModelScope.launch {
            runCatching {
                repo.updateLanguage(current.name, lang, translate = true)
                // Profile/description translation lives behind set-config and is stored
                // separately from the legacy language fields.
                val charsOn = try {
                    repo.enableCharacterTranslation()
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    false
                }
                val base = _profile.value ?: current
                base.copy(
                    user_id = base.user_id,
                    token = "",
                    name = base.name,
                    avatar = base.avatar,
                    author_note = base.author_note,
                    email = base.email,
                    vip = base.vip,
                    ad_free = base.ad_free,
                    coin = base.coin,
                    star_coin = base.star_coin,
                    nsfw = base.nsfw,
                    login_type = base.login_type,
                    is_bind_email = base.is_bind_email,
                    is_set_password = base.is_set_password,
                    reg_time = base.reg_time,
                    lang_code = lang,
                    is_translate = 1,
                    is_robot_translation = if (charsOn) 1 else base.is_robot_translation,
                    character_translation = if (charsOn) allTranslationsOn else base.character_translation,
                )
            }
                .onSuccess { merged ->
                    _profile.value = merged
                    saveProfile(merged)
                    _contentLang.value = lang
                }
                .onFailure { e ->
                    if (e is CancellationException) return@onFailure
                    if (force) _message.value = e.message ?: "Не удалось применить язык"
                    // Let the feed load with the old server state instead of waiting forever.
                    _contentLang.value = lang
                }
        }
    }

    fun logout() {
        clearLocalSession()
    }

    private fun clearLocalSession() {
        store.clearSession()
        _profile.value = null
        _coins.value = null
        _contentLang.value = null
        _loggedIn.value = false
    }
}
