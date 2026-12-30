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
| `AndroidManifest.xml` | Declares launcher activity, offline-only posture (zero network/storage permissions), and disabled backups |
| `MainActivity.kt` | Enables edge-to-edge light system bars and mounts the Compose root |
| `ui/theme/Theme.kt` | Defines the Material 3 theme and `WhiteSurface` (`#FFFFFF`) color scheme |
| `res/values/themes.xml` | Ensures pure white window background from cold start to avoid flash |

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
│       │   │   ├── FileManagerApp.kt         # Planned: Application class (DI & startup config)
│       │   │   ├── MainActivity.kt           # Implemented: Edge-to-edge host Activity
│       │   │   ├── navigation/               # Planned: Root NavHost, top-level routes, adaptive chrome
│       │   │   └── ui/theme/                 # Implemented: Material 3 theme (split Color/Type/Shape as it grows)
│       │   │       └── Theme.kt              # Implemented
│       │   └── res/                          # Icons, strings, XML themes, backup/data extraction rules
│       ├── test/kotlin/org/fossified/filemanager/
│       └── androidTest/kotlin/org/fossified/filemanager/
│
├── core/                                     # Shared reusable foundation (packages now -> Gradle modules later)
│   ├── common/                               # Pure Kotlin: Dispatchers, Result types, formatters, safe logger
│   ├── model/                                # Pure Kotlin immutable models (FileEntry, VolumeInfo, SortOption)
│   ├── designsystem/                         # Material 3 Expressive tokens, reusable components, icons, themes
│   ├── ui/                                   # Shared Compose components (file rows, selection bar, dialogs)
│   ├── data/                                 # Repositories, FileProvider integration, offline caching
│   ├── database/                             # Room DB (bookmarks, recents — 100% offline)
│   ├── datastore/                            # DataStore preferences (theme, sort order, hidden files, view mode)
│   ├── storage/                              # Android 9+ storage abstraction (SAF, MediaStore, NIO/File, SD/USB)
│   ├── archive/                              # Safe ZIP/TAR read/write/extract (Zip Slip protection)
│   ├── security/                             # Path traversal validator, Android Keystore, SHA-256/512 hashing
│   └── testing/                              # Shared fakes, coroutine test rules, temp filesystem fixtures
│
├── feature/                                  # Self-contained vertical feature slices (UI + ViewModel + State)
│   ├── browser/                              # Directory listing, breadcrumbs, sort/filter, multi-select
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
├── IMPLEMENTATION_PLAN.md                    # Product spec & build rules (always consult with this doc)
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

- **Stage 1 — Current (`v0.1.0`, single `:app` module):** Keep zero empty placeholder modules. As each new file is added, place it under the matching package inside `app/src/main/kotlin/org/fossified/filemanager/` (e.g., `core/model/`, `core/storage/`, `feature/browser/`), respecting the exact dependency rules above. Note: Move `ui/theme/` into `core/designsystem/theme/` when design system tokens expand.
- **Stage 2 — Multi-module graduation:** Once a package holds substantive code with a stable API, promote it directly to a Gradle module (`:core:*` or `:feature:*`) and introduce `build-logic/` convention plugins for shared Gradle configuration.
