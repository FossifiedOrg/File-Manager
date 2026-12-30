package org.fossified.filemanager.core.data

import kotlinx.coroutines.flow.Flow
import org.fossified.filemanager.core.model.ThemeMode

/**
 * Contract for reading and persisting the user's selected [ThemeMode] offline.
 */
interface ThemeRepository {
    val themeMode: Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)
}
