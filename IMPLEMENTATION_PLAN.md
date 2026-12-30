# FOSSIFIED File Manager — Implementation Plan

## 1. Product Identity

- **Organization:** FOSSIFIED
- **Project:** File Manager
- **Application ID:** `org.fossified.filemanager`
- **Platform:** Android 9+ (`minSdk = 28`, `compileSdk = 37`, `targetSdk = 37`)
- **Language:** 100% Kotlin
- **UI Framework:** Jetpack Compose with Material 3
- **License:** Apache License 2.0 (source code); CC BY 4.0 (documentation and applicable assets)

## 2. Core Principles

1. Free and open-source software.
2. Absolute offline functionality (zero network permissions, zero telemetry, zero remote calls).
3. Privacy-first defaults (`allowBackup="false"`, excluded cloud backup and device transfer rules).
4. Minimal permissions requested only when a feature explicitly requires them.
5. High performance, low memory footprint, and smooth responsiveness on older devices (Android 9+).
6. Clean, modern Material 3 interface (moving toward Material 3 Expressive as UI features are added).
7. Maintainable, layered, and modular architecture.
8. Accessibility, RTL support, and adaptive layouts.
9. Explicit error handling and safe file operations.
10. Cross-device and cross-architecture compatibility.

## 3. Architecture & Folder Structure Standard

> [!IMPORTANT]
> - **Pure Kotlin:** The initial project brief described a Kotlin + Rust/JNI + Docker architecture. The explicit product directive for this repository supersedes that choice: **the app is fully Kotlin** with no Rust, JNI, NDK, or Docker build requirements. See [TECHNICAL_DECISIONS.md](docs/TECHNICAL_DECISIONS.md) (`ADR-001`).
> - **Folder Structure (Always Refer When Building):** Before creating or moving any file, package, or module, always follow the canonical modern folder structure and dependency rules in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md#canonical-modern-folder-structure-single-source-of-truth) (feature-sliced `feature/*`, shared `core/*`, app shell `:app`, UDF per feature, no feature-to-feature imports, Stage 1 packages → Stage 2 Gradle modules).

## 4. Current Scope (v0.1.0 — Implemented)

- Blank, pure-Kotlin Android project scaffold (`org.fossified.filemanager`).
- First launched dashboard UI shell under `feature/dashboard/` matching `image_reference/dashboard.png` (top search bar, 4×2 categories card, Quick access card, Storage and services card, Recents/Files bottom bar) with static placeholder data and no functionality yet.
- Backend-only theme support for `LIGHT` (`#F5F5F7` canvas / `#FFFFFF` cards), `DARK`, and `AMOLED` (`#000000`) persisted offline via Jetpack DataStore (`core/model`, `core/datastore`, `core/data`, `core/designsystem/theme`), with no theme picker/settings UI yet.
- Zero network and zero storage permissions declared.
- Gradle Kotlin DSL + Version Catalog (`gradle/libs.versions.toml`), Gradle 9.7.1, AGP 9.5.3 (built-in Kotlin 2.2.10), Compose BOM `2026.09.00`.
- Unit tests (`ThemeModeTest`, `OfflineThemeRepositoryTest`, `ThemeDefaultsTest`) and device instrumented tests (`MainActivityTest`, `ThemePreferencesDataSourceTest`, `DashboardScreenTest`).

## 5. Planned Milestones

- **Phase 1 — Foundation (Current):** Blank offline Kotlin + Compose shell verified on physical Android device.
- **Phase 2 — Core Theme & Navigation:** Material 3 theming (light/dark/dynamic color where supported), navigation shell, and adaptive layout structure.
- **Phase 3 — Storage Access & Browsing:** Scoped Storage / SAF and optional `MANAGE_EXTERNAL_STORAGE` flow (explicitly gated and explained), directory listing, sorting, filtering, and search.
- **Phase 4 — File Operations:** Copy, move, rename, delete (with confirmation/trash), folder creation, conflict resolution, and progress tracking using Kotlin coroutines.
- **Phase 5 — Archives & Tools:** Safe archive inspection/extraction (ZIP/TAR protection against Zip Slip), storage analysis, checksum verification, and Android Keystore-backed vault/encryption if requested.
- **Phase 6 — Hardening & Release:** Accessibility audit, performance profiling, comprehensive test suite, reproducible signed release builds.
