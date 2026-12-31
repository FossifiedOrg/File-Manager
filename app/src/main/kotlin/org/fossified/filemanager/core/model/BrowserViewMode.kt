package org.fossified.filemanager.core.model

/**
 * Display layout modes for directory listings in the file browser.
 *
 * Persisted via [storageKey] rather than enum ordinal/name so future refactors
 * do not break stored user preferences.
 */
enum class BrowserViewMode(val storageKey: String) {
    LIST("list"),
    GRID("grid");

    fun toggled(): BrowserViewMode = if (this == LIST) GRID else LIST

    companion object {
        val DEFAULT: BrowserViewMode = LIST

        fun fromStorageKey(key: String?): BrowserViewMode =
            entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}
