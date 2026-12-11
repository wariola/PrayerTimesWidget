package com.prayertimes.widget.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.prayertimes.widget.R
import com.prayertimes.widget.data.AppLocaleHelper
import com.prayertimes.widget.data.PrayerPreferences
import com.prayertimes.widget.model.PrayerType
import com.prayertimes.widget.ui.MainActivity
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Manages the native Android [NotificationChannel] and posts low-intrusion prayer-time
 * notifications using the device's default notification (message) beep sound.
 */
object PrayerNotificationHelper {

    const val CHANNEL_ID = "prayer_time_alerts"
    const val NOTIFICATION_ID_PRAYER = 2001

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true
        }
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Creates (or updates the localized label of) the native prayer-time notification channel.
     * Uses [NotificationManager.IMPORTANCE_DEFAULT] and the system default notification sound
     * (the standard message notification beep) for minimal intrusion while respecting DND/Silent.
     */
    fun ensureChannel(context: Context) {
        val appContext = context.applicationContext
        val prefs = PrayerPreferences(appContext)
        val localizedContext = AppLocaleHelper.wrap(appContext, prefs.appLanguage)
        val notificationManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE)
            as? NotificationManager ?: return

        val defaultBeepUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            CHANNEL_ID,
            localizedContext.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = localizedContext.getString(R.string.notif_channel_description)
            setSound(defaultBeepUri, audioAttributes)
            enableVibration(true)
            setShowBadge(false)
        }

        notificationManager.createNotificationChannel(channel)
    }

    fun showPrayerNotification(
        context: Context,
        prayer: PrayerType,
        prayerTime: ZonedDateTime,
        locationLabel: String
    ) {
        val appContext = context.applicationContext
        if (!hasNotificationPermission(appContext)) return
        val managerCompat = NotificationManagerCompat.from(appContext)
        if (!managerCompat.areNotificationsEnabled()) return

        ensureChannel(appContext)

        val prefs = PrayerPreferences(appContext)
        val language = prefs.appLanguage
        val localizedContext = AppLocaleHelper.wrap(appContext, language)

        val use24Hour = prefs.use24HourOverride ?: DateFormat.is24HourFormat(appContext)
        val timeFormatter = DateTimeFormatter.ofPattern(
            if (use24Hour) "HH:mm" else "h:mm a",
            language.locale
        )
        val prayerLabel = prayer.labelFor(language, short = false)
        val formattedTime = prayerTime.format(timeFormatter)

        val title = localizedContext.getString(R.string.notif_prayer_title, prayerLabel)
        val contentText = if (locationLabel.isNotBlank()) {
            "$formattedTime • $locationLabel"
        } else {
            formattedTime
        }

        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID_PRAYER,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_prayer)
            .setContentTitle(title)
            .setContentText(contentText)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setWhen(prayerTime.toInstant().toEpochMilli())
            .setShowWhen(true)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(contentPendingIntent)
            .build()

        try {
            managerCompat.notify(NOTIFICATION_ID_PRAYER, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently; fail silently without crashing
        }
    }

    /**
     * Builds an Intent that opens Android's native per-channel notification settings screen
     * so the user can customize the beep sound, vibration, or DND override natively.
     */
    fun buildChannelSettingsIntent(context: Context): Intent {
        ensureChannel(context)
        return Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL_ID)
        }
    }
}
