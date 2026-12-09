package com.prayertimes.widget.model

/**
 * Supported Islamic prayer time calculation conventions.
 *
 * Each convention defines the sun depression angle for Fajr, either an Isha
 * depression angle or a fixed minute interval after Maghrib, and optional
 * precautionary minute offsets (ihtiyat) applied by national authorities.
 */
enum class CalculationMethod(
    val displayName: String,
    val shortName: String,
    val fajrAngle: Double,
    val ishaAngle: Double? = null,
    val ishaIntervalMinutes: Int? = null,
    val fajrOffsetMinutes: Int = 0,
    val sunriseOffsetMinutes: Int = 0,
    val dhuhrOffsetMinutes: Int = 0,
    val asrOffsetMinutes: Int = 0,
    val maghribOffsetMinutes: Int = 0,
    val ishaOffsetMinutes: Int = 0
) {
    MWL(
        displayName = "Muslim World League",
        shortName = "MWL",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),
    ISNA(
        displayName = "ISNA (North America)",
        shortName = "ISNA",
        fajrAngle = 15.0,
        ishaAngle = 15.0
    ),
    EGYPT(
        displayName = "Egyptian General Authority",
        shortName = "Egypt",
        fajrAngle = 19.5,
        ishaAngle = 17.5
    ),
    MAKKAH(
        displayName = "Umm Al-Qura (Makkah)",
        shortName = "Makkah",
        fajrAngle = 18.5,
        ishaIntervalMinutes = 90
    ),
    KARACHI(
        displayName = "University of Islamic Sciences, Karachi",
        shortName = "Karachi",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    ),
    JAKIM(
        displayName = "JAKIM (Malaysia)",
        shortName = "JAKIM",
        fajrAngle = 18.0,
        ishaAngle = 18.0,
        fajrOffsetMinutes = 2,
        sunriseOffsetMinutes = -1,
        dhuhrOffsetMinutes = 2,
        asrOffsetMinutes = 2,
        maghribOffsetMinutes = 2,
        ishaOffsetMinutes = 2
    ),
    SINGAPORE(
        displayName = "MUIS (Singapore)",
        shortName = "MUIS",
        fajrAngle = 20.0,
        ishaAngle = 18.0
    ),
    TURKEY(
        displayName = "Diyanet (Turkey)",
        shortName = "Diyanet",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    );

    companion object {
        fun fromNameOrDefault(name: String?, default: CalculationMethod = MWL): CalculationMethod {
            if (name.isNullOrBlank()) return default
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: default
        }

        /**
         * Picks a sensible default calculation convention from an ISO 3166-1 alpha-2 country code.
         */
        fun defaultForCountryCode(countryCode: String?): CalculationMethod {
            return when (countryCode?.uppercase()) {
                "US", "CA" -> ISNA
                "SA" -> MAKKAH
                "EG" -> EGYPT
                "PK", "IN", "BD", "AF" -> KARACHI
                "MY" -> JAKIM
                "SG", "ID", "BN" -> SINGAPORE
                "TR" -> TURKEY
                else -> MWL
            }
        }
    }
}
