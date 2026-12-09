package com.prayertimes.widget.model

import java.util.Locale
import kotlin.math.abs

/**
 * Persisted geographic location used to compute prayer times.
 */
data class UserLocation(
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val countryCode: String? = null,
    val isManual: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun formattedCoordinates(): String {
        val latDir = if (latitude >= 0) "N" else "S"
        val lonDir = if (longitude >= 0) "E" else "W"
        return String.format(
            Locale.US,
            "%.2f°%s, %.2f°%s",
            abs(latitude),
            latDir,
            abs(longitude),
            lonDir
        )
    }

    fun displayLabel(): String = cityName.ifBlank { formattedCoordinates() }
}
