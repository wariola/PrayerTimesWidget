package com.prayertimes.widget.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.prayertimes.widget.data.PrayerPreferences
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Coordinates battery-friendly periodic updates (via [WorkManager]) and prayer-boundary
 * alarms (via [AlarmManager]) so the widget transitions accurately at each prayer time
 * and at midnight.
 */
object PrayerWidgetScheduler {

    private const val PERIODIC_WORK_NAME = "prayer_times_widget_periodic_update"
    private const val ALARM_REQUEST_CODE = 1001

    fun schedulePeriodicUpdates(context: Context) {
        val workRequest = PeriodicWorkRequestBuilder<PrayerUpdateWorker>(
            15,
            TimeUnit.MINUTES
        ).build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    fun scheduleNextBoundaryAlarm(context: Context, nextPrayerInstant: Instant) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return

        // Wake up at whichever occurs first: the next prayer time or local midnight
        val nextMidnight = LocalDate.now(ZoneId.systemDefault())
            .plusDays(1)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()

        val targetInstant = if (nextPrayerInstant.isBefore(nextMidnight)) {
            nextPrayerInstant
        } else {
            nextMidnight
        }

        // Add a small 2-second buffer so the clock is safely past the boundary when fired
        val triggerAtMillis = (targetInstant.toEpochMilli() + 2_000L)
            .coerceAtLeast(System.currentTimeMillis() + 5_000L)

        val pendingIntent = buildAlarmPendingIntent(appContext)
        val prefs = PrayerPreferences(appContext)
        val alarmType = if (prefs.notificationsEnabled || prefs.liveUpdateEnabled) {
            AlarmManager.RTC_WAKEUP
        } else {
            AlarmManager.RTC
        }

        try {
            val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()
            if (canUseExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    alarmType,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    alarmType,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                alarmType,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelAll(context: Context) {
        val appContext = context.applicationContext
        WorkManager.getInstance(appContext).cancelUniqueWork(PERIODIC_WORK_NAME)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        alarmManager?.cancel(buildAlarmPendingIntent(appContext))
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, PrayerTimesWidgetProvider::class.java).apply {
            action = PrayerTimesWidgetProvider.ACTION_PRAYER_TIME_ALARM
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
