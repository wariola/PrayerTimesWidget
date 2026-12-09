# Muslim Prayer Times — Android Home Screen Widget

An offline-first Android home-screen widget and companion configuration app that calculates accurate daily Islamic prayer times (`Fajr`, `Sunrise`, `Dhuhr`, `Asr`, `Maghrib`, `Isha`) from the device's current location and time zone.

## Key Features

- **Offline Astronomical Engine**: Pure-Kotlin solar position calculator (`PrayerTimeCalculator`) based on USNO / Jean Meeus equations with iterative refinement, automatic DST/time-zone handling, and Umm al-Qura Hijri date display (`HijriDateFormatter`).
- **Multiple Calculation Conventions**: Muslim World League (MWL), ISNA (North America), Egyptian General Authority, Umm Al-Qura (Makkah), Karachi, JAKIM (Malaysia), MUIS (Singapore), and Diyanet (Turkey), with automatic region-based defaults.
- **Juristic & High-Latitude Support**: Standard (Shafi'i/Maliki/Hanbali) & Hanafi Asr shadow factors, plus high-latitude twilight adjustments (Middle of the Night, One-Seventh of the Night, Twilight Angle).
- **Device Location (No Play Services Required)**: Uses Android's `LocationManager` (`FUSED_PROVIDER` on API 31+, `NETWORK_PROVIDER`, `GPS_PROVIDER`) + `Geocoder` for city display, with offline caching and manual coordinate fallback.
- **Responsive Home-Screen Widget**: Automatically adapts between Compact (2×2), Standard (4×2), and Expanded (4×3+) layouts, supports Light & Dark mode, includes a one-tap refresh button, and pins directly to the home screen via `requestPinAppWidget`.
- **Reliable Background Updates**: Combines `AlarmManager` prayer-boundary & midnight alarms, 15-minute periodic `WorkManager` refreshes, and receivers for time, time-zone, date, locale, and device boot events.

## Project Structure

- `app/src/main/java/com/prayertimes/widget/calculation/` — Astronomical calculation, next-prayer resolution, and Hijri date formatting.
- `app/src/main/java/com/prayertimes/widget/location/` — `DeviceLocationProvider` using `LocationManager` & `Geocoder`.
- `app/src/main/java/com/prayertimes/widget/widget/` — `PrayerTimesWidgetProvider`, `PrayerWidgetUpdater`, `PrayerWidgetScheduler`, `PrayerUpdateWorker`.
- `app/src/main/java/com/prayertimes/widget/ui/` — `MainActivity` (companion timetable, settings, and widget configuration).
- `app/src/main/res/layout/` — Responsive widget layouts (`widget_prayer_compact.xml`, `widget_prayer_medium.xml`, `widget_prayer_large.xml`) and `activity_main.xml`.

## Build & Install

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Install onto a connected Android device or emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
