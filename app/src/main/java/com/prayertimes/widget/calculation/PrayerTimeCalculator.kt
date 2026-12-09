package com.prayertimes.widget.calculation

import com.prayertimes.widget.model.AsrMethod
import com.prayertimes.widget.model.CalculationMethod
import com.prayertimes.widget.model.DailyPrayerTimes
import com.prayertimes.widget.model.HighLatitudeRule
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Offline astronomical calculator for Muslim prayer times.
 *
 * Uses the USNO / Jean Meeus solar position equations with iterative refinement
 * and converts each event's exact UTC instant into the device's [ZoneId], ensuring
 * accurate results across Daylight Saving Time transitions and global time zones.
 */
object PrayerTimeCalculator {

    private const val SUNRISE_SUNSET_ANGLE = 0.833
    private const val REFINEMENT_ITERATIONS = 2

    private enum class Direction {
        CCW, // Before solar noon (Fajr, Sunrise)
        CW   // After solar noon (Asr, Sunset, Maghrib, Isha)
    }

    private data class SunPosition(
        val declination: Double,
        val equationOfTime: Double
    )

    private data class SolarTimes(
        val fajr: Double,
        val sunrise: Double,
        val dhuhr: Double,
        val asr: Double,
        val sunset: Double,
        val maghrib: Double,
        val isha: Double
    )

    /**
     * Calculates the six daily prayer schedule times for the given [date], coordinates,
     * [zoneId], and calculation configuration.
     */
    fun calculate(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId,
        method: CalculationMethod = CalculationMethod.MWL,
        asrMethod: AsrMethod = AsrMethod.STANDARD,
        highLatitudeRule: HighLatitudeRule = HighLatitudeRule.MIDDLE_OF_THE_NIGHT,
        elevationMeters: Double = 0.0
    ): DailyPrayerTimes {
        require(latitude in -90.0..90.0) { "Latitude must be between -90 and 90 degrees" }
        require(longitude in -180.0..180.0) { "Longitude must be between -180 and 180 degrees" }

        val jDate = julianDate(date.year, date.monthValue, date.dayOfMonth) - longitude / 360.0
        val riseSetAngle = SUNRISE_SUNSET_ANGLE + 0.0347 * sqrt(elevationMeters.coerceAtLeast(0.0))

        // Initial approximations in local solar hours
        var times = SolarTimes(
            fajr = 5.0,
            sunrise = 6.0,
            dhuhr = 12.0,
            asr = 13.0,
            sunset = 18.0,
            maghrib = 18.0,
            isha = 18.0
        )

        repeat(REFINEMENT_ITERATIONS) {
            times = computeSolarTimes(
                times = times,
                jDate = jDate,
                latitude = latitude,
                riseSetAngle = riseSetAngle,
                method = method,
                asrMethod = asrMethod
            )
        }

        // Apply method-specific Isha interval (e.g. Umm Al-Qura: 90 minutes after Maghrib)
        val rawMaghrib = times.sunset
        val rawIsha = if (method.ishaIntervalMinutes != null) {
            rawMaghrib + method.ishaIntervalMinutes / 60.0
        } else {
            times.isha
        }

        val adjusted = adjustHighLatitudes(
            times = times.copy(maghrib = rawMaghrib, isha = rawIsha),
            method = method,
            rule = highLatitudeRule
        )

        val utcMidnight = date.atStartOfDay(ZoneOffset.UTC).toInstant()

        return DailyPrayerTimes(
            date = date,
            fajr = solarHoursToZonedDateTime(adjusted.fajr, longitude, utcMidnight, zoneId, method.fajrOffsetMinutes),
            sunrise = solarHoursToZonedDateTime(adjusted.sunrise, longitude, utcMidnight, zoneId, method.sunriseOffsetMinutes),
            dhuhr = solarHoursToZonedDateTime(adjusted.dhuhr, longitude, utcMidnight, zoneId, method.dhuhrOffsetMinutes),
            asr = solarHoursToZonedDateTime(adjusted.asr, longitude, utcMidnight, zoneId, method.asrOffsetMinutes),
            maghrib = solarHoursToZonedDateTime(adjusted.maghrib, longitude, utcMidnight, zoneId, method.maghribOffsetMinutes),
            isha = solarHoursToZonedDateTime(adjusted.isha, longitude, utcMidnight, zoneId, method.ishaOffsetMinutes)
        )
    }

