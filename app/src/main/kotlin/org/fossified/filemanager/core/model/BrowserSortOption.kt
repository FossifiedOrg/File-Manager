package org.fossified.filemanager.core.model

/**
 * Sorting options for files and folders in the browser dropdown.
 *
 * Persisted via [storageKey] rather than enum ordinal/name so future refactors
 * do not break stored user preferences.
 */
enum class BrowserSortOption(
    val storageKey: String,
    val label: String,
) {
    BY_NAME("by_name", "By name"),
    BY_TYPE("by_type", "By type"),
    SMALLEST_FIRST("smallest_first", "Smallest first"),
    LARGEST_FIRST("largest_first", "Largest first"),
    OLDEST_FIRST("oldest_first", "Oldest first"),
    NEWEST_FIRST("newest_first", "Newest first");

    companion object {
        val DEFAULT: BrowserSortOption = BY_NAME

        fun fromStorageKey(key: String?): BrowserSortOption =
            entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}
