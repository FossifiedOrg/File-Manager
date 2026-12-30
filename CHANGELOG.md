# Changelog

All notable changes to FOSSIFIED File Manager are recorded here in chronological order.

## [0.1.0] - 2026-12-30

### CHG-002 — Document Canonical Modern Folder Structure

- **Component:** Technical documentation (`docs/ARCHITECTURE.md`, `IMPLEMENTATION_PLAN.md`, `README.md`)
- **Status:** Completed
- **Description:**
  - Added the canonical modern Android (Kotlin + Jetpack Compose + Material 3) folder structure (`app/`, `core/*`, `feature/*`, `build-logic/`) to `docs/ARCHITECTURE.md` as the single source of truth.
  - Documented per-feature UDF slice layout, dependency direction diagram/rules, test mirroring, and Stage 1 (package boundaries inside `:app`) → Stage 2 (Gradle multi-module graduation) adoption path aligned with `ADR-005`.
  - Cross-referenced the structure from `IMPLEMENTATION_PLAN.md` (marked as a mandatory reference when building) and `README.md`.
- **Files modified:** `docs/ARCHITECTURE.md`, `IMPLEMENTATION_PLAN.md`, `README.md`, `CHANGELOG.md`
- **Dependencies affected:** None.
- **Architecture impact:** Codifies target modular layout and placement rules for all future development without altering existing `v0.1.0` source files.
- **Tests performed:** Documentation-only change; no build or runtime tests required.

### CHG-001 — Initial Pure-Kotlin Offline Blank Project

- **Component:** Project scaffold, `:app` module, theme, manifest, Gradle wrapper, documentation
- **Status:** Implemented and verified
- **Description:**
  - Created a blank, pure-Kotlin Android project targeting Android 9+ (`minSdk = 28`, `compileSdk = 37`, `targetSdk = 37`).
  - Configured Jetpack Compose with Material 3 rendering a pure white (`#FFFFFF`) edge-to-edge screen with light system bar styling (`MainActivity` / `BlankScreen`).
  - Enforced offline-only baseline: zero network permissions, zero storage permissions, `allowBackup="false"`, and excluded cloud/device transfer backup rules.
  - Added Gradle 9.7.1 wrapper, AGP 9.5.3 (built-in Kotlin 2.2.10), and version catalog (`gradle/libs.versions.toml`).
  - Added baseline unit test (`ThemeDefaultsTest`) and instrumented Compose test (`MainActivityTest`).
  - Created project documentation (`IMPLEMENTATION_PLAN.md`, `README.md`, `CHANGELOG.md`, and `docs/*`).
- **Files created:**
  - `.gitignore`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradlew`, `gradlew.bat`
  - `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`
  - `app/build.gradle.kts`, `app/proguard-rules.pro`
  - `app/src/main/AndroidManifest.xml`
  - `app/src/main/kotlin/org/fossified/filemanager/MainActivity.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/ui/theme/Theme.kt`
  - `app/src/main/res/drawable/ic_launcher_foreground.xml`
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`
  - `app/src/main/res/values/colors.xml`, `strings.xml`, `themes.xml`
  - `app/src/main/res/xml/backup_rules.xml`, `data_extraction_rules.xml`
  - `app/src/test/kotlin/org/fossified/filemanager/ThemeDefaultsTest.kt`
  - `app/src/androidTest/kotlin/org/fossified/filemanager/MainActivityTest.kt`
  - `IMPLEMENTATION_PLAN.md`, `README.md`, `CHANGELOG.md`
  - `docs/ARCHITECTURE.md`, `docs/TECHNICAL_DECISIONS.md`, `docs/DEVELOPMENT.md`, `docs/ROADMAP.md`, `docs/SECURITY.md`, `docs/TESTING.md`
  - `local.properties` (git-ignored, machine-local SDK path)
- **Dependencies introduced:**
  - `com.android.application` `9.5.3`
  - `org.jetbrains.kotlin.plugin.compose` `2.2.10`
  - `androidx.core:core-ktx` `1.20.0`
  - `androidx.lifecycle:lifecycle-runtime-ktx` `2.11.1`
  - `androidx.activity:activity-compose` `1.13.1`
  - `androidx.compose:compose-bom` `2026.09.00` (`ui`, `ui-graphics`, `ui-tooling`, `ui-tooling-preview`, `material3`, `ui-test-junit4`, `ui-test-manifest`)
  - `junit:junit` `4.13.2`
  - `androidx.test.ext:junit` `1.3.0`
  - `androidx.test.espresso:espresso-core` `3.7.0`
- **Architecture impact:** Established pure-Kotlin, single-module (`:app`) starting architecture; intentionally omitted Rust/JNI/NDK and Docker per explicit project direction (`ADR-001`).
- **Tests performed:**
  - `./gradlew assembleDebug testDebugUnitTest lintDebug --no-daemon` — passed (`BUILD SUCCESSFUL`).
  - `adb install -r` + cold launch on Nokia 4.2 (Android 11, API 30, `arm64-v8a`) — verified running with pure white screen and zero app exceptions.
  - `./gradlew connectedDebugAndroidTest --no-daemon` — passed (`2/2` tests in `2.297s` on Nokia 4.2).
- **Known issues / limitations:**
  - `compose-bom` is pinned to `2026.09.00` because `2026.12.00` requires `compileSdk 37.1`, while the local SDK provides `android-37.0`.
  - Lint reported 1 minor cleanup (`ObsoleteSdkInt` for `mipmap-anydpi-v26` since `minSdk = 28`) and 3 newer-version notices.
  - `MainActivityTest.kt` uses `createAndroidComposeRule` (deprecated in favor of `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule`).
  - No file manager functionality exists yet by design (blank white screen foundation).
