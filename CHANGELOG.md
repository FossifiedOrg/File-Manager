# Changelog

All notable changes to FOSSIFIED File Manager are recorded here in chronological order.

## [0.1.0] - 2026-12-30

### CHG-015 — Performance & Memory Optimizations Across Browser, Sorter, and Thumbnails

- **Component:** `core/model`, `core/storage`, `FileManagerApp.kt`, `feature/browser`
- **Status:** Implemented and verified
- **Description:**
  - **Zero-allocation natural sort** (`FileEntrySorter.compareNaturalIgnoreCase`): compares numeric runs and leading zeros strictly by index with zero substring/string allocations during `TimSort` on large directories.
  - **Batched child-count updates** (`BrowserViewModel.loadChildCountsAsync`): accumulates completed subfolder counts in a `ConcurrentHashMap` and flushes into `StateFlow` at ~80 ms intervals (plus a final flush on completion), eliminating O(N²) full-list diffs on directories with many subfolders.
  - **Parallel initial preferences load** (`BrowserViewModel.init`): combines `viewMode`, `displayMode`, `sortOption`, and `appSortOption` in a single `combine(...).first()` snapshot instead of 4 sequential emissions.
  - **Leaner directory & App mode scans** (`FileSystemDataSource`): avoids redundant `Pair` allocations in recursive counts, checks `isDirectory` once per entry, pre-sizes result `ArrayList`, caches App-mode discovery for 30 s (`invalidateCaches()` helper added), and drops `Sequence` overhead on hot loops.
  - **Leaner bitmap memory & system trim hooks** (`FileThumbnailLoader` + `FileManagerApp`): performs single-pass `Matrix` center-crop + downscale (halving peak bitmap allocation during scroll), switched APK icon scaling to `Bitmap.scale` KTX (clearing 1 lint hint), and wired `onTrimMemory`/`onLowMemory` to trim or evict the thumbnail cache under memory pressure.
  - **Reduced Compose recomposition overhead** (`BrowserUiState`, `BrowserScreen`): zero-allocation `allSelectableSelected` loop and memoized `tagsByPath` map for O(1) per-row/tile tag lookups.
- **Files modified:**
  - `FileManagerApp.kt`
  - `core/model/FileEntrySorter.kt`
  - `core/storage/FileSystemDataSource.kt`, `core/storage/FileThumbnailLoader.kt`
  - `feature/browser/BrowserUiState.kt`, `BrowserViewModel.kt`, `BrowserScreen.kt`
  - `CHANGELOG.md`, `docs/TESTING.md`
- **Dependencies affected:** None.
- **Tests performed:**
  - `./gradlew assembleDebug assembleRelease testDebugUnitTest lintDebug --no-daemon`: **PASS** (**76/76** unit tests, `lintDebug` 0 errors / 7 total notices — down from 8).
  - `./gradlew connectedDebugAndroidTest --no-daemon` (Nokia 4.2 awake): **PASS** (**16/16** device tests).
  - R8 release APK (`2.9 MB`) cold launch on Nokia 4.2: `989 ms` → `985 ms` → `921 ms`; Phone storage smoke test clean with `0` app exceptions in `logcat`.

### CHG-014 — Add Offline Image, PDF, and APK Thumbnails (List & Grid Modes)

- **Component:** `core/storage/FileThumbnailLoader.kt`, `FileManagerApp.kt`, `feature/browser` (`FileThumbnail.kt`, `BrowserEntryRow`, `BrowserEntryGridTile`, `BrowserScreen`, `BrowserRoute`), tests
- **Status:** Implemented and verified
- **Description:**
  - Added memory-bounded, 100% offline `FileThumbnailLoader` with **zero new Gradle dependencies**:
    - **Images** (`.jpg`, `.jpeg`, `.png`, `.webp`, `.gif`, `.bmp`, `.heic`, `.heif`, `.avif`): two-pass power-of-2 downsampling (`RGB_565`), EXIF orientation correction, and center-crop scaling.
    - **PDFs** (`.pdf`): mutex-guarded first-page rendering onto white background using built-in `PdfRenderer`, framed with a subtle hairline border so white pages pop cleanly in Light mode.
    - **APKs** (`.apk`): uninstalled app icon extraction via `PackageManager.getPackageArchiveInfo` (`sourceDir`/`publicSourceDir` set properly; API 33+ `PackageInfoFlags` compatible).
    - Bounded `LruCache` (`1/8` heap, clamped `4–24 MB`) keyed by `path|lastModifiedMillis|targetPx` and `Semaphore(4)` IO concurrency; corrupt or unreadable files fall back cleanly to `FileRowIcon`.
  - Added `FileEntryIcon` composable (`feature/browser/components/FileThumbnail.kt`) and wired into both List (`42.dp`, `6.dp` radius) and Grid (`70.dp`, `8.dp` radius) views; enabled 2-line wrapping on long file names.
- **Files created:**
  - `app/src/main/kotlin/org/fossified/filemanager/core/storage/FileThumbnailLoader.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/feature/browser/components/FileThumbnail.kt`
  - `app/src/test/kotlin/org/fossified/filemanager/core/storage/FileThumbnailLoaderTest.kt`
  - `app/src/androidTest/kotlin/org/fossified/filemanager/core/storage/FileThumbnailLoaderAndroidTest.kt`
- **Files modified:**
  - `FileManagerApp.kt`, `feature/browser/BrowserRoute.kt`, `BrowserScreen.kt`
  - `feature/browser/components/BrowserEntryRow.kt`, `BrowserEntryGridTile.kt`
  - `CHANGELOG.md`, `docs/ARCHITECTURE.md`, `docs/TESTING.md`
- **Dependencies affected:** None.
- **Tests performed:**
  - `./gradlew assembleDebug testDebugUnitTest assembleRelease lintDebug --no-daemon`: **PASS** (**76/76** unit tests).
  - `./gradlew connectedDebugAndroidTest --no-daemon`: **PASS** (**16/16** device tests on Nokia 4.2, including real PNG, PDF, and corrupt-APK decoding in `FileThumbnailLoaderAndroidTest`).
  - `lintDebug`: **0 errors** (5 baseline notices + 3 intentional no-new-dep/minor hints in `FileThumbnailLoader.kt`: 2 `ExifInterface` platform hints + 1 `Bitmap.scale` KTX hint).
  - Real-device verification on Nokia 4.2 (`Download` folder, R8 release APK, `845 ms` cold launch): visually verified **JPG** photo (upright EXIF), **PDF** first-page previews (3 real PDFs), and **APK** extracted app icon (`app-release_041229.apk`, 41.7 MB) in both **Grid** and **List** modes with `0` app exceptions in `logcat`.

