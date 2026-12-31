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

## Latest Verified Results (2026-12-31, CHG-007)

- `assembleDebug`: **PASS**
- `assembleRelease`: **PASS**
- `testDebugUnitTest`: **PASS** (35/35 — added `BrowserViewModeTest` 4, `OfflineBrowserPreferencesRepositoryTest` 3, `FormattersTest` +1, `BrowserViewModelTest` +1)
- `connectedDebugAndroidTest`: **PASS** (10/10 on Nokia 4.2 — added `BrowserPreferencesDataSourceTest` 2, `BrowserScreenTest` +1)
- `lintDebug`: **PASS** (0 errors, 0 warnings; 5 baseline informational notices)
- Real-device verification on Nokia 4.2 (Android 11): verified list→grid toggle on **Phone storage**, 3-column grid layout with centered `DCIM` gallery badge, short `MM/dd/yyyy` dates, async child counts, bulleted list toggle icon, and DataStore persistence across force-stop/relaunch on **SD Card** (`629 ms` cold launch, zero app exceptions in `logcat`).
