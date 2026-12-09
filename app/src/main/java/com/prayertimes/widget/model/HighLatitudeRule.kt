package com.prayertimes.widget.model

/**
 * Adjustment strategies for latitudes above ~48° where twilight may persist all night.
 */
enum class HighLatitudeRule(
    val displayName: String,
    val displayNameMs: String
) {
    MIDDLE_OF_THE_NIGHT("Middle of the Night", "Pertengahan Malam"),
    SEVENTH_OF_THE_NIGHT("One-Seventh of the Night", "Satu Pertujuh Malam"),
    TWILIGHT_ANGLE("Twilight Angle (Angle / 60)", "Sudut Senja (Sudut / 60)"),
    NONE("None", "Tiada");

    fun labelFor(language: AppLanguage): String = when (language) {
        AppLanguage.MALAY -> displayNameMs
        AppLanguage.ENGLISH -> displayName
    }

    companion object {
        fun fromNameOrDefault(
            name: String?,
            default: HighLatitudeRule = MIDDLE_OF_THE_NIGHT
        ): HighLatitudeRule {
            if (name.isNullOrBlank()) return default
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: default
        }
    }
}
