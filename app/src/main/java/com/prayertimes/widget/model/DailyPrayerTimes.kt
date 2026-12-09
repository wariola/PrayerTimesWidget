package com.prayertimes.widget.model

import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * Calculated prayer times for a single calendar date in the target time zone.
 */
data class DailyPrayerTimes(
    val date: LocalDate,
    val fajr: ZonedDateTime,
    val sunrise: ZonedDateTime,
    val dhuhr: ZonedDateTime,
    val asr: ZonedDateTime,
    val maghrib: ZonedDateTime,
    val isha: ZonedDateTime
) {
    fun timeFor(type: PrayerType): ZonedDateTime = when (type) {
        PrayerType.FAJR -> fajr
        PrayerType.SUNRISE -> sunrise
        PrayerType.DHUHR -> dhuhr
        PrayerType.ASR -> asr
        PrayerType.MAGHRIB -> maghrib
        PrayerType.ISHA -> isha
    }

    fun asOrderedList(): List<Pair<PrayerType, ZonedDateTime>> = listOf(
        PrayerType.FAJR to fajr,
        PrayerType.SUNRISE to sunrise,
        PrayerType.DHUHR to dhuhr,
        PrayerType.ASR to asr,
        PrayerType.MAGHRIB to maghrib,
        PrayerType.ISHA to isha
    )
}
