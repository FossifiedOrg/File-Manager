package org.fossified.filemanager

import android.app.Application
import org.fossified.filemanager.core.data.OfflineThemeRepository
import org.fossified.filemanager.core.data.ThemeRepository
import org.fossified.filemanager.core.datastore.ThemePreferencesDataSource
import org.fossified.filemanager.core.datastore.themePreferencesDataStore

/**
 * Application root providing shared offline dependencies without heavyweight DI overhead.
 */
class FileManagerApp : Application() {
    val themeRepository: ThemeRepository by lazy {
        OfflineThemeRepository(
            preferencesDataSource = ThemePreferencesDataSource(themePreferencesDataStore),
        )
    }
}
