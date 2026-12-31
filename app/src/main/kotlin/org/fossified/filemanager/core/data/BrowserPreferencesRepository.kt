package org.fossified.filemanager.core.data

import kotlinx.coroutines.flow.Flow
import org.fossified.filemanager.core.model.BrowserViewMode

/**
 * Contract for reading and persisting file browser preferences offline.
 */
interface BrowserPreferencesRepository {
    val viewMode: Flow<BrowserViewMode>

    suspend fun setViewMode(mode: BrowserViewMode)
}
