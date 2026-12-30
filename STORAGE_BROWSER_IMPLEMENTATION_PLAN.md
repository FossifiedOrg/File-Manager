# Storage Browser & Permission Flow — Phased Implementation Plan

> [!IMPORTANT]
> **Status:** Draft — **awaiting explicit user approval before any code changes.**
> Follows the project's canonical architecture and folder layout in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), pure-Kotlin directive (`ADR-001`), offline/privacy guarantees ([docs/SECURITY.md](docs/SECURITY.md)), and Android 9+ (`minSdk = 28`, `compileSdk = 37`, `targetSdk = 37`) target.

---

## 1. Objective & Scope

When the user taps **Phone storage** or **SD Card** on the Dashboard (`feature/dashboard`):

1. Check storage access permission according to the device's Android version (API 28–37).
2. If not granted, show a clear, privacy-first in-app **permission rationale dialog** tailored to the OS version ("Allow" runtime prompt on Android 9–10; "Allow management of all files" Settings flow on Android 11–17; plus Settings redirect if permanently denied and optional SAF folder-picker fallback).
3. Once granted (including automatic re-check on `ON_RESUME` when returning from System Settings), navigate smoothly into the **Folder Browser** matching [image_reference/folder.jpg](image_reference/folder.jpg) with **real, working backend logic** for both **Phone storage** and **removable SD Card** (and USB/other mounted public volumes if present).
4. Keep cold-launch performance fast (`~550–780 ms` R8 release target on Nokia 4.2), zero network permissions, zero telemetry, and full Light / Dark / AMOLED theme support.

### Tested Hardware Baseline

Inspected on the connected **Nokia 4.2 (Android 11, API 30, `arm64-v8a`)**:
- **Phone storage:** `/storage/emulated/0` (`20G` total, `15G` available, `28%` used)
- **Removable SD Card:** `/storage/5442-17FA` (`public:179,65`, `60G` total, `30G` available, `50%` used)

Both real volumes will be verified end-to-end.

---

## 2. Visual Specification (from `image_reference/folder.jpg`)

