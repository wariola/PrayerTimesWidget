package com.prayertimes.widget

import com.prayertimes.widget.model.AppLanguage
import com.prayertimes.widget.qibla.QiblaCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaCalculatorTest {

    @Test
    fun calculatesAccurateBearingsAndDistancesFromMajorCities() {
        // Kuala Lumpur -> Makkah: ~292.5°, ~6,975 km
        val klBearing = QiblaCalculator.calculateBearing(3.1390, 101.6869)
        val klDist = QiblaCalculator.calculateDistanceKm(3.1390, 101.6869)
        assertEquals(292.5, klBearing, 0.5)
        assertEquals(6975.0, klDist, 40.0)

        // New York City -> Makkah: ~58.5°
        val nycBearing = QiblaCalculator.calculateBearing(40.7128, -74.0060)
        assertEquals(58.5, nycBearing, 0.5)

        // London -> Makkah: ~119.0°
        val londonBearing = QiblaCalculator.calculateBearing(51.5074, -0.1278)
        assertEquals(119.0, londonBearing, 0.5)

        // Jakarta -> Makkah: ~295.1°
        val jakartaBearing = QiblaCalculator.calculateBearing(-6.2088, 106.8456)
        assertEquals(295.1, jakartaBearing, 0.5)
    }

    @Test
    fun handlesRelativeWrapAroundAngleAndAlignmentTolerance() {
        assertEquals(4.0, QiblaCalculator.relativeAngle(2.0, 358.0), 0.001)
        assertEquals(-4.0, QiblaCalculator.relativeAngle(358.0, 2.0), 0.001)
        assertEquals(180.0, QiblaCalculator.relativeAngle(180.0, 0.0), 0.001)

        assertTrue(QiblaCalculator.isAligned(2.0, 359.0, toleranceDegrees = 5.0))
        assertFalse(QiblaCalculator.isAligned(20.0, 10.0, toleranceDegrees = 5.0))
    }

    @Test
    fun formatsCardinalDirectionsInMalayAndEnglish() {
        assertEquals("BL", QiblaCalculator.cardinalDirection(292.5, AppLanguage.MALAY))
        assertEquals("NW", QiblaCalculator.cardinalDirection(292.5, AppLanguage.ENGLISH))
        assertEquals("U", QiblaCalculator.cardinalDirection(359.0, AppLanguage.MALAY))
        assertEquals("N", QiblaCalculator.cardinalDirection(0.0, AppLanguage.ENGLISH))
        assertEquals("TG", QiblaCalculator.cardinalDirection(135.0, AppLanguage.MALAY))
        assertEquals("SE", QiblaCalculator.cardinalDirection(135.0, AppLanguage.ENGLISH))
    }
}
