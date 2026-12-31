package org.fossified.filemanager.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class FileEntrySorterTest {
    private val sampleEntries = listOf(
        FileEntry("file10.txt", "/file10.txt", false, 500L, 3_000L),
        FileEntry("Alpha", "/Alpha", true, 0L, 2_000L),
        FileEntry("photo.jpg", "/photo.jpg", false, 1_000L, 1_000L),
        FileEntry(".nomedia", "/.nomedia", false, 0L, 4_000L),
        FileEntry("beta", "/beta", true, 0L, 5_000L),
        FileEntry("file2.txt", "/file2.txt", false, 200L, 2_500L),
        FileEntry("app.apk", "/app.apk", false, 2_000L, 500L),
        FileEntry("README", "/README", false, 300L, 1_500L),
    )

    @Test
    fun sortsByNameWithFoldersFirstAndNaturalNumbers() {
        val names = FileEntrySorter.sort(sampleEntries, BrowserSortOption.BY_NAME).map { it.name }
        assertEquals(
            listOf("Alpha", "beta", ".nomedia", "app.apk", "file2.txt", "file10.txt", "photo.jpg", "README"),
            names,
        )
    }

    @Test
    fun sortsByTypeWithExtensionlessFilesLast() {
        val names = FileEntrySorter.sort(sampleEntries, BrowserSortOption.BY_TYPE).map { it.name }
        assertEquals(
            listOf("Alpha", "beta", "app.apk", "photo.jpg", "file2.txt", "file10.txt", ".nomedia", "README"),
            names,
        )
    }

    @Test
    fun sortsSmallestFirstKeepingFoldersFirst() {
        val names = FileEntrySorter.sort(sampleEntries, BrowserSortOption.SMALLEST_FIRST).map { it.name }
        assertEquals(
            listOf("Alpha", "beta", ".nomedia", "file2.txt", "README", "file10.txt", "photo.jpg", "app.apk"),
            names,
        )
    }

    @Test
    fun sortsLargestFirstKeepingFoldersFirst() {
        val names = FileEntrySorter.sort(sampleEntries, BrowserSortOption.LARGEST_FIRST).map { it.name }
        assertEquals(
            listOf("Alpha", "beta", "app.apk", "photo.jpg", "file10.txt", "README", "file2.txt", ".nomedia"),
            names,
        )
    }

    @Test
    fun sortsOldestFirstForFoldersAndFiles() {
        val names = FileEntrySorter.sort(sampleEntries, BrowserSortOption.OLDEST_FIRST).map { it.name }
        assertEquals(
            listOf("Alpha", "beta", "app.apk", "photo.jpg", "README", "file2.txt", "file10.txt", ".nomedia"),
            names,
        )
    }

    @Test
    fun sortsNewestFirstForFoldersAndFiles() {
        val names = FileEntrySorter.sort(sampleEntries, BrowserSortOption.NEWEST_FIRST).map { it.name }
        assertEquals(
            listOf("beta", "Alpha", ".nomedia", "file10.txt", "file2.txt", "README", "photo.jpg", "app.apk"),
            names,
        )
    }
}
