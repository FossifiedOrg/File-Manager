package org.fossified.filemanager.core.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FileThumbnailLoaderTest {
    @Test
    fun detectsImagePdfAndApkThumbnailKinds() {
        assertEquals(ThumbnailKind.IMAGE, FileThumbnailLoader.kindForFile("wallpaper.JPG", isDirectory = false))
        assertEquals(ThumbnailKind.IMAGE, FileThumbnailLoader.kindForFile("shot.png", isDirectory = false))
        assertEquals(ThumbnailKind.IMAGE, FileThumbnailLoader.kindForFile("pic.webp", isDirectory = false))
        assertEquals(ThumbnailKind.IMAGE, FileThumbnailLoader.kindForFile("photo.heic", isDirectory = false))
        assertEquals(ThumbnailKind.PDF, FileThumbnailLoader.kindForFile("invoice.pdf", isDirectory = false))
        assertEquals(ThumbnailKind.APK, FileThumbnailLoader.kindForFile("app-release.apk", isDirectory = false))

        assertNull(FileThumbnailLoader.kindForFile("folder.jpg", isDirectory = true))
        assertNull(FileThumbnailLoader.kindForFile("notes.txt", isDirectory = false))
        assertNull(FileThumbnailLoader.kindForFile("archive.zip", isDirectory = false))
        assertNull(FileThumbnailLoader.kindForFile(".megaignore", isDirectory = false))
    }

    @Test
    fun calculatesPowerOfTwoSampleSizeSafely() {
        assertEquals(1, FileThumbnailLoader.calculateInSampleSize(128, 128, 128))
        assertEquals(1, FileThumbnailLoader.calculateInSampleSize(256, 256, 192))
        assertEquals(8, FileThumbnailLoader.calculateInSampleSize(4000, 3000, 200))
        assertEquals(16, FileThumbnailLoader.calculateInSampleSize(4000, 4000, 128))
    }

    @Test
    fun buildsCacheKeyWithPathTimestampAndSize() {
        val k1 = FileThumbnailLoader.buildCacheKey("/vol/a.jpg", 1000L, 128)
        val k2 = FileThumbnailLoader.buildCacheKey("/vol/a.jpg", 2000L, 128)
        val k3 = FileThumbnailLoader.buildCacheKey("/vol/a.jpg", 1000L, 256)
        assertEquals(k1, FileThumbnailLoader.buildCacheKey("/vol/a.jpg", 1000L, 128))
        assert(k1 != k2)
        assert(k1 != k3)
    }
}
