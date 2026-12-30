package org.fossified.filemanager.core.storage

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import java.io.File
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.fossified.filemanager.core.model.StorageVolumeInfo
import org.fossified.filemanager.core.model.StorageVolumeKind

/**
 * Discovers real mounted storage volumes (internal storage, SD card, USB) across API 28–37.
 */
class StorageVolumeProvider(
    private val context: Context,
) {
    fun getMountedVolumes(): List<StorageVolumeInfo> {
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
            ?: return listOfNotNull(fallbackPrimaryVolume())

        val discovered = mutableListOf<StorageVolumeInfo>()
        val seenPaths = mutableSetOf<String>()

        val volumes: List<StorageVolume> = storageManager.storageVolumes
        for (volume in volumes) {
            if (volume.state != Environment.MEDIA_MOUNTED && volume.state != Environment.MEDIA_MOUNTED_READ_ONLY) {
                continue
            }
            val rootFile = resolveVolumeDirectory(volume) ?: continue
            val canonicalPath = try {
                rootFile.canonicalPath
            } catch (_: Exception) {
                rootFile.path
            }
            if (!seenPaths.add(canonicalPath)) continue

            val (total, available) = readStatFs(canonicalPath)
            val kind = when {
                volume.isPrimary -> StorageVolumeKind.INTERNAL
                volume.isRemovable -> {
                    val desc = volume.getDescription(context).orEmpty().lowercase()
                    if (desc.contains("usb") || desc.contains("otg")) {
                        StorageVolumeKind.USB
                    } else {
                        StorageVolumeKind.SD_CARD
                    }
                }
                else -> StorageVolumeKind.SD_CARD
            }

            val id = if (volume.isPrimary) {
                INTERNAL_VOLUME_ID
            } else {
                volume.uuid?.takeIf { it.isNotBlank() } ?: canonicalPath.substringAfterLast('/')
            }

            val label = when (kind) {
                StorageVolumeKind.INTERNAL -> "Phone storage"
                StorageVolumeKind.SD_CARD -> "SD Card"
                StorageVolumeKind.USB -> volume.getDescription(context)?.takeIf { it.isNotBlank() } ?: "USB storage"
            }

            discovered += StorageVolumeInfo(
                id = id,
                label = label,
                rootPath = canonicalPath,
                totalBytes = total,
                availableBytes = available,
                kind = kind,
                isMounted = true,
            )
        }

        // API 28–29 fallback if StorageVolume directory mapping returned no removable roots.
        if (discovered.none { it.kind == StorageVolumeKind.INTERNAL }) {
            fallbackPrimaryVolume()?.let { discovered.add(0, it) }
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            val externalDirs = context.getExternalFilesDirs(null)
            externalDirs.drop(1).filterNotNull().forEach { appDir ->
                val rootPath = appDir.path.substringBefore("/Android/data/")
                if (rootPath.isNotBlank() && rootPath != appDir.path && seenPaths.add(rootPath)) {
                    val (total, available) = readStatFs(rootPath)
                    discovered += StorageVolumeInfo(
                        id = rootPath.substringAfterLast('/'),
                        label = "SD Card",
                        rootPath = rootPath,
                        totalBytes = total,
                        availableBytes = available,
                        kind = StorageVolumeKind.SD_CARD,
                        isMounted = true,
                    )
                }
            }
        }

        return discovered.sortedBy { volume ->
            when (volume.kind) {
                StorageVolumeKind.INTERNAL -> 0
                StorageVolumeKind.SD_CARD -> 1
                StorageVolumeKind.USB -> 2
            }
        }
    }

    /** Emits whenever storage media is mounted, unmounted, ejected, or removed. */
    fun observeVolumeChanges(): Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED)
            addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_EJECT)
            addAction(Intent.ACTION_MEDIA_REMOVED)
            addDataScheme("file")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        awaitClose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered
            }
        }
    }

    private fun resolveVolumeDirectory(volume: StorageVolume): File? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return volume.directory
        }
        if (volume.isPrimary) {
            @Suppress("DEPRECATION")
            return Environment.getExternalStorageDirectory()
        }
        val uuid = volume.uuid
        if (!uuid.isNullOrBlank()) {
            val candidate = File("/storage/$uuid")
            if (candidate.exists()) return candidate
        }
        return null
    }

    private fun fallbackPrimaryVolume(): StorageVolumeInfo? {
        @Suppress("DEPRECATION")
        val primary = Environment.getExternalStorageDirectory() ?: return null
        val path = try {
            primary.canonicalPath
        } catch (_: Exception) {
            primary.path
        }
        val (total, available) = readStatFs(path)
        return StorageVolumeInfo(
            id = INTERNAL_VOLUME_ID,
            label = "Phone storage",
            rootPath = path,
            totalBytes = total,
            availableBytes = available,
            kind = StorageVolumeKind.INTERNAL,
            isMounted = true,
        )
    }

    private fun readStatFs(path: String): Pair<Long, Long> = try {
        val stat = StatFs(path)
        stat.totalBytes to stat.availableBytes
    } catch (_: IllegalArgumentException) {
        0L to 0L
    } catch (_: SecurityException) {
        0L to 0L
    }

    companion object {
        const val INTERNAL_VOLUME_ID = "primary"
    }
}
