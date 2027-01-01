package org.fossified.filemanager.core.storage

import android.os.Build
import java.io.File
import org.fossified.filemanager.core.model.AppFolderBadge
import org.fossified.filemanager.core.model.BrowserDisplayMode
import org.fossified.filemanager.core.model.DirectoryResult
import org.fossified.filemanager.core.model.FileCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileSystemDataSourceTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun listsFoldersFirstThenFilesInNaturalOrder() {
        val root = tempFolder.newFolder("vol")
        File(root, "DCIM").mkdir()
        File(root, ".hidden").mkdir()
        File(root, "cache").mkdir()
        File(root, "Alarms").mkdir()
        File(root, "file10.txt").writeText("ten")
        File(root, "file2.txt").writeText("two")
        File(root, "binary64.bin").writeBytes(ByteArray(256))

        val ds = FileSystemDataSource(sdkInt = Build.VERSION_CODES.R)
        val result = ds.listDirectory(root.path, root.path, showHidden = true)

        assertTrue(result is DirectoryResult.Success)
        val names = (result as DirectoryResult.Success).entries.map { it.name }
        assertEquals(
            listOf(".hidden", "Alarms", "cache", "DCIM", "binary64.bin", "file2.txt", "file10.txt"),
            names,
        )
        assertEquals(FileCategory.UNKNOWN, result.entries.first { it.name == "binary64.bin" }.category)
        assertEquals(256L, result.entries.first { it.name == "binary64.bin" }.sizeBytes)
    }

    @Test
    fun countsDirectChildrenAndCachesResult() {
        val root = tempFolder.newFolder("vol")
        val sub = File(root, "Pictures").apply { mkdir() }
        File(sub, "a.jpg").writeText("1")
        File(sub, "b.jpg").writeText("2")
        File(sub, ".nomedia").writeText("")

        val ds = FileSystemDataSource(sdkInt = Build.VERSION_CODES.R)
        assertEquals(3, ds.countDirectChildren(sub.path, root.path, showHidden = true))
        assertEquals(2, ds.countDirectChildren(sub.path, root.path, showHidden = false))
    }

    @Test
    fun blocksPathTraversalOutsideRoot() {
        val root = tempFolder.newFolder("vol")
        val other = tempFolder.newFolder("other")
        val ds = FileSystemDataSource(sdkInt = Build.VERSION_CODES.R)

        val result = ds.listDirectory(other.path, root.path)
        assertTrue(result is DirectoryResult.Error)
        assertNull(ds.countDirectChildren(other.path, root.path))
    }

    @Test
    fun reportsRestrictedForAndroidDataOnApi30Plus() {
        val root = tempFolder.newFolder("vol")
        val restricted = File(root, "Android/data").apply { mkdirs() }
        val ds = FileSystemDataSource(sdkInt = Build.VERSION_CODES.R)

        val result = ds.listDirectory(restricted.path, root.path)
        assertTrue(result is DirectoryResult.Restricted)
    }

    @Test
    fun reportsNotFoundForMissingDirectory() {
        val root = tempFolder.newFolder("vol")
        val ds = FileSystemDataSource(sdkInt = Build.VERSION_CODES.R)

        val result = ds.listDirectory("${root.path}/does_not_exist", root.path)
        assertTrue(result is DirectoryResult.NotFound)
    }

    @Test
    fun featuredModeFiltersRootToCuratedFoldersAndVisibleFiles() {
        val root = tempFolder.newFolder("vol")
        listOf("DCIM", "Documents", "Download", "Movies", "Music", "Pictures", "Alarms", "Android", ".hidden").forEach {
            File(root, it).mkdir()
        }
        File(root, "Camera.zip").writeText("zip")
        File(root, ".secret").writeText("hid")

        val ds = FileSystemDataSource(sdkInt = Build.VERSION_CODES.R)
        val result = ds.listDirectory(root.path, root.path, displayMode = BrowserDisplayMode.FEATURED)

        assertTrue(result is DirectoryResult.Success)
        val names = (result as DirectoryResult.Success).entries.map { it.name }
        assertEquals(
            listOf("DCIM", "Documents", "Download", "Movies", "Music", "Pictures", "Camera.zip"),
            names,
        )
    }

    @Test
    fun appModeDiscoversNonEmptyKnownAndMediaAppFolders() {
        val root = tempFolder.newFolder("vol")
        File(root, "DCIM/Camera").apply { mkdirs() }.let {
            File(it, "img1.jpg").writeText("1")
            File(it, "img2.jpg").writeText("2")
        }
        File(root, "Pictures/Screenshots").apply { mkdirs() }.let {
            File(it, "s1.png").writeText("1")
        }
        File(root, "Music").mkdir() // Empty -> excluded
        File(root, "Android/media/com.whatsapp/WhatsApp").apply { mkdirs() }.let {
            File(it, "msg.jpg").writeText("1")
        }

        val ds = FileSystemDataSource(sdkInt = Build.VERSION_CODES.R)
        val result = ds.listAppFolders(root.path)

        assertTrue(result is DirectoryResult.Success)
        val entries = (result as DirectoryResult.Success).entries
        val byName = entries.associateBy { it.name }
        assertEquals(2, byName["Albums"]?.childCount)
        assertEquals(AppFolderBadge.ALBUMS, byName["Albums"]?.appBadge)
        assertEquals(1, byName["Screenshots"]?.childCount)
        assertEquals(AppFolderBadge.SCREENSHOTS, byName["Screenshots"]?.appBadge)
        assertEquals(1, byName["WhatsApp"]?.childCount)
        assertEquals(AppFolderBadge.WHATSAPP, byName["WhatsApp"]?.appBadge)
        assertNull(byName["Music"])
    }
}
