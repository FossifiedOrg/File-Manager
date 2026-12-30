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

## Latest Verified Results (2026-12-30, CHG-006)

- `assembleDebug`: **PASS** (`32 MB` unminified debug APK)
- `assembleRelease`: **PASS** (`2.2 MB` R8-minified + resource-shrunk APK)
- `testDebugUnitTest`: **PASS** (26/26 — `FormattersTest` 3, `PathValidatorTest` 3, `StoragePermissionManagerTest` 2, `FileSystemDataSourceTest` 5, `BrowserViewModelTest` 2, `ThemeModeTest` 4, `OfflineThemeRepositoryTest` 3, `ThemeDefaultsTest` 4)
- `connectedDebugAndroidTest`: **PASS** (7/7 on Nokia 4.2 — `MainActivityTest` 2, `ThemePreferencesDataSourceTest` 2, `DashboardScreenTest` 1, `BrowserScreenTest` 2)
- `lintDebug`: **PASS** (0 errors, 0 warnings; 5 baseline informational notices)
- Cold-launch benchmark on Nokia 4.2 (Android 11, R8 Release fresh install): **`825–879 ms`**
- Real-device flows verified on Nokia 4.2: live Dashboard volumes (`Phone storage` 28%, `SD Card` 49%), permission rationale dialog, `ON_RESUME` auto-open after grant, real Phone storage & SD Card directory listings (including async `2336` child count in `Short Videos`), `Android/data` restricted state, zero app exceptions in `logcat`.
- Not physically executed: Android 9 (API 28) / Android 10 (API 29) runtime permission dialogs (covered by `StoragePermissionManagerTest` JVM tests).
