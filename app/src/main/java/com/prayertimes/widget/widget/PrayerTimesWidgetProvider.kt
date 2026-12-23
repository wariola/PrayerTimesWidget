package com.prayertimes.widget.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.prayertimes.widget.data.PrayerPreferences
import com.prayertimes.widget.location.TravelLocationManager
import com.prayertimes.widget.notification.PrayerLiveUpdateManager
import com.prayertimes.widget.notification.PrayerNotificationManager
import com.prayertimes.widget.shortcut.AppShortcutManager
import com.prayertimes.widget.tile.PrayerQuickSettingsTileService
import com.prayertimes.widget.ui.AppIconManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Android Home Screen AppWidgetProvider for Muslim Prayer Times.
 *
 * Responds to standard widget lifecycle callbacks, widget resize changes, manual refresh taps,
 * notification Dismiss actions, scheduled prayer-boundary alarms, Quick Settings tile refreshes,
 * launcher app shortcut syncs, and system time/timezone/date/boot broadcasts.
 */
class PrayerTimesWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        PrayerWidgetScheduler.schedulePeriodicUpdates(context)
        PrayerWidgetUpdater.updateWidgetPickerPreview(context)
        AppShortcutManager.syncShortcuts(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        val prefs = PrayerPreferences(context)
        if (!prefs.notificationsEnabled && !prefs.liveUpdateEnabled) {
            PrayerWidgetScheduler.cancelAll(context)
        }
        TravelLocationManager.syncTracking(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        PrayerWidgetScheduler.schedulePeriodicUpdates(context)
        PrayerWidgetUpdater.updateWidgetsFromCache(context, appWidgetIds)
        runAsyncUpdate(context, refreshLocation = false)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        PrayerWidgetUpdater.updateWidgetsFromCache(context, intArrayOf(appWidgetId))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH_WIDGET -> {
                runAsyncUpdate(context, refreshLocation = true)
            }
            ACTION_DISMISS_PRAYER_NOTIFICATION -> {
                val id = intent.getIntExtra(PrayerNotificationManager.EXTRA_NOTIFICATION_ID, -1)
                PrayerNotificationManager.dismissNotification(context, id)
            }
            ACTION_PRAYER_TIME_ALARM -> {
                PrayerNotificationManager.notifyIfDue(context)
                PrayerLiveUpdateManager.sync(context)
                PrayerQuickSettingsTileService.requestTileUpdate(context)
                AppShortcutManager.syncShortcuts(context)
                PrayerWidgetScheduler.schedulePeriodicUpdates(context)
                runAsyncUpdate(context, refreshLocation = false)
            }
            Intent.ACTION_TIMEZONE_CHANGED -> {
                PrayerLiveUpdateManager.sync(context)
                PrayerQuickSettingsTileService.requestTileUpdate(context)
                AppShortcutManager.syncShortcuts(context)
                PrayerWidgetScheduler.schedulePeriodicUpdates(context)
                runAsyncUpdate(context, refreshLocation = true)
            }
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val prefs = PrayerPreferences(context)
                AppIconManager.syncLauncherIcon(context, prefs.colorTheme, prefs.dynamicAppIconEnabled)
                TravelLocationManager.syncTracking(context)
                PrayerLiveUpdateManager.sync(context)
                PrayerQuickSettingsTileService.requestTileUpdate(context)
                AppShortcutManager.syncShortcuts(context)
                PrayerWidgetScheduler.schedulePeriodicUpdates(context)
                runAsyncUpdate(context, refreshLocation = false)
            }
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED -> {
                PrayerLiveUpdateManager.sync(context)
                PrayerQuickSettingsTileService.requestTileUpdate(context)
                AppShortcutManager.syncShortcuts(context)
                PrayerWidgetScheduler.schedulePeriodicUpdates(context)
                runAsyncUpdate(context, refreshLocation = false)
            }
        }
    }

    private fun runAsyncUpdate(context: Context, refreshLocation: Boolean) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                PrayerWidgetUpdater.updateAllWidgets(
                    context = appContext,
                    refreshDeviceLocation = refreshLocation
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "io.github.wariola.prayertimes.ACTION_REFRESH_WIDGET"
        const val ACTION_PRAYER_TIME_ALARM = "io.github.wariola.prayertimes.ACTION_PRAYER_TIME_ALARM"
        const val ACTION_DISMISS_PRAYER_NOTIFICATION =
            "io.github.wariola.prayertimes.ACTION_DISMISS_PRAYER_NOTIFICATION"
    }
}
