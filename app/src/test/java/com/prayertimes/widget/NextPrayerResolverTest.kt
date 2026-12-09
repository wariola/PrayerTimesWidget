package com.prayertimes.widget

import com.prayertimes.widget.calculation.NextPrayerResolver
import com.prayertimes.widget.calculation.PrayerTimeCalculator
import com.prayertimes.widget.model.CalculationMethod
import com.prayertimes.widget.model.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class NextPrayerResolverTest {

    private val zone = ZoneId.of("America/Los_Angeles")
    private val today = LocalDate.of(2025, 10, 15)
    private val todayTimes = PrayerTimeCalculator.calculate(
        date = today,
        latitude = 37.7749,
        longitude = -122.4194,
        zoneId = zone,
        method = CalculationMethod.ISNA
    )
    private val tomorrowTimes = PrayerTimeCalculator.calculate(
        date = today.plusDays(1),
        latitude = 37.7749,
        longitude = -122.4194,
        zoneId = zone,
        method = CalculationMethod.ISNA
    )

    @Test
    fun beforeFajrResolvesNextPrayerAsTodayFajr() {
        val now = todayTimes.fajr.minusHours(1)
        val state = NextPrayerResolver.resolve(now, todayTimes, tomorrowTimes)

        assertEquals(PrayerType.ISHA, state.currentPrayer)
        assertEquals(PrayerType.FAJR, state.nextPrayer)
        assertEquals(todayTimes.fajr, state.nextPrayerTime)
        assertFalse(state.isNextPrayerTomorrow)
        assertEquals(Duration.ofHours(1), state.timeRemaining)
    }

    @Test
    fun middayResolvesNextPrayerAsAsr() {
        val now = todayTimes.dhuhr.plusMinutes(30)
        val state = NextPrayerResolver.resolve(now, todayTimes, tomorrowTimes)

        assertEquals(PrayerType.DHUHR, state.currentPrayer)
        assertEquals(PrayerType.ASR, state.nextPrayer)
        assertEquals(todayTimes.asr, state.nextPrayerTime)
        assertFalse(state.isNextPrayerTomorrow)
    }

    @Test
    fun afterIshaRollsOverToTomorrowFajr() {
        val now = todayTimes.isha.plusMinutes(45)
        val state = NextPrayerResolver.resolve(now, todayTimes, tomorrowTimes)

        assertEquals(PrayerType.ISHA, state.currentPrayer)
        assertEquals(PrayerType.FAJR, state.nextPrayer)
        assertEquals(tomorrowTimes.fajr, state.nextPrayerTime)
        assertTrue(state.isNextPrayerTomorrow)
        assertTrue(state.timeRemaining > Duration.ofHours(5))
    }

    @Test
    fun formatsCountdownLabelsCleanlyInMalayAndEnglish() {
        // Default: Bahasa Melayu
        assertEquals("dlm <1m", NextPrayerResolver.formatCountdown(Duration.ofSeconds(40)))
        assertEquals("dlm 15m", NextPrayerResolver.formatCountdown(Duration.ofMinutes(15)))
        assertEquals("dlm 2j", NextPrayerResolver.formatCountdown(Duration.ofHours(2)))
        assertEquals("dlm 1j 24m", NextPrayerResolver.formatCountdown(Duration.ofMinutes(84)))

        // English
        assertEquals("in <1m", NextPrayerResolver.formatCountdown(Duration.ofSeconds(40), com.prayertimes.widget.model.AppLanguage.ENGLISH))
        assertEquals("in 15m", NextPrayerResolver.formatCountdown(Duration.ofMinutes(15), com.prayertimes.widget.model.AppLanguage.ENGLISH))
        assertEquals("in 2h", NextPrayerResolver.formatCountdown(Duration.ofHours(2), com.prayertimes.widget.model.AppLanguage.ENGLISH))
        assertEquals("in 1h 24m", NextPrayerResolver.formatCountdown(Duration.ofMinutes(84), com.prayertimes.widget.model.AppLanguage.ENGLISH))
    }
}
