# Architecture

## Current Architecture (v0.1.0)

FOSSIFIED File Manager is currently a **100% Kotlin**, single-module (`:app`) Android application built with Jetpack Compose and Material 3.

```mermaid
flowchart TD
    AndroidOS["Android OS (API 28+)"] --> MainActivity["MainActivity (ComponentActivity)"]
    MainActivity --> Theme["FileManagerTheme (Material 3)"]
    Theme --> BlankScreen["BlankScreen (Pure White Surface)"]
```

### Components

| Layer / File | Responsibility |
|---|---|
| `AndroidManifest.xml` | Declares `FileManagerApp`, launcher activity, offline-only posture (zero network/storage permissions), and disabled backups |
| `FileManagerApp.kt` | Lightweight manual DI root exposing `ThemeRepository` |
| `MainActivity.kt` | Collects `themeMode` via `collectAsStateWithLifecycle`, applies matching system bar style, and mounts the blank Compose root |
| `core/model/ThemeMode.kt` | Pure Kotlin `ThemeMode` enum (`LIGHT`, `DARK`, `AMOLED`) with `storageKey` serialization and `isDark` helper |
| `core/datastore/ThemePreferencesDataSource.kt` | Offline Jetpack DataStore Preferences persistence for `ThemeMode` with `IOException` fallback |
| `core/data/ThemeRepository.kt` & `OfflineThemeRepository.kt` | Repository interface and offline implementation decoupling UI/ViewModels from DataStore |
| `core/designsystem/theme/Color.kt` & `Theme.kt` | Light (`#FFFFFF`), Dark (`#121316`), and AMOLED (`#000000`) palettes, `colorSchemeFor()`, and `FileManagerTheme` |
| `res/values/themes.xml` | Pure white initial window background for cold start |

## Comparison with Initial Template Brief

- **Previous template proposal:** Kotlin UI + Rust core backend + JNI bridge + Cargo + Docker build environment.
- **Current implemented architecture:** Pure Kotlin / JVM + Android platform APIs, built directly with Gradle and AGP 9.5.3.
- **Reason for change:** Explicit project directive requiring the app to be fully Kotlin with Android 9+ support.
- **Data flow & communication:** Direct Kotlin calls; no JNI boundary, marshaling overhead, or native `.so` libraries authored by the project.
- **Migration path:** If native Rust components are ever required later, core interfaces should remain decoupled so a library module + NDK/Cargo/JNI implementation can be introduced cleanly behind repository abstractions.

## Canonical Modern Folder Structure (Single Source of Truth)

> [!IMPORTANT]
> Always refer to this folder structure before creating or moving any file, package, or Gradle module. New features must follow these boundaries so the codebase stays scalable, testable, and consistent with modern Android (Kotlin + Jetpack Compose + Material 3) recommendations.

### Target Project Layout

