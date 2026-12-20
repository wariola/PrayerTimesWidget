package com.prayertimes.widget.location

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.os.Build
import com.prayertimes.widget.data.PrayerPreferences
import com.prayertimes.widget.widget.PrayerWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives background OS location updates when the user travels beyond the distance threshold,
 * recalculates prayer times, switches regional method when enabled, and refreshes widgets/alarms.
 */
class TravelLocationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val location: Location = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(LocationManager.KEY_LOCATION_CHANGED, Location::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(LocationManager.KEY_LOCATION_CHANGED)
        } ?: return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = PrayerPreferences(appContext)
                if (!prefs.autoTravelLocationEnabled) return@launch
                val cached = prefs.getSavedLocation()
                if (cached?.isManual == true) return@launch
                if (!DeviceLocationProvider.shouldAcceptLocationUpdate(
                        cached,
                        location.latitude,
                        location.longitude
                    )
                ) {
                    return@launch
                }

                val fresh = DeviceLocationProvider(appContext).buildUserLocationFromFix(location)
                prefs.applyDetectedLocation(fresh)
                PrayerWidgetUpdater.updateWidgetsFromCache(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
