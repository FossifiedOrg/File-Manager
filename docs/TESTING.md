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

## Latest Verified Results (2026-12-30, v0.1.0)

- `assembleDebug`: **PASS**
- `testDebugUnitTest` (`ThemeDefaultsTest.whiteSurfaceIsPureWhite`): **PASS** (1/1)
- `lintDebug`: **PASS** (0 errors, 0 warnings; 4 informational hints noted in `CHANGELOG.md`)
- Merged manifest permission check: **PASS** (0 network permissions, 0 storage permissions)
- ADB install & cold launch on Nokia 4.2: **PASS** (`TotalTime: 2837 ms`, visually verified pure white screen via screenshot, zero app exceptions in `logcat`)
- `connectedDebugAndroidTest` (`MainActivityTest`): **PASS** (2/2 in 2.297s on Nokia 4.2)
