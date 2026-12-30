package org.fossified.filemanager.core.model

/**
 * Result of attempting to list a directory path.
 */
sealed interface DirectoryResult {
    data class Success(
        val path: String,
        val entries: List<FileEntry>,
    ) : DirectoryResult

    /** Access denied by Android OS privacy rules (e.g., Android/data or Android/obb on API 30+). */
    data class Restricted(val path: String) : DirectoryResult

    /** Storage permission was not granted or was revoked while backgrounded. */
    data object PermissionDenied : DirectoryResult

    /** Volume is unmounted or directory no longer exists. */
    data class NotFound(val path: String) : DirectoryResult

    /** Safe error description without exposing sensitive user filenames. */
    data class Error(val path: String, val message: String) : DirectoryResult
}
