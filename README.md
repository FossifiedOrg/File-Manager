# FOSSIFIED File Manager

A privacy-first, 100% offline, open-source Android file manager written entirely in **Kotlin** with **Jetpack Compose** and **Material 3**.

## Status

`v0.1.0` — Initial blank project foundation rendering a pure white edge-to-edge screen. No file browsing, storage permissions, or network permissions are included yet.

## Tech Stack

- **Language:** Kotlin (built-in AGP 9.x Kotlin support, JVM 17 target)
- **UI:** Jetpack Compose + Material 3 (`compose-bom:2026.09.00`)
- **Build System:** Gradle 9.7.1 + Android Gradle Plugin 9.5.3 + Version Catalog
- **Compatibility:** Android 9+ (`minSdk = 28`, `compileSdk = 37`, `targetSdk = 37`)
- **Privacy:** Zero network permissions, `allowBackup="false"`, zero analytics/telemetry

## Project Structure

```text
.
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── kotlin/org/fossified/filemanager/
│       │   │   ├── FileManagerApp.kt
│       │   │   ├── MainActivity.kt
│       │   │   └── core/
│       │   │       ├── data/
│       │   │       ├── datastore/
│       │   │       ├── designsystem/theme/
│       │   │       └── model/
│       │   └── res/
│       ├── test/kotlin/org/fossified/filemanager/core/
│       └── androidTest/kotlin/org/fossified/filemanager/
├── docs/
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```

## Quick Start

```bash
# Build debug APK
./gradlew assembleDebug

# Run JVM unit tests
./gradlew testDebugUnitTest

# Run Android lint
./gradlew lintDebug

# Install on connected ADB device
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Run instrumented tests on connected device
./gradlew connectedDebugAndroidTest
```

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md#canonical-modern-folder-structure-single-source-of-truth) for the **canonical target folder structure** (modern `app` / `core/*` / `feature/*` architecture with strict dependency rules) that all new code must follow.

See [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) for full setup details.

## Documentation

- `plans/` (local, git-ignored) — Implementation plans (`IMPLEMENTATION_PLAN.md`, `STORAGE_BROWSER_IMPLEMENTATION_PLAN.md`, etc.)
- [CHANGELOG.md](CHANGELOG.md) — Chronological engineering change log
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — System architecture
- [docs/TECHNICAL_DECISIONS.md](docs/TECHNICAL_DECISIONS.md) — Architecture decision records (ADRs)
- [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) — Development and build setup
- [docs/ROADMAP.md](docs/ROADMAP.md) — Milestones and future plan
- [docs/SECURITY.md](docs/SECURITY.md) — Security and privacy guidelines
- [docs/TESTING.md](docs/TESTING.md) — Testing strategy and verification procedures

## License

- **Source code:** Apache License 2.0
- **Documentation and applicable assets:** CC BY 4.0
