package com.prayertimes.widget.notification

import com.prayertimes.widget.model.DailyPrayerTimes
import com.prayertimes.widget.model.PrayerType
import java.time.ZonedDateTime

/**
 * Pure-Kotlin snapshot of the next obligatory prayer notification to schedule.
 */
data class ScheduledPrayerAlert(
    val prayer: PrayerType,
    val triggerTime: ZonedDateTime,
    val notificationKey: String
)

/**
 * Resolves the next obligatory daily prayer (Fajr, Dhuhr, Asr, Maghrib, Isha — excluding Sunrise)
 * and validates delivery grace windows so alarms delayed by Doze still notify while stale
 * alarms from hours earlier are skipped cleanly.
 */
object PrayerNotificationPlanner {

    const val EARLY_TOLERANCE_MS = 60_000L
    const val DEFAULT_GRACE_WINDOW_MS = 30 * 60_000L

    fun nextObligatoryPrayer(
        now: ZonedDateTime,
        todayTimes: DailyPrayerTimes,
        tomorrowTimes: DailyPrayerTimes
    ): ScheduledPrayerAlert {
        val nextToday = todayTimes.asOrderedList()
            .firstOrNull { (type, time) -> type.isObligatoryPrayer && time.isAfter(now) }

        val (prayer, triggerTime) = nextToday ?: (PrayerType.FAJR to tomorrowTimes.fajr)
        return ScheduledPrayerAlert(
            prayer = prayer,
            triggerTime = triggerTime,
            notificationKey = buildNotificationKey(prayer, triggerTime)
        )
    }

    fun buildNotificationKey(prayer: PrayerType, prayerTime: ZonedDateTime): String =
        "${prayerTime.toLocalDate()}:${prayer.name}"

    fun isWithinDeliveryGraceWindow(
        scheduledTimeMillis: Long,
        nowMillis: Long,
        graceWindowMillis: Long = DEFAULT_GRACE_WINDOW_MS
    ): Boolean {
        val delta = nowMillis - scheduledTimeMillis
        return delta >= -EARLY_TOLERANCE_MS && delta <= graceWindowMillis
    }
}
