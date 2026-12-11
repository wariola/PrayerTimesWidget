package com.prayertimes.widget.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.prayertimes.widget.data.PrayerPreferences
import com.prayertimes.widget.model.PrayerType
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Receives scheduled prayer-time alarms and system time/boot broadcasts to post the native
 * prayer notification and chain-schedule the next obligatory prayer.
 */
class PrayerNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        when (intent.action) {
            ACTION_PRAYER_NOTIFICATION -> handlePrayerAlarm(appContext, intent)
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                PrayerNotificationScheduler.syncSchedule(appContext)
            }
        }
    }

    private fun handlePrayerAlarm(context: Context, intent: Intent) {
        val prefs = PrayerPreferences(context)
        if (!prefs.notificationsEnabled) {
            PrayerNotificationScheduler.cancel(context)
            return
        }

        val prayerName = intent.getStringExtra(EXTRA_PRAYER_TYPE)
        val prayer = prayerName?.let { name ->
            PrayerType.entries.firstOrNull { it.name == name }
        }
        val triggerTimeMillis = intent.getLongExtra(EXTRA_TRIGGER_TIME_MILLIS, -1L)
        val notificationKey = intent.getStringExtra(EXTRA_NOTIFICATION_KEY)

        if (prayer != null &&
            prayer.isObligatoryPrayer &&
            triggerTimeMillis > 0L &&
            !notificationKey.isNullOrBlank() &&
            notificationKey != prefs.lastNotifiedPrayerKey &&
            PrayerNotificationPlanner.isWithinDeliveryGraceWindow(
                scheduledTimeMillis = triggerTimeMillis,
                nowMillis = System.currentTimeMillis()
            )
        ) {
            prefs.lastNotifiedPrayerKey = notificationKey
            val prayerTime = ZonedDateTime.ofInstant(
                Instant.ofEpochMilli(triggerTimeMillis),
                ZoneId.systemDefault()
            )
            val locationLabel = prefs.getSavedLocation()?.displayLabel().orEmpty()
            PrayerNotificationHelper.showPrayerNotification(
                context = context,
                prayer = prayer,
                prayerTime = prayerTime,
                locationLabel = locationLabel
            )
        }

        // Always chain-schedule the next obligatory prayer
        PrayerNotificationScheduler.syncSchedule(context)
    }

    companion object {
        const val ACTION_PRAYER_NOTIFICATION =
            "io.github.wariola.prayertimes.ACTION_PRAYER_NOTIFICATION"
        const val EXTRA_PRAYER_TYPE = "extra_prayer_type"
        const val EXTRA_TRIGGER_TIME_MILLIS = "extra_trigger_time_millis"
        const val EXTRA_NOTIFICATION_KEY = "extra_notification_key"
    }
}
