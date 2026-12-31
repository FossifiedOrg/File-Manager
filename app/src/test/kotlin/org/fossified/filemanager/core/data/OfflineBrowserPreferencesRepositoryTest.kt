package org.fossified.filemanager.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.fossified.filemanager.core.datastore.BrowserPreferencesDataSource
import org.fossified.filemanager.core.model.BrowserViewMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OfflineBrowserPreferencesRepositoryTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun defaultsToListViewWhenUnset() = runTest {
        val repo = createRepository(backgroundScope)
        assertEquals(BrowserViewMode.LIST, repo.viewMode.first())
    }

    @Test
    fun persistsListAndGridViewModes() = runTest {
        val repo = createRepository(backgroundScope)

        repo.setViewMode(BrowserViewMode.GRID)
        assertEquals(BrowserViewMode.GRID, repo.viewMode.first())

        repo.setViewMode(BrowserViewMode.LIST)
        assertEquals(BrowserViewMode.LIST, repo.viewMode.first())
    }

    @Test
    fun fallsBackToListOnUnknownStoredValue() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { tempFolder.newFile("corrupt_browser.preferences_pb") },
        )
        dataStore.edit { prefs ->
            prefs[BrowserPreferencesDataSource.VIEW_MODE_KEY] = "legacy_masonry"
        }
        val repo = OfflineBrowserPreferencesRepository(BrowserPreferencesDataSource(dataStore))
        assertEquals(BrowserViewMode.LIST, repo.viewMode.first())
    }

    private fun createRepository(scope: CoroutineScope): BrowserPreferencesRepository {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { tempFolder.newFile("browser_${System.nanoTime()}.preferences_pb") },
        )
        return OfflineBrowserPreferencesRepository(BrowserPreferencesDataSource(dataStore))
    }
}
