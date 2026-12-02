package com.note.fehrist.data

enum class AppLanguage(val code: String, val nativeName: String) {
    TJ("tj", "Тоҷикӣ"),
    RU("ru", "Русский"),
    EN("en", "English");

    companion object {
        /** Picks the app language that matches a system locale tag, falling back to Russian. */
        fun fromLocale(languageTag: String): AppLanguage = when (languageTag.substringBefore('-').lowercase()) {
            "tg" -> TJ
            "en" -> EN
            else -> RU
        }
    }
}

enum class AccountDomain(val code: String) {
    CREDIT("credit"),
    ISLAMIC("islamic"),
    BUSINESS("business"),
    BUDGET("budget");

    companion object {
        fun fromCode(code: String?): AccountDomain? = entries.firstOrNull { it.code == code }
    }
}

/** Text available in each of the app languages. */
data class Localized(val tj: String, val ru: String, val en: String) {
    operator fun get(language: AppLanguage): String = when (language) {
        AppLanguage.TJ -> tj
        AppLanguage.RU -> ru
        AppLanguage.EN -> en
    }

    fun isBlank(): Boolean = tj.isBlank() && ru.isBlank() && en.isBlank()

    companion object {
        val EMPTY = Localized("", "", "")
    }
}

data class Account(
    val number: String,
    val domain: AccountDomain,
    val name: Localized,
    val description: Localized = Localized.EMPTY,
    /** Explicit parent number; null means it is derived from the number itself. */
    val parentNumber: String? = null,
) {
    /** Stable identifier: numbers are unique only within one chart of accounts. */
    val key: String get() = "${domain.code}:$number"
}
