package org.fossified.filemanager.core.model

/**
 * Classification of a mounted storage volume.
 */
enum class StorageVolumeKind {
    INTERNAL,
    SD_CARD,
    USB,
}

/**
 * Real mounted storage volume metadata discovered from the Android OS.
 */
data class StorageVolumeInfo(
    val id: String,
    val label: String,
    val rootPath: String,
    val totalBytes: Long,
    val availableBytes: Long,
    val kind: StorageVolumeKind,
    val isMounted: Boolean = true,
) {
    val usedBytes: Long
        get() = (totalBytes - availableBytes).coerceAtLeast(0L)

    val usedPercent: Int
        get() = if (totalBytes > 0L) {
            ((usedBytes.toDouble() / totalBytes.toDouble()) * 100.0)
                .toInt()
                .coerceIn(0, 100)
        } else {
            0
        }
}