| Area | Reference Element | Planned Behavior (Real Backend) |
|---|---|---|
| **Top bar** | `<` Back chevron + Bold title (`Phone storage` / `SD Card` / current folder name) | Pops subfolder → parent → Dashboard (also wired to system/predictive Back). |
| **Top bar actions** | Search icon (`🔍`), Utility/Action icon (see Open Question #1), Multi-select toggle (`[✓]`) | Live inline filter/search; utility sheet (Storage info / Refresh / Show hidden shortcut, pending Q1); toggles selection mode with contextual action bar. |
| **Toolbar left** | `System mode ↕` dropdown | Switches display mode (e.g., **System mode** showing hidden `.dotfiles` vs **Standard mode** hiding `.dotfiles` — pending Q2), persisted in DataStore. |
| **Toolbar left** | `By name ↕` dropdown | Sort by **Name**, **Date**, **Size**, or **Type** + **Ascending / Descending** + **Folders first**, persisted in DataStore. |
| **Toolbar right** | New folder icon (`📁+`) | Opens Create Folder dialog with full name validation (empty, `/`, `..`, duplicates, FAT32/exFAT invalid chars on SD card). |
| **Toolbar right** | Layout toggle icon (grid / list) | Switches **List view** ↔ **Grid view**, persisted in DataStore. |
| **Breadcrumb bar** | `Phone storage ⓘ` (root) / `Phone storage > DCIM > Camera` | Horizontally scrollable clickable path segments; tapping `ⓘ` opens **Storage Details** sheet (path, filesystem/mount type, used/free/total, permission status). |
| **Folder row** | Rounded yellow folder icon (+ smart gallery badge for `DCIM`/`Pictures`), bold name, timestamp (`MM/dd/yyyy, HH:mm` or locale short), trailing **direct child count** + `>` | Opens subfolder on tap; child counts computed asynchronously on `Dispatchers.IO` and cached (never blocks list rendering). |
| **File row** | Rounded category/binary badge (`?` for unknown like `.bin`, themed badges for images/video/audio/docs/APKs/archives/text), bold name, timestamp + human-readable size (`277 KB`, `1.2 MB`) | Opens details preview sheet / safe `FileProvider` Open-With intent (no crash when no handler exists); shows selection checkbox in multi-select mode. |
| **Fast scroll** | Floating vertical `↕` thumb pill on right edge | Smooth draggable fast scrollbar for long directories. |
| **Special states** | — | Loading skeleton/spinner (delayed slightly to avoid flash), Empty folder state, Protected OS folder (`Android/data`, `Android/obb` on API 30+), Permission-required card with **Grant** / **Choose folder (SAF)**, Volume unmounted error state, and Error retry state. |
| **Theming** | Light reference shown | Full Light, Dark, and AMOLED (`#000000` background) palette support using existing `MaterialTheme.colorScheme` tokens. |

---

## 3. Android Version-Aware Permission Strategy (API 28–37)

### Manifest Changes (`app/src/main/AndroidManifest.xml`)

```xml
<!-- Android 9 (API 28) & Android 10 (API 29) -->
<uses-permission
    android:name="android.permission.READ_EXTERNAL_STORAGE"
    android:maxSdkVersion="29" />
<uses-permission
    android:name="android.permission.WRITE_EXTERNAL_STORAGE"
    android:maxSdkVersion="29" />

<!-- Android 11+ (API 30–37): full offline browsing across Phone storage & SD Card -->
<uses-permission
    android:name="android.permission.MANAGE_EXTERNAL_STORAGE"
    tools:ignore="ScopedStorage" />
```

On `<application>`:
- `android:requestLegacyExternalStorage="true"` (honored on **Android 10 / API 29** for full legacy path access; automatically ignored on API 30+).
- Zero network permissions remain strictly enforced.

### Exact Behavior Matrix by Android Version

| Android Version | API Level | Permission Check | In-App Dialog Shown | System Flow Triggered | Removable SD Card Notes |
|---|---|---|---|---|---|
| **Android 9 (Pie)** | 28 | `checkSelfPermission(READ_EXTERNAL_STORAGE)` & `WRITE_EXTERNAL_STORAGE` | **"Allow storage access"** — offline privacy note, *Not now* / **Allow** | `ActivityResultContracts.RequestMultiplePermissions` | Read via `File` API; writing to SD root uses SAF `ACTION_OPEN_DOCUMENT_TREE` + `takePersistableUriPermission` |
| **Android 10 (Q)** | 29 | Same as API 28 (`requestLegacyExternalStorage="true"` active) | **"Allow storage access"** — offline privacy note, *Not now* / **Allow** | `RequestMultiplePermissions` | Read via `File` API; writing to SD root uses SAF `ACTION_OPEN_DOCUMENT_TREE` + persisted URI |
| **Android 9–10 (Permanently denied)** | 28–29 | Denied & `!shouldShowRequestPermissionRationale` after prior request | **"Permission required in Settings"** — step-by-step instructions, *Cancel* / **Open Settings** | `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` (`package:`) | Re-checks on `ON_RESUME` |
| **Android 11–17 (R → 17)** | 30–37 | `Environment.isExternalStorageManager()` | **"Allow management of all files"** — explains Phone storage & SD Card access, 100% offline guarantee, toggle instructions, *Not now* / **Allow access** / optional *Choose folder instead* | Fallback chain:<br>1. `ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION` (`package:`)<br>2. `ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION`<br>3. `ACTION_APPLICATION_DETAILS_SETTINGS` | Full direct read/write to `/storage/<UUID>` once granted. `Android/data` & `Android/obb` stay OS-restricted → show graceful inline message instead of failing |
| **User declines All Files Access (API 30+)** | 30–37 | `!isExternalStorageManager()` | Keeps user safely on Dashboard (or optional limited view) with **Try again** / **Choose folder (SAF)** option | `ACTION_OPEN_DOCUMENT_TREE` (persisted URI grant via `DocumentFile`) | Allows scoped browsing of user-picked folder/SD card with zero broad permission |

### Crucial Edge Cases Handled

1. **Returning from System Settings (`ON_RESUME`):** Track `pendingVolumeToOpen` in state/SavedStateHandle. When the activity resumes and the permission check flips to `GRANTED`, auto-dismiss the dialog and immediately open the volume the user originally clicked (`Phone storage` or `SD Card`).
2. **OEM Intent Crashes:** Some vendor ROMs throw `ActivityNotFoundException` or `SecurityException` on `ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION`; always wrap in safe fallback chain.
3. **Revoked Permission While Inside Browser:** On `ON_RESUME`, if permission was revoked in Settings while backgrounded, cleanly transition to the Permission Required state instead of displaying empty/error listings.
4. **Protected Directories (`Android/data`, `Android/obb`):** Detect unreadable system-protected paths on API 30+ and render a clear explanatory banner ("Restricted by Android privacy rules on Android 11+") with Back navigation.
5. **Unmounted / Ejected SD Card:** Listen to `ACTION_MEDIA_MOUNTED`, `ACTION_MEDIA_UNMOUNTED`, `ACTION_MEDIA_EJECT`, `ACTION_MEDIA_REMOVED` via lifecycle-aware receiver; refresh volume list and gracefully navigate back if the currently open SD card is removed.
6. **Distribution Note:** Document in `docs/TECHNICAL_DECISIONS.md` (`ADR-007`) that `MANAGE_EXTERNAL_STORAGE` is standard for full open-source file managers (F-Droid / direct APK), whereas Google Play requires an All Files Access declaration form.

---

## 4. Target Architecture & File Placement (Canonical Structure)

Strictly mirrors [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) (Stage 1 packages inside `:app`, zero feature-to-feature imports):

```text
app/src/main/kotlin/org/fossified/filemanager/
├── FileManagerApp.kt                          # Wires StorageRepository, BrowserPreferencesDataSource, PermissionManager
├── MainActivity.kt                            # Hosts root NavHost & lifecycle-aware theme/system bars
├── navigation/
│   └── FileManagerNavHost.kt                  # Routes: Dashboard <-> Browser (no feature-to-feature imports)
│
├── core/
│   ├── common/
│   │   ├── AppDispatchers.kt                  # Injectable IO/Default/Main dispatchers for JVM testing
│   │   ├── ByteSizeFormatter.kt               # Pure Kotlin binary/decimal size formatting (e.g., 277 KB, 20.01 GB)
│   │   └── DateFormatter.kt                   # Thread-safe java.time formatter (zero SimpleDateFormat allocs)
│   ├── model/
│   │   ├── StorageVolumeInfo.kt               # id, label, rootPath, totalBytes, availableBytes, usedPercent, kind, isMounted
│   │   ├── FileEntry.kt                       # name, path, isDirectory, sizeBytes, lastModifiedMillis, childCount?, category, isHidden, isWritable
│   │   ├── BrowserPreferences.kt              # SortOption, SortDirection, ViewMode, DisplayMode, foldersFirst
│   │   └── StorageAccessState.kt              # Granted, NeedsLegacyPermission, NeedsAllFilesAccess, PermanentlyDenied, SafOnly
│   ├── security/
│   │   └── PathValidator.kt                   # Canonical path containment check + safe file/folder name validator
│   ├── storage/
│   │   ├── StoragePermissionManager.kt        # API 28–37 permission status, intent builder with OEM fallbacks
│   │   ├── StorageVolumeProvider.kt           # StorageManager + StatFs (API 30+ directory; API 28–29 safe fallback) + mount receiver
│   │   ├── FileSystemDataSource.kt            # Direct File/NIO listing, lazy child count cache, mkdir, rename, delete, search
│   │   └── SafDocumentDataSource.kt           # SAF DocumentFile wrapper for API 28–29 SD writes & user-picked folder fallback
│   ├── datastore/
│   │   └── BrowserPreferencesDataSource.kt    # Persists sort, direction, viewMode, displayMode, foldersFirst, SAF tree URIs
│   ├── data/
│   │   ├── StorageRepository.kt               # Interface (volumes, listDirectory, countChildren, createFolder, rename, delete, search)
│   │   └── LocalStorageRepository.kt          # Combines FileSystemDataSource + SafDocumentDataSource + PathValidator + dispatchers
│   └── ui/
│       └── PermissionDialog.kt                # Reusable Material 3 version-aware rationale & Settings dialogs
│
├── feature/
│   ├── dashboard/                             # Updated: click handlers, live volume stats, permission gate hook
│   └── browser/                               # New vertical feature slice matching docs/ARCHITECTURE.md
│       ├── BrowserNavigation.kt               # Route constant/args & NavGraphBuilder extension
│       ├── BrowserRoute.kt                    # Stateful entry (ViewModel, collectAsStateWithLifecycle, BackHandler, dialogs)
│       ├── BrowserScreen.kt                   # Stateless Compose UI + Light/Dark/AMOLED previews
│       ├── BrowserViewModel.kt                # UDF state holder, navigation stack, sort/filter/search, selection, mutations
│       ├── BrowserUiState.kt                  # Immutable state, BreadcrumbItem, BrowserDialog sealed interface
│       └── components/
│           ├── BrowserTopBar.kt               # Back, title, search mode input, action icon, multi-select toggle
│           ├── BrowserToolbar.kt              # Display mode dropdown, sort dropdown, new folder, list/grid toggle
│           ├── BrowserBreadcrumbBar.kt        # Scrollable path chips + root info icon
│           ├── BrowserEntryRow.kt             # List row (folder + count + chevron; file + date + size; checkbox)
│           ├── BrowserEntryGridTile.kt        # Grid tile layout when ViewMode.GRID is active
│           ├── BrowserIcons.kt                # drawWithCache icons (yellow folder, smart DCIM/Pictures badges, file type glyphs, toolbar icons)
│           ├── BrowserFastScrollbar.kt        # Draggable floating ↕ fast-scroll thumb
│           ├── BrowserDialogs.kt              # Create folder, rename, delete confirmation, storage info, item details
│           └── BrowserEmptyStates.kt          # Empty folder, no search matches, restricted Android/data, permission required, error retry
```

### Dependency Flow Check
```mermaid
flowchart TD
    App[":app (FileManagerApp, MainActivity, navigation/)"] --> Dashboard["feature/dashboard"]
    App --> Browser["feature/browser"]
    Dashboard --> CoreUI["core/designsystem & core/ui"]
    Dashboard --> CoreData["core/data & core/model"]
    Browser --> CoreUI
    Browser --> CoreData
    CoreData --> CoreInfra["core/storage, core/datastore, core/security"]
    CoreInfra --> CoreBase["core/model & core/common"]
    CoreUI --> CoreBase
```
Zero feature-to-feature imports (`feature/dashboard` never imports `feature/browser` or vice versa).

---

## 5. Dependencies Proposal (Verified Compatible with `compileSdk = 37`, AGP `9.5.3`, Kotlin `2.2.10`)

| Dependency | Version | `minCompileSdk` | Why Needed |
|---|---|---:|---|
| `androidx.lifecycle:lifecycle-viewmodel-compose` | `2.11.1` | 37.0 | Proper `ViewModel` scoping for `BrowserViewModel` (matches existing `lifecycleRuntimeKtx = "2.11.1"`). |
| `androidx.navigation:navigation-compose` | `2.10.2` | 37.0 | Clean Dashboard ↔ Browser back stack, saved state, predictive back compatibility (string route args; no serialization plugin needed). |
| `androidx.documentfile:documentfile` | `1.1.0` | 34 | SAF `DocumentFile` support for API 28–29 removable SD card writes and optional SAF fallback. |

*No `material-icons-extended` (keeps R8 release APK tiny and fast via `drawWithCache` vector glyphs).*

---

## 6. Phased Implementation Plan

### Phase 1 — Core Models, Security, Formatters & Dependencies
- Add approved dependencies to `gradle/libs.versions.toml` and `app/build.gradle.kts`.
- Create `core/common/` (`AppDispatchers`, `ByteSizeFormatter`, `DateFormatter`).
- Create `core/model/` (`StorageVolumeInfo`, `FileEntry`, `BrowserPreferences`, `StorageAccessState`).
- Create `core/security/PathValidator.kt` (canonical containment + safe filename validation including FAT32/exFAT edge cases).
- **Tests:** JVM unit tests for `ByteSizeFormatterTest`, `DateFormatterTest`, and `PathValidatorTest` (traversal `../`, null bytes, invalid chars, leading/trailing dots, symlink escape cases).
- **Gate:** `./gradlew assembleDebug testDebugUnitTest --no-daemon` passes.

### Phase 2 — Manifest, Permission Engine, Volume Discovery & Live Dashboard Hook
- Update `AndroidManifest.xml` (`READ/WRITE_EXTERNAL_STORAGE` `maxSdkVersion="29"`, `requestLegacyExternalStorage="true"`, `MANAGE_EXTERNAL_STORAGE` with `tools:ignore="ScopedStorage"`).
- Create `core/storage/StoragePermissionManager.kt` (API 28–37 checks + OEM-safe Settings intent fallback chain).
- Create `core/storage/StorageVolumeProvider.kt` (`StorageManager` + `StatFs` async loader + API 28–29 SD root fallback + mount/unmount `BroadcastReceiver`).
- Create `core/ui/PermissionDialog.kt` (Material 3 dialogs for API 28–29 Allow rationale, Permanently Denied Settings redirect, and API 30+ "Allow management of all files" with offline privacy copy + optional SAF fallback).
- Wire `core/datastore/BrowserPreferencesDataSource.kt` (sort, direction, viewMode, displayMode, foldersFirst, persisted SAF URIs).
- Wire `DashboardScreen` / `StorageServicesCard` click callbacks + live volume stats (keeping cold launch non-blocking by loading volumes asynchronously after first frame) + `ON_RESUME` auto-launch of pending volume once granted.
- **Tests:** Unit tests for `StoragePermissionManagerTest` (API-level branching & state transitions) and `BrowserPreferencesDataSourceTest`; merged manifest permission audit.
- **Gate:** Verified on Nokia 4.2 (Android 11) — tapping **Phone storage** or **SD Card** shows the "Allow management of all files" dialog, opens System Settings cleanly, and returns seamlessly on grant.

### Phase 3 — Storage Backend Repository (`File` / NIO + SAF)
- Create `core/storage/FileSystemDataSource.kt`:
  - Non-blocking directory listing on `Dispatchers.IO`.
  - Sorting (`NAME` natural/case-insensitive numeric-aware, `DATE`, `SIZE`, `TYPE`) + direction + `foldersFirst`.
  - Display mode filtering (show/hide `.dotfiles`), inline search query filtering.
  - Lazy, cancellable, cached direct child counting for folders (bounded concurrency so folders with hundreds of subdirectories open instantaneously).
  - Detect protected `Android/data` and `Android/obb` directories on API 30+ and return typed `DirectoryResult.Restricted`.
  - File mutations (`createFolder`, `rename`, `delete` recursive with `PathValidator` guard).
- Create `core/storage/SafDocumentDataSource.kt` (persisted tree URI listing/create/rename/delete for API 28–29 SD card writes & optional SAF fallback).
- Create `core/data/StorageRepository.kt` & `LocalStorageRepository.kt`.
- Wire repositories in `FileManagerApp.kt`.
- **Tests:** Extensive JVM unit tests using `TemporaryFolder` fixtures (`LocalStorageRepositoryTest`: sorting including natural numeric order, dotfiles toggle, child count accuracy, search filter, create/rename/delete validation, path traversal rejection, empty/nonexistent/unreadable handling) + device instrumented test for real storage volume read.
- **Gate:** All unit & instrumented backend tests pass; zero main-thread disk I/O verified.

### Phase 4 — Browser Feature Slice (UI Matching `image_reference/folder.jpg`)
- Create `navigation/FileManagerNavHost.kt` and wire into `MainActivity.kt` (replacing direct `DashboardScreen()` mount).
- Build `feature/browser/`:
  - `BrowserNavigation.kt`, `BrowserUiState.kt`, `BrowserViewModel.kt` (SavedStateHandle for volume root & path restoration across config changes/process death; coroutine cancellation on rapid folder taps!).
  - `BrowserIcons.kt` (`drawWithCache` vector glyphs: yellow folder, smart `DCIM`/`Pictures` badges, file-type badges including `?` binary icon, back/search/sort/new-folder/grid/list/checkbox/info icons).
  - `BrowserTopBar.kt`, `BrowserToolbar.kt`, `BrowserBreadcrumbBar.kt`.
  - `BrowserEntryRow.kt` (List view matching `folder.jpg`) + `BrowserEntryGridTile.kt` (Grid view).
  - `BrowserFastScrollbar.kt` (draggable `↕` thumb).
  - `BrowserEmptyStates.kt` (loading, empty, no search match, restricted OS dir, permission revoked, unmounted/error retry).
  - `BrowserRoute.kt` & `BrowserScreen.kt` (with Light / Dark / AMOLED `@Preview`s and `BackHandler` stepping up directories before popping to Dashboard).
- **Tests:** Compose UI tests (`BrowserScreenTest`: renders rows/counts/breadcrumbs, sort & display mode dropdowns, view mode toggle, search filter, empty & restricted states, Dark/AMOLED rendering).
- **Gate:** Build + lint + unit + device UI tests pass; visual side-by-side comparison against `image_reference/folder.jpg` on Nokia 4.2 for both **Phone storage** and **SD Card**.

### Phase 5 — Interactive Folder & File Actions
- `BrowserDialogs.kt`:
  - **Create folder** dialog (inline validation errors, refreshes list on success).
  - **Storage details (`ⓘ`)** modal sheet (total/used/available, mount path, volume kind, permission status).
  - **Item details** modal sheet (name, full path, size, type/MIME, last modified, permissions flags, child count).
  - **Rename** dialog (validates name, handles conflict).
  - **Delete** confirmation dialog (supports single & multi-select batch delete with safe count summary and snackbar feedback).
- Multi-select contextual top bar (`X selected`, Select All / Clear, Rename when 1 selected, Details, Delete).
- Safe file-open helper (`FileProvider` configured non-exported with `grantUriPermissions="true"` and safe fallback toast/snackbar if no viewer app is installed). *(Note: only if you want tapping a file to open it in external apps now — otherwise show Item details sheet!)*
- **Tests:** Unit tests for ViewModel mutation states & conflict handling + device tests on a scratch folder on Phone storage & SD Card (cleaned up afterward!).

### Phase 6 — Performance Verification, Accessibility & Security Audit
- Build both debug and R8-minified release APKs (`assembleDebug`, `assembleRelease`).
- Benchmark cold-launch time on Nokia 4.2 (confirm no startup regression vs `CHG-005` baseline: `773–786 ms` fresh release / `547 ms` AOT).
- Test scrolling smoothness (`dumpsys gfxinfo`) on a folder with many items.
- Accessibility audit: `48dp` minimum touch targets, `contentDescription` on all icon buttons, TalkBack reading order, RTL mirroring.
- Security audit: inspect merged manifest (zero network permissions, non-exported `FileProvider` if added), confirm no private filenames logged, confirm `PathValidator` guards every mutating entry point.
- Lint audit (`lintDebug` = 0 errors, 0 warnings outside informational version hints).

### Phase 7 — Real-Device End-to-End Verification, Documentation & Commit
- Verify on Nokia 4.2 (Android 11):
  1. Dashboard tap → "Allow management of all files" dialog → *Not now* stays safely on Dashboard.
  2. Tap again → *Allow access* → System Settings opens → toggle ON → auto-returns directly into **Phone storage**.
  3. Navigate subfolders (`DCIM`, `Download`, `Android/data` restricted banner, breadcrumbs, Back gesture).
  4. Open **SD Card** (`5442-17FA`) → verify real folders/files/stats and safe unmount handling message.
  5. Test Search, Sort (`Name`/`Date`/`Size`/`Type` + asc/desc), Mode toggle (hidden `.dotfiles`), List ↔ Grid toggle (verify persistence after force-stop/relaunch), Fast-scroll thumb, Create Folder → Rename → Delete on a temporary test folder, and Light/Dark/AMOLED screenshots.
  6. Revoke permission in Settings → resume app → confirm graceful re-prompt.
- Update `CHANGELOG.md`, `IMPLEMENTATION_PLAN.md`, `docs/ARCHITECTURE.md`, `docs/TECHNICAL_DECISIONS.md` (`ADR-007`: storage permission strategy & `ADR-008`: navigation/ViewModel), `docs/SECURITY.md`, `docs/TESTING.md`, `README.md`.
- Note: Android 9 (API 28) and Android 10 (API 29) runtime dialog flows cannot be physically executed on the Android 11 Nokia 4.2 unless an API 28/29 emulator is available; they will be covered by unit tests and explicitly marked accordingly in `docs/TESTING.md`.
- Wait for user review/approval before creating any Git commit.

---

## 7. Open Questions to Confirm Before Phase 1

1. **Top-right middle icon** (between Search `🔍` and Multi-select `[✓]` in `folder.jpg`): it looks like a vendor "Clean" brush/tray icon. Should it open a **Quick Utility sheet** (Storage info, Refresh, Toggle hidden files, Remove empty folders — safe/offline), or just **Refresh / Storage info**, or be omitted until the dedicated cleaner feature is built?
2. **`System mode ↕` dropdown semantics:** In `folder.jpg`, dotfiles (`.vivocrash`, `.yuetu_unlock`) are visible under `System mode`. Should we support:
   - **System mode** = show all files including hidden `.dotfiles`
   - **Standard mode** = hide `.dotfiles` (default or optional — which default do you prefer?)
3. **File tap action:** When tapping a regular file (e.g. `binary64.bin` or a photo), should it open an **Item details sheet** first (strictly offline, zero extra manifest providers), or also wire `FileProvider` **Open with…** external apps?
4. **Live Dashboard stats:** Should Phase 2 also replace the static Dashboard percentages (`Phone storage 40%`, `SD Card 50%`) with real `StatFs` values (and hide/show unmounted state if a phone has no SD card)?
5. **Dependencies approval:** Approve adding `lifecycle-viewmodel-compose:2.11.1`, `navigation-compose:2.10.2`, and `documentfile:1.1.0`?
