package com.prayertimes.widget.model

/**
 * Juristic shadow-length factor used to determine the start of Asr prayer.
 */
enum class AsrMethod(
    val displayName: String,
    val displayNameMs: String,
    val shadowFactor: Double
) {
    STANDARD(
        displayName = "Standard (Shafi'i, Maliki, Hanbali)",
        displayNameMs = "Standard (Syafi'i, Maliki, Hanbali)",
        shadowFactor = 1.0
    ),
    HANAFI(
        displayName = "Hanafi",
        displayNameMs = "Hanafi",
        shadowFactor = 2.0
    );

    fun labelFor(language: AppLanguage): String = when (language) {
        AppLanguage.MALAY -> displayNameMs
        AppLanguage.ENGLISH -> displayName
    }

    companion object {
        fun fromNameOrDefault(name: String?, default: AsrMethod = STANDARD): AsrMethod {
            if (name.isNullOrBlank()) return default
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: default
        }
    }
}
