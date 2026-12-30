package org.fossified.filemanager.core.storage

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import org.fossified.filemanager.core.model.StorageAccessState

/**
 * Encapsulates Android 9–17 (API 28–37) storage permission checks and Settings intents.
 */
object StoragePermissionManager {
    val legacyPermissions: Array<String> = arrayOf(
        Manifest.permission.READ_EXTERNAL_STORAGE,
        Manifest.permission.WRITE_EXTERNAL_STORAGE,
    )

    fun isAllFilesApi(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun hasStorageAccess(context: Context): Boolean = checkAccessState(
        sdkInt = Build.VERSION.SDK_INT,
        isExternalStorageManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            false
        },
        hasLegacyRead = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_EXTERNAL_STORAGE,
        ) == PackageManager.PERMISSION_GRANTED,
        hasLegacyWrite = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
        ) == PackageManager.PERMISSION_GRANTED,
        isPermanentlyDenied = false,
    ) == StorageAccessState.GRANTED

    fun currentAccessState(
        context: Context,
        isLegacyPermanentlyDenied: Boolean = false,
    ): StorageAccessState = checkAccessState(
        sdkInt = Build.VERSION.SDK_INT,
        isExternalStorageManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            false
        },
        hasLegacyRead = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_EXTERNAL_STORAGE,
        ) == PackageManager.PERMISSION_GRANTED,
        hasLegacyWrite = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
        ) == PackageManager.PERMISSION_GRANTED,
        isPermanentlyDenied = isLegacyPermanentlyDenied,
    )

    /** Pure logic extracted for deterministic JVM unit testing across API levels. */
    internal fun checkAccessState(
        sdkInt: Int,
        isExternalStorageManager: Boolean,
        hasLegacyRead: Boolean,
        hasLegacyWrite: Boolean,
        isPermanentlyDenied: Boolean,
    ): StorageAccessState = when {
        sdkInt >= Build.VERSION_CODES.R -> {
            if (isExternalStorageManager) {
                StorageAccessState.GRANTED
            } else {
                StorageAccessState.NEEDS_ALL_FILES_ACCESS
            }
        }
        hasLegacyRead && hasLegacyWrite -> StorageAccessState.GRANTED
        isPermanentlyDenied -> StorageAccessState.PERMANENTLY_DENIED
        else -> StorageAccessState.NEEDS_LEGACY_PERMISSION
    }

    /**
     * Opens the appropriate System Settings page with OEM-safe fallback intents.
     * Returns true if an activity was launched.
     */
    fun launchPermissionSettings(context: Context): Boolean {
        val candidates = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(
                Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    "package:${context.packageName}".toUri(),
                ),
                Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
                appDetailsIntent(context),
            )
        } else {
            listOf(appDetailsIntent(context))
        }

        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
                continue
            } catch (_: SecurityException) {
                continue
            }
        }
        return false
    }

    private fun appDetailsIntent(context: Context): Intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        "package:${context.packageName}".toUri(),
    )
}
