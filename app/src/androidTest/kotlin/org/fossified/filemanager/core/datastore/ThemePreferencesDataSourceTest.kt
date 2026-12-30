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
import org.fossified.filemanager.core.model.ThemeMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemePreferencesDataSourceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val testFiles = mutableListOf<File>()

    @After
    fun tearDown() {
        testFiles.forEach { it.delete() }
    }

    @Test
    fun persistsAcrossReadsOnDevice() = runTest {
        val file = context.preferencesDataStoreFile("test_theme_${System.nanoTime()}").also {
            testFiles += it
        }
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { file },
        )
        val dataSource = ThemePreferencesDataSource(dataStore)

        assertEquals(ThemeMode.LIGHT, dataSource.themeMode.first())

        dataSource.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, dataSource.themeMode.first())

        dataSource.setThemeMode(ThemeMode.AMOLED)
        assertEquals(ThemeMode.AMOLED, dataSource.themeMode.first())

        dataSource.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, dataSource.themeMode.first())
    }

    @Test
    fun applicationProvidesThemeRepository() {
        val app = context as FileManagerApp
        assertNotNull(app.themeRepository)
    }
}
