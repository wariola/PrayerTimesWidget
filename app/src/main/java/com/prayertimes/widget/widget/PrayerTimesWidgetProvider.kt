package com.prayertimes.widget.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.prayertimes.widget.notification.PrayerNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Android Home Screen AppWidgetProvider for Muslim Prayer Times.
 *
 * Responds to standard widget lifecycle callbacks, widget resize changes, manual refresh taps,
 * scheduled prayer-boundary alarms (and optional prayer notifications), and system
 * time/timezone/date/boot broadcasts.
 */
class PrayerTimesWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        PrayerWidgetScheduler.schedulePeriodicUpdates(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        PrayerWidgetScheduler.cancelAll(context)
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
            ACTION_PRAYER_TIME_ALARM -> {
                PrayerNotificationManager.notifyIfDue(context)
                PrayerWidgetScheduler.schedulePeriodicUpdates(context)
                runAsyncUpdate(context, refreshLocation = false)
            }
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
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
    }
}
