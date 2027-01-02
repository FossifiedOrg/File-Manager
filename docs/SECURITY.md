# Security & Privacy

## Guarantees in v0.1.0

- **Zero network capability:** No `INTERNET`, `ACCESS_NETWORK_STATE`, or `ACCESS_WIFI_STATE` permissions are declared or merged into the APK.
- **Zero telemetry or analytics:** No third-party tracking, crash-reporting, or advertising SDKs are included.
- **Zero storage permissions:** The blank scaffold does not request any storage permissions.
- **Disabled backups:** `android:allowBackup="false"`, with `backup_rules.xml` and `data_extraction_rules.xml` explicitly excluding `root`, `file`, `database`, `sharedpref`, and `external` domains from cloud backup and device-to-device transfer.
- **Memory & native safety:** Pure Kotlin codebase with no custom JNI/native code. (Only standard AndroidX transitive `libandroidx.graphics.path.so` is bundled by Jetpack Compose Graphics.)

## Verification Check

After every dependency or manifest change, inspect the merged manifest to ensure no unintended permissions were introduced:

```bash
./gradlew :app:processDebugMainManifest
cat app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml
```

In `v0.1.0`, the only merged `<uses-permission>` is AndroidX's signature-level internal permission `org.fossified.filemanager.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`.

## Implemented Protections (CHG-011)

- **Zero network capability:** Verified in merged release manifest — zero `INTERNET`, `ACCESS_NETWORK_STATE`, or `ACCESS_WIFI_STATE` permissions.
- **Non-exported `FileProvider`:** `org.fossified.filemanager.fileprovider` (`exported="false"`, `grantUriPermissions="true"`, scoped in `res/xml/file_paths.xml`) ensures no raw `file://` URIs are exposed when sharing.
- **Path traversal & symlink safety:** `PathValidator` (`resolveWithinRoot`, `resolveChildSafe`, `isSameOrDescendant`, `isSystemProtectedPath`) guards delete, rename, copy, move, and ZIP compression; iterative stack deletion and ZIP entry sanitization prevent escaping mounted volume roots or writing leading-`/`/`..` archive entries.
- **System-directory protection:** `Android`, `Android/data`, `Android/obb`, `LOST.DIR`, and `System Volume Information` remain unchecked on Select All and blocked from direct mutations.
- **Shortcut intent validation:** `MainActivity` validates incoming `ACTION_OPEN_SHORTCUT` targets against currently mounted volumes via `PathValidator.resolveWithinRoot` before navigating.
- **Private logging:** Zero filenames, directory contents, or tag labels logged in release builds.

## Requirements for Upcoming Features

1. **Path traversal protection:** Canonicalize and validate all paths before copy, move, delete, or archive extraction (prevent Zip Slip `../` escapes and unsafe symlink traversal).
2. **Safe file sharing:** Expose files exclusively through a non-exported `FileProvider` with narrowly scoped `grantUriPermissions`.
3. **Key management:** Store cryptographic keys strictly in the Android Keystore; never hardcode secrets or log key material.
4. **Private logging:** Never log user file names, directory contents, or sensitive paths in release builds.
5. **Least privilege:** Prefer SAF and scoped permissions where sufficient; explain any broader storage permission clearly before requesting it.
