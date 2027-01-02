package org.fossified.filemanager.core.model

/**
 * High-level mutation mode stored in clipboard or reported in progress UI.
 */
enum class FileOperationType {
    COPY,
    MOVE,
    DELETE,
    RENAME,
    COMPRESS,
}

/**
 * Strategy selected by the user when a copy/move destination already contains an item
 * with the same name.
 */
enum class ConflictStrategy {
    SKIP,
    REPLACE,
    KEEP_BOTH,
}

/**
 * Cross-directory clipboard entry used for Copy and Move flows across volumes.
 */
data class PendingClipboard(
    val type: FileOperationType,
    val items: List<FileEntry>,
    val sourceDirectory: String,
    val sourceVolumeRoot: String,
) {
    init {
        require(type == FileOperationType.COPY || type == FileOperationType.MOVE) {
            "Clipboard only supports COPY or MOVE operations."
        }
    }
}

/**
 * Live progress snapshot emitted while executing a batch file operation.
 */
data class OperationProgress(
    val type: FileOperationType,
    val currentIndex: Int,
    val totalItems: Int,
    val currentName: String,
    val bytesDone: Long = 0L,
    val totalBytes: Long = 0L,
) {
    val fraction: Float?
        get() = when {
            totalBytes > 0L -> (bytesDone.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            totalItems > 0 -> (currentIndex.toFloat() / totalItems.toFloat()).coerceIn(0f, 1f)
            else -> null
        }
}

/**
 * Description of a single destination naming conflict needing user resolution.
 */
data class OperationConflict(
    val sourceName: String,
    val destinationPath: String,
    val isDirectory: Boolean,
)

/**
 * Outcome returned after a file operation finishes.
 */
data class OperationResult(
    val type: FileOperationType,
    val succeededCount: Int = 0,
    val skippedCount: Int = 0,
    val failedCount: Int = 0,
    val message: String,
    val outputPath: String? = null,
    val createdPath: String? = null,
    val renamedMapping: Map<String, String> = emptyMap(),
    val deletedPaths: Set<String> = emptySet(),
) {
    val hasFailures: Boolean get() = failedCount > 0
}

/**
 * Detailed metadata displayed in the Details dialog for a single item or multi-selection.
 */
data class FileDetailsInfo(
    val isMultiple: Boolean,
    val displayName: String,
    val path: String,
    val typeLabel: String,
    val mimeType: String? = null,
    val itemCount: Int = 1,
    val fileCount: Int = 0,
    val folderCount: Int = 0,
    val sizeBytes: Long? = null,
    val isCalculatingSize: Boolean = false,
    val lastModifiedMillis: Long? = null,
    val isReadable: Boolean = true,
    val isWritable: Boolean = true,
    val isHidden: Boolean = false,
)
