package com.example.ui.i18n

import java.util.Locale

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val shortLabel: String,
) {
    ENGLISH("en", "English (US)", "EN"),
    SPANISH("es", "Español", "ES"),
    PORTUGUESE_BR("pt-BR", "Português (BR)", "PT"),
    FRENCH("fr", "Français", "FR"),
    GERMAN("de", "Deutsch", "DE"),
    ITALIAN("it", "Italiano", "IT");

    fun locale(): Locale = when (this) {
        ENGLISH -> Locale.US
        SPANISH -> Locale.forLanguageTag("es-ES")
        PORTUGUESE_BR -> Locale.forLanguageTag("pt-BR")
        FRENCH -> Locale.FRENCH
        GERMAN -> Locale.GERMAN
        ITALIAN -> Locale.ITALIAN
    }

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: ENGLISH
    }
}
