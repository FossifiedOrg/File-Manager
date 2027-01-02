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

## Latest Verified Results (2027-01-02, CHG-015)

- `assembleDebug` & `assembleRelease`: **PASS** (R8-shrunk signed APK: `2.9 MB`)
- `testDebugUnitTest`: **PASS** (**76/76**)
- `connectedDebugAndroidTest`: **PASS** (**16/16** on Nokia 4.2, Android 11)
- `lintDebug`: **PASS** (0 errors; 7 total notices — down from 8 after switching APK icon resize to `Bitmap.scale`)
- Cold launch on Nokia 4.2 (R8 release APK, 3 back-to-back launches post-install): `989 ms` → `985 ms` → `921 ms`; Phone storage smoke test clean with `0` app exceptions in `logcat`.

### Previous Baseline (2027-01-02, CHG-014)

- `assembleDebug` & `assembleRelease`: **PASS**
- `testDebugUnitTest`: **PASS** (**76/76** — added `FileThumbnailLoaderTest`)
- `connectedDebugAndroidTest`: **PASS** (**16/16** on Nokia 4.2 — added `FileThumbnailLoaderAndroidTest` verifying real PNG, PDF, and corrupt-APK decoding)
- `lintDebug`: **PASS** (0 errors; 5 baseline notices + 2 platform `ExifInterface` notices + 1 `Bitmap.scale` KTX hint in `FileThumbnailLoader.kt`)
- Real-device verification on Nokia 4.2 (`Download` folder, R8 release APK, cold launch `845 ms`): visually verified upright JPG thumbnail, first-page PDF previews, and extracted uninstalled APK icon in both List and Grid modes; `0` app exceptions in `logcat`.

### Previous Baseline (2027-01-02, CHG-013)

- `assembleDebug` & `assembleRelease`: **PASS**
- `testDebugUnitTest`: **PASS** (**73/73**)
- `connectedDebugAndroidTest`: **PASS** (**15/15** on Nokia 4.2 — added `rendersRenameDialogWithClearButtonOkAndCancel`)
- `lintDebug`: **PASS** (0 errors, 0 new warnings; 5 baseline informational notices)
- Real-device verification on Nokia 4.2 (R8 release APK, cold launch `959 ms`): visually matched rounded `32.dp` Rename modal with keyboard open, yellow selection highlight, circular `×` clear button, pill `OK`, and `Cancel`; verified end-to-end rename and zero `logcat` errors.

### Previous Baseline (2027-01-02, CHG-012)

- `assembleDebug` & `assembleRelease`: **PASS**
- `testDebugUnitTest`: **PASS** (**73/73**)
- `connectedDebugAndroidTest`: **PASS** (**14/14** on Nokia 4.2 — added `rendersEmptyFolderNoContentAndRefreshButton`)
- `lintDebug`: **PASS** (0 errors, 0 new warnings; 5 baseline informational notices)
- Real-device verification on Nokia 4.2 (`Alarms` empty folder): visually matched `No content` document icon, yellow `Refresh` pill, `Search`/`New folder`-only chrome, yellow parent breadcrumb + `▸`, and live `Refresh` round-trip.

### Previous Baseline (2027-01-02, CHG-011)

- `assembleDebug`: **PASS**
- `assembleRelease`: **PASS** (R8-shrunk signed APK: `2.8 MB`)
- `testDebugUnitTest`: **PASS** (**73/73** — added `FileNameValidatorTest`, `PathValidatorTest` extensions, `FileOperationEngineTest`, `OfflineTagRepositoryTest`, `BrowserViewModelTest` selection tests)
- `connectedDebugAndroidTest`: **PASS** (**13/13** on Nokia 4.2 — added `BrowserScreenTest` selection bar, warning pill & More menu test)
- `lintDebug`: **PASS** (0 errors, 0 new warnings; 5 baseline informational notices after fixing `ShortcutHelper` `UseKtx` hints)
- Cold launch on Nokia 4.2 (Android 11, R8 release): `1074 ms` immediately post-install, `888 ms` on subsequent cold launch; zero app exceptions in `logcat`.
- Real-device E2E verification on Nokia 4.2 (scratch `_fossified_e2e_test` cleaned up afterward):
  - Select All skips `Android` (`573 selected`), tapping `Android` shows `"Folders under the system directory do not support this operation"`.
  - Rounded `More` menu renders all 5 items (`Compress`, `Rename`, `Tags`, `Home screen shortcuts`, `Details`).
  - Stem-selected `Rename` (`alpha.txt` → `alpha_renamed.txt`), ZIP `Compress` (`alpha_renamed.zip`), offline `Tags` (`Important` red dot + Details tag badge), `Copy` → `SubDir` → `Paste here`, `Delete`, `Share` (`ChooserActivity`), and `Home screen shortcuts` (`AddItemActivity`) all verified end-to-end on device.

### Previous Baseline (2027-01-02, CHG-010)

- `assembleDebug`: **PASS**
- `assembleRelease`: **PASS**
- `testDebugUnitTest`: **PASS** (55/55 — added `BrowserDisplayModeTest` 4, `FileSystemDataSourceTest` +2, `OfflineBrowserPreferencesRepositoryTest` +1, `BrowserViewModelTest` +1)
- `connectedDebugAndroidTest`: **PASS** (12/12 on Nokia 4.2 — added `BrowserScreenTest` +1)
- `lintDebug`: **PASS** (0 errors, 0 warnings; 5 baseline informational notices)
- Post-polish rebuild (`entries` cleared on display-mode switch): `assembleRelease testDebugUnitTest lintDebug` **PASS**
- Real-device verification on Nokia 4.2 (Android 11): verified mode dropdown, **Featured mode** (`workspace.zip` folded ZIP badge), **App mode** on both **SD Card** and **Phone storage**, and DataStore persistence across force-stop/relaunch (`631 ms` cold launch, zero app exceptions in `logcat`).
