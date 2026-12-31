package org.fossified.filemanager.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class BrowserViewModeTest {
    @Test
    fun defaultIsList() {
        assertEquals(BrowserViewMode.LIST, BrowserViewMode.DEFAULT)
    }

    @Test
    fun storageKeysAreUniqueAndRoundTrip() {
        val keys = BrowserViewMode.entries.map { it.storageKey }
        assertEquals(keys.size, keys.toSet().size)
        BrowserViewMode.entries.forEach { mode ->
            assertEquals(mode, BrowserViewMode.fromStorageKey(mode.storageKey))
        }
    }

    @Test
    fun unknownOrNullKeyFallsBackToDefault() {
        assertEquals(BrowserViewMode.LIST, BrowserViewMode.fromStorageKey(null))
        assertEquals(BrowserViewMode.LIST, BrowserViewMode.fromStorageKey(""))
        assertEquals(BrowserViewMode.LIST, BrowserViewMode.fromStorageKey("carousel"))
    }

    @Test
    fun toggledSwitchesBetweenListAndGrid() {
        assertEquals(BrowserViewMode.GRID, BrowserViewMode.LIST.toggled())
        assertEquals(BrowserViewMode.LIST, BrowserViewMode.GRID.toggled())
    }
}
