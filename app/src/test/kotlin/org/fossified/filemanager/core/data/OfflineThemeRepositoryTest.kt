package org.fossified.filemanager.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.fossified.filemanager.core.datastore.ThemePreferencesDataSource
import org.fossified.filemanager.core.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OfflineThemeRepositoryTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun defaultsToLightModeWhenUnset() = runTest {
        val repo = createRepository(backgroundScope)
        assertEquals(ThemeMode.LIGHT, repo.themeMode.first())
    }

    @Test
    fun persistsLightDarkAndAmoledModes() = runTest {
        val repo = createRepository(backgroundScope)

        repo.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, repo.themeMode.first())

        repo.setThemeMode(ThemeMode.AMOLED)
        assertEquals(ThemeMode.AMOLED, repo.themeMode.first())

        repo.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, repo.themeMode.first())
    }

    @Test
    fun fallsBackToLightOnUnknownStoredValue() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { tempFolder.newFile("corrupt_theme.preferences_pb") },
        )
        dataStore.edit { prefs ->
            prefs[ThemePreferencesDataSource.THEME_MODE_KEY] = "legacy_sepia"
        }
        val repo = OfflineThemeRepository(ThemePreferencesDataSource(dataStore))
        assertEquals(ThemeMode.LIGHT, repo.themeMode.first())
    }

    private fun createRepository(scope: CoroutineScope): ThemeRepository {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { tempFolder.newFile("theme_${System.nanoTime()}.preferences_pb") },
        )
        return OfflineThemeRepository(ThemePreferencesDataSource(dataStore))
    }
}
