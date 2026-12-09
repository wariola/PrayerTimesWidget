package com.prayertimes.widget.calculation

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * Formats a Gregorian [LocalDate] into an Umm al-Qura Islamic (Hijri) date string.
 */
object HijriDateFormatter {

    private val MONTH_NAMES = arrayOf(
        "Muharram",
        "Safar",
        "Rabi' I",
        "Rabi' II",
        "Jumada I",
        "Jumada II",
        "Rajab",
        "Sha'ban",
        "Ramadan",
        "Shawwal",
        "Dhu al-Qi'dah",
        "Dhu al-Hijjah"
    )

    fun format(date: LocalDate): String {
        return try {
            val hijri = HijrahDate.from(date)
            val day = hijri.get(ChronoField.DAY_OF_MONTH)
            val monthIndex = (hijri.get(ChronoField.MONTH_OF_YEAR) - 1).coerceIn(0, 11)
            val year = hijri.get(ChronoField.YEAR_OF_ERA)
            "$day ${MONTH_NAMES[monthIndex]} $year AH"
        } catch (_: Exception) {
            ""
        }
    }
}