### CHG-013 — Redesign Rename Dialog to Match Reference

- **Component:** `feature/browser/components/BrowserOperationDialogs.kt`, `BrowserScreenTest`
- **Status:** Implemented and verified
- **Description:**
  - Replaced the Material `AlertDialog` / `OutlinedTextField` in `RenameEntryDialog` with a centered rounded `32.dp` modal card matching the uploaded reference:
    - Centered **`Rename`** title.
    - Minimal underline `BasicTextField` with warm yellow cursor/selection highlight (`#EAB800`), trailing circular grey `×` clear button, `ImeAction.Done` keyboard submit, stem-only pre-selection, and inline validation errors.
    - Stacked wide yellow pill **`OK`** button (bold white text) and centered **`Cancel`** button underneath.
- **Files modified:**
  - `app/src/main/kotlin/org/fossified/filemanager/feature/browser/components/BrowserOperationDialogs.kt`
  - `app/src/androidTest/kotlin/org/fossified/filemanager/feature/browser/BrowserScreenTest.kt`
  - `CHANGELOG.md`, `docs/TESTING.md`
- **Dependencies affected:** None.
- **Tests performed:**
  - `./gradlew assembleDebug assembleRelease testDebugUnitTest lintDebug connectedDebugAndroidTest --no-daemon`: **PASS** (**73/73** unit tests, **15/15** device tests on Nokia 4.2, `lintDebug` 0 errors / 0 new warnings).
  - Real-device verification on Nokia 4.2 (R8 release APK): visually matched reference screenshot with keyboard open, verified circular `×` clear button, `OK` submission, disk rename (`_rename_ui_test` → `_rename_ui_done`), and zero app exceptions in `logcat`.

### CHG-012 — Match Empty Folder State, Chrome & Refresh Button to Reference

- **Component:** `feature/browser` (`BrowserEmptyStates`, `BrowserTopBar`, `BrowserToolbar`, `BrowserBreadcrumbBar`, `BrowserScreen`), `BrowserScreenTest`
- **Status:** Implemented and verified
- **Description:**
  - Replaced the empty-folder illustration with `EmptyDocumentGlyph` (outlined rounded document with a darker folded top-right corner triangle, theme-aware for Light, Dark, and AMOLED modes).
  - Updated `BrowserEmptyFolderState` to display **`No content`** and a rounded full-pill **`Refresh`** button (yellow `#EAB800` text, subtle hairline border) wired to `viewModel::refresh`.
  - Simplified empty-folder chrome (when truly empty in `System mode`): hides `Clean`, `Select items`, mode/sort dropdowns, and list/grid toggle while keeping `Search` and `New folder` visible. In `Featured mode`, keeps the mode dropdown accessible so users can reveal hidden dotfiles.
  - Highlighted parent breadcrumbs in yellow with a filled right-pointing triangle separator (`▸`) when viewing an empty folder.
- **Files modified:**
  - `feature/browser/components/BrowserEmptyStates.kt`, `BrowserTopBar.kt`, `BrowserToolbar.kt`, `BrowserBreadcrumbBar.kt`
  - `feature/browser/BrowserScreen.kt`
  - `app/src/androidTest/kotlin/org/fossified/filemanager/feature/browser/BrowserScreenTest.kt`
  - `CHANGELOG.md`, `docs/TESTING.md`
- **Dependencies affected:** None.
- **Tests performed:**
  - `./gradlew assembleDebug assembleRelease testDebugUnitTest lintDebug connectedDebugAndroidTest --no-daemon`: **PASS** (**73/73** unit tests, **14/14** device tests on Nokia 4.2, `lintDebug` 0 errors / 0 new warnings).
  - Real-device verification on Nokia 4.2 (`Alarms` folder): visually verified empty state screenshot (`Search` + `New folder` only, yellow parent crumb + `▸`, `EmptyDocumentGlyph`, `No content`, `Refresh` pill) and live `Refresh` detection when a file was added and later removed.

### CHG-011 — Add Multi-Select Mode, System Warning Pill, Bottom Action Bar & Overflow Menu

- **Component:** `core/common`, `core/model`, `core/security`, `core/datastore`, `core/data`, `core/storage`, `feature/browser`, `navigation`, `MainActivity`, `AndroidManifest.xml`, tests
- **Status:** Implemented and verified
- **Description:**
  - Implemented full **multi-select mode** inside `feature/browser/` (list and grid views):
    - Top-right `[✓]` button and item long-press entry; `BrowserSelectionTopBar` (`Select all` checkbox, centered `N selected`, close `✕`); dimmed/disabled toolbar during selection; Back-button precedence (dialog → selection mode → parent folder → Dashboard).
    - Top-right corner checkbox on grid tiles (`BrowserEntryGridTile`) and trailing checkbox on list rows (`BrowserEntryRow`).
  - Added **system-directory protection** in `PathValidator` (`isSystemProtectedPath`, `isSameOrDescendant`, `resolveChildSafe`) keeping `Android`, `Android/data`, `Android/obb`, `LOST.DIR`, and `System Volume Information` unchecked on Select All and blocking direct mutations with the floating rounded warning pill **`"Folders under the system directory do not support this operation"`** (`BrowserWarningPill`).
  - Built the **5-item bottom action bar** (`Share`, `Copy`, `Move`, `Delete`, `More`) and rounded `20.dp` **`More` overflow menu** (`Compress`, `Rename`, `Tags`, `Home screen shortcuts`, `Details`) with zero new Gradle dependencies:
    - **`Share`:** Non-exported `FileProvider` (`res/xml/file_paths.xml`, `FileShareHelper`) launching `ACTION_SEND` / `ACTION_SEND_MULTIPLE` with safe `content://` URIs (batch cap 500; blocks raw folders with compress prompt).
    - **`Copy` & `Move`:** App-scoped `ClipboardStore` enabling browsing across **Phone storage ↔ SD Card** with persistent `BrowserClipboardPasteBar`; `StatFs` space check, self/descendant rejection, conflict dialog (`Skip` / `Replace` / `Keep both` + `Apply to all`), cross-volume copy → verify → delete, and partial-file cleanup on cancel.
    - **`Delete`:** Confirmation dialog, safe iterative symlink-aware recursive deletion inside `volumeRootPath`, progress dialog with cancel.
    - **`Compress`:** Streaming `ZipOutputStream` (`FileOperationEngine.compressToZip`) with sanitized relative entry paths and partial `.zip` cleanup on cancel.
    - **`Rename`:** Single-selection dialog with stem-only pre-selection, live `FileNameValidator` checks, and FAT32/exFAT case-only rename support.
    - **`Tags`:** Offline DataStore-backed preset (`Important`, `Work`, `Personal`, `Favorites`) and custom tags (`TagPreferencesDataSource`, `OfflineTagRepository`) with Base64-encoded keys, subtle colored dot indicators on rows/tiles, and automatic path sync on rename/move/delete.
    - **`Home screen shortcuts`:** `ShortcutManagerCompat.requestPinShortcut` with rendered yellow folder / file-category icon bitmap (`ShortcutHelper`) and validated cold/warm `ACTION_OPEN_SHORTCUT` handling in `MainActivity` → `FileManagerNavHost`.
    - **`Details`:** Async cancellable metadata dialog showing single-item MIME, location, exact byte size, recursive folder counts, timestamp, attributes, and tags (or multi-selection summary).