    private fun computeSolarTimes(
        times: SolarTimes,
        jDate: Double,
        latitude: Double,
        riseSetAngle: Double,
        method: CalculationMethod,
        asrMethod: AsrMethod
    ): SolarTimes {
        val fajrDay = dayPortion(times.fajr, 5.0)
        val sunriseDay = dayPortion(times.sunrise, 6.0)
        val dhuhrDay = dayPortion(times.dhuhr, 12.0)
        val asrDay = dayPortion(times.asr, 13.0)
        val sunsetDay = dayPortion(times.sunset, 18.0)
        val ishaDay = dayPortion(times.isha, 18.0)

        val fajr = sunAngleTime(jDate, latitude, method.fajrAngle, fajrDay, Direction.CCW)
        val sunrise = sunAngleTime(jDate, latitude, riseSetAngle, sunriseDay, Direction.CCW)
        val dhuhr = midDay(jDate, dhuhrDay)
        val asr = asrTime(jDate, latitude, asrMethod.shadowFactor, asrDay)
        val sunset = sunAngleTime(jDate, latitude, riseSetAngle, sunsetDay, Direction.CW)
        val isha = if (method.ishaAngle != null) {
            sunAngleTime(jDate, latitude, method.ishaAngle, ishaDay, Direction.CW)
        } else {
            sunset
        }

        return SolarTimes(
            fajr = fajr,
            sunrise = sunrise,
            dhuhr = dhuhr,
            asr = asr,
            sunset = sunset,
            maghrib = sunset,
            isha = isha
        )
    }

    private fun adjustHighLatitudes(
        times: SolarTimes,
        method: CalculationMethod,
        rule: HighLatitudeRule
    ): SolarTimes {
        // Fallback for extreme polar latitudes where sunrise/sunset itself does not occur
        val safeSunrise = if (times.sunrise.isNaN()) times.dhuhr - 6.0 else times.sunrise
        val safeSunset = if (times.sunset.isNaN()) times.dhuhr + 6.0 else times.sunset
        val safeMaghrib = if (times.maghrib.isNaN()) safeSunset else times.maghrib

        val nightDuration = timeDiff(safeSunset, safeSunrise)

        val effectiveRule = if (rule == HighLatitudeRule.NONE && (times.fajr.isNaN() || times.isha.isNaN())) {
            HighLatitudeRule.MIDDLE_OF_THE_NIGHT
        } else {
            rule
        }

        val adjustedFajr = if (effectiveRule == HighLatitudeRule.NONE) {
            times.fajr
        } else {
            val fajrPortion = nightPortion(method.fajrAngle, effectiveRule) * nightDuration
            if (times.fajr.isNaN() || timeDiff(times.fajr, safeSunrise) > fajrPortion) {
                safeSunrise - fajrPortion
            } else {
                times.fajr
            }
        }

        val adjustedIsha = if (method.ishaIntervalMinutes != null) {
            safeMaghrib + method.ishaIntervalMinutes / 60.0
        } else if (effectiveRule == HighLatitudeRule.NONE) {
            times.isha
        } else {
            val ishaAngle = method.ishaAngle ?: 17.0
            val ishaPortion = nightPortion(ishaAngle, effectiveRule) * nightDuration
            if (times.isha.isNaN() || timeDiff(safeSunset, times.isha) > ishaPortion) {
                safeSunset + ishaPortion
            } else {
                times.isha
            }
        }

        val safeAsr = if (times.asr.isNaN()) (times.dhuhr + safeSunset) / 2.0 else times.asr

        return SolarTimes(
            fajr = adjustedFajr,
            sunrise = safeSunrise,
            dhuhr = times.dhuhr,
            asr = safeAsr,
            sunset = safeSunset,
            maghrib = safeMaghrib,
            isha = adjustedIsha
        )
    }

