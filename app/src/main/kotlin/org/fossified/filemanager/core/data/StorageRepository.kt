package org.fossified.filemanager.core.data

import kotlinx.coroutines.flow.Flow
import org.fossified.filemanager.core.model.DirectoryResult
import org.fossified.filemanager.core.model.StorageVolumeInfo

/**
 * Contract for discovering mounted storage volumes and reading directories offline.
 */
interface StorageRepository {
    suspend fun getMountedVolumes(): List<StorageVolumeInfo>

    fun observeVolumeChanges(): Flow<Unit>

    suspend fun listDirectory(
        directoryPath: String,
        allowedRootPath: String,
        showHidden: Boolean = true,
    ): DirectoryResult

    suspend fun countDirectChildren(
        directoryPath: String,
        allowedRootPath: String,
        showHidden: Boolean = true,
    ): Int?
}
