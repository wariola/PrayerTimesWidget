package com.prayertimes.widget.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import com.prayertimes.widget.model.UserLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Fetches device coordinates via Android's built-in [LocationManager] (no Google Play Services
 * dependency required) and reverse-geocodes a readable city name when network geocoding is available.
 */
class DeviceLocationProvider(private val context: Context) {

    private val appContext = context.applicationContext
    private val locationManager =
        appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    fun hasLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    /**
     * Returns the freshest available device location, optionally requesting a fresh fix
     * when [requestFreshFix] is true.
     */
    @SuppressLint("MissingPermission")
    suspend fun fetchLocation(
        requestFreshFix: Boolean = true,
        timeoutMillis: Long = 8_000L
    ): UserLocation? {
        if (!hasLocationPermission() || locationManager == null) return null

        val lastKnown = getBestLastKnownLocation()
        val isLastKnownRecent = lastKnown != null &&
            (System.currentTimeMillis() - lastKnown.time) < FRESH_LOCATION_MAX_AGE_MS

        val rawLocation = when {
            isLastKnownRecent && !requestFreshFix -> lastKnown
            requestFreshFix -> requestCurrentFix(timeoutMillis) ?: lastKnown
            else -> lastKnown
        } ?: return null

        val (cityLabel, countryCode) = reverseGeocode(rawLocation.latitude, rawLocation.longitude)
        return UserLocation(
            latitude = rawLocation.latitude,
            longitude = rawLocation.longitude,
            cityName = cityLabel,
            countryCode = countryCode,
            isManual = false,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(): Location? {
        val lm = locationManager ?: return null
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }.filter { provider ->
            runCatching { lm.allProviders.contains(provider) }.getOrDefault(false)
        }

        var best: Location? = null
        for (provider in providers) {
            val candidate = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null || candidate.time > best.time) {
                best = candidate
            }
        }
        return best
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestCurrentFix(timeoutMillis: Long): Location? {
        val lm = locationManager ?: return null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return getBestLastKnownLocation()
        }

        val provider = selectActiveProvider(lm) ?: return null

        return withTimeoutOrNull(timeoutMillis) {
            suspendCancellableCoroutine { continuation ->
                val cancellationSignal = CancellationSignal()
                continuation.invokeOnCancellation { cancellationSignal.cancel() }
                try {
                    lm.getCurrentLocation(
                        provider,
                        cancellationSignal,
                        appContext.mainExecutor
                    ) { location ->
                        if (continuation.isActive) {
                            continuation.resume(location)
                        }
                    }
                } catch (_: Exception) {
                    if (continuation.isActive) {
                        continuation.resume(null)
                    }
                }
            }
        }
    }

    private fun selectActiveProvider(lm: LocationManager): String? {
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
        }
        return candidates.firstOrNull { provider ->
            runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)
        }
    }

    private suspend fun reverseGeocode(
        latitude: Double,
        longitude: Double
    ): Pair<String, String?> = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext "" to null
        val geocoder = Geocoder(appContext, Locale.getDefault())

        val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(4_000L) {
                suspendCancellableCoroutine { continuation ->
                    try {
                        geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                            if (continuation.isActive) {
                                continuation.resume(addresses.firstOrNull())
                            }
                        }
                    } catch (_: Exception) {
                        if (continuation.isActive) {
                            continuation.resume(null)
                        }
                    }
                }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching { geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull() }
                .getOrNull()
        }

        if (address == null) return@withContext "" to null

        val locality = address.locality
            ?: address.subAdminArea
            ?: address.adminArea
            ?: ""
        val region = address.adminArea
        val country = address.countryCode

        val label = when {
            locality.isNotBlank() && !country.isNullOrBlank() && locality != region ->
                "$locality, $country"
            locality.isNotBlank() -> locality
            !region.isNullOrBlank() -> region
            else -> ""
        }
        label to country
    }

    fun hasBackgroundLocationPermission(): Boolean {
        if (!hasLocationPermission()) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_BACKGROUND_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun buildUserLocationFromFix(location: Location): UserLocation {
        val (cityLabel, countryCode) = reverseGeocode(location.latitude, location.longitude)
        return UserLocation(
            latitude = location.latitude,
            longitude = location.longitude,
            cityName = cityLabel,
            countryCode = countryCode,
            isManual = false,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    companion object {
        private const val FRESH_LOCATION_MAX_AGE_MS = 30 * 60 * 1000L // 30 minutes
        private const val EARTH_RADIUS_METERS = 6_371_000.0
        const val MIN_TRAVEL_MOVE_METERS = 3_000.0

        fun distanceMeters(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double
        ): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val rLat1 = Math.toRadians(lat1)
            val rLat2 = Math.toRadians(lat2)
            val sinLat = kotlin.math.sin(dLat / 2.0)
            val sinLon = kotlin.math.sin(dLon / 2.0)
            val a = sinLat * sinLat + kotlin.math.cos(rLat1) * kotlin.math.cos(rLat2) * sinLon * sinLon
            val c = 2.0 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt((1.0 - a).coerceAtLeast(0.0)))
            return EARTH_RADIUS_METERS * c
        }

        fun shouldAcceptLocationUpdate(
            previous: UserLocation?,
            newLat: Double,
            newLon: Double,
            minMoveMeters: Double = MIN_TRAVEL_MOVE_METERS
        ): Boolean {
            if (previous == null || previous.cityName.isBlank()) return true
            return distanceMeters(previous.latitude, previous.longitude, newLat, newLon) >= minMoveMeters
        }
    }
}
