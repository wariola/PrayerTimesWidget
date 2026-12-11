package com.prayertimes.widget.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.prayertimes.widget.calculation.PrayerTimeCalculator
import com.prayertimes.widget.data.PrayerPreferences
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Schedules a single low-overhead native [AlarmManager] wake-up for the next obligatory prayer
 * time (Fajr, Dhuhr, Asr, Maghrib, or Isha) when notifications are enabled.
 *
 * Uses no foreground services or wake locks, and gracefully falls back to
 * [AlarmManager.setAndAllowWhileIdle] when exact alarm permission is not granted.
 */
object PrayerNotificationScheduler {

    private const val NOTIFICATION_ALARM_REQUEST_CODE = 2002

    fun syncSchedule(context: Context) {
        val appContext = context.applicationContext
        val prefs = PrayerPreferences(appContext)
        if (!prefs.notificationsEnabled || !PrayerNotificationHelper.hasNotificationPermission(appContext)) {
            cancel(appContext)
            return
        }

        val location = prefs.getSavedLocation()
        if (location == null) {
            cancel(appContext)
            return
        }

        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return

        val zoneId = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zoneId)
        val today = now.toLocalDate()

        val todayTimes = PrayerTimeCalculator.calculate(
            date = today,
            latitude = location.latitude,
            longitude = location.longitude,
            zoneId = zoneId,
            method = prefs.calculationMethod,
            asrMethod = prefs.asrMethod,
            highLatitudeRule = prefs.highLatitudeRule
        )
        val tomorrowTimes = PrayerTimeCalculator.calculate(
            date = today.plusDays(1),
            latitude = location.latitude,
            longitude = location.longitude,
            zoneId = zoneId,
            method = prefs.calculationMethod,
            asrMethod = prefs.asrMethod,
            highLatitudeRule = prefs.highLatitudeRule
        )

        val nextAlert = PrayerNotificationPlanner.nextObligatoryPrayer(now, todayTimes, tomorrowTimes)
        val triggerAtMillis = nextAlert.triggerTime.toInstant().toEpochMilli()
            .coerceAtLeast(System.currentTimeMillis() + 5_000L)

        val pendingIntent = buildAlarmPendingIntent(
            context = appContext,
            prayerName = nextAlert.prayer.name,
            triggerTimeMillis = nextAlert.triggerTime.toInstant().toEpochMilli(),
            notificationKey = nextAlert.notificationKey
        )

        try {
            val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()
            if (canUseExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return
        val intent = Intent(appContext, PrayerNotificationReceiver::class.java).apply {
            action = PrayerNotificationReceiver.ACTION_PRAYER_NOTIFICATION
        }
        val existing = PendingIntent.getBroadcast(
            appContext,
            NOTIFICATION_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        prayerName: String,
        triggerTimeMillis: Long,
        notificationKey: String
    ): PendingIntent {
        val intent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            action = PrayerNotificationReceiver.ACTION_PRAYER_NOTIFICATION
            putExtra(PrayerNotificationReceiver.EXTRA_PRAYER_TYPE, prayerName)
            putExtra(PrayerNotificationReceiver.EXTRA_TRIGGER_TIME_MILLIS, triggerTimeMillis)
            putExtra(PrayerNotificationReceiver.EXTRA_NOTIFICATION_KEY, notificationKey)
        }
        return PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
