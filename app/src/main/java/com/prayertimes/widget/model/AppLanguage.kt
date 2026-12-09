package com.prayertimes.widget.model

import java.util.Locale

/**
 * Supported in-app and widget display languages.
 * Defaults to Bahasa Melayu ([MALAY]) across the app and home-screen widgets.
 */
enum class AppLanguage(
    val code: String,
    val displayName: String,
    val locale: Locale
) {
    MALAY("ms", "Bahasa Melayu", Locale("ms", "MY")),
    ENGLISH("en", "English", Locale.ENGLISH);

    companion object {
        fun fromCodeOrDefault(code: String?, default: AppLanguage = MALAY): AppLanguage {
            if (code.isNullOrBlank()) return default
            return entries.firstOrNull {
                it.code.equals(code, ignoreCase = true) || it.name.equals(code, ignoreCase = true)
            } ?: default
        }
    }
}
