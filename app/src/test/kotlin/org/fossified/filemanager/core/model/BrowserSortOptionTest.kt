package org.fossified.filemanager.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class BrowserSortOptionTest {
    @Test
    fun defaultIsByName() {
        assertEquals(BrowserSortOption.BY_NAME, BrowserSortOption.DEFAULT)
    }

    @Test
    fun labelsMatchExpectedMenuOrder() {
        assertEquals(
            listOf(
                "By name",
                "By type",
                "Smallest first",
                "Largest first",
                "Oldest first",
                "Newest first",
            ),
            BrowserSortOption.entries.map { it.label },
        )
    }

    @Test
    fun storageKeysAreUniqueAndRoundTrip() {
        val keys = BrowserSortOption.entries.map { it.storageKey }
        assertEquals(keys.size, keys.toSet().size)
        BrowserSortOption.entries.forEach { option ->
            assertEquals(option, BrowserSortOption.fromStorageKey(option.storageKey))
        }
    }

    @Test
    fun unknownOrNullKeyFallsBackToDefault() {
        assertEquals(BrowserSortOption.BY_NAME, BrowserSortOption.fromStorageKey(null))
        assertEquals(BrowserSortOption.BY_NAME, BrowserSortOption.fromStorageKey(""))
        assertEquals(BrowserSortOption.BY_NAME, BrowserSortOption.fromStorageKey("random"))
    }
}
