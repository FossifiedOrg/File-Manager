package org.fossified.filemanager

import android.app.Application
import org.fossified.filemanager.core.common.AppDispatchers
import org.fossified.filemanager.core.data.BrowserPreferencesRepository
import org.fossified.filemanager.core.data.ClipboardStore
import org.fossified.filemanager.core.data.LocalStorageRepository
import org.fossified.filemanager.core.data.OfflineBrowserPreferencesRepository
import org.fossified.filemanager.core.data.OfflineTagRepository
import org.fossified.filemanager.core.data.OfflineThemeRepository
import org.fossified.filemanager.core.data.StorageRepository
import org.fossified.filemanager.core.data.TagRepository
import org.fossified.filemanager.core.data.ThemeRepository
import org.fossified.filemanager.core.datastore.BrowserPreferencesDataSource
import org.fossified.filemanager.core.datastore.TagPreferencesDataSource
import org.fossified.filemanager.core.datastore.ThemePreferencesDataSource
import org.fossified.filemanager.core.datastore.browserPreferencesDataStore
import org.fossified.filemanager.core.datastore.tagPreferencesDataStore
import org.fossified.filemanager.core.datastore.themePreferencesDataStore
import org.fossified.filemanager.core.storage.FileOperationEngine
import org.fossified.filemanager.core.storage.FileSystemDataSource
import org.fossified.filemanager.core.storage.FileThumbnailLoader
import org.fossified.filemanager.core.storage.StorageVolumeProvider

/**
 * Application root providing shared offline dependencies without heavyweight DI overhead.
 */
class FileManagerApp : Application() {
    val dispatchers: AppDispatchers by lazy { AppDispatchers() }

    val themeRepository: ThemeRepository by lazy {
        OfflineThemeRepository(
            preferencesDataSource = ThemePreferencesDataSource(themePreferencesDataStore),
        )
    }

    val browserPreferencesRepository: BrowserPreferencesRepository by lazy {
        OfflineBrowserPreferencesRepository(
            preferencesDataSource = BrowserPreferencesDataSource(browserPreferencesDataStore),
        )
    }

    val tagRepository: TagRepository by lazy {
        OfflineTagRepository(
            preferencesDataSource = TagPreferencesDataSource(tagPreferencesDataStore),
        )
    }

    val clipboardStore: ClipboardStore by lazy { ClipboardStore() }

    val fileOperationEngine: FileOperationEngine by lazy {
        FileOperationEngine(dispatchers = dispatchers)
    }

    val thumbnailLoader: FileThumbnailLoader by lazy {
        FileThumbnailLoader(
            appContext = applicationContext,
            dispatchers = dispatchers,
        )
    }

    val storageRepository: StorageRepository by lazy {
        LocalStorageRepository(
            volumeProvider = StorageVolumeProvider(applicationContext),
            fileSystemDataSource = FileSystemDataSource(),
            dispatchers = dispatchers,
        )
    }
}
