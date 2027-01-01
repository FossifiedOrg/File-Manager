package org.fossified.filemanager.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class BrowserDisplayModeTest {
    @Test
    fun defaultsAreSystemAndByItemCount() {
        assertEquals(BrowserDisplayMode.SYSTEM, BrowserDisplayMode.DEFAULT)
        assertEquals(BrowserAppSortOption.BY_ITEM_COUNT, BrowserAppSortOption.DEFAULT)
    }

    @Test
    fun displayModeKeysRoundTripAndFallback() {
        val keys = BrowserDisplayMode.entries.map { it.storageKey }
        assertEquals(keys.size, keys.toSet().size)
        BrowserDisplayMode.entries.forEach { mode ->
            assertEquals(mode, BrowserDisplayMode.fromStorageKey(mode.storageKey))
        }
        assertEquals(BrowserDisplayMode.SYSTEM, BrowserDisplayMode.fromStorageKey(null))
        assertEquals(BrowserDisplayMode.SYSTEM, BrowserDisplayMode.fromStorageKey("unknown"))
    }

    @Test
    fun appSortOptionKeysRoundTripAndFallback() {
        val keys = BrowserAppSortOption.entries.map { it.storageKey }
        assertEquals(keys.size, keys.toSet().size)
        BrowserAppSortOption.entries.forEach { opt ->
            assertEquals(opt, BrowserAppSortOption.fromStorageKey(opt.storageKey))
        }
        assertEquals(BrowserAppSortOption.BY_ITEM_COUNT, BrowserAppSortOption.fromStorageKey("bad"))
    }

    @Test
    fun sortsAppFoldersByItemCountAndByName() {
        val apps = listOf(
            FileEntry("Instagram", "/ig", true, 0L, 0L, childCount = 11),
            FileEntry("Albums", "/dcim", true, 0L, 0L, childCount = 746),
            FileEntry("Screenshots", "/ss", true, 0L, 0L, childCount = 101),
        )
        assertEquals(
            listOf("Albums", "Screenshots", "Instagram"),
            FileEntrySorter.sortAppFolders(apps, BrowserAppSortOption.BY_ITEM_COUNT).map { it.name },
        )
        assertEquals(
            listOf("Albums", "Instagram", "Screenshots"),
            FileEntrySorter.sortAppFolders(apps, BrowserAppSortOption.BY_NAME).map { it.name },
        )
    }
}
