package com.prayertimes.widget.qibla

import com.prayertimes.widget.model.AppLanguage
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin great-circle Qibla bearing and distance calculator toward the Kaaba in Makkah.
 */
object QiblaCalculator {

    const val KAABA_LATITUDE = 21.422487
    const val KAABA_LONGITUDE = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0088

    /**
     * Computes initial forward azimuth (true north = 0°, clockwise) from `(latitude, longitude)`
     * to the Kaaba in Makkah, normalized to `[0.0, 360.0)`.
     */
    fun calculateBearing(latitude: Double, longitude: Double): Double {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LATITUDE)
        val deltaLambda = Math.toRadians(KAABA_LONGITUDE - longitude)

        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val bearing = Math.toDegrees(atan2(y, x))
        return normalizeDegrees(bearing)
    }

    /**
     * Computes great-circle Haversine distance in kilometers from `(latitude, longitude)`
     * to the Kaaba in Makkah.
     */
    fun calculateDistanceKm(latitude: Double, longitude: Double): Double {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LATITUDE)
        val dPhi = Math.toRadians(KAABA_LATITUDE - latitude)
        val dLambda = Math.toRadians(KAABA_LONGITUDE - longitude)

        val sinHalfPhi = sin(dPhi / 2.0)
        val sinHalfLambda = sin(dLambda / 2.0)
        val a = sinHalfPhi * sinHalfPhi +
            cos(phi1) * cos(phi2) * sinHalfLambda * sinHalfLambda
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_KM * c
    }

    /**
     * Returns signed shortest turn angle from `deviceAzimuth` to `qiblaBearing` in `(-180.0, 180.0]`.
     * Positive means turn right (clockwise); negative means turn left (counter-clockwise).
     */
    fun relativeAngle(qiblaBearing: Double, deviceAzimuth: Double): Double {
        var diff = normalizeDegrees(qiblaBearing) - normalizeDegrees(deviceAzimuth)
        while (diff > 180.0) diff -= 360.0
        while (diff <= -180.0) diff += 360.0
        return diff
    }

    fun isAligned(
        qiblaBearing: Double,
        deviceAzimuth: Double,
        toleranceDegrees: Double = 5.0
    ): Boolean = abs(relativeAngle(qiblaBearing, deviceAzimuth)) <= toleranceDegrees

    fun cardinalDirection(bearing: Double, language: AppLanguage): String {
        val labels = if (language == AppLanguage.MALAY) {
            arrayOf("U", "TL", "T", "TG", "S", "BD", "B", "BL")
        } else {
            arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        }
        val normalized = normalizeDegrees(bearing)
        val index = (((normalized + 22.5) / 45.0).toInt()) % 8
        return labels[index]
    }

    fun normalizeDegrees(degrees: Double): Double {
        var result = degrees % 360.0
        if (result < 0.0) result += 360.0
        return result
    }

    @Suppress("unused")
    private fun degCheck() = PI // keeps math imports consistent across compilers
}
