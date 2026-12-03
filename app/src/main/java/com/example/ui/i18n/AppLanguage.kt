package com.example.ui.i18n

import java.util.Locale

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val shortLabel: String,
) {
    ENGLISH("en", "English (US)", "EN"),
    SPANISH("es", "Español", "ES");

    fun locale(): Locale = when (this) {
        ENGLISH -> Locale.US
        SPANISH -> Locale.forLanguageTag("es-ES")
    }

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: ENGLISH
    }
}
