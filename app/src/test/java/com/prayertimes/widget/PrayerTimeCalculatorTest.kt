package com.prayertimes.widget

import com.prayertimes.widget.calculation.HijriDateFormatter
import com.prayertimes.widget.calculation.PrayerTimeCalculator
import com.prayertimes.widget.model.AsrMethod
import com.prayertimes.widget.model.CalculationMethod
import com.prayertimes.widget.model.HighLatitudeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs

class PrayerTimeCalculatorTest {

    @Test
    fun calculatesAccurateTimesForMakkahUmmAlQura() {
        // Makkah (21.4225° N, 39.8262° E) on 2025-03-21 (vernal equinox), Asia/Riyadh (UTC+3)
        val times = PrayerTimeCalculator.calculate(
            date = LocalDate.of(2025, 3, 21),
            latitude = 21.4225,
            longitude = 39.8262,
            zoneId = ZoneId.of("Asia/Riyadh"),
            method = CalculationMethod.MAKKAH,
            asrMethod = AsrMethod.STANDARD
        )

        // Expected around equinox in Makkah:
        // Fajr ~05:10, Sunrise ~06:24, Dhuhr ~12:28, Asr ~15:50, Maghrib ~18:32, Isha = Maghrib + 90m (~20:02)
        assertWithinMinutes(LocalTime.of(5, 10), times.fajr.toLocalTime(), 4)
        assertWithinMinutes(LocalTime.of(6, 24), times.sunrise.toLocalTime(), 3)
        assertWithinMinutes(LocalTime.of(12, 28), times.dhuhr.toLocalTime(), 3)
        assertWithinMinutes(LocalTime.of(15, 50), times.asr.toLocalTime(), 4)
        assertWithinMinutes(LocalTime.of(18, 32), times.maghrib.toLocalTime(), 3)

        // Umm Al-Qura defines Isha as exactly 90 minutes after Maghrib
        assertEquals(90L, Duration.between(times.maghrib, times.isha).toMinutes())
    }

    @Test
    fun calculatesAccurateTimesForNewYorkIsna() {
        // New York City (40.7128° N, -74.0060° W) on 2025-07-01 (EDT, UTC-4)
        val times = PrayerTimeCalculator.calculate(
            date = LocalDate.of(2025, 7, 1),
            latitude = 40.7128,
            longitude = -74.0060,
            zoneId = ZoneId.of("America/New_York"),
            method = CalculationMethod.ISNA,
            asrMethod = AsrMethod.STANDARD
        )

        // Expected NYC summer times (ISNA 15°/15°, EDT):
        // Fajr ~03:54, Sunrise ~05:29, Dhuhr ~13:00, Asr ~17:04, Maghrib ~20:31, Isha ~22:06
        assertWithinMinutes(LocalTime.of(3, 54), times.fajr.toLocalTime(), 4)
        assertWithinMinutes(LocalTime.of(5, 29), times.sunrise.toLocalTime(), 3)
        assertWithinMinutes(LocalTime.of(13, 0), times.dhuhr.toLocalTime(), 3)
        assertWithinMinutes(LocalTime.of(17, 4), times.asr.toLocalTime(), 4)
        assertWithinMinutes(LocalTime.of(20, 31), times.maghrib.toLocalTime(), 3)
        assertWithinMinutes(LocalTime.of(22, 6), times.isha.toLocalTime(), 4)
    }

    @Test
    fun hanafiAsrIsSignificantlyLaterThanStandardAsr() {
        val date = LocalDate.of(2025, 6, 15)
        val zone = ZoneId.of("Asia/Karachi")

        val standard = PrayerTimeCalculator.calculate(
            date = date,
            latitude = 24.8607,
            longitude = 67.0011,
            zoneId = zone,
            method = CalculationMethod.KARACHI,
            asrMethod = AsrMethod.STANDARD
        )
        val hanafi = PrayerTimeCalculator.calculate(
            date = date,
            latitude = 24.8607,
            longitude = 67.0011,
            zoneId = zone,
            method = CalculationMethod.KARACHI,
            asrMethod = AsrMethod.HANAFI
        )

        val diffMinutes = Duration.between(standard.asr, hanafi.asr).toMinutes()
        assertTrue("Expected Hanafi Asr to be 45-90 minutes later, got $diffMinutes", diffMinutes in 45..90)
        assertEquals(standard.fajr, hanafi.fajr)
        assertEquals(standard.dhuhr, hanafi.dhuhr)
        assertEquals(standard.maghrib, hanafi.maghrib)
    }