- **Files created:**
  - `app/src/main/res/xml/file_paths.xml`
  - `core/common/FileNameValidator.kt`, `core/model/FileOperationModels.kt`, `core/model/TagModels.kt`
  - `core/datastore/TagPreferencesDataSource.kt`, `core/data/TagRepository.kt`, `core/data/OfflineTagRepository.kt`, `core/data/ClipboardStore.kt`
  - `core/storage/FileOperationEngine.kt`, `core/storage/FileShareHelper.kt`, `core/storage/ShortcutHelper.kt`
  - `feature/browser/components/SelectionIcons.kt`, `BrowserSelectionTopBar.kt`, `BrowserSelectionBottomBar.kt`, `BrowserClipboardPasteBar.kt`, `BrowserWarningPill.kt`, `BrowserOperationDialogs.kt`
  - Tests: `FileNameValidatorTest.kt`, `FileOperationEngineTest.kt`, `OfflineTagRepositoryTest.kt`
- **Files modified:**
  - `AndroidManifest.xml`, `FileManagerApp.kt`, `MainActivity.kt`, `navigation/FileManagerNavHost.kt`
  - `core/security/PathValidator.kt`
  - `feature/browser/BrowserUiState.kt`, `BrowserViewModel.kt`, `BrowserScreen.kt`, `BrowserRoute.kt`, `BrowserNavigation.kt`
  - `feature/browser/components/BrowserTopBar.kt`, `BrowserToolbar.kt`, `BrowserEntryRow.kt`, `BrowserEntryGridTile.kt`
  - `PathValidatorTest.kt`, `BrowserViewModelTest.kt`, `BrowserScreenTest.kt`
  - `CHANGELOG.md`, `docs/ARCHITECTURE.md`, `docs/SECURITY.md`, `docs/TESTING.md`
- **Dependencies affected:** None (zero new dependencies, zero network permissions).
- **Tests performed:**
  - `./gradlew assembleDebug assembleRelease testDebugUnitTest lintDebug --no-daemon`: **PASS** (**73/73** unit tests).
  - `./gradlew connectedDebugAndroidTest --no-daemon`: **PASS** (**13/13** device tests on Nokia 4.2, Android 11).
  - Post-`UseKtx` cleanup (`ShortcutHelper.kt`): `./gradlew assembleRelease lintDebug --no-daemon`: **PASS** (`lintDebug` 0 errors, 0 new warnings; 5 baseline informational notices).
  - Signed R8 release APK (`2.8 MB`) verified on Nokia 4.2: cold launch `888 ms` (2nd launch; `1074 ms` immediately post-install); zero app exceptions in `logcat`.
  - Real-device E2E verification inside `_fossified_e2e_test` (removed afterward): Select All skipping `Android`, exact warning pill, `More` overflow menu, stem-selected `Rename`, ZIP `Compress`, offline `Tags` dot + `Details`, `Copy` → `SubDir` → `Paste here`, `Delete`, `Share` (`ChooserActivity`), and `Home screen shortcuts` (`AddItemActivity`).

### CHG-010 — Add Featured Mode & App Mode with Dropdown and Badges

- **Component:** `core/model`, `core/datastore`, `core/data`, `core/storage`, `feature/browser`, tests
- **Status:** Implemented and verified
- **Description:**
  - Added **Featured mode** and **App mode** alongside **System mode** via a rounded `20.dp` toolbar dropdown (`ToolbarDropdown`, reusing the exact sorting menu design with dimmed open trigger, dividers, and yellow active checkmark).
  - **Featured mode:** At volume root, shows curated user folders (`DCIM`, `Documents`, `Download`, `Movies`, `Music`, `Pictures`) plus non-hidden root files (e.g., `workspace.zip`); inside subfolders, hides `.dotfiles`.
  - **App mode:** Discovers non-empty well-known app/media folders (`DCIM` → `Albums`, `Screenshots`, `Screen Recordings`, `Screencasts`, `WhatsApp`, `WhatsApp Business`, `Telegram`, `Instagram`, `Phone Services`, `Downloads`, `Music`, `Videos`, `Documents`, `Pictures`, `Archives`, plus any non-empty `Android/media/<pkg>`) strictly offline with bounded recursive item counts (`maxDepth = 3`, `maxCount = 10,000`, skipping OS-restricted `Android/data` and `Android/obb`).
    - Clean App mode hub chrome matching the reference screenshot: hides Multi-select checkbox, New folder icon, and breadcrumb bar; shows **`By item count`** / **`By name`** sort dropdown; displays centered app badges (`FolderBadgeIcon`), up to 2-line centered labels, and item counts only.
    - Tapping an app folder opens its real contents; pressing Back returns straight back to the App mode hub via `appFolderRootPath`.
    - Clears stale items immediately on display-mode switches so previous mode entries never flash during scans.
  - Upgraded the `FileCategory.ARCHIVE` icon to a yellow folded ZIP document silhouette with zipper teeth (matching `Camera.zip` in the Featured mode reference).
  - Persisted `BrowserDisplayMode` and `BrowserAppSortOption` offline in Jetpack DataStore.
