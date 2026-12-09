package com.prayertimes.widget.calculation

import com.prayertimes.widget.model.AppLanguage
import com.prayertimes.widget.model.DailyPrayerTimes
import com.prayertimes.widget.model.PrayerType
import java.time.Duration
import java.time.ZonedDateTime

/**
 * Snapshot of the currently active prayer period and the next upcoming scheduled time.
 */
data class PrayerScheduleState(
    val todayTimes: DailyPrayerTimes,
    val currentPrayer: PrayerType?,
    val nextPrayer: PrayerType,
    val nextPrayerTime: ZonedDateTime,
    val isNextPrayerTomorrow: Boolean,
    val timeRemaining: Duration
)

/**
 * Resolves the active prayer, next upcoming prayer (including rollover to tomorrow's Fajr),
 * and human-readable localized countdown labels.
 */
object NextPrayerResolver {

    fun resolve(
        now: ZonedDateTime,
        todayTimes: DailyPrayerTimes,
        tomorrowTimes: DailyPrayerTimes
    ): PrayerScheduleState {
        val entries = todayTimes.asOrderedList()

        // Find the first entry strictly after 'now'
        val nextIndex = entries.indexOfFirst { (_, time) -> time.isAfter(now) }

        return if (nextIndex != -1) {
            val (nextType, nextTime) = entries[nextIndex]
            val currentType = if (nextIndex > 0) entries[nextIndex - 1].first else PrayerType.ISHA
            val remaining = Duration.between(now, nextTime).coerceAtLeast(Duration.ZERO)
            PrayerScheduleState(
                todayTimes = todayTimes,
                currentPrayer = currentType,
                nextPrayer = nextType,
                nextPrayerTime = nextTime,
                isNextPrayerTomorrow = false,
                timeRemaining = remaining
            )
        } else {
            // All of today's prayers have passed -> next prayer is tomorrow's Fajr
            val nextTime = tomorrowTimes.fajr
            val remaining = Duration.between(now, nextTime).coerceAtLeast(Duration.ZERO)
            PrayerScheduleState(
                todayTimes = todayTimes,
                currentPrayer = PrayerType.ISHA,
                nextPrayer = PrayerType.FAJR,
                nextPrayerTime = nextTime,
                isNextPrayerTomorrow = true,
                timeRemaining = remaining
            )
        }
    }

    /**
     * Formats a positive [Duration] into a concise localized countdown label
     * (e.g., "dlm 2j 15m" in Malay or "in 2h 15m" in English).
     */
    fun formatCountdown(
        duration: Duration,
        language: AppLanguage = AppLanguage.MALAY
    ): String {
        val prefix = if (language == AppLanguage.MALAY) "dlm" else "in"
        val hourUnit = if (language == AppLanguage.MALAY) "j" else "h"
        val totalSeconds = duration.seconds.coerceAtLeast(0L)
        if (totalSeconds < 60L) {
            return "$prefix <1m"
        }
        val totalMinutes = (totalSeconds + 30L) / 60L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0 && minutes > 0 -> "$prefix ${hours}${hourUnit} ${minutes}m"
            hours > 0 -> "$prefix ${hours}${hourUnit}"
            else -> "$prefix ${minutes}m"
        }
    }
}
