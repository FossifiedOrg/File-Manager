package org.fossified.filemanager.core.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import org.fossified.filemanager.core.model.StorageAccessState

/**
 * Android version-aware permission rationale dialog shared across Dashboard and Browser.
 */
@Composable
fun StoragePermissionDialog(
    accessState: StorageAccessState,
    volumeLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val (title, body, confirmLabel) = when (accessState) {
        StorageAccessState.NEEDS_ALL_FILES_ACCESS -> Triple(
            "Allow management of all files",
            "To browse files and folders in $volumeLabel, allow FOSSIFIED File Manager to manage all files on this device.\n\n" +
                "Privacy: This app works 100% offline with zero internet access — your files never leave your device.\n\n" +
                "On the next screen, turn on \"Allow access to manage all files\" and return here.",
            "Allow access",
        )
        StorageAccessState.PERMANENTLY_DENIED -> Triple(
            "Storage permission required",
            "Storage access was denied. Open App Settings → Permissions → Storage and enable access to browse $volumeLabel.\n\n" +
                "FOSSIFIED File Manager works 100% offline.",
            "Open Settings",
        )
        StorageAccessState.NEEDS_LEGACY_PERMISSION,
        StorageAccessState.GRANTED,
        -> Triple(
            "Allow storage access",
            "Allow FOSSIFIED File Manager to access files and folders in $volumeLabel.\n\n" +
                "This app works 100% offline with zero internet access.",
            "Allow",
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Text(text = body)
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Not now",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}
