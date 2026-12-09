package com.prayertimes.widget.model

/**
 * Daily prayer schedule entries displayed by the widget and companion app.
 */
enum class PrayerType(
    val displayName: String,
    val shortName: String,
    val displayNameMs: String,
    val shortNameMs: String,
    val isObligatoryPrayer: Boolean
) {
    FAJR("Fajr", "Fajr", "Subuh", "Subuh", true),
    SUNRISE("Sunrise", "Rise", "Syuruk", "Syuruk", false),
    DHUHR("Dhuhr", "Dhuhr", "Zohor", "Zohor", true),
    ASR("Asr", "Asr", "Asar", "Asar", true),
    MAGHRIB("Maghrib", "Maghr", "Maghrib", "Maghr", true),
    ISHA("Isha", "Isha", "Isyak", "Isyak", true);

    fun labelFor(language: AppLanguage, short: Boolean = false): String = when (language) {
        AppLanguage.MALAY -> if (short) shortNameMs else displayNameMs
        AppLanguage.ENGLISH -> if (short) shortName else displayName
    }
}