```text
File-Manager/
├── app/                                      # Application shell: DI root, Activity, root NavHost, wiring
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── kotlin/org/fossified/filemanager/
│       │   │   ├── FileManagerApp.kt         # Implemented: Application class (manual DI root)
│       │   │   ├── MainActivity.kt           # Implemented: Edge-to-edge host Activity (blank UI, theme-reactive)
│       │   │   └── navigation/               # Planned: Root NavHost, top-level routes, adaptive chrome
│       │   └── res/                          # Icons, strings, XML themes, backup/data extraction rules
│       ├── test/kotlin/org/fossified/filemanager/
│       └── androidTest/kotlin/org/fossified/filemanager/
│
├── core/                                     # Shared reusable foundation (packages now -> Gradle modules later)
│   ├── common/                               # Implemented: AppDispatchers, ByteSizeFormatter, DateFormatter, FileNameValidator
│   ├── model/                                # Implemented: ThemeMode, BrowserViewMode, BrowserDisplayMode, BrowserSortOption, FileEntrySorter, StorageVolumeInfo, FileEntry, AppFolderBadge, DirectoryResult, StorageAccessState, FileOperationModels, TagModels
│   ├── designsystem/                         # Implemented: theme (Light/Dark/AMOLED) & icon (shared glyphs)
│   ├── ui/                                   # Implemented: StoragePermissionDialog (version-aware rationale)
│   ├── data/                                 # Implemented: ThemeRepository, BrowserPreferencesRepository, StorageRepository, TagRepository, ClipboardStore (offline)
│   ├── database/                             # Room DB (bookmarks, recents — 100% offline)
│   ├── datastore/                            # Implemented: ThemePreferencesDataSource, BrowserPreferencesDataSource, TagPreferencesDataSource (DataStore)
│   ├── storage/                              # Implemented: StoragePermissionManager, StorageVolumeProvider, FileSystemDataSource, FileOperationEngine, FileShareHelper, ShortcutHelper, FileThumbnailLoader
│   ├── archive/                              # Safe ZIP/TAR read/write/extract (Zip Slip protection)
│   ├── security/                             # Implemented: PathValidator (canonical containment, system-dir protection, restricted paths)
│   └── testing/                              # Shared fakes, coroutine test rules, temp filesystem fixtures
│
├── feature/                                  # Self-contained vertical feature slices (UI + ViewModel + State)
│   ├── dashboard/                            # Implemented: home dashboard, live storage volumes & permission gating
│   ├── browser/                              # Implemented (System, Featured, App modes; list/grid; sorting; multi-select; bottom bar & More menu operations): directory browsing, breadcrumbs, fast scroll
│   ├── operations/                           # Copy, move, rename, delete, conflict dialog, progress queue
│   ├── search/                               # Fast cancellable offline search & metadata filters
│   ├── storage/                              # Storage volumes overview & disk usage analyzer
│   ├── archive/                              # Archive browser & compress/extract flows
│   ├── viewer/                               # Lightweight offline previews (text, image, details/properties)
│   ├── bookmarks/                            # Pinned folders & recent files
│   ├── vault/                                # Optional Keystore-encrypted private folder (planned)
│   └── settings/                             # Appearance, privacy, permissions, hidden files, licenses
│
├── build-logic/                              # Planned (multi-module stage): Gradle convention plugins
├── docs/                                     # Architecture, ADRs, dev guide, roadmap, security, testing
├── gradle/
│   ├── libs.versions.toml                    # Single source of truth for dependency & plugin versions
│   └── wrapper/
├── plans/                                    # Local git-ignored implementation plans
├── README.md
├── CHANGELOG.md
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```

### Anatomy of Each Feature Slice (`feature/<name>/`)

```text
feature/<name>/
├── <Name>Navigation.kt       # Type-safe route & NavGraphBuilder extension
├── <Name>Route.kt            # Stateful entry collecting StateFlow (collectAsStateWithLifecycle)
├── <Name>Screen.kt           # Stateless Compose UI + @Preview functions
├── <Name>ViewModel.kt        # Holds UiState, handles user intents, coordinates repositories
├── <Name>UiState.kt          # Immutable data class / sealed interface
└── components/               # Composables private to this feature only
```

### Dependency Direction Rules

```mermaid
flowchart TD
    App[":app"] --> Features["feature/*"]
    App --> Core["core/*"]
    Features --> CoreUI["core/designsystem & core/ui"]
    Features --> CoreData["core/data & core/model"]
    CoreData --> CoreInfra["core/storage, core/archive, core/database, core/datastore, core/security"]
    CoreInfra --> CoreBase["core/model & core/common"]
    CoreUI --> CoreBase
```

1. **No feature-to-feature imports:** `feature/a` must never depend on `feature/b`. Route cross-feature navigation through `:app/navigation/`.
2. **Pure Kotlin core:** `core/model` and `core/common` should avoid Android framework imports so business logic stays fast and JVM-testable.
3. **Unidirectional Data Flow (UDF):** State flows down (`StateFlow` → `Route` → `Screen`); events flow up (`Screen` callbacks → `ViewModel`).
4. **No dumping grounds:** Avoid generic `utils/`, `helpers/`, or `misc/` packages; place code by cohesive responsibility (`core/common`, `core/storage`, `core/security`, etc.).
5. **Test path mirror:** Unit tests under `src/test/...` and instrumented tests under `src/androidTest/...` must mirror the exact package path of the code they verify.
6. **Version catalog only:** Declare all dependency and plugin versions exclusively in `gradle/libs.versions.toml`.

### Pragmatic Two-Stage Adoption (Consistent with ADR-005)

- **Stage 1 — Current (single `:app` module):** Zero empty placeholder modules. Implemented packages live directly under `app/src/main/kotlin/org/fossified/filemanager/` mirroring the target layout (`core/model/`, `core/datastore/`, `core/data/`, `core/designsystem/theme/`), respecting the exact dependency rules above.
- **Stage 2 — Multi-module graduation:** Once a package holds substantive code with a stable API, promote it directly to a Gradle module (`:core:*` or `:feature:*`) and introduce `build-logic/` convention plugins for shared Gradle configuration.
