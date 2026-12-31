package org.fossified.filemanager.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.fossified.filemanager.FileManagerApp
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.BrowserViewMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BrowserPreferencesDataSourceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val testFiles = mutableListOf<File>()

    @After
    fun tearDown() {
        testFiles.forEach { it.delete() }
    }

    @Test
    fun persistsViewModeAcrossReadsOnDevice() = runTest {
        val file = context.preferencesDataStoreFile("test_browser_${System.nanoTime()}").also {
            testFiles += it
        }
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { file },
        )
        val dataSource = BrowserPreferencesDataSource(dataStore)

        assertEquals(BrowserViewMode.LIST, dataSource.viewMode.first())

        dataSource.setViewMode(BrowserViewMode.GRID)
        assertEquals(BrowserViewMode.GRID, dataSource.viewMode.first())

        dataSource.setViewMode(BrowserViewMode.LIST)
        assertEquals(BrowserViewMode.LIST, dataSource.viewMode.first())

        assertEquals(BrowserSortOption.BY_NAME, dataSource.sortOption.first())
        dataSource.setSortOption(BrowserSortOption.NEWEST_FIRST)
        assertEquals(BrowserSortOption.NEWEST_FIRST, dataSource.sortOption.first())
    }

    @Test
    fun applicationProvidesBrowserPreferencesRepository() {
        val app = context as FileManagerApp
        assertNotNull(app.browserPreferencesRepository)
    }
}