- **Files created:**
  - `app/src/main/kotlin/org/fossified/filemanager/core/model/BrowserDisplayMode.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/feature/browser/components/FolderBadgeIcon.kt`
  - `app/src/test/kotlin/org/fossified/filemanager/core/model/BrowserDisplayModeTest.kt`
- **Files modified:**
  - `core/model/FileEntry.kt` (`AppFolderBadge`), `core/model/FileEntrySorter.kt` (`sortAppFolders`)
  - `core/datastore/BrowserPreferencesDataSource.kt`, `core/data/BrowserPreferencesRepository.kt`, `core/data/OfflineBrowserPreferencesRepository.kt`
  - `core/storage/FileSystemDataSource.kt`, `core/data/StorageRepository.kt`, `core/data/LocalStorageRepository.kt`
  - `feature/browser/BrowserUiState.kt`, `BrowserViewModel.kt`, `BrowserScreen.kt`, `BrowserRoute.kt`
  - `feature/browser/components/BrowserToolbar.kt`, `BrowserTopBar.kt`, `BrowserEntryRow.kt`, `BrowserEntryGridTile.kt`, `BrowserEmptyStates.kt`, `BrowserIcons.kt`
  - `FileSystemDataSourceTest.kt`, `OfflineBrowserPreferencesRepositoryTest.kt`, `BrowserViewModelTest.kt`, `BrowserScreenTest.kt`
  - `CHANGELOG.md`, `docs/ARCHITECTURE.md`, `docs/TESTING.md`
- **Dependencies affected:** None.
- **Tests performed:**
  - `./gradlew assembleDebug assembleRelease testDebugUnitTest lintDebug connectedDebugAndroidTest --no-daemon`: **PASS** (`BUILD SUCCESSFUL`; **55/55** unit tests, **12/12** device tests, `lintDebug` 0 errors / 0 warnings).
  - After clearing stale entries on display-mode switch in `BrowserViewModel.kt`: `./gradlew assembleRelease testDebugUnitTest lintDebug --no-daemon`: **PASS**. *(Note: `connectedDebugAndroidTest` was not re-run after that 1-state-update polish.)*
  - Real-device verification on Nokia 4.2: verified mode dropdown, **Featured mode** (`DCIM`, `Documents`, `Download`, `Movies`, `Music`, `Pictures`, `workspace.zip` with folded yellow ZIP badge), **App mode** on both **SD Card** (`Short Videos` 2336, `Archives` 1434, `Video Songs` 17, `Downloads` 4, `Albums` 3, `Screencasts` 3) and **Phone storage** (`Downloads` 5, `Albums` 1), and DataStore persistence across force-stop/relaunch (`631 ms` cold launch, zero app exceptions).

### CHG-009 — Move Implementation Plans to Ignored `plans/` Folder

- **Component:** Repository layout, `.gitignore`, `README.md`, `docs/ARCHITECTURE.md`
- **Status:** Completed
- **Description:**
  - Moved `IMPLEMENTATION_PLAN.md` and `STORAGE_BROWSER_IMPLEMENTATION_PLAN.md` into `plans/` (preserved on disk).
  - Added `/plans/` to `.gitignore` and untracked both plan files from Git.
  - Updated references in `README.md` and `docs/ARCHITECTURE.md`.
- **Files moved (local, untracked):** `plans/IMPLEMENTATION_PLAN.md`, `plans/STORAGE_BROWSER_IMPLEMENTATION_PLAN.md`
- **Files modified:** `.gitignore`, `README.md`, `docs/ARCHITECTURE.md`, `CHANGELOG.md`
- **Dependencies affected:** None.

### CHG-008 — Interactive Sorting Dropdown with Real Sorting & Persistence

- **Component:** `core/model`, `core/datastore`, `core/data`, `core/storage`, `feature/browser`, tests
- **Status:** Implemented and verified
- **Description:**
  - Built the working **Sorting dropdown** matching the uploaded reference screenshot:
    - Displays the active option label + `↕` chevron in `BrowserToolbar` (dimmed while expanded).
    - Rounded `20.dp` `DropdownMenu` with subtle `outlineVariant` dividers, warm yellow active label + `CheckGlyph`, and all 6 exact options in order: `By name`, `By type`, `Smallest first`, `Largest first`, `Oldest first`, `Newest first`.
  - Extracted pure-Kotlin `FileEntrySorter` (reused by both `FileSystemDataSource` and `BrowserViewModel`) keeping folders grouped before files:
    - `BY_NAME`: natural case-insensitive numeric order.
    - `BY_TYPE`: folders by name; files by lowercase extension (extensionless/dotfiles last) then natural name.
    - `SMALLEST_FIRST` / `LARGEST_FIRST`: folders by name (stable while async counts load); files by byte size ascending/descending then natural name.
    - `OLDEST_FIRST` / `NEWEST_FIRST`: folders and files by `lastModifiedMillis` ascending/descending then natural name.
  - Re-sorts in-memory immediately in `BrowserViewModel` (zero redundant disk I/O or flicker), scrolls back to top when sort order changes (`BrowserScreen`), and persists `BrowserSortOption` offline via Jetpack DataStore (`BrowserPreferencesDataSource` / `BrowserPreferencesRepository`).
- **Files created:**
  - `app/src/main/kotlin/org/fossified/filemanager/core/model/BrowserSortOption.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/core/model/FileEntrySorter.kt`
  - `app/src/test/kotlin/org/fossified/filemanager/core/model/BrowserSortOptionTest.kt`
  - `app/src/test/kotlin/org/fossified/filemanager/core/model/FileEntrySorterTest.kt`
- **Files modified:**
  - `core/datastore/BrowserPreferencesDataSource.kt`, `core/data/BrowserPreferencesRepository.kt`, `core/data/OfflineBrowserPreferencesRepository.kt`, `core/storage/FileSystemDataSource.kt`
  - `feature/browser/BrowserUiState.kt`, `BrowserViewModel.kt`, `BrowserScreen.kt`, `BrowserRoute.kt`
  - `feature/browser/components/BrowserIcons.kt` (`CheckGlyph`), `BrowserToolbar.kt`
  - `OfflineBrowserPreferencesRepositoryTest.kt`, `BrowserViewModelTest.kt`, `BrowserPreferencesDataSourceTest.kt`, `BrowserScreenTest.kt`
  - `CHANGELOG.md`, `docs/ARCHITECTURE.md`, `docs/TESTING.md`
