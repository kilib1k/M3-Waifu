package com.m3waifu.app.ui

/** A language supported by Hi Waifu for translation / chat language. */
data class LanguageOption(val code: String, val label: String)

/** Languages offered in the language picker (Russian names, Russian first). */
val LANGUAGE_OPTIONS: List<LanguageOption> = listOf(
    LanguageOption("ru", "Русский"),
    LanguageOption("en", "Английский"),
    LanguageOption("uk", "Украинский"),
    LanguageOption("es", "Испанский"),
    LanguageOption("pt", "Португальский"),
    LanguageOption("de", "Немецкий"),
    LanguageOption("fr", "Французский"),
    LanguageOption("it", "Итальянский"),
    LanguageOption("ja", "Японский"),
    LanguageOption("ko", "Корейский"),
    LanguageOption("zh", "Китайский"),
    LanguageOption("ar", "Арабский"),
    LanguageOption("tr", "Турецкий"),
    LanguageOption("th", "Тайский"),
    LanguageOption("vi", "Вьетнамский"),
    LanguageOption("id", "Индонезийский"),
    LanguageOption("hi", "Хинди"),
    LanguageOption("ms", "Малайский"),
    LanguageOption("tl", "Филиппинский"),
)

/** Human-readable Russian name for a language code. */
fun languageLabel(code: String): String {
    val c = code.lowercase()
    return LANGUAGE_OPTIONS.firstOrNull { it.code == c }?.label ?: c.uppercase()
}
