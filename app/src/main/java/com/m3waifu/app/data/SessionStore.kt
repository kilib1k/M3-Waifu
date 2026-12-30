package com.m3waifu.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import java.security.SecureRandom

/**
 * Persistent session + settings storage backed by SharedPreferences.
 * Tokens: `loginToken` is the account JWT (sent as `authorization` header), `adapterToken`
 * is the short-lived gateway token (sent as `token`). Both are required for API calls.
 */
class SessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("m3waifu_prefs", Context.MODE_PRIVATE)

    val deviceId: String
        get() = prefs.getString("device_id", null) ?: generateDeviceId().also {
            prefs.edit().putString("device_id", it).apply()
        }

    private fun generateDeviceId(): String {
        val rnd = SecureRandom()
        val sb = StringBuilder(32)
        repeat(32) { sb.append("0123456789ABCDEF"[rnd.nextInt(16)]) }
        return sb.toString()
    }

    val loginToken: String? get() = prefs.getString("login_token", null)
    val adapterToken: String? get() = prefs.getString("adapter_token", null)
    val uid: Long get() = prefs.getLong("uid", 0L)
    var isGuest: Boolean
        get() = prefs.getBoolean("is_guest", false)
        set(value) { prefs.edit().putBoolean("is_guest", value).apply() }

    var guestOpenId: String?
        get() = prefs.getString("guest_open_id", null)
        set(value) {
            val e = prefs.edit()
            if (value == null) e.remove("guest_open_id") else e.putString("guest_open_id", value)
            e.apply()
        }

    var userJson: String?
        get() = prefs.getString("user_json", null)
        set(value) { prefs.edit().putString("user_json", value).apply() }

    var lastCoins: Int
        get() = prefs.getInt("last_coins", 0)
        set(value) { prefs.edit().putInt("last_coins", value).apply() }

    val isLoggedIn: Boolean
        get() = !loginToken.isNullOrBlank() && !adapterToken.isNullOrBlank() && uid > 0L

    fun saveSession(
        loginToken: String,
        adapterToken: String,
        uid: Long,
        profileJson: String,
        guest: Boolean,
    ) {
        prefs.edit()
            .putString("login_token", loginToken)
            .putString("adapter_token", adapterToken)
            .putLong("uid", uid)
            .putString("user_json", profileJson)
            .putBoolean("is_guest", guest)
            .apply()
    }

    fun updateAdapterToken(token: String) {
        prefs.edit().putString("adapter_token", token).apply()
    }

    fun clearSession() {
        prefs.edit()
            .remove("login_token")
            .remove("adapter_token")
            .remove("uid")
            .remove("user_json")
            .remove("is_guest")
            .remove("guest_open_id")
            .apply()
    }

    fun authHeaders(): AuthHeaders? =
        if (isLoggedIn) AuthHeaders(uid = uid.toString(), token = adapterToken, authorization = loginToken) else null

    // ---- Settings (observable) ----

    /** 0 = system, 1 = light, 2 = dark */
    val darkMode = MutableStateFlow(prefs.getInt("dark_mode", 0))
    val dynamicColor = MutableStateFlow(prefs.getBoolean("dynamic_color", true))

    fun setDarkMode(value: Int) {
        prefs.edit().putInt("dark_mode", value).apply()
        darkMode.value = value
    }

    fun setDynamicColor(value: Boolean) {
        prefs.edit().putBoolean("dynamic_color", value).apply()
        dynamicColor.value = value
    }

    // ---- Language & translation ----
    // langMode: 0 = system language, 1 = manually selected language.

    val langMode = MutableStateFlow(prefs.getInt("lang_mode", 0))
    val langCode = MutableStateFlow(prefs.getString("lang_code", "") ?: "")
    val translateEnabled = MutableStateFlow(prefs.getBoolean("translate_enabled", false))

    fun setLangMode(value: Int) {
        prefs.edit().putInt("lang_mode", value).apply()
        langMode.value = value
    }

    fun setLangCode(value: String) {
        prefs.edit().putString("lang_code", value).apply()
        langCode.value = value
    }

    fun setTranslateEnabled(value: Boolean) {
        prefs.edit().putBoolean("translate_enabled", value).apply()
        translateEnabled.value = value
    }

    /** Language code derived from the device locale, restricted to the languages Hi Waifu supports. */
    fun systemLang(): String {
        val raw = java.util.Locale.getDefault().language.lowercase()
        val mapped = when (raw) {
            "in" -> "id"
            "iw" -> "he"
            "fil" -> "tl"
            "nb", "nn" -> "no"
            else -> raw
        }
        return if (mapped in SUPPORTED_LANGS) mapped else "en"
    }

    /** Language actually sent in API headers (`Lang`) and legacy request bodies (`lang`). */
    val effectiveLang: String
        get() = if (langMode.value == 1) langCode.value.ifBlank { systemLang() } else systemLang()

    companion object {
        val SUPPORTED_LANGS: Set<String> = setOf(
            "en", "ru", "uk", "es", "pt", "de", "fr", "it", "ja", "ko", "zh", "ar", "tr", "th", "vi", "id", "hi", "ms", "tl",
        )
    }
}