- **Dependencies affected:** None.
- **Tests performed:**
  - `./gradlew assembleDebug assembleRelease testDebugUnitTest lintDebug connectedDebugAndroidTest --no-daemon`: **PASS** (`BUILD SUCCESSFUL`).
  - Unit tests: **47/47 PASS**.
  - Connected tests on Nokia 4.2 (Android 11): **11/11 PASS**.
  - `lintDebug`: **0 errors, 0 warnings** (5 baseline informational notices).
  - Real-device verification on Nokia 4.2: verified rounded dropdown appearance & dimmed trigger, active yellow checkmark, live re-sorting (`Newest first` placed `Download` above `DCIM`), and DataStore persistence across force-stop/relaunch (zero app exceptions).

### CHG-007 — Interactive Grid View Mode with Offline Persistence

- **Component:** `core/model`, `core/datastore`, `core/data`, `core/common`, `navigation/`, `feature/browser`, tests
- **Status:** Implemented and verified
- **Description:**
  - Wired the browser toolbar **Grid / List view toggle** button and added the **3-column Grid view mode** matching the uploaded reference layout:
    - Displays the 4-square grid icon in `LIST` mode (`"Switch to grid view"`) and a bulleted list icon (`ListViewGlyph`) in `GRID` mode (`"Switch to list view"`).
    - Added `BrowserEntryGridTile` with larger `70.dp` rounded yellow folders (centered gallery badge on `DCIM`/`Pictures`), centered file category/unknown badges, single-line ellipsized name, short `MM/dd/yyyy` date (`DateFormatter.formatShortDate`), and async direct child count or formatted size (with reserved line height so rows stay aligned).
    - Refactored `BrowserFastScrollbar` around a shared `FastScrollbarTrack` adding `BrowserGridFastScrollbar` for `LazyGridState` (auto-hiding at rest).
  - Persisted `BrowserViewMode` (`LIST` / `GRID`) offline in Jetpack DataStore (`BrowserPreferencesDataSource` + `BrowserPreferencesRepository` / `OfflineBrowserPreferencesRepository`), wired through `FileManagerApp` → `MainActivity` → `FileManagerNavHost` → `BrowserViewModel`.
- **Files created:**
  - `app/src/main/kotlin/org/fossified/filemanager/core/model/BrowserViewMode.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/core/datastore/BrowserPreferencesDataSource.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/core/data/BrowserPreferencesRepository.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/core/data/OfflineBrowserPreferencesRepository.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/feature/browser/components/BrowserEntryGridTile.kt`
  - `app/src/test/kotlin/org/fossified/filemanager/core/model/BrowserViewModeTest.kt`
  - `app/src/test/kotlin/org/fossified/filemanager/core/data/OfflineBrowserPreferencesRepositoryTest.kt`
  - `app/src/androidTest/kotlin/org/fossified/filemanager/core/datastore/BrowserPreferencesDataSourceTest.kt`
- **Files modified:**
  - `core/common/DateFormatter.kt`, `FileManagerApp.kt`, `MainActivity.kt`, `navigation/FileManagerNavHost.kt`
  - `feature/browser/BrowserNavigation.kt`, `BrowserRoute.kt`, `BrowserUiState.kt`, `BrowserViewModel.kt`, `BrowserScreen.kt`
  - `feature/browser/components/BrowserToolbar.kt`, `BrowserIcons.kt`, `BrowserFastScrollbar.kt`
  - `FormattersTest.kt`, `BrowserViewModelTest.kt`, `BrowserScreenTest.kt`
  - `CHANGELOG.md`, `docs/ARCHITECTURE.md`, `docs/TESTING.md`
- **Dependencies affected:** None.
- **Tests performed:**
  - `./gradlew assembleDebug assembleRelease testDebugUnitTest lintDebug connectedDebugAndroidTest --no-daemon`: **PASS** (`BUILD SUCCESSFUL`).
  - Unit tests: **35/35 PASS**.
  - Connected tests on Nokia 4.2 (Android 11): **10/10 PASS**.
  - `lintDebug`: **0 errors, 0 warnings** (5 baseline informational notices).
  - Real-device verification on Nokia 4.2: verified list→grid toggle on **Phone storage**, centered `DCIM` gallery badge, short dates and async child counts, and DataStore persistence across force-stop/relaunch on **SD Card** (`629 ms` cold launch, zero app exceptions).

### CHG-006 — Real Files & Folders Browser with Android 9–17 Permissions

- **Component:** `core/common`, `core/model`, `core/security`, `core/storage`, `core/data`, `core/designsystem/icon`, `core/ui`, `navigation/`, `feature/dashboard`, `feature/browser`, `AndroidManifest.xml`, tests
- **Status:** Implemented and verified (toolbar icons/dropdowns/file mutations intentionally deferred)
- **Description:**
  - Wired **Phone storage** and **SD Card** rows on the Dashboard to live OS volume discovery (`StorageManager` + `StatFs`, including dynamic mount/unmount observer and API 28–29 root fallback) and Android version-aware permission gating:
    - **Android 9–10 (API 28–29):** `READ_EXTERNAL_STORAGE` + `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="29"`) with `requestLegacyExternalStorage="true"`, in-app **"Allow storage access"** dialog, runtime permission launcher, and permanently-denied Settings redirect.
    - **Android 11–17 (API 30–37):** `MANAGE_EXTERNAL_STORAGE`, in-app **"Allow management of all files"** dialog with offline privacy notice, OEM-safe Settings intent fallback chain, and automatic `ON_RESUME` re-check to open the pending volume (persisted with `rememberSaveable`).
  - Implemented `feature/browser/` matching `image_reference/folder.jpg` for **files and folders only**:
    - Working `<` back button + system `BackHandler` stepping up folders before returning to Dashboard.
    - Live clickable breadcrumb bar (`Phone storage` / `SD Card` → subfolders).
    - Real off-main-thread directory listing (`Dispatchers.IO`) with `PathValidator` canonical containment, folders-first case-insensitive natural sorting, lazy bounded-concurrency (`Semaphore(4)`) cached direct child counts, `java.time` timestamps, SI byte sizes, smart `DCIM`/`Pictures` folder badges, category/unknown file badges (`?`), draggable auto-hiding fast-scroll thumb (`↕`), and graceful Empty / Restricted (`Android/data`, `Android/obb`) / Permission Denied / Not Found / Error states.
    - Other top-bar/toolbar icons (`Search`, `Clean`, `Multi-select`, `System mode`, `By name`, `New folder`, `Grid view`, root `ⓘ`) are rendered as visual placeholders (no-op) to be implemented later.
  - Moved shared `SearchGlyph` and `ChevronRightGlyph` into `core/designsystem/icon/CommonGlyphs.kt` to preserve zero feature-to-feature imports.
  - Updated Dashboard `StorageServicesCard` font sizing (`9.5.sp` single-line) so live capacity text fits cleanly on `360dp` displays without ellipsis.