    @Test
    fun handlesHighLatitudeSummerGracefullyWithoutNaN() {
        // Oslo, Norway (59.9139° N, 10.7522° E) at summer solstice where sun never reaches 18° below horizon
        val times = PrayerTimeCalculator.calculate(
            date = LocalDate.of(2025, 6, 21),
            latitude = 59.9139,
            longitude = 10.7522,
            zoneId = ZoneId.of("Europe/Oslo"),
            method = CalculationMethod.MWL,
            highLatitudeRule = HighLatitudeRule.MIDDLE_OF_THE_NIGHT
        )

        assertTrue(times.fajr.isBefore(times.sunrise))
        assertTrue(times.sunrise.isBefore(times.dhuhr))
        assertTrue(times.dhuhr.isBefore(times.asr))
        assertTrue(times.asr.isBefore(times.maghrib))
        assertTrue(times.maghrib.isBefore(times.isha))
    }

    @Test
    fun handlesDstSpringForwardTransitionAccurately() {
        // US spring-forward day: 2025-03-09 in America/New_York (clocks jump 02:00 -> 03:00)
        val zone = ZoneId.of("America/New_York")
        val times = PrayerTimeCalculator.calculate(
            date = LocalDate.of(2025, 3, 9),
            latitude = 40.7128,
            longitude = -74.0060,
            zoneId = zone,
            method = CalculationMethod.ISNA
        )

        // All prayers on March 9 occur after 03:00 EDT, so all should have UTC-4 offset (-14400s)
        assertEquals(-4 * 3600, times.fajr.offset.totalSeconds)
        assertEquals(-4 * 3600, times.dhuhr.offset.totalSeconds)
        assertEquals(-4 * 3600, times.maghrib.offset.totalSeconds)
        assertTrue(times.fajr.isBefore(times.sunrise))
        assertTrue(times.sunrise.isBefore(times.dhuhr))
        assertTrue(times.dhuhr.isBefore(times.asr))
        assertTrue(times.asr.isBefore(times.maghrib))
        assertTrue(times.maghrib.isBefore(times.isha))
    }

    @Test
    fun calculatesAccurateTimesForKualaLumpurJakim() {
        // Kuala Lumpur (3.1390° N, 101.6869° E) on 2026-12-08, Asia/Kuala_Lumpur (UTC+8)
        // Official JAKIM e-Solat WLY01 reference: 05:55, 07:06, 13:08, 16:30, 19:05, 20:20
        assertEquals(CalculationMethod.JAKIM, CalculationMethod.defaultForCountryCode("MY"))

        val times = PrayerTimeCalculator.calculate(
            date = LocalDate.of(2026, 12, 8),
            latitude = 3.1390,
            longitude = 101.6869,
            zoneId = ZoneId.of("Asia/Kuala_Lumpur"),
            method = CalculationMethod.JAKIM,
            asrMethod = AsrMethod.STANDARD
        )

        assertWithinMinutes(LocalTime.of(5, 55), times.fajr.toLocalTime(), 2)
        assertWithinMinutes(LocalTime.of(7, 6), times.sunrise.toLocalTime(), 2)
        assertWithinMinutes(LocalTime.of(13, 8), times.dhuhr.toLocalTime(), 2)
        assertWithinMinutes(LocalTime.of(16, 30), times.asr.toLocalTime(), 2)
        assertWithinMinutes(LocalTime.of(19, 5), times.maghrib.toLocalTime(), 2)
        assertWithinMinutes(LocalTime.of(20, 20), times.isha.toLocalTime(), 2)
    }

    @Test
    fun defaultsToJakimAndBahasaMelayu() {
        assertEquals(CalculationMethod.JAKIM, CalculationMethod.fromNameOrDefault(null))
        assertEquals(CalculationMethod.JAKIM, CalculationMethod.entries.first())
        assertEquals(
            com.prayertimes.widget.model.AppLanguage.MALAY,
            com.prayertimes.widget.model.AppLanguage.fromCodeOrDefault(null)
        )
        assertEquals(
            "Subuh",
            com.prayertimes.widget.model.PrayerType.FAJR.labelFor(com.prayertimes.widget.model.AppLanguage.MALAY)
        )
        assertEquals(
            "Zohor",
            com.prayertimes.widget.model.PrayerType.DHUHR.labelFor(com.prayertimes.widget.model.AppLanguage.MALAY)
        )
        assertEquals(
            "Isyak",
            com.prayertimes.widget.model.PrayerType.ISHA.labelFor(com.prayertimes.widget.model.AppLanguage.MALAY)
        )
    }

