# Development Guide

## Prerequisites

- **JDK:** Java 17+ (verified with OpenJDK `25.0.5.1`; bytecode targets JVM 17)
- **Android SDK:** `platforms;android-37.0`, `build-tools;36.0.0`, `platform-tools` (`adb`)
- **Gradle:** Uses the repository wrapper (`./gradlew`, Gradle `9.7.1`) — no global Gradle install required
- **Docker / Rust / NDK:** Not required (project is fully Kotlin; see [TECHNICAL_DECISIONS.md](TECHNICAL_DECISIONS.md))

## Local SDK Configuration

Create a git-ignored `local.properties` file at the repository root:

```properties
sdk.dir=/path/to/Android/Sdk
```

Alternatively, set `ANDROID_HOME` or `ANDROID_SDK_ROOT` in your shell environment.

## Build Commands

```bash
# Compile and package debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Run Android lint checks
./gradlew lintDebug

# Run all three checks together
./gradlew assembleDebug testDebugUnitTest lintDebug

# Build minified release APK (unsigned by default)
./gradlew assembleRelease
```

## Installing and Testing via ADB

```bash
# Verify connected device
adb devices -l

# Install debug APK
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Launch MainActivity
adb shell am start -W -n org.fossified.filemanager/.MainActivity

# Run Compose instrumented tests on the device
./gradlew connectedDebugAndroidTest
```

## Version Catalog

All dependency and plugin versions are pinned in [`gradle/libs.versions.toml`](../gradle/libs.versions.toml).
