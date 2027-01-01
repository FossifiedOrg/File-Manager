package org.fossified.filemanager.core.model

/**
 * Top-level browsing modes exposed in the browser toolbar dropdown.
 *
 * Persisted via [storageKey] rather than enum ordinal/name so future refactors
 * do not break stored user preferences.
 */
enum class BrowserDisplayMode(
    val storageKey: String,
    val label: String,
) {
    FEATURED("featured", "Featured mode"),
    SYSTEM("system", "System mode"),
    APP("app", "App mode");

    companion object {
        val DEFAULT: BrowserDisplayMode = SYSTEM

        fun fromStorageKey(key: String?): BrowserDisplayMode =
            entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}

/**
 * Sort options specifically for virtual app folders in [BrowserDisplayMode.APP].
 */
enum class BrowserAppSortOption(
    val storageKey: String,
    val label: String,
) {
    BY_ITEM_COUNT("by_item_count", "By item count"),
    BY_NAME("by_name", "By name");

    companion object {
        val DEFAULT: BrowserAppSortOption = BY_ITEM_COUNT

        fun fromStorageKey(key: String?): BrowserAppSortOption =
            entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}