    @Test
    fun supportsAllTenColorThemesWithKedahDefaultAndClassicFallback() {
        val themes = com.prayertimes.widget.model.WidgetColorTheme.entries
        assertEquals(10, themes.size)
        assertTrue(com.prayertimes.widget.model.WidgetColorTheme.USE_CLUB_THEME_NAMES)
        assertEquals(
            com.prayertimes.widget.model.WidgetColorTheme.EMERALD,
            com.prayertimes.widget.model.WidgetColorTheme.fromNameOrDefault(null)
        )
        assertEquals(
            com.prayertimes.widget.model.WidgetColorTheme.DYNAMIC,
            com.prayertimes.widget.model.WidgetColorTheme.fromNameOrDefault("dynamic")
        )
        assertEquals(
            com.prayertimes.widget.model.WidgetColorTheme.UMAR_PASHA,
            com.prayertimes.widget.model.WidgetColorTheme.fromNameOrDefault("umar_pasha")
        )

        // Football Club display names (default mode)
        assertEquals(
            "Kedah FC",
            com.prayertimes.widget.model.WidgetColorTheme.EMERALD.labelFor(com.prayertimes.widget.model.AppLanguage.MALAY)
        )
        assertEquals(
            "Kedah FC",
            com.prayertimes.widget.model.WidgetColorTheme.EMERALD.labelFor(com.prayertimes.widget.model.AppLanguage.ENGLISH)
        )
        assertEquals(
            "Umar Pasha",
            com.prayertimes.widget.model.WidgetColorTheme.UMAR_PASHA.labelFor(com.prayertimes.widget.model.AppLanguage.MALAY)
        )
        assertEquals(
            "Umar Pasha",
            com.prayertimes.widget.model.WidgetColorTheme.UMAR_PASHA.labelFor(com.prayertimes.widget.model.AppLanguage.ENGLISH)
        )
        assertEquals(
            "Chelsea",
            com.prayertimes.widget.model.WidgetColorTheme.SAPPHIRE.labelFor(com.prayertimes.widget.model.AppLanguage.MALAY)
        )
        assertEquals(
            "Borussia Dortmund",
            com.prayertimes.widget.model.WidgetColorTheme.OBSIDIAN.labelFor(com.prayertimes.widget.model.AppLanguage.ENGLISH)
        )
        assertEquals(
            "AS Roma",
            com.prayertimes.widget.model.WidgetColorTheme.DESERT.labelFor(com.prayertimes.widget.model.AppLanguage.MALAY)
        )
        assertEquals(
            "Manchester City",
            com.prayertimes.widget.model.WidgetColorTheme.ANDALUSIA.labelFor(com.prayertimes.widget.model.AppLanguage.ENGLISH)
        )
        assertEquals(
            "Liquid Glass",
            com.prayertimes.widget.model.WidgetColorTheme.GLASS.labelFor(com.prayertimes.widget.model.AppLanguage.MALAY)
        )
        assertEquals(
            "Liquid Glass",
            com.prayertimes.widget.model.WidgetColorTheme.GLASS.labelFor(com.prayertimes.widget.model.AppLanguage.ENGLISH)
        )
        assertEquals(
            listOf(
                com.prayertimes.widget.model.WidgetColorTheme.DYNAMIC,
                com.prayertimes.widget.model.WidgetColorTheme.CRIMSON_NOIR,
                com.prayertimes.widget.model.WidgetColorTheme.GLASS,
                com.prayertimes.widget.model.WidgetColorTheme.AUNI_IZZAH,
                com.prayertimes.widget.model.WidgetColorTheme.EMERALD
            ),
            themes.take(5)
        )
        assertEquals(com.prayertimes.widget.model.WidgetColorTheme.UMAR_PASHA, themes[5])
        assertEquals(
            "Auni Izzah",
            com.prayertimes.widget.model.WidgetColorTheme.AUNI_IZZAH.labelFor(com.prayertimes.widget.model.AppLanguage.ENGLISH)
        )
        assertEquals(
            "Manchester United",
            com.prayertimes.widget.model.WidgetColorTheme.CRIMSON_NOIR.labelFor(com.prayertimes.widget.model.AppLanguage.MALAY)
        )
        assertEquals(
            "Dinamik (Material You)",
            com.prayertimes.widget.model.WidgetColorTheme.DYNAMIC.labelFor(com.prayertimes.widget.model.AppLanguage.MALAY)
        )
        assertEquals(
            "Dynamic (Material You)",
            com.prayertimes.widget.model.WidgetColorTheme.DYNAMIC.labelFor(com.prayertimes.widget.model.AppLanguage.ENGLISH)
        )

        // Preserved Play-Safe classic fallback names (easily revertible via USE_CLUB_THEME_NAMES = false)
        assertEquals(
            "Zamrud & Emas",
            com.prayertimes.widget.model.WidgetColorTheme.EMERALD.labelFor(
                com.prayertimes.widget.model.AppLanguage.MALAY,
                useClubNames = false
            )
        )
        assertEquals(
            "Emerald & Gold",
            com.prayertimes.widget.model.WidgetColorTheme.EMERALD.labelFor(
                com.prayertimes.widget.model.AppLanguage.ENGLISH,
                useClubNames = false
            )
        )
        assertEquals(
            "Kaabah & Emas",
            com.prayertimes.widget.model.WidgetColorTheme.OBSIDIAN.labelFor(
                com.prayertimes.widget.model.AppLanguage.MALAY,
                useClubNames = false
            )
        )
        assertEquals(
            "Crimson Noir",
            com.prayertimes.widget.model.WidgetColorTheme.CRIMSON_NOIR.labelFor(
                com.prayertimes.widget.model.AppLanguage.ENGLISH,
                useClubNames = false
            )
        )
        assertEquals(
            "Kaca Cecair",
            com.prayertimes.widget.model.WidgetColorTheme.GLASS.labelFor(
                com.prayertimes.widget.model.AppLanguage.MALAY,
                useClubNames = false
            )
        )
        assertEquals(
            "Umar Pasha",
            com.prayertimes.widget.model.WidgetColorTheme.UMAR_PASHA.labelFor(
                com.prayertimes.widget.model.AppLanguage.MALAY,
                useClubNames = false
            )
        )
        assertEquals(
            "Umar Pasha",
            com.prayertimes.widget.model.WidgetColorTheme.UMAR_PASHA.labelFor(
                com.prayertimes.widget.model.AppLanguage.ENGLISH,
                useClubNames = false
            )
        )

        // Wardah / Iwani edition badges
        assertEquals("Wardah Edition", com.prayertimes.widget.model.WidgetColorTheme.AUNI_IZZAH.editionName())
        assertEquals("Iwani Edition", com.prayertimes.widget.model.WidgetColorTheme.EMERALD.editionName())
        assertEquals("Iwani Edition", com.prayertimes.widget.model.WidgetColorTheme.DYNAMIC.editionName())
        assertEquals("Iwani Edition", com.prayertimes.widget.model.WidgetColorTheme.UMAR_PASHA.editionName())

        // Distinct adaptive launcher aliases per theme
        val aliases = themes.map { it.launcherAliasName }.toSet()
        assertEquals(10, aliases.size)
        assertTrue(aliases.all { it.startsWith("com.prayertimes.widget.Launcher") })
        assertEquals(
            "com.prayertimes.widget.LauncherCrimson",
            com.prayertimes.widget.ui.AppIconManager.resolveAliasClassName(
                com.prayertimes.widget.model.WidgetColorTheme.CRIMSON_NOIR,
                dynamicIconEnabled = true
            )
        )
        assertEquals(
            "com.prayertimes.widget.LauncherUmar",
            com.prayertimes.widget.ui.AppIconManager.resolveAliasClassName(
                com.prayertimes.widget.model.WidgetColorTheme.UMAR_PASHA,
                dynamicIconEnabled = true
            )
        )
        assertEquals(
            "com.prayertimes.widget.LauncherEmerald",
            com.prayertimes.widget.ui.AppIconManager.resolveAliasClassName(
                com.prayertimes.widget.model.WidgetColorTheme.CRIMSON_NOIR,
                dynamicIconEnabled = false
            )
        )
    }

