package com.prayertimes.widget.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.prayertimes.widget.R
import com.prayertimes.widget.calculation.NextPrayerResolver
import com.prayertimes.widget.calculation.PrayerScheduleState
import com.prayertimes.widget.calculation.PrayerTimeCalculator
import com.prayertimes.widget.data.AppLocaleHelper
import com.prayertimes.widget.data.PrayerPreferences
import com.prayertimes.widget.model.AppLanguage
import com.prayertimes.widget.model.PrayerType
import com.prayertimes.widget.ui.MainActivity
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Coordinates the optional Android 16 (API 36+) Live Update / Status Bar Pill and Lock-Screen
 * ongoing countdown notification, with a clean silent ongoing countdown fallback on API 26–35.
 */
object PrayerLiveUpdateManager {

    const val CHANNEL_ID = "prayer_live_update_v1"
    private const val NOTIFICATION_ID_LIVE_UPDATE = 2003
    private const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"

    fun ensureChannel(context: Context) {
        val localized = AppLocaleHelper.wrap(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        // IMPORTANCE_DEFAULT (silenced) is required by Android 16 to allow Live Update promotion.
        val channel = NotificationChannel(
            CHANNEL_ID,
            localized.getString(R.string.live_update_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = localized.getString(R.string.live_update_channel_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    fun canPostPromoted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return runCatching { manager.canPostPromotedNotifications() }.getOrDefault(false)
    }

    fun sync(
        context: Context,
        now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault())
    ) {
        val appContext = context.applicationContext
        val prefs = PrayerPreferences(appContext)
        if (!prefs.liveUpdateEnabled || !PrayerNotificationManager.hasNotificationPermission(appContext)) {
            cancel(appContext)
            return
        }

        val location = prefs.getSavedLocation()
        if (location == null) {
            cancel(appContext)
            return
        }

        val language = prefs.appLanguage
        val localized = AppLocaleHelper.wrap(appContext, language)
        ensureChannel(localized)

        val zone = now.zone
        val today = now.toLocalDate()
        val todayTimes = PrayerTimeCalculator.calculate(
            date = today,
            latitude = location.latitude,
            longitude = location.longitude,
            zoneId = zone,
            method = prefs.calculationMethod,
            asrMethod = prefs.asrMethod,
            highLatitudeRule = prefs.highLatitudeRule
        )
        val tomorrowTimes = PrayerTimeCalculator.calculate(
            date = today.plusDays(1),
            latitude = location.latitude,
            longitude = location.longitude,
            zoneId = zone,
            method = prefs.calculationMethod,
            asrMethod = prefs.asrMethod,
            highLatitudeRule = prefs.highLatitudeRule
        )
        val state = NextPrayerResolver.resolve(now, todayTimes, tomorrowTimes)
        val previousTime = resolvePreviousBoundary(now, todayTimes, state) {
            PrayerTimeCalculator.calculate(
                date = today.minusDays(1),
                latitude = location.latitude,
                longitude = location.longitude,
                zoneId = zone,
                method = prefs.calculationMethod,
                asrMethod = prefs.asrMethod,
                highLatitudeRule = prefs.highLatitudeRule
            ).isha
        }

        val progress = computeProgressPercent(previousTime, state.nextPrayerTime, now)
        val shortChip = buildShortChipText(state.nextPrayer, state.timeRemaining, language)
        val accentColor = ContextCompat.getColor(localized, prefs.colorTheme.pillBgColorRes)

        val use24Hour = prefs.use24HourOverride ?: DateFormat.is24HourFormat(appContext)
        val formatter = DateTimeFormatter.ofPattern(
            if (use24Hour) "HH:mm" else "h:mm a",
            language.locale
        )
        val nextName = state.nextPrayer.labelFor(language)
        val title = "$nextName • ${state.nextPrayerTime.format(formatter)}"
        val countdown = NextPrayerResolver.formatCountdown(state.timeRemaining, language)
        val body = "${location.displayLabel()} • $countdown"
        val targetEpochMs = state.nextPrayerTime.toInstant().toEpochMilli()

        val openIntent = Intent(localized, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            localized,
            NOTIFICATION_ID_LIVE_UPDATE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            val manager = localized.getSystemService(NotificationManager::class.java) ?: return
            val style = Notification.ProgressStyle()
                .addProgressSegment(Notification.ProgressStyle.Segment(100).setColor(accentColor))
                .setProgress(progress)
                .setStyledByProgress(true)

            val notification = Notification.Builder(localized, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_prayer)
                .setContentTitle(title)
                .setContentText(body)
                .setSubText(location.displayLabel())
                .setShortCriticalText(shortChip)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setLocalOnly(false)
                .setShowWhen(true)
                .setWhen(targetEpochMs)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setColor(accentColor)
                .setCategory(Notification.CATEGORY_PROGRESS)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(pendingIntent)
                .addExtras(Bundle().apply { putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true) })
                .setStyle(style)
                .build()

            runCatching { manager.notify(NOTIFICATION_ID_LIVE_UPDATE, notification) }
        } else {
            val notification = NotificationCompat.Builder(localized, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_prayer)
                .setContentTitle(title)
                .setContentText(body)
                .setSubText(location.displayLabel())
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setLocalOnly(false)
                .setSilent(true)
                .setShowWhen(true)
                .setWhen(targetEpochMs)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setProgress(100, progress, false)
                .setColor(accentColor)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(pendingIntent)
                .build()

            runCatching {
                NotificationManagerCompat.from(localized).notify(NOTIFICATION_ID_LIVE_UPDATE, notification)
            }
        }
    }

    fun cancel(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID_LIVE_UPDATE)
        }
    }

