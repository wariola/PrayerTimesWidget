package com.prayertimes.widget.calculation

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
 * and human-readable countdown labels.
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
     * Formats a positive [Duration] into a concise countdown label like "in 2h 15m" or "in 18m".
     */
    fun formatCountdown(duration: Duration): String {
        val totalSeconds = duration.seconds.coerceAtLeast(0L)
        if (totalSeconds < 60L) {
            return "in <1m"
        }
        // Round up partial minutes slightly so "1m 59s" shows "2m" rather than dropping early
        val totalMinutes = (totalSeconds + 30L) / 60L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0 && minutes > 0 -> "in ${hours}h ${minutes}m"
            hours > 0 -> "in ${hours}h"
            else -> "in ${minutes}m"
        }
    }
}