    @Test
    fun dotMatrixClockMeasuresColumnsAndSupportsMalayAndEnglishTokens() {
        assertEquals(1, com.prayertimes.widget.ui.DotMatrixClockRenderer.measureColumns(""))
        assertEquals(35, com.prayertimes.widget.ui.DotMatrixClockRenderer.measureColumns("4:31 PM"))
        assertEquals(26, com.prayertimes.widget.ui.DotMatrixClockRenderer.measureColumns("16:31"))
        assertEquals(47, com.prayertimes.widget.ui.DotMatrixClockRenderer.measureColumns("12:05 PTG"))
        assertEquals(22, com.prayertimes.widget.ui.DotMatrixClockRenderer.measureColumns("--:--"))

        for (ch in ('0'..'9') + ('A'..'Z')) {
            val glyph = com.prayertimes.widget.ui.DotMatrixClockRenderer.glyphFor(ch)
            assertEquals(
                "Expected 7 rows for '$ch'",
                com.prayertimes.widget.ui.DotMatrixClockRenderer.ROWS,
                glyph.size
            )
            assertTrue("Expected lit dots for '$ch'", glyph.any { row -> '#' in row })
        }
    }

    @Test
    fun liveUpdateComputesProgressAndConciseStatusBarChip() {
        val zone = ZoneId.of("Asia/Kuala_Lumpur")
        val start = LocalDate.of(2026, 12, 11).atTime(13, 0).atZone(zone)
        val end = start.plusHours(3)

        assertEquals(0, com.prayertimes.widget.notification.PrayerLiveUpdateManager.computeProgressPercent(start, end, start))
        assertEquals(50, com.prayertimes.widget.notification.PrayerLiveUpdateManager.computeProgressPercent(start, end, start.plusMinutes(90)))
        assertEquals(100, com.prayertimes.widget.notification.PrayerLiveUpdateManager.computeProgressPercent(start, end, end.plusMinutes(5)))

        for (lang in com.prayertimes.widget.model.AppLanguage.entries) {
            for (prayer in com.prayertimes.widget.model.PrayerType.entries) {
                val chip = com.prayertimes.widget.notification.PrayerLiveUpdateManager
                    .buildShortChipText(prayer, Duration.ofMinutes(42), lang)
                assertTrue("Expected chip '$chip' <= 7 chars for $prayer/$lang", chip.length in 1..7)
            }
        }
    }