    private fun nightPortion(angle: Double, rule: HighLatitudeRule): Double = when (rule) {
        HighLatitudeRule.MIDDLE_OF_THE_NIGHT -> 0.5
        HighLatitudeRule.SEVENTH_OF_THE_NIGHT -> 1.0 / 7.0
        HighLatitudeRule.TWILIGHT_ANGLE -> angle / 60.0
        HighLatitudeRule.NONE -> 0.5
    }

    private fun solarHoursToZonedDateTime(
        solarHours: Double,
        longitude: Double,
        utcMidnight: Instant,
        zoneId: ZoneId,
        offsetMinutes: Int = 0
    ): ZonedDateTime {
        // Subtracting longitude/15 converts local solar hours to exact UTC hours from 00:00 UTC
        val utcHours = solarHours - longitude / 15.0
        // Round to nearest minute as standard in Islamic prayer timetables, then apply ihtiyat offset
        val totalMinutes = (utcHours * 60.0).roundToLong() + offsetMinutes
        val exactInstant = utcMidnight.plus(Duration.ofMinutes(totalMinutes))
        return exactInstant.atZone(zoneId)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): SunPosition {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
        val e = 23.439 - 0.00000036 * d

        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = asinDeg(sinDeg(e) * sinDeg(l))

        return SunPosition(declination = decl, equationOfTime = eqt)
    }

    private fun midDay(jDate: Double, timeFraction: Double): Double {
        val eqt = sunPosition(jDate + timeFraction).equationOfTime
        return fixHour(12.0 - eqt)
    }

    private fun sunAngleTime(
        jDate: Double,
        latitude: Double,
        angle: Double,
        timeFraction: Double,
        direction: Direction
    ): Double {
        val decl = sunPosition(jDate + timeFraction).declination
        val noon = midDay(jDate, timeFraction)
        val numerator = -sinDeg(angle) - sinDeg(decl) * sinDeg(latitude)
        val denominator = cosDeg(decl) * cosDeg(latitude)
        if (abs(denominator) < 1e-12) return Double.NaN
        val cosH = numerator / denominator
        if (cosH < -1.0 || cosH > 1.0) return Double.NaN
        val hourAngle = acosDeg(cosH) / 15.0
        return noon + if (direction == Direction.CCW) -hourAngle else hourAngle
    }

    private fun asrTime(
        jDate: Double,
        latitude: Double,
        shadowFactor: Double,
        timeFraction: Double
    ): Double {
        val decl = sunPosition(jDate + timeFraction).declination
        val altitude = acotDeg(shadowFactor + tanDeg(abs(latitude - decl)))
        // sunAngleTime expects depression below horizon, so pass -altitude
        return sunAngleTime(jDate, latitude, -altitude, timeFraction, Direction.CW)
    }

    private fun dayPortion(hours: Double, fallbackHours: Double): Double {
        val safe = if (hours.isNaN()) fallbackHours else hours
        return safe / 24.0
    }

    private fun timeDiff(time1: Double, time2: Double): Double = fixHour(time2 - time1)

    private fun fixAngle(a: Double): Double = fix(a, 360.0)
    private fun fixHour(h: Double): Double = fix(h, 24.0)

    private fun fix(value: Double, range: Double): Double {
        var result = value - range * floor(value / range)
        if (result < 0.0) result += range
        return result
    }

    private fun degToRad(deg: Double): Double = deg * Math.PI / 180.0
    private fun radToDeg(rad: Double): Double = rad * 180.0 / Math.PI

    private fun sinDeg(deg: Double): Double = sin(degToRad(deg))
    private fun cosDeg(deg: Double): Double = cos(degToRad(deg))
    private fun tanDeg(deg: Double): Double = tan(degToRad(deg))
    private fun asinDeg(x: Double): Double = radToDeg(asin(x))
    private fun acosDeg(x: Double): Double = radToDeg(acos(x))
    private fun atan2Deg(y: Double, x: Double): Double = radToDeg(atan2(y, x))
    private fun acotDeg(x: Double): Double = radToDeg(atan(1.0 / x))
}
