# Publishing PrayerTimesWidget to F-Droid

This repository is preconfigured for F-Droid's source-built FOSS pipeline:
- **License**: GNU GPL-3.0-or-later ([`LICENSE`](LICENSE))
- **FOSS dependencies only**: Pure AndroidX, Material Components, WorkManager, and Kotlin Coroutines (zero Play Services / trackers / proprietary binaries)
- **Dependency metadata block disabled**: `dependenciesInfo { includeInApk = false; includeInBundle = false }` in `app/build.gradle.kts`
- **Fastlane metadata**: Populated under `fastlane/metadata/android/en-US/`

## Pre-Submission Checklist

1. **Confirm your `applicationId`**
   - Update `applicationId` in `app/build.gradle.kts` if you want a personal reverse-domain ID (e.g., `io.github.<yourusername>.prayertimes`).
   - Rename `fdroid/com.prayertimes.widget.yml` to match your final `applicationId`.
2. **Add real screenshots**
   - Drop 2–4 PNG screenshots (showing the home-screen widget + companion app) into `fastlane/metadata/android/en-US/images/phoneScreenshots/` and delete the `.gitkeep` placeholder.
3. **Publish your public Git repository and tag `v1.0.0`**
   ```bash
   git init
   git add .
   git commit -m "Initial release v1.0.0"
   git branch -M main
   git remote add origin https://github.com/<YOUR_USERNAME>/PrayerTimesWidget.git
   git push -u origin main
   git tag v1.0.0
   git push origin v1.0.0
   ```
4. **Open a Merge Request on `fdroid/fdroiddata` (GitLab)**
   - Fork https://gitlab.com/fdroid/fdroiddata.
   - Update `AuthorName`, `SourceCode`, `IssueTracker`, `Changelog`, and `Repo` in `fdroid/com.prayertimes.widget.yml`.
   - Copy that YAML file into your `fdroiddata` fork at `metadata/<your.applicationId>.yml`.
   - Open a Merge Request against `fdroid/fdroiddata` and wait for CI (`fdroid lint`, `fdroid scanner`, and clean source build) and maintainer review.

## Optional: Local Signed Release Build (for GitHub Releases / IzzyOnDroid)

Create an uncommitted `keystore.properties` in the project root:
```properties
storeFile=release-keystore.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=prayerwidget
keyPassword=YOUR_KEY_PASSWORD
```
Then run:
```bash
./gradlew assembleRelease
```
