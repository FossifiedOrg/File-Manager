# Technical Decisions

## ADR-001: Pure Kotlin Implementation (No Rust / JNI / Docker)

- **Date:** 2026-12-30
- **Status:** Accepted
- **Previous context:** The initial engineering template described a Kotlin + Rust/JNI + Cargo + Docker development environment.
- **Decision:** Build FOSSIFIED File Manager **fully in Kotlin** using standard Gradle/AGP tooling without Rust, JNI, NDK, or Docker.
- **Reason:** Explicit user directive: *"app should be fully kotlin and support the android 9+"*.
- **Components affected:** Entire repository layout, build scripts, CI/local toolchain, and documentation.
- **Dependencies avoided:** Cargo, Rust toolchains, Android NDK, JNI bindings, Docker container setup.
- **Consequences:**
  - *Pros:* Simpler build and debugging, single language across UI and core logic, smaller APK size, no JNI safety/marshaling surface, full Android Studio/Gradle tooling support.
  - *Cons:* CPU-bound tasks (e.g., large archive processing, bulk hashing, encryption) will run on the JVM/ART rather than native Rust, requiring careful coroutine dispatching and streaming I/O to minimize allocations.
- **Migration note:** Keep future core file operations behind clean Kotlin interfaces so native code could be introduced in a separate module if ever justified by measured benchmarks.

## ADR-002: Minimum SDK 28 (Android 9 Pie), Compile/Target SDK 37

- **Date:** 2026-12-30
- **Status:** Accepted
- **Decision:** Set `minSdk = 28`, `compileSdk = 37`, `targetSdk = 37`.
- **Reason:** Matches the Android 9+ requirement while compiling against the installed Android 17 (`android-37.0`) SDK platform.
- **Consequences:**
  - Scoped Storage differences across Android 9 (legacy external storage), Android 10 (opt-out/SAF), and Android 11+ (scoped storage / SAF / optional `MANAGE_EXTERNAL_STORAGE`) must be handled explicitly when storage features are added.
  - `minSdk = 28` allows native `windowLightNavigationBar` and adaptive icons without pre-Oreo fallbacks.

## ADR-003: AGP 9.5.3 Built-in Kotlin & Compose BOM `2026.09.00`

- **Date:** 2026-12-30
- **Status:** Accepted
- **Decision:** Use Gradle `9.7.1`, AGP `9.5.3` (built-in Kotlin `2.2.10` without applying the legacy `org.jetbrains.kotlin.android` plugin), `org.jetbrains.kotlin.plugin.compose` `2.2.10`, and `androidx.compose:compose-bom:2026.09.00`.
- **Reason:** `compose-bom:2026.12.00` (`ui:1.13.1`) requires `compileSdk 37.1`, whereas the available local SDK is `android-37.0`. `compose-bom:2026.09.00` (`ui:1.12.1`, `material3:1.4.0`) targets `minCompileSdk = 37` with `minCompileMinorSdk = 0`.
- **Consequences:** Zero extra host SDK installations required; builds cleanly offline once dependencies are cached. Upgrade to `2026.12.00+` only after installing SDK `37.1`+.

## ADR-004: Zero-Permission Offline Baseline

- **Date:** 2026-12-30
- **Status:** Accepted
- **Decision:** Declare zero runtime or network permissions in `v0.1.0`, set `android:allowBackup="false"`, and exclude all backup/device-transfer domains.
- **Reason:** Core offline and privacy-first principles. Permissions must only be introduced when a user-facing feature strictly requires them.
- **Consequences:** Merged manifest contains no `INTERNET`, network, or storage permissions (only AndroidX's signature-level internal `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`).

## ADR-006: Offline Theme Backend via DataStore Preferences

- **Date:** 2026-12-30
- **Status:** Accepted
- **Decision:** Model themes with pure Kotlin `ThemeMode` (`LIGHT`, `DARK`, `AMOLED` using stable string `storageKey` values), persist them offline with `androidx.datastore:datastore-preferences:1.3.0`, expose them through `ThemeRepository`, and map them to Material 3 color schemes in `core/designsystem/theme/` (`AMOLED` uses true `#000000` background/surface). Keep manual DI in `FileManagerApp`.
- **Consequences:** Zero UI chrome added until requested; fully testable across JVM and device; resilient to enum renames and `IOException` read failures (falls back to `LIGHT`). No network or storage permissions introduced.

## ADR-005: Single `:app` Module for Initial Blank Scaffold

- **Date:** 2026-12-30
- **Status:** Accepted
- **Decision:** Start with a single `:app` module rather than empty multi-module placeholders.
- **Reason:** Avoid unnecessary architectural complexity before real domain/data code exists. Modules will be split out as features grow.
