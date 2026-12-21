package com.prayertimes.widget.shortcut

import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.prayertimes.widget.R
import com.prayertimes.widget.calculation.NextPrayerResolver
import com.prayertimes.widget.calculation.PrayerTimeCalculator
import com.prayertimes.widget.data.AppLocaleHelper
import com.prayertimes.widget.data.PrayerPreferences
import com.prayertimes.widget.model.AppLanguage
import com.prayertimes.widget.model.PrayerType
import com.prayertimes.widget.ui.AppIconManager
import com.prayertimes.widget.ui.MainActivity
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Publishes dynamic long-press launcher app shortcuts bound to the active `<activity-alias>`
 * so launchers always display live next-prayer info and quick GPS refresh alongside the
 * static Qibla and StandBy shortcuts in `res/xml/shortcuts.xml`.
 */
object AppShortcutManager {

    private const val SHORTCUT_ID_NEXT_PRAYER = "dynamic_next_prayer"
    private const val SHORTCUT_ID_REFRESH_GPS = "dynamic_refresh_gps"

    fun buildNextPrayerShortcutLabel(
        prayer: PrayerType,
        formattedTime: String,
        language: AppLanguage
    ): String {
        val label = prayer.labelFor(language, short = false)
        return "$label • $formattedTime"
    }

    fun syncShortcuts(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            val maxShortcuts = ShortcutManagerCompat.getMaxShortcutCountPerActivity(appContext)
            if (maxShortcuts <= 0) return

            val prefs = PrayerPreferences(appContext)
            val language = prefs.appLanguage
            val localized = AppLocaleHelper.wrap(appContext, language)
            val activeLauncher = AppIconManager.resolveActiveLauncherComponent(
                appContext,
                prefs.colorTheme,
                prefs.dynamicAppIconEnabled
            )

            val location = prefs.getSavedLocation()
            val (nextShort, nextLong) = if (location != null) {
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
                val state = NextPrayerResolver.resolve(now, todayTimes, tomorrowTimes)
                val use24Hour = prefs.use24HourOverride ?: DateFormat.is24HourFormat(appContext)
                val formatter = DateTimeFormatter.ofPattern(
                    if (use24Hour) "HH:mm" else "h:mm a",
                    language.locale
                )
                val label = buildNextPrayerShortcutLabel(
                    state.nextPrayer,
                    state.nextPrayerTime.format(formatter),
                    language
                )
                label to "${label} • ${NextPrayerResolver.formatCountdown(state.timeRemaining, language)}"
            } else {
                val fallback = localized.getString(R.string.shortcut_next_prayer_fallback)
                fallback to fallback
            }

            val nextPrayerIntent = Intent(appContext, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val refreshGpsIntent = Intent(appContext, MainActivity::class.java).apply {
                action = MainActivity.ACTION_SHORTCUT_REFRESH_GPS
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

            val nextPrayerShortcut = ShortcutInfoCompat.Builder(appContext, SHORTCUT_ID_NEXT_PRAYER)
                .setActivity(activeLauncher)
                .setShortLabel(nextShort)
                .setLongLabel(nextLong)
                .setIcon(IconCompat.createWithResource(appContext, R.drawable.ic_shortcut_prayer))
                .setIntent(nextPrayerIntent)
                .setRank(0)
                .build()

            val refreshGpsShortcut = ShortcutInfoCompat.Builder(appContext, SHORTCUT_ID_REFRESH_GPS)
                .setActivity(activeLauncher)
                .setShortLabel(localized.getString(R.string.shortcut_refresh_gps_short))
                .setLongLabel(localized.getString(R.string.shortcut_refresh_gps_long))
                .setIcon(IconCompat.createWithResource(appContext, R.drawable.ic_shortcut_gps))
                .setIntent(refreshGpsIntent)
                .setRank(1)
                .build()

            val dynamicList = listOf(nextPrayerShortcut, refreshGpsShortcut)
            ShortcutManagerCompat.setDynamicShortcuts(appContext, dynamicList)
        }
    }
}