- **Dependencies added:**
  - `androidx.lifecycle:lifecycle-viewmodel-compose` `2.11.1`
  - `androidx.navigation:navigation-compose` `2.10.2`
- **Tests performed:**
  - `./gradlew assembleDebug assembleRelease testDebugUnitTest lintDebug connectedDebugAndroidTest --no-daemon`: **PASS** (`BUILD SUCCESSFUL`).
  - Unit tests: **26/26 PASS** (`FormattersTest` 3, `PathValidatorTest` 3, `StoragePermissionManagerTest` 2, `FileSystemDataSourceTest` 5, `BrowserViewModelTest` 2, `ThemeModeTest` 4, `OfflineThemeRepositoryTest` 3, `ThemeDefaultsTest` 4).
  - Connected tests on Nokia 4.2 (Android 11): **7/7 PASS** (`MainActivityTest` 2, `ThemePreferencesDataSourceTest` 2, `DashboardScreenTest` 1, `BrowserScreenTest` 2).
  - `lintDebug`: **0 errors, 0 warnings** (5 baseline informational notices; `ModifierParameter` and `UseKtx` hints resolved).
  - Real-device verification on Nokia 4.2: verified live volumes (`Phone storage` 28%, `SD Card` 49%), permission rationale dialog, `ON_RESUME` auto-open after granting `MANAGE_EXTERNAL_STORAGE`, real **Phone storage** & **SD Card** listings (including async count of `2336` items in `Short Videos`), `Android/data` restricted state, and cold launch (`2.2 MB` R8 release APK, `825–879 ms` fresh install).
- **Known limitations:**
  - Android 9 (API 28) and Android 10 (API 29) runtime prompt flows are covered by JVM unit tests only (connected test device is Android 11).
  - Non-folder/file controls (`Search`, `Clean`, `Multi-select`, `System mode`, `By name`, `New folder`, `Grid view`, root `ⓘ`, file tap open-with) are deferred per instruction.

### CHG-005 — Update Storage & Services Card Design and Optimize App Launch

- **Component:** `StorageServicesCard`, `DashboardModels`, `DashboardIcons`, `Color.kt`, `MainActivity`, `AndroidManifest.xml`, `DashboardScreenTest`
- **Status:** Implemented and verified
- **Description:**
  - Updated `Storage and services` card to match `image_reference/dashboard.png`:
    - Replaced `Cross-device services` row with notched `SD Card` volume row (`Available: 32.15 GB / 64 GB`, purple `#9152F8` `50%` capsule progress bar).
    - Updated `Phone storage` row with outlined smartphone icon, single-line `Available: 20.01 GB / 50 GB`, and blue `#1F9CF0` `40%` capsule progress bar.
    - Placed a single horizontal divider between the storage volume rows and `Recently deleted` (`0`).
  - Optimized cold-launch and draw performance:
    - Converted all glyphs in `DashboardIcons.kt` to `Modifier.drawWithCache` to eliminate per-frame `Path`/`Stroke` allocations.
    - Guarded `MainActivity.applySystemBarStyle()` with `appliedDarkBars` to prevent redundant `enableEdgeToEdge()` calls on initial composition.
    - Removed unused `androidx.emoji2.text.EmojiCompatInitializer` from `AndroidManifest.xml` startup provider (verified removed in merged manifest).
    - Verified R8-minified release build (`1.8 MB` vs `31 MB` debug) and profiled cold-launch speed on Nokia 4.2 (Android 11):
      - Baseline debug (`run-from-apk`, `debuggable=true`): `3,420–3,659 ms`
      - Debug (`quicken` compiled): `1,075–1,084 ms`
      - R8 release (`speed-profile`, fresh install): **`773–786 ms`** (`4.5×` faster)
      - R8 release (`speed` AOT): **`547 ms`** (`6.4×` faster)
- **Files modified:**
  - `app/src/main/kotlin/org/fossified/filemanager/core/designsystem/theme/Color.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/feature/dashboard/DashboardModels.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/feature/dashboard/DashboardScreen.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/feature/dashboard/components/StorageServicesCard.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/feature/dashboard/components/DashboardIcons.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/MainActivity.kt`
  - `app/src/main/AndroidManifest.xml`
  - `app/src/androidTest/kotlin/org/fossified/filemanager/feature/dashboard/DashboardScreenTest.kt`
  - `CHANGELOG.md`, `docs/TESTING.md`
- **Dependencies affected:** None.
- **Tests performed:**
  - `./gradlew assembleDebug assembleRelease lintDebug --no-daemon`: **PASS** (`BUILD SUCCESSFUL`; `lintDebug` 0 errors, 0 warnings, 5 informational notices).
  - Unit tests (`testDebugUnitTest`): **11/11 PASS**.
  - Connected tests (`connectedDebugAndroidTest` on Nokia 4.2): **5/5 PASS** (`DashboardScreenTest` updated for `Phone storage` 40%, `SD Card` 50%, `Recently deleted`).
  - R8 release APK (signed into scratch directory with debug keystore for local verification) installed and verified on Nokia 4.2 with zero app exceptions and visually verified screenshot.

### CHG-004 — First Launched Dashboard Screen (UI Shell Only)

