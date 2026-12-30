package org.fossified.filemanager.core.model

/**
 * Supported visual theme modes for FOSSIFIED File Manager.
 *
 * Persisted via [storageKey] rather than enum ordinal/name so future refactors
 * do not break stored user preferences.
 */
enum class ThemeMode(val storageKey: String) {
    LIGHT("light"),
    DARK("dark"),
    AMOLED("amoled");

    /** True when the mode uses dark surfaces and expects light system bar icons. */
    val isDark: Boolean
        get() = this != LIGHT

    companion object {
        val DEFAULT: ThemeMode = LIGHT

        fun fromStorageKey(key: String?): ThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}