    @Test
    fun prayerNotificationTriggersForObligatoryPrayersAndSkipsSyuruk() {
        val times = PrayerTimeCalculator.calculate(
            date = LocalDate.of(2026, 12, 8),
            latitude = 3.1390,
            longitude = 101.6869,
            zoneId = ZoneId.of("Asia/Kuala_Lumpur"),
            method = CalculationMethod.JAKIM
        )
        val schedule = times.asOrderedList()

        // 1 minute after Zohor -> should trigger Zohor notification
        val dueZohor = com.prayertimes.widget.notification.PrayerNotificationManager
            .findDueObligatoryPrayer(times.dhuhr.plusMinutes(1), schedule)
        assertEquals(com.prayertimes.widget.model.PrayerType.DHUHR, dueZohor?.first)

        // 1 minute after Syuruk (Sunrise) -> should NOT trigger notification
        val dueSunrise = com.prayertimes.widget.notification.PrayerNotificationManager
            .findDueObligatoryPrayer(times.sunrise.plusMinutes(1), schedule)
        assertEquals(null, dueSunrise)

        // 30 minutes after Zohor -> outside alert window, should NOT trigger
        val staleZohor = com.prayertimes.widget.notification.PrayerNotificationManager
            .findDueObligatoryPrayer(times.dhuhr.plusMinutes(30), schedule)
        assertEquals(null, staleZohor)
    }

    @Test
    fun formatsHijriDateCorrectlyInMalayAndEnglish() {
        val formattedMs = HijriDateFormatter.format(LocalDate.of(2025, 3, 1))
        assertTrue("Expected Malay Hijri date with H suffix, got '$formattedMs'", formattedMs.endsWith("H"))
        assertTrue("Expected 1446 in Malay Hijri date, got '$formattedMs'", formattedMs.contains("1446"))

        val formattedEn = HijriDateFormatter.format(
            LocalDate.of(2025, 3, 1),
            com.prayertimes.widget.model.AppLanguage.ENGLISH
        )
        assertTrue("Expected English Hijri date with AH suffix, got '$formattedEn'", formattedEn.endsWith("AH"))
        assertTrue("Expected 1446 in English Hijri date, got '$formattedEn'", formattedEn.contains("1446"))
    }

    private fun assertWithinMinutes(expected: LocalTime, actual: LocalTime, toleranceMinutes: Long) {
        val diff = abs(Duration.between(expected, actual).toMinutes())
        assertTrue(
            "Expected ~$expected (±${toleranceMinutes}m) but got $actual (diff=${diff}m)",
            diff <= toleranceMinutes
        )
    }
}
