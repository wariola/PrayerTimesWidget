package com.prayertimes.widget.calculation

import com.prayertimes.widget.model.AppLanguage
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * Formats a Gregorian [LocalDate] into an Umm al-Qura Islamic (Hijri) date string
 * in Bahasa Melayu (default) or English.
 */
object HijriDateFormatter {

    private val MONTH_NAMES_MS = arrayOf(
        "Muharam",
        "Safar",
        "Rabiulawal",
        "Rabiulakhir",
        "Jamadilawal",
        "Jamadilakhir",
        "Rejab",
        "Syaaban",
        "Ramadan",
        "Syawal",
        "Zulkaedah",
        "Zulhijjah"
    )

    private val MONTH_NAMES_EN = arrayOf(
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

    fun format(date: LocalDate, language: AppLanguage = AppLanguage.MALAY): String {
        return try {
            val hijri = HijrahDate.from(date)
            val day = hijri.get(ChronoField.DAY_OF_MONTH)
            val monthIndex = (hijri.get(ChronoField.MONTH_OF_YEAR) - 1).coerceIn(0, 11)
            val year = hijri.get(ChronoField.YEAR_OF_ERA)
            val months = if (language == AppLanguage.MALAY) MONTH_NAMES_MS else MONTH_NAMES_EN
            val era = if (language == AppLanguage.MALAY) "H" else "AH"
            "$day ${months[monthIndex]} $year $era"
        } catch (_: Exception) {
            ""
        }
    }
}
