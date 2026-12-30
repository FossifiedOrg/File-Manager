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
import org.fossified.filemanager.core.model.ThemeMode

private const val THEME_PREFERENCES_NAME = "theme_preferences"

/** Offline DataStore instance dedicated to theme preferences. */
val Context.themePreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = THEME_PREFERENCES_NAME,
)

/**
 * Low-level offline persistence wrapper for [ThemeMode] backed by Jetpack DataStore.
 */
class ThemePreferencesDataSource(
    private val dataStore: DataStore<Preferences>,
) {
    val themeMode: Flow<ThemeMode> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            ThemeMode.fromStorageKey(preferences[THEME_MODE_KEY])
        }
        .distinctUntilChanged()

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[THEME_MODE_KEY] = mode.storageKey
        }
    }

    companion object {
        internal val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
    }
}