    internal fun computeProgressPercent(
        periodStart: ZonedDateTime,
        periodEnd: ZonedDateTime,
        now: ZonedDateTime
    ): Int {
        val totalSeconds = Duration.between(periodStart, periodEnd).seconds
        if (totalSeconds <= 0L) return 100
        val elapsedSeconds = Duration.between(periodStart, now).seconds.coerceIn(0L, totalSeconds)
        return ((elapsedSeconds * 100L) / totalSeconds).toInt().coerceIn(0, 100)
    }

    internal fun buildShortChipText(
        prayer: PrayerType,
        remaining: Duration,
        language: AppLanguage
    ): String {
        val totalMinutes = ((remaining.seconds.coerceAtLeast(0L)) + 30L) / 60L
        val hours = totalMinutes / 60L
        val hourUnit = if (language == AppLanguage.MALAY) "j" else "h"
        val timePart = when {
            hours > 0 -> "${hours}${hourUnit}"
            totalMinutes <= 1 -> "1m"
            else -> "${totalMinutes}m"
        }

        val fullShort = prayer.labelFor(language, short = true)
        val fullCandidate = "$fullShort $timePart"
        if (fullCandidate.length <= 7) {
            return fullCandidate
        }

        val compactLabel = when (language) {
            AppLanguage.MALAY -> when (prayer) {
                PrayerType.FAJR -> "Sub"
                PrayerType.SUNRISE -> "Syr"
                PrayerType.DHUHR -> "Zoh"
                PrayerType.ASR -> "Asr"
                PrayerType.MAGHRIB -> "Mgr"
                PrayerType.ISHA -> "Isy"
            }
            AppLanguage.ENGLISH -> when (prayer) {
                PrayerType.FAJR -> "Fjr"
                PrayerType.SUNRISE -> "Sun"
                PrayerType.DHUHR -> "Dhr"
                PrayerType.ASR -> "Asr"
                PrayerType.MAGHRIB -> "Mgr"
                PrayerType.ISHA -> "Ish"
            }
        }
        return "$compactLabel $timePart".take(7)
    }

    private inline fun resolvePreviousBoundary(
        now: ZonedDateTime,
        todayTimes: com.prayertimes.widget.model.DailyPrayerTimes,
        state: PrayerScheduleState,
        yesterdayIshaSupplier: () -> ZonedDateTime
    ): ZonedDateTime {
        if (state.isNextPrayerTomorrow) {
            return todayTimes.isha
        }
        return todayTimes.asOrderedList()
            .lastOrNull { (_, time) -> !time.isAfter(now) }
            ?.second
            ?: yesterdayIshaSupplier()
    }
}
