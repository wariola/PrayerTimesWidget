package com.prayertimes.widget.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.prayertimes.widget.R
import com.prayertimes.widget.calculation.PrayerTimeCalculator
import com.prayertimes.widget.data.AppLocaleHelper
import com.prayertimes.widget.data.PrayerPreferences
import com.prayertimes.widget.model.PrayerType
import com.prayertimes.widget.ui.MainActivity
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Lightweight, native Android prayer-time notification manager.
 *
 * Uses Android's built-in notification channel and default system message notification
 * beep ([Settings.System.DEFAULT_NOTIFICATION_URI]), respecting Silent/Vibrate/DND modes
 * with zero bundled audio bloat and deduplication per (date, prayer).
 */
object PrayerNotificationManager {

    const val CHANNEL_ID = "prayer_time_alerts_v2"
    private const val LEGACY_CHANNEL_ID = "prayer_time_alerts"
    private const val NOTIFICATION_ID_PRAYER = 2001
    private const val NOTIFICATION_ID_TEST = 2002
    private const val ALERT_WINDOW_MINUTES = 10L

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannel(context: Context) {
        val localized = AppLocaleHelper.wrap(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        // Clean up legacy channel if present so the new sound/importance settings take effect
        runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_ID) }

        val defaultSound = Settings.System.DEFAULT_NOTIFICATION_URI
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            CHANNEL_ID,
            localized.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = localized.getString(R.string.notification_channel_desc)
            setSound(defaultSound, audioAttributes)
            enableVibration(true)
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Checks whether an obligatory prayer (Fajr, Dhuhr, Asr, Maghrib, Isha) has just entered
     * within the last [ALERT_WINDOW_MINUTES] and posts a single native notification if not
     * already notified for today's slot.
     */
    fun notifyIfDue(context: Context, now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault())) {
        val appContext = context.applicationContext
        val prefs = PrayerPreferences(appContext)
        if (!prefs.notificationsEnabled || !hasNotificationPermission(appContext)) return

        val location = prefs.getSavedLocation() ?: return
        val today = now.toLocalDate()
        val todayTimes = PrayerTimeCalculator.calculate(
            date = today,
            latitude = location.latitude,
            longitude = location.longitude,
            zoneId = now.zone,
            method = prefs.calculationMethod,
            asrMethod = prefs.asrMethod,
            highLatitudeRule = prefs.highLatitudeRule
        )

        val dueEntry = findDueObligatoryPrayer(now, todayTimes.asOrderedList()) ?: return
        val (prayerType, prayerTime) = dueEntry
        val dedupeKey = buildDedupeKey(today, prayerType)
        if (prefs.lastNotifiedPrayerKey == dedupeKey) return

        val language = prefs.appLanguage
        val localized = AppLocaleHelper.wrap(appContext, language)
        val use24Hour = prefs.use24HourOverride ?: DateFormat.is24HourFormat(appContext)
        val formatter = DateTimeFormatter.ofPattern(
            if (use24Hour) "HH:mm" else "h:mm a",
            language.locale
        )

        val prayerLabel = prayerType.labelFor(language)
        val formattedTime = prayerTime.format(formatter)
        val title = localized.getString(R.string.notification_prayer_title, prayerLabel)
        val body = localized.getString(
            R.string.notification_prayer_body,
            prayerLabel,
            formattedTime,
            location.displayLabel()
        )

        postNotification(localized, NOTIFICATION_ID_PRAYER, title, body)
        prefs.lastNotifiedPrayerKey = dedupeKey
    }

    /**
     * Sends an immediate test notification using the default system message beep.
     */
    fun sendTestNotification(context: Context) {
        val appContext = context.applicationContext
        if (!hasNotificationPermission(appContext)) return
        val prefs = PrayerPreferences(appContext)
        val localized = AppLocaleHelper.wrap(appContext, prefs.appLanguage)
        val editionLabel = localized.getString(prefs.colorTheme.editionLabelRes())
        postNotification(
            context = localized,
            notificationId = NOTIFICATION_ID_TEST,
            title = localized.getString(R.string.notification_test_title),
            body = localized.getString(R.string.notification_test_body, editionLabel)
        )
    }

    internal fun findDueObligatoryPrayer(
        now: ZonedDateTime,
        schedule: List<Pair<PrayerType, ZonedDateTime>>
    ): Pair<PrayerType, ZonedDateTime>? {
        return schedule
            .filter { (type, _) -> type.isObligatoryPrayer }
            .lastOrNull { (_, time) ->
                val elapsed = Duration.between(time, now)
                !elapsed.isNegative && elapsed.toMinutes() <= ALERT_WINDOW_MINUTES
            }
    }

    internal fun buildDedupeKey(date: LocalDate, prayerType: PrayerType): String =
        "${date}:${prayerType.name}"

    private fun postNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ) {
        ensureChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_prayer)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setSound(Settings.System.DEFAULT_NOTIFICATION_URI)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            val nm = NotificationManagerCompat.from(context)
            nm.cancel(notificationId)
            nm.notify(notificationId, notification)
        }
    }
}
