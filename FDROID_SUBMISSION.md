# Publishing PrayerTimesWidget to F-Droid

This repository is 100% ready for F-Droid's source-built FOSS pipeline:
- **Application ID**: `io.github.wariola.prayertimes`
- **License**: GNU GPL-3.0-or-later ([`LICENSE`](LICENSE))
- **FOSS dependencies only**: Pure AndroidX, Material Components, WorkManager, and Kotlin Coroutines (zero Play Services / trackers / proprietary binaries)
- **Dependency metadata block disabled**: `dependenciesInfo { includeInApk = false; includeInBundle = false }` in `app/build.gradle.kts`
- **Fastlane metadata & screenshots**: Populated under `fastlane/metadata/android/en-US/` and `fastlane/metadata/android/ms-MY/` (including phone and 7-inch unfolded Galaxy Z Fold 3 screenshots)

## Final Step: Open the Merge Request on `fdroid/fdroiddata` (GitLab)

1. Sign in / create an account at https://gitlab.com and **fork** https://gitlab.com/fdroid/fdroiddata.
2. Copy `fdroid/io.github.wariola.prayertimes.yml` into your fork at `metadata/io.github.wariola.prayertimes.yml`.
3. Open a **Merge Request** against `fdroid/fdroiddata`.
4. GitLab CI will run `fdroid lint`, `fdroid scanner`, and test-build your APK from tag `v1.2.1`. Once approved and merged by a maintainer, F-Droid builds, signs, and publishes the app within a few days.
