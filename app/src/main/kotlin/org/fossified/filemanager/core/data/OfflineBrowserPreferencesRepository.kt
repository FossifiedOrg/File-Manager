package org.fossified.filemanager.core.data

import kotlinx.coroutines.flow.Flow
import org.fossified.filemanager.core.datastore.BrowserPreferencesDataSource
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.BrowserViewMode

/**
 * Offline implementation of [BrowserPreferencesRepository] backed by [BrowserPreferencesDataSource].
 */
class OfflineBrowserPreferencesRepository(
    private val preferencesDataSource: BrowserPreferencesDataSource,
) : BrowserPreferencesRepository {
    override val viewMode: Flow<BrowserViewMode> = preferencesDataSource.viewMode
    override val sortOption: Flow<BrowserSortOption> = preferencesDataSource.sortOption

    override suspend fun setViewMode(mode: BrowserViewMode) {
        preferencesDataSource.setViewMode(mode)
    }

    override suspend fun setSortOption(option: BrowserSortOption) {
        preferencesDataSource.setSortOption(option)
    }
}
