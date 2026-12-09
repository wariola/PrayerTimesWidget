package com.prayertimes.widget.model

/**
 * Juristic shadow-length factor used to determine the start of Asr prayer.
 */
enum class AsrMethod(
    val displayName: String,
    val shadowFactor: Double
) {
    STANDARD("Standard (Shafi'i, Maliki, Hanbali)", 1.0),
    HANAFI("Hanafi", 2.0);

    companion object {
        fun fromNameOrDefault(name: String?, default: AsrMethod = STANDARD): AsrMethod {
            if (name.isNullOrBlank()) return default
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: default
        }
    }
}
