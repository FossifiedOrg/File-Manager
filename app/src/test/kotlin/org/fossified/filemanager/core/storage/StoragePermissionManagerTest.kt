package org.fossified.filemanager.core.storage

import android.os.Build
import org.fossified.filemanager.core.model.StorageAccessState
import org.junit.Assert.assertEquals
import org.junit.Test

class StoragePermissionManagerTest {
    @Test
    fun api28And29CheckLegacyReadAndWrite() {
        assertEquals(
            StorageAccessState.GRANTED,
            StoragePermissionManager.checkAccessState(
                sdkInt = Build.VERSION_CODES.P,
                isExternalStorageManager = false,
                hasLegacyRead = true,
                hasLegacyWrite = true,
                isPermanentlyDenied = false,
            ),
        )
        assertEquals(
            StorageAccessState.NEEDS_LEGACY_PERMISSION,
            StoragePermissionManager.checkAccessState(
                sdkInt = Build.VERSION_CODES.Q,
                isExternalStorageManager = false,
                hasLegacyRead = true,
                hasLegacyWrite = false,
                isPermanentlyDenied = false,
            ),
        )
        assertEquals(
            StorageAccessState.PERMANENTLY_DENIED,
            StoragePermissionManager.checkAccessState(
                sdkInt = Build.VERSION_CODES.Q,
                isExternalStorageManager = false,
                hasLegacyRead = false,
                hasLegacyWrite = false,
                isPermanentlyDenied = true,
            ),
        )
    }

    @Test
    fun api30PlusRequiresAllFilesAccess() {
        assertEquals(
            StorageAccessState.NEEDS_ALL_FILES_ACCESS,
            StoragePermissionManager.checkAccessState(
                sdkInt = Build.VERSION_CODES.R,
                isExternalStorageManager = false,
                hasLegacyRead = true,
                hasLegacyWrite = true,
                isPermanentlyDenied = false,
            ),
        )
        assertEquals(
            StorageAccessState.GRANTED,
            StoragePermissionManager.checkAccessState(
                sdkInt = 37,
                isExternalStorageManager = true,
                hasLegacyRead = false,
                hasLegacyWrite = false,
                isPermanentlyDenied = false,
            ),
        )
    }
}
