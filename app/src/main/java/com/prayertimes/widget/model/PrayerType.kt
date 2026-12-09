package com.prayertimes.widget.model

/**
 * Daily prayer schedule entries displayed by the widget and companion app.
 */
enum class PrayerType(
    val displayName: String,
    val shortName: String,
    val isObligatoryPrayer: Boolean
) {
    FAJR("Fajr", "Fajr", true),
    SUNRISE("Sunrise", "Rise", false),
    DHUHR("Dhuhr", "Dhuhr", true),
    ASR("Asr", "Asr", true),
    MAGHRIB("Maghrib", "Maghr", true),
    ISHA("Isha", "Isha", true)
}
