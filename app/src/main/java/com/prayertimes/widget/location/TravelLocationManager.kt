package com.prayertimes.widget.location

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.location.LocationRequest
import android.os.Build
import com.prayertimes.widget.data.PrayerPreferences

/**
 * Registers and clears native [LocationManager] PendingIntent updates so traveling users receive
 * automatic city and prayer-time updates with near-zero battery drain (no Play Services required).
 */
object TravelLocationManager {

    const val ACTION_TRAVEL_LOCATION_UPDATE =
        "io.github.wariola.prayertimes.ACTION_TRAVEL_LOCATION_UPDATE"

    private const val REQUEST_CODE_TRAVEL_UPDATE = 2002
    private const val PASSIVE_MIN_TIME_MS = 15 * 60 * 1000L
    private const val ACTIVE_MIN_TIME_MS = 30 * 60 * 1000L
    private const val TRAVEL_MIN_DISTANCE_METERS = 5_000f

    @SuppressLint("MissingPermission")
    fun syncTracking(context: Context) {
        val appContext = context.applicationContext
        val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val pendingIntent = buildPendingIntent(appContext)

        // Always clear prior registrations to prevent duplicate updates.
        runCatching { lm.removeUpdates(pendingIntent) }

        val prefs = PrayerPreferences(appContext)
        val saved = prefs.getSavedLocation()
        val provider = DeviceLocationProvider(appContext)
        val shouldTrack = prefs.autoTravelLocationEnabled &&
            saved?.isManual != true &&
            provider.hasBackgroundLocationPermission()

        if (!shouldTrack) return

        val availableProviders = runCatching { lm.allProviders }.getOrDefault(emptyList())

        if (availableProviders.contains(LocationManager.PASSIVE_PROVIDER)) {
            runCatching {
                lm.requestLocationUpdates(
                    LocationManager.PASSIVE_PROVIDER,
                    PASSIVE_MIN_TIME_MS,
                    TRAVEL_MIN_DISTANCE_METERS,
                    pendingIntent
                )
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            availableProviders.contains(LocationManager.FUSED_PROVIDER)
        ) {
            runCatching {
                val request = LocationRequest.Builder(ACTIVE_MIN_TIME_MS)
                    .setQuality(LocationRequest.QUALITY_LOW_POWER)
                    .setMinUpdateIntervalMillis(PASSIVE_MIN_TIME_MS)
                    .setMinUpdateDistanceMeters(TRAVEL_MIN_DISTANCE_METERS)
                    .build()
                lm.requestLocationUpdates(
                    LocationManager.FUSED_PROVIDER,
                    request,
                    pendingIntent
                )
            }
        } else if (availableProviders.contains(LocationManager.NETWORK_PROVIDER)) {
            runCatching {
                lm.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    ACTIVE_MIN_TIME_MS,
                    TRAVEL_MIN_DISTANCE_METERS,
                    pendingIntent
                )
            }
        }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, TravelLocationReceiver::class.java).apply {
            action = ACTION_TRAVEL_LOCATION_UPDATE
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_TRAVEL_UPDATE,
            intent,
            flags
        )
    }
}
