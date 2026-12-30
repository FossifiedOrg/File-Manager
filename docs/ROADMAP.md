# Roadmap

## v0.1.0 — Blank Offline Foundation (Current)
- [x] Pure-Kotlin Android project scaffold (`org.fossified.filemanager`)
- [x] Android 9+ (`minSdk = 28`) compatibility
- [x] Pure white edge-to-edge Jetpack Compose screen
- [x] Zero network / storage permissions and disabled backups
- [x] Verified build, unit test, lint, and cold launch on physical Nokia 4.2 (Android 11)

## v0.2.0 — Design System & Navigation Shell (Planned)
- [ ] Material 3 Expressive theme tokens (light, dark, dynamic color on Android 12+)
- [ ] Predictive back gesture support and navigation scaffold
- [ ] Clean empty-state and settings screen foundations

## v0.3.0 — Storage Access & Directory Browsing (Planned)
- [ ] Scoped Storage / SAF tree access and Android 9–17 compatibility layer
- [ ] Read-only directory listing, breadcrumbs, sorting, and filtering
- [ ] Fast local filename search with cancellable coroutines

## v0.4.0 — Core File Operations (Planned)
- [ ] Create folder/file, rename, copy, move, delete, and conflict handling
- [ ] Background operation queue with progress and cancellation
- [ ] Share and open-with integration via `FileProvider`

## v0.5.0 — Utilities & Security (Planned)
- [ ] Safe archive browsing and extraction (Zip Slip protection)
- [ ] Storage usage breakdown
- [ ] Checksum calculator (SHA-256 / SHA-512)
- [ ] Optional Android Keystore-backed encrypted vault

## v1.0.0 — Production Release (Planned)
- [ ] Accessibility and responsive tablet/foldable polish
- [ ] Full automated unit, integration, and UI test coverage
- [ ] Signed reproducible release pipeline (F-Droid / GitHub Releases)
