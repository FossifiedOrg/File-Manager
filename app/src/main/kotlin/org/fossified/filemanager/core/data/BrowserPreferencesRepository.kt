package org.fossified.filemanager.core.data

import kotlinx.coroutines.flow.Flow
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.BrowserViewMode

/**
 * Contract for reading and persisting file browser preferences offline.
 */
interface BrowserPreferencesRepository {
    val viewMode: Flow<BrowserViewMode>
    val sortOption: Flow<BrowserSortOption>

    suspend fun setViewMode(mode: BrowserViewMode)
    suspend fun setSortOption(option: BrowserSortOption)
}
