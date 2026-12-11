package com.prayertimes.widget.tile

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.text.format.DateFormat
import com.prayertimes.widget.R
import com.prayertimes.widget.calculation.NextPrayerResolver
import com.prayertimes.widget.calculation.PrayerTimeCalculator
import com.prayertimes.widget.data.AppLocaleHelper
import com.prayertimes.widget.data.PrayerPreferences
import com.prayertimes.widget.ui.MainActivity
import com.prayertimes.widget.widget.PrayerWidgetUpdater
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Native Android Quick Settings tile showing the next upcoming prayer time and countdown
 * directly in the notification shade / Quick Settings panel with zero background polling.
 */
class PrayerQuickSettingsTileService : TileService() {

    override fun onTileAdded() {
        super.onTileAdded()
        refreshTile()
    }

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        PrayerWidgetUpdater.updateWidgetsFromCache(applicationContext)
        refreshTile()

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                REQUEST_CODE_OPEN_APP,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(launchIntent)
        }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val prefs = PrayerPreferences(applicationContext)
        val language = prefs.appLanguage
        val localized = AppLocaleHelper.wrap(this, language)
        val location = prefs.getSavedLocation()

        tile.icon = Icon.createWithResource(this, R.drawable.ic_notification_prayer)

        if (location == null) {
            tile.state = Tile.STATE_INACTIVE
            tile.label = localized.getString(R.string.qs_tile_label)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = localized.getString(R.string.widget_setup_title)
            }
            tile.updateTile()
            return
        }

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
        val use24Hour = prefs.use24HourOverride ?: DateFormat.is24HourFormat(applicationContext)
        val formatter = DateTimeFormatter.ofPattern(
            if (use24Hour) "HH:mm" else "h:mm a",
            language.locale
        )

        tile.state = Tile.STATE_ACTIVE
        tile.label = "${state.nextPrayer.labelFor(language)} • ${state.nextPrayerTime.format(formatter)}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = NextPrayerResolver.formatCountdown(state.timeRemaining, language)
        }
        tile.updateTile()
    }

    companion object {
        private const val REQUEST_CODE_OPEN_APP = 3001

        fun requestTileUpdate(context: Context) {
            val appContext = context.applicationContext
            runCatching {
                requestListeningState(
                    appContext,
                    ComponentName(appContext, PrayerQuickSettingsTileService::class.java)
                )
            }
        }
    }
}
