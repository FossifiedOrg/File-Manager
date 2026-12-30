package org.fossified.filemanager.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {
    @Test
    fun defaultIsLight() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.DEFAULT)
    }

    @Test
    fun storageKeysAreUniqueAndRoundTrip() {
        val keys = ThemeMode.entries.map { it.storageKey }
        assertEquals(keys.size, keys.toSet().size)
        ThemeMode.entries.forEach { mode ->
            assertEquals(mode, ThemeMode.fromStorageKey(mode.storageKey))
        }
    }

    @Test
    fun unknownOrNullKeyFallsBackToDefault() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorageKey(null))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorageKey(""))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorageKey("invalid_mode"))
    }

    @Test
    fun isDarkMatchesExpectedModes() {
        assertFalse(ThemeMode.LIGHT.isDark)
        assertTrue(ThemeMode.DARK.isDark)
        assertTrue(ThemeMode.AMOLED.isDark)
    }
}
