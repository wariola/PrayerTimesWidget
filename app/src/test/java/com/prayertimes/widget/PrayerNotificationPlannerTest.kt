package com.prayertimes.widget

import com.prayertimes.widget.model.DailyPrayerTimes
import com.prayertimes.widget.model.PrayerType
import com.prayertimes.widget.notification.PrayerNotificationPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class PrayerNotificationPlannerTest {

    private val zone = ZoneId.of("Asia/Kuala_Lumpur")
    private val today = LocalDate.of(2026, 12, 11)
    private val tomorrow = today.plusDays(1)

    private val todayTimes = DailyPrayerTimes(
        date = today,
        fajr = ZonedDateTime.of(2026, 12, 11, 5, 50, 0, 0, zone),
        sunrise = ZonedDateTime.of(2026, 12, 11, 7, 5, 0, 0, zone),
        dhuhr = ZonedDateTime.of(2026, 12, 11, 13, 10, 0, 0, zone),
        asr = ZonedDateTime.of(2026, 12, 11, 16, 32, 0, 0, zone),
        maghrib = ZonedDateTime.of(2026, 12, 11, 19, 8, 0, 0, zone),
        isha = ZonedDateTime.of(2026, 12, 11, 20, 22, 0, 0, zone)
    )

    private val tomorrowTimes = DailyPrayerTimes(
        date = tomorrow,
        fajr = ZonedDateTime.of(2026, 12, 12, 5, 51, 0, 0, zone),
        sunrise = ZonedDateTime.of(2026, 12, 12, 7, 6, 0, 0, zone),
        dhuhr = ZonedDateTime.of(2026, 12, 12, 13, 11, 0, 0, zone),
        asr = ZonedDateTime.of(2026, 12, 12, 16, 33, 0, 0, zone),
        maghrib = ZonedDateTime.of(2026, 12, 12, 19, 9, 0, 0, zone),
        isha = ZonedDateTime.of(2026, 12, 12, 20, 23, 0, 0, zone)
    )

    @Test
    fun skipsSunriseAndSchedulesDhuhrAfterFajr() {
        val afterFajr = ZonedDateTime.of(2026, 12, 11, 6, 0, 0, 0, zone)
        val alert = PrayerNotificationPlanner.nextObligatoryPrayer(afterFajr, todayTimes, tomorrowTimes)
        assertEquals(PrayerType.DHUHR, alert.prayer)
        assertEquals(todayTimes.dhuhr, alert.triggerTime)
        assertEquals("2026-12-11:DHUHR", alert.notificationKey)
    }

    @Test
    fun rollsOverToTomorrowsFajrAfterIsha() {
        val afterIsha = ZonedDateTime.of(2026, 12, 11, 21, 0, 0, 0, zone)
        val alert = PrayerNotificationPlanner.nextObligatoryPrayer(afterIsha, todayTimes, tomorrowTimes)
        assertEquals(PrayerType.FAJR, alert.prayer)
        assertEquals(tomorrowTimes.fajr, alert.triggerTime)
        assertEquals("2026-12-12:FAJR", alert.notificationKey)
    }

    @Test
    fun deliveryGraceWindowAllowsSmallDozeDelayAndRejectsStaleAlarms() {
        val scheduled = 1_000_000_000L
        assertTrue(PrayerNotificationPlanner.isWithinDeliveryGraceWindow(scheduled, scheduled))
        assertTrue(PrayerNotificationPlanner.isWithinDeliveryGraceWindow(scheduled, scheduled - 30_000L))
        assertTrue(PrayerNotificationPlanner.isWithinDeliveryGraceWindow(scheduled, scheduled + 10 * 60_000L))
        assertFalse(PrayerNotificationPlanner.isWithinDeliveryGraceWindow(scheduled, scheduled + 60 * 60_000L))
        assertFalse(PrayerNotificationPlanner.isWithinDeliveryGraceWindow(scheduled, scheduled - 5 * 60_000L))
    }
}
