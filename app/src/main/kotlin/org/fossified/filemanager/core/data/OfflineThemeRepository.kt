package org.fossified.filemanager.core.data

import kotlinx.coroutines.flow.Flow
import org.fossified.filemanager.core.datastore.ThemePreferencesDataSource
import org.fossified.filemanager.core.model.ThemeMode

/**
 * Offline implementation of [ThemeRepository] backed by [ThemePreferencesDataSource].
 */
class OfflineThemeRepository(
    private val preferencesDataSource: ThemePreferencesDataSource,
) : ThemeRepository {
    override val themeMode: Flow<ThemeMode> = preferencesDataSource.themeMode

    override suspend fun setThemeMode(mode: ThemeMode) {
        preferencesDataSource.setThemeMode(mode)
    }
}
