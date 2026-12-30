package org.fossified.filemanager.core.model

/**
 * Version-aware storage access permission state.
 */
enum class StorageAccessState {
    GRANTED,
    NEEDS_LEGACY_PERMISSION,
    NEEDS_ALL_FILES_ACCESS,
    PERMANENTLY_DENIED,
}
