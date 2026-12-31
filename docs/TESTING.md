# Testing Strategy

## Test Layers

| Layer | Location | Tooling | Purpose |
|---|---|---|---|
| Unit tests | `app/src/test/` | JUnit 4 | Pure Kotlin logic, theme defaults, future path validation and use cases |
| Instrumented / UI tests | `app/src/androidTest/` | AndroidX Test + Compose UI Test | Activity lifecycle, Compose rendering, Android framework/storage behavior |
| Static analysis | Gradle task | Android Lint (`lintDebug`) | API compatibility (`minSdk = 28`), manifest/security issues, resource hygiene |
| Manual device smoke test | Physical device | ADB | Cold start, visual verification, logcat crash check |

## Current Test Environment

- **Device:** Nokia 4.2 (`DT89571GA1962614489`)
- **OS:** Android 11 (API 30)
- **ABI:** `arm64-v8a`

## Commands

```bash
# JVM unit tests
./gradlew testDebugUnitTest

# Android lint (HTML + SARIF reports in app/build/reports/)
./gradlew lintDebug

# Instrumented tests on connected ADB device
./gradlew connectedDebugAndroidTest
```

## Latest Verified Results (2026-12-31, CHG-008)

- `assembleDebug`: **PASS**
- `assembleRelease`: **PASS**
- `testDebugUnitTest`: **PASS** (47/47 — added `BrowserSortOptionTest` 4, `FileEntrySorterTest` 6, `OfflineBrowserPreferencesRepositoryTest` +1, `BrowserViewModelTest` +1)
- `connectedDebugAndroidTest`: **PASS** (11/11 on Nokia 4.2 — added `BrowserScreenTest` +1, extended `BrowserPreferencesDataSourceTest`)
- `lintDebug`: **PASS** (0 errors, 0 warnings; 5 baseline informational notices)
- Real-device verification on Nokia 4.2 (Android 11): verified sort dropdown UI (dimmed trigger, rounded card, yellow active checkmark, 6 exact options), live re-sorting (`Newest first` moved `Download` ahead of `DCIM`), and DataStore persistence across force-stop/relaunch (zero app exceptions in `logcat`).
