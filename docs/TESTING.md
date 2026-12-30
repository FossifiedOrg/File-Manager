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

## Latest Verified Results (2026-12-30, CHG-005)

- `assembleDebug`: **PASS** (`31 MB` unminified debug APK)
- `assembleRelease`: **PASS** (`1.8 MB` R8-minified + resource-shrunk APK with compiled ART profile)
- `testDebugUnitTest`: **PASS** (11/11 — `ThemeModeTest` 4/4, `OfflineThemeRepositoryTest` 3/3, `ThemeDefaultsTest` 4/4)
- `connectedDebugAndroidTest`: **PASS** (5/5 on Nokia 4.2 — `MainActivityTest` 2/2, `ThemePreferencesDataSourceTest` 2/2, `DashboardScreenTest` 1/1)
- `lintDebug`: **PASS** (0 errors, 0 warnings; 5 informational notices)
- Cold-launch benchmark on Nokia 4.2 (Android 11, Snapdragon 439):
  - Debug APK (`run-from-apk`, fresh install): `3,659 ms`
  - Debug APK (`quicken`): `1,075–1,084 ms`
  - R8 Release APK (`speed-profile`, fresh install): **`773–786 ms`**
  - R8 Release APK (`speed` AOT): **`547 ms`**
- Visual verification on Nokia 4.2: **PASS** (updated `Phone storage` 40% blue bar and `SD Card` 50% purple bar verified, zero app exceptions in `logcat`)
