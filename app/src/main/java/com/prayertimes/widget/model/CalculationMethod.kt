package com.prayertimes.widget.model

/**
 * Supported Islamic prayer time calculation conventions.
 *
 * Defaults to [JAKIM] (Malaysia) using the official post-2019 MKI standard
 * (18° Fajr / 18° Isha with +2m ihtiyat and -1m Syuruk offsets).
 */
enum class CalculationMethod(
    val displayName: String,
    val displayNameMs: String,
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
    JAKIM(
        displayName = "JAKIM (Malaysia)",
        displayNameMs = "JAKIM (Malaysia)",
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
        displayNameMs = "MUIS (Singapura)",
        shortName = "MUIS",
        fajrAngle = 20.0,
        ishaAngle = 18.0
    ),
    MWL(
        displayName = "Muslim World League",
        displayNameMs = "Liga Dunia Islam (MWL)",
        shortName = "MWL",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),
    ISNA(
        displayName = "ISNA (North America)",
        displayNameMs = "ISNA (Amerika Utara)",
        shortName = "ISNA",
        fajrAngle = 15.0,
        ishaAngle = 15.0
    ),
    EGYPT(
        displayName = "Egyptian General Authority",
        displayNameMs = "Pihak Berkuasa Mesir",
        shortName = "Egypt",
        fajrAngle = 19.5,
        ishaAngle = 17.5
    ),
    MAKKAH(
        displayName = "Umm Al-Qura (Makkah)",
        displayNameMs = "Umm Al-Qura (Makkah)",
        shortName = "Makkah",
        fajrAngle = 18.5,
        ishaIntervalMinutes = 90
    ),
    KARACHI(
        displayName = "University of Islamic Sciences, Karachi",
        displayNameMs = "Universiti Sains Islam, Karachi",
        shortName = "Karachi",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    ),
    TURKEY(
        displayName = "Diyanet (Turkey)",
        displayNameMs = "Diyanet (Turki)",
        shortName = "Diyanet",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    );

    fun labelFor(language: AppLanguage): String = when (language) {
        AppLanguage.MALAY -> displayNameMs
        AppLanguage.ENGLISH -> displayName
    }

    companion object {
        fun fromNameOrDefault(name: String?, default: CalculationMethod = JAKIM): CalculationMethod {
            if (name.isNullOrBlank()) return default
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: default
        }

        /**
         * Picks a regional calculation convention from an ISO 3166-1 alpha-2 country code.
         */
        fun defaultForCountryCode(countryCode: String?): CalculationMethod {
            val normalized = countryCode?.trim()?.uppercase()
            if (normalized.isNullOrEmpty()) return JAKIM
            return when (normalized) {
                "MY" -> JAKIM
                "SG", "ID", "BN" -> SINGAPORE
                "US", "CA" -> ISNA
                "SA", "AE", "QA", "KW", "BH", "OM", "YE" -> MAKKAH
                "EG", "SD", "LY", "LB", "SY", "JO", "PS", "IQ" -> EGYPT
                "PK", "IN", "BD", "AF" -> KARACHI
                "TR" -> TURKEY
                else -> MWL
            }
        }
    }
}