- **Component:** `feature/dashboard`, `core/designsystem/theme`, `MainActivity`, `themes.xml`, `DashboardScreenTest`
- **Status:** Implemented and verified
- **Description:**
  - Built the first launched dashboard screen modeled after `image_reference/dashboard.png` with **no functionality** (static placeholder labels/counts and no-op actions).
  - Split the UI cleanly into modular components under `feature/dashboard/`:
    - `DashboardScreen.kt` (scrollable `Scaffold` with bottom bar and theme previews)
    - `DashboardModels.kt` (static UI models & `DashboardSampleData`)
    - `components/DashboardTopBar.kt` (Search pill + Scan & Overflow icon buttons with accessibility descriptions)
    - `components/CategoryGridCard.kt` (4×2 grid: Images, Videos, Audio, Documents, APKs, Archives, Tags, Private space)
    - `components/QuickAccessCard.kt` (header + "All >" + WhatsApp, Telegram, Screenshots, Apps)
    - `components/StorageServicesCard.kt` (Phone storage, Cross-device services, Recently deleted with dividers)
    - `components/DashboardBottomBar.kt` (Recents & selected Files tab)
    - `components/DashboardIcons.kt` (lightweight Compose `Canvas` vector glyphs; zero extra icon dependencies)
  - Updated `core/designsystem/theme/` surface tokens (`LightBackground = #F5F5F7`, `LightSurface = #FFFFFF`, `DarkSurface = #1B1C20`, `AmoledSurface = #0F1014`, bottom bar tokens, and category hues) plus `themes.xml` launch background `#FFF5F5F7` for crisp card contrast across Light, Dark, and AMOLED.
  - Replaced `BlankScreen` in `MainActivity` with `DashboardScreen()`.
- **Files created:**
  - `app/src/main/kotlin/org/fossified/filemanager/feature/dashboard/DashboardScreen.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/feature/dashboard/DashboardModels.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/feature/dashboard/components/DashboardTopBar.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/feature/dashboard/components/CategoryGridCard.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/feature/dashboard/components/QuickAccessCard.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/feature/dashboard/components/StorageServicesCard.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/feature/dashboard/components/DashboardBottomBar.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/feature/dashboard/components/DashboardIcons.kt`
  - `app/src/androidTest/kotlin/org/fossified/filemanager/feature/dashboard/DashboardScreenTest.kt`
- **Files modified:**
  - `app/src/main/kotlin/org/fossified/filemanager/MainActivity.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/core/designsystem/theme/Color.kt`, `Theme.kt`
  - `app/src/main/res/values/themes.xml`
  - `app/src/test/kotlin/org/fossified/filemanager/core/designsystem/theme/ThemeDefaultsTest.kt`
  - `CHANGELOG.md`, `IMPLEMENTATION_PLAN.md`, `docs/ARCHITECTURE.md`, `docs/TESTING.md`
- **Dependencies affected:** None (zero new dependencies; vector glyphs drawn natively with Compose `Canvas`).
- **Architecture impact:** First vertical feature slice (`feature/dashboard/`) added per `docs/ARCHITECTURE.md`, depending solely on `core/designsystem/theme` and `core/model`.
- **Tests performed:**
  - `./gradlew assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest --no-daemon` — passed (`BUILD SUCCESSFUL`).
  - Unit tests: **11/11 PASS** (`ThemeModeTest` 4/4, `OfflineThemeRepositoryTest` 3/3, `ThemeDefaultsTest` 4/4).
  - Connected tests on Nokia 4.2 (Android 11): **5/5 PASS** (`MainActivityTest` 2/2, `ThemePreferencesDataSourceTest` 2/2, `DashboardScreenTest` 1/1).
  - `lintDebug`: **0 errors, 0 warnings** (5 informational notices).
  - Reinstalled & visually verified on Nokia 4.2 (`TotalTime: 3792 ms`, zero app exceptions).

### CHG-003 — Backend Theme Support (Light, Dark, AMOLED) & Canonical Package Layout

- **Component:** `FileManagerApp`, `MainActivity`, `core/model`, `core/datastore`, `core/data`, `core/designsystem/theme`, tests
- **Status:** Implemented and verified
- **Description:**
  - Added backend-only theme support for `LIGHT`, `DARK`, and `AMOLED` (true `#000000` background/surface) with **no theme picker or settings UI**.
  - Reorganized theme files into the canonical folder structure defined in `docs/ARCHITECTURE.md` (moved `ui/theme/Theme.kt` → `core/designsystem/theme/` split into `Color.kt` + `Theme.kt`; moved `ThemeDefaultsTest.kt` → `core/designsystem/theme/ThemeDefaultsTest.kt`).
  - Added pure Kotlin `ThemeMode` enum (`storageKey` persistence with safe fallback to `LIGHT`), `ThemePreferencesDataSource` (Jetpack DataStore Preferences, handles `IOException`), `ThemeRepository` / `OfflineThemeRepository`, and `FileManagerApp` DI root.
  - Updated `MainActivity` to observe `themeRepository.themeMode` via `collectAsStateWithLifecycle`, update edge-to-edge system bar style accordingly, and render `MaterialTheme.colorScheme.background` on the blank screen.
- **Files created:**
  - `app/src/main/kotlin/org/fossified/filemanager/FileManagerApp.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/core/model/ThemeMode.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/core/datastore/ThemePreferencesDataSource.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/core/data/ThemeRepository.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/core/data/OfflineThemeRepository.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/core/designsystem/theme/Color.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/core/designsystem/theme/Theme.kt`
  - `app/src/test/kotlin/org/fossified/filemanager/core/model/ThemeModeTest.kt`
  - `app/src/test/kotlin/org/fossified/filemanager/core/data/OfflineThemeRepositoryTest.kt`
  - `app/src/test/kotlin/org/fossified/filemanager/core/designsystem/theme/ThemeDefaultsTest.kt`
  - `app/src/androidTest/kotlin/org/fossified/filemanager/core/datastore/ThemePreferencesDataSourceTest.kt`
- **Files modified:**
  - `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/kotlin/org/fossified/filemanager/MainActivity.kt`
  - `docs/ARCHITECTURE.md`, `docs/TESTING.md`, `docs/TECHNICAL_DECISIONS.md`, `IMPLEMENTATION_PLAN.md`, `CHANGELOG.md`
- **Files removed (relocated):**
  - `app/src/main/kotlin/org/fossified/filemanager/ui/theme/Theme.kt`
  - `app/src/test/kotlin/org/fossified/filemanager/ThemeDefaultsTest.kt`
- **Dependencies added:**
  - `androidx.datastore:datastore-preferences` `1.3.0`
  - `androidx.lifecycle:lifecycle-runtime-compose` `2.11.1`
  - `org.jetbrains.kotlinx:kotlinx-coroutines-test` `1.10.2` (test / androidTest)
