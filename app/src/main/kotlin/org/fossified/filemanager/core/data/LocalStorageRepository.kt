package org.fossified.filemanager.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.fossified.filemanager.core.common.AppDispatchers
import org.fossified.filemanager.core.model.BrowserDisplayMode
import org.fossified.filemanager.core.model.DirectoryResult
import org.fossified.filemanager.core.model.StorageVolumeInfo
import org.fossified.filemanager.core.storage.FileSystemDataSource
import org.fossified.filemanager.core.storage.StorageVolumeProvider

/**
 * Offline implementation of [StorageRepository] executing all filesystem I/O on [AppDispatchers.io].
 */
class LocalStorageRepository(
    private val volumeProvider: StorageVolumeProvider,
    private val fileSystemDataSource: FileSystemDataSource,
    private val dispatchers: AppDispatchers = AppDispatchers(),
) : StorageRepository {
    override suspend fun getMountedVolumes(): List<StorageVolumeInfo> = withContext(dispatchers.io) {
        volumeProvider.getMountedVolumes()
    }

    override fun observeVolumeChanges(): Flow<Unit> = volumeProvider.observeVolumeChanges()

    override suspend fun listDirectory(
        directoryPath: String,
        allowedRootPath: String,
        showHidden: Boolean,
        displayMode: BrowserDisplayMode,
    ): DirectoryResult = withContext(dispatchers.io) {
        fileSystemDataSource.listDirectory(
            directoryPath = directoryPath,
            allowedRootPath = allowedRootPath,
            showHidden = showHidden,
            displayMode = displayMode,
        )
    }

    override suspend fun listAppFolders(
        allowedRootPath: String,
    ): DirectoryResult = withContext(dispatchers.io) {
        fileSystemDataSource.listAppFolders(allowedRootPath = allowedRootPath)
    }

    override suspend fun countDirectChildren(
        directoryPath: String,
        allowedRootPath: String,
        showHidden: Boolean,
    ): Int? = withContext(dispatchers.io) {
        fileSystemDataSource.countDirectChildren(
            directoryPath = directoryPath,
            allowedRootPath = allowedRootPath,
            showHidden = showHidden,
        )
    }
}
