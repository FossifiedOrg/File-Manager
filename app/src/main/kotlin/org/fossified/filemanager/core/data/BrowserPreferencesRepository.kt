package org.fossified.filemanager.core.data

import kotlinx.coroutines.flow.Flow
import org.fossified.filemanager.core.model.BrowserAppSortOption
import org.fossified.filemanager.core.model.BrowserDisplayMode
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.BrowserViewMode

/**
 * Contract for reading and persisting file browser preferences offline.
 */
interface BrowserPreferencesRepository {
    val viewMode: Flow<BrowserViewMode>
    val sortOption: Flow<BrowserSortOption>
    val displayMode: Flow<BrowserDisplayMode>
    val appSortOption: Flow<BrowserAppSortOption>

    suspend fun setViewMode(mode: BrowserViewMode)
    suspend fun setSortOption(option: BrowserSortOption)
    suspend fun setDisplayMode(mode: BrowserDisplayMode)
    suspend fun setAppSortOption(option: BrowserAppSortOption)
}
