package org.fossified.filemanager.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.fossified.filemanager.core.model.BrowserAppSortOption
import org.fossified.filemanager.core.model.BrowserDisplayMode
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.BrowserViewMode

private const val BROWSER_PREFERENCES_NAME = "browser_preferences"

/** Offline DataStore instance dedicated to file browser preferences. */
val Context.browserPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = BROWSER_PREFERENCES_NAME,
)

/**
 * Offline persistence wrapper for file browser preferences backed by Jetpack DataStore.
 */
class BrowserPreferencesDataSource(
    private val dataStore: DataStore<Preferences>,
) {
    private val safeData = dataStore.data.catch { exception ->
        if (exception is IOException) {
            emit(emptyPreferences())
        } else {
            throw exception
        }
    }

    val viewMode: Flow<BrowserViewMode> = safeData
        .map { preferences ->
            BrowserViewMode.fromStorageKey(preferences[VIEW_MODE_KEY])
        }
        .distinctUntilChanged()

    val sortOption: Flow<BrowserSortOption> = safeData
        .map { preferences ->
            BrowserSortOption.fromStorageKey(preferences[SORT_OPTION_KEY])
        }
        .distinctUntilChanged()

    val displayMode: Flow<BrowserDisplayMode> = safeData
        .map { preferences ->
            BrowserDisplayMode.fromStorageKey(preferences[DISPLAY_MODE_KEY])
        }
        .distinctUntilChanged()

    val appSortOption: Flow<BrowserAppSortOption> = safeData
        .map { preferences ->
            BrowserAppSortOption.fromStorageKey(preferences[APP_SORT_OPTION_KEY])
        }
        .distinctUntilChanged()

    suspend fun setViewMode(mode: BrowserViewMode) {
        dataStore.edit { preferences ->
            preferences[VIEW_MODE_KEY] = mode.storageKey
        }
    }

    suspend fun setSortOption(option: BrowserSortOption) {
        dataStore.edit { preferences ->
            preferences[SORT_OPTION_KEY] = option.storageKey
        }
    }

    suspend fun setDisplayMode(mode: BrowserDisplayMode) {
        dataStore.edit { preferences ->
            preferences[DISPLAY_MODE_KEY] = mode.storageKey
        }
    }

    suspend fun setAppSortOption(option: BrowserAppSortOption) {
        dataStore.edit { preferences ->
            preferences[APP_SORT_OPTION_KEY] = option.storageKey
        }
    }

    companion object {
        internal val VIEW_MODE_KEY = stringPreferencesKey("view_mode")
        internal val SORT_OPTION_KEY = stringPreferencesKey("sort_option")
        internal val DISPLAY_MODE_KEY = stringPreferencesKey("display_mode")
        internal val APP_SORT_OPTION_KEY = stringPreferencesKey("app_sort_option")
    }
}