- **Architecture impact:** First Stage 1 adoption of `core/model`, `core/datastore`, `core/data`, `core/designsystem`, and `FileManagerApp` within `:app`, following `docs/ARCHITECTURE.md` dependency rules with zero feature-to-feature or upward dependencies.
- **Tests performed:**
  - `./gradlew assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest --no-daemon` — passed (`BUILD SUCCESSFUL`).
  - Unit tests: **11/11 PASS** (`ThemeModeTest` 4/4, `OfflineThemeRepositoryTest` 3/3, `ThemeDefaultsTest` 4/4).
  - Connected tests on Nokia 4.2 (Android 11): **4/4 PASS** (`MainActivityTest` 2/2, `ThemePreferencesDataSourceTest` 2/2).
  - `lintDebug`: **0 errors, 0 warnings** (5 informational notices).
  - Merged manifest permission check: **0 network permissions, 0 storage permissions**.
  - Reinstalled and cold-launched on Nokia 4.2 (`TotalTime: 2765 ms`, blank pure white screen confirmed, zero app exceptions).

### CHG-002 — Document Canonical Modern Folder Structure

- **Component:** Technical documentation (`docs/ARCHITECTURE.md`, `IMPLEMENTATION_PLAN.md`, `README.md`)
- **Status:** Completed
- **Description:**
  - Added the canonical modern Android (Kotlin + Jetpack Compose + Material 3) folder structure (`app/`, `core/*`, `feature/*`, `build-logic/`) to `docs/ARCHITECTURE.md` as the single source of truth.
  - Documented per-feature UDF slice layout, dependency direction diagram/rules, test mirroring, and Stage 1 (package boundaries inside `:app`) → Stage 2 (Gradle multi-module graduation) adoption path aligned with `ADR-005`.
  - Cross-referenced the structure from `IMPLEMENTATION_PLAN.md` (marked as a mandatory reference when building) and `README.md`.
- **Files modified:** `docs/ARCHITECTURE.md`, `IMPLEMENTATION_PLAN.md`, `README.md`, `CHANGELOG.md`
- **Dependencies affected:** None.
- **Architecture impact:** Codifies target modular layout and placement rules for all future development without altering existing `v0.1.0` source files.
- **Tests performed:** Documentation-only change; no build or runtime tests required.

### CHG-001 — Initial Pure-Kotlin Offline Blank Project

- **Component:** Project scaffold, `:app` module, theme, manifest, Gradle wrapper, documentation
- **Status:** Implemented and verified
- **Description:**
  - Created a blank, pure-Kotlin Android project targeting Android 9+ (`minSdk = 28`, `compileSdk = 37`, `targetSdk = 37`).
  - Configured Jetpack Compose with Material 3 rendering a pure white (`#FFFFFF`) edge-to-edge screen with light system bar styling (`MainActivity` / `BlankScreen`).
  - Enforced offline-only baseline: zero network permissions, zero storage permissions, `allowBackup="false"`, and excluded cloud/device transfer backup rules.
  - Added Gradle 9.7.1 wrapper, AGP 9.5.3 (built-in Kotlin 2.2.10), and version catalog (`gradle/libs.versions.toml`).
  - Added baseline unit test (`ThemeDefaultsTest`) and instrumented Compose test (`MainActivityTest`).
  - Created project documentation (`IMPLEMENTATION_PLAN.md`, `README.md`, `CHANGELOG.md`, and `docs/*`).
- **Files created:**
  - `.gitignore`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradlew`, `gradlew.bat`
  - `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`
  - `app/build.gradle.kts`, `app/proguard-rules.pro`
  - `app/src/main/AndroidManifest.xml`
  - `app/src/main/kotlin/org/fossified/filemanager/MainActivity.kt`
  - `app/src/main/kotlin/org/fossified/filemanager/ui/theme/Theme.kt`
  - `app/src/main/res/drawable/ic_launcher_foreground.xml`
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`
  - `app/src/main/res/values/colors.xml`, `strings.xml`, `themes.xml`
  - `app/src/main/res/xml/backup_rules.xml`, `data_extraction_rules.xml`
  - `app/src/test/kotlin/org/fossified/filemanager/ThemeDefaultsTest.kt`
  - `app/src/androidTest/kotlin/org/fossified/filemanager/MainActivityTest.kt`
  - `IMPLEMENTATION_PLAN.md`, `README.md`, `CHANGELOG.md`
  - `docs/ARCHITECTURE.md`, `docs/TECHNICAL_DECISIONS.md`, `docs/DEVELOPMENT.md`, `docs/ROADMAP.md`, `docs/SECURITY.md`, `docs/TESTING.md`
  - `local.properties` (git-ignored, machine-local SDK path)
- **Dependencies introduced:**
  - `com.android.application` `9.5.3`
  - `org.jetbrains.kotlin.plugin.compose` `2.2.10`
  - `androidx.core:core-ktx` `1.20.0`
  - `androidx.lifecycle:lifecycle-runtime-ktx` `2.11.1`
  - `androidx.activity:activity-compose` `1.13.1`
  - `androidx.compose:compose-bom` `2026.09.00` (`ui`, `ui-graphics`, `ui-tooling`, `ui-tooling-preview`, `material3`, `ui-test-junit4`, `ui-test-manifest`)
  - `junit:junit` `4.13.2`
  - `androidx.test.ext:junit` `1.3.0`
  - `androidx.test.espresso:espresso-core` `3.7.0`
- **Architecture impact:** Established pure-Kotlin, single-module (`:app`) starting architecture; intentionally omitted Rust/JNI/NDK and Docker per explicit project direction (`ADR-001`).
- **Tests performed:**
  - `./gradlew assembleDebug testDebugUnitTest lintDebug --no-daemon` — passed (`BUILD SUCCESSFUL`).
  - `adb install -r` + cold launch on Nokia 4.2 (Android 11, API 30, `arm64-v8a`) — verified running with pure white screen and zero app exceptions.
  - `./gradlew connectedDebugAndroidTest --no-daemon` — passed (`2/2` tests in `2.297s` on Nokia 4.2).
- **Known issues / limitations:**
  - `compose-bom` is pinned to `2026.09.00` because `2026.12.00` requires `compileSdk 37.1`, while the local SDK provides `android-37.0`.
  - Lint reported 1 minor cleanup (`ObsoleteSdkInt` for `mipmap-anydpi-v26` since `minSdk = 28`) and 3 newer-version notices.
  - `MainActivityTest.kt` uses `createAndroidComposeRule` (deprecated in favor of `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule`).
  - No file manager functionality exists yet by design (blank white screen foundation).
