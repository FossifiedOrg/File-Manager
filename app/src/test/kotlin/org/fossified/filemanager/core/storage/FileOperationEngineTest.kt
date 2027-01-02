package org.fossified.filemanager.core.storage

import java.io.File
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.fossified.filemanager.core.common.AppDispatchers
import org.fossified.filemanager.core.model.ConflictStrategy
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.model.FileOperationType
import org.fossified.filemanager.core.security.PathValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileOperationEngineTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private val syncDispatchers = AppDispatchers(
        io = Dispatchers.Unconfined,
        default = Dispatchers.Unconfined,
        main = Dispatchers.Unconfined,
    )

    private val engine = FileOperationEngine(
        dispatchers = syncDispatchers,
        freeSpaceProvider = { 100L * 1024L * 1024L },
    )

    private fun entryOf(file: File) = FileEntry(
        name = file.name,
        path = file.path,
        isDirectory = file.isDirectory,
        sizeBytes = if (file.isDirectory) 0L else file.length(),
        lastModifiedMillis = file.lastModified(),
    )

    @Test
    fun deletesSingleAndRecursiveAndSkipsProtectedAndroid() = runTest {
        val root = tempFolder.newFolder("vol")
        val androidDir = File(root, "Android").apply { mkdirs() }
        val nested = File(root, "Stuff/Sub").apply { mkdirs() }
        val innerFile = File(nested, "data.txt").apply { writeText("hello") }
        val singleFile = File(root, "temp.txt").apply { writeText("bye") }

        val result = engine.deleteEntries(
            items = listOf(entryOf(androidDir), entryOf(File(root, "Stuff")), entryOf(singleFile)),
            volumeRootPath = root.path,
        )

        assertEquals(2, result.succeededCount)
        assertEquals(1, result.skippedCount)
        assertTrue(androidDir.exists())
        assertFalse(innerFile.exists())
        assertFalse(File(root, "Stuff").exists())
        assertFalse(singleFile.exists())
    }

    @Test
    fun renamesValidRejectsDuplicateAndHandlesCaseOnly() = runTest {
        val root = tempFolder.newFolder("vol_rename")
        val a = File(root, "alpha.txt").apply { writeText("a") }
        val b = File(root, "beta.txt").apply { writeText("b") }

        val dupResult = engine.renameEntry(entryOf(a), "BETA.txt", root.path)
        assertTrue(dupResult.hasFailures)
        assertTrue(a.exists())
        assertTrue(b.exists())

        val okResult = engine.renameEntry(entryOf(a), "gamma.txt", root.path)
        assertFalse(okResult.hasFailures)
        assertFalse(a.exists())
        assertTrue(File(root, "gamma.txt").exists())

        val caseResult = engine.renameEntry(entryOf(File(root, "gamma.txt")), "Gamma.txt", root.path)
        assertFalse(caseResult.hasFailures)
        assertTrue(File(root, "Gamma.txt").exists())
    }

    @Test
    fun copiesNestedFolderAndResolvesConflicts() = runTest {
        val root = tempFolder.newFolder("vol_copy")
        val srcDir = File(root, "Source").apply { mkdirs() }
        val srcFile = File(srcDir, "doc.txt").apply { writeText("new-content") }
        val dstDir = File(root, "Dest").apply { mkdirs() }
        val existingDst = File(dstDir, "doc.txt").apply { writeText("old-content") }

        // Keep both
        val keepBoth = engine.copyOrMoveEntries(
            operationType = FileOperationType.COPY,
            items = listOf(entryOf(srcFile)),
            sourceVolumeRoot = root.path,
            destinationDirPath = dstDir.path,
            destinationVolumeRoot = root.path,
            onConflict = { ConflictDecision(ConflictStrategy.KEEP_BOTH, applyToAll = false) },
        )
        assertEquals(1, keepBoth.succeededCount)
        assertEquals("old-content", existingDst.readText())
        assertEquals("new-content", File(dstDir, "doc (1).txt").readText())

        // Skip
        val skip = engine.copyOrMoveEntries(
            operationType = FileOperationType.COPY,
            items = listOf(entryOf(srcFile)),
            sourceVolumeRoot = root.path,
            destinationDirPath = dstDir.path,
            destinationVolumeRoot = root.path,
            onConflict = { ConflictDecision(ConflictStrategy.SKIP, applyToAll = true) },
        )
        assertEquals(1, skip.skippedCount)

        // Replace
        val replace = engine.copyOrMoveEntries(
            operationType = FileOperationType.COPY,
            items = listOf(entryOf(srcFile)),
            sourceVolumeRoot = root.path,
            destinationDirPath = dstDir.path,
            destinationVolumeRoot = root.path,
            onConflict = { ConflictDecision(ConflictStrategy.REPLACE, applyToAll = false) },
        )
        assertEquals(1, replace.succeededCount)
        assertEquals("new-content", existingDst.readText())
    }

    @Test
    fun rejectsMovingFolderIntoItselfAndBlocksProtectedDestination() = runTest {
        val root = tempFolder.newFolder("vol_move")
        val parent = File(root, "Parent").apply { mkdirs() }
        val child = File(parent, "Child").apply { mkdirs() }
        val android = File(root, "Android").apply { mkdirs() }

        val intoChild = engine.copyOrMoveEntries(
            operationType = FileOperationType.MOVE,
            items = listOf(entryOf(parent)),
            sourceVolumeRoot = root.path,
            destinationDirPath = child.path,
            destinationVolumeRoot = root.path,
            onConflict = { ConflictDecision(ConflictStrategy.SKIP, false) },
        )
        assertTrue(intoChild.hasFailures)
        assertTrue(parent.exists())

        val intoAndroid = engine.copyOrMoveEntries(
            operationType = FileOperationType.COPY,
            items = listOf(entryOf(parent)),
            sourceVolumeRoot = root.path,
            destinationDirPath = android.path,
            destinationVolumeRoot = root.path,
            onConflict = { ConflictDecision(ConflictStrategy.SKIP, false) },
        )
        assertEquals(PathValidator.SYSTEM_DIR_WARNING_MESSAGE, intoAndroid.message)
    }

    @Test
    fun movesAcrossDistinctRootsCopyVerifyDelete() = runTest {
        val phoneRoot = tempFolder.newFolder("phone")
        val sdRoot = tempFolder.newFolder("sdcard")
        val src = File(phoneRoot, "movie.mp4").apply { writeBytes(ByteArray(1024) { 42 }) }

        val result = engine.copyOrMoveEntries(
            operationType = FileOperationType.MOVE,
            items = listOf(entryOf(src)),
            sourceVolumeRoot = phoneRoot.path,
            destinationDirPath = sdRoot.path,
            destinationVolumeRoot = sdRoot.path,
            onConflict = { ConflictDecision(ConflictStrategy.SKIP, false) },
        )

        assertEquals(1, result.succeededCount)
        assertFalse(src.exists())
        val moved = File(sdRoot, "movie.mp4")
        assertTrue(moved.exists())
        assertEquals(1024L, moved.length())
        assertEquals(mapOf(src.path to moved.path), result.renamedMapping)
    }

    @Test
    fun compressesFilesAndFoldersIntoValidSafeZip() = runTest {
        val root = tempFolder.newFolder("vol_zip")
        val folder = File(root, "Docs").apply { mkdirs() }
        File(folder, "notes.txt").apply { writeText("hello zip") }
        val extra = File(root, "top.txt").apply { writeText("top") }

        val result = engine.compressToZip(
            items = listOf(entryOf(folder), entryOf(extra)),
            destinationDirPath = root.path,
            rawArchiveName = "Bundle",
            volumeRootPath = root.path,
        )

        assertFalse(result.hasFailures)
        val zipFile = File(root, "Bundle.zip")
        assertTrue(zipFile.exists())

        ZipFile(zipFile).use { zf ->
            val names = zf.entries().toList().map { it.name }.toSet()
            assertTrue(names.none { it.startsWith("/") || it.contains("..") })
            assertTrue("Docs/notes.txt" in names)
            assertTrue("top.txt" in names)
            val content = zf.getInputStream(zf.getEntry("Docs/notes.txt")).bufferedReader().readText()
            assertEquals("hello zip", content)
        }
    }

    @Test
    fun inspectsSingleAndMultipleDetailsAccurately() = runTest {
        val root = tempFolder.newFolder("vol_details")
        val dir = File(root, "Folder").apply { mkdirs() }
        val sub = File(dir, "Sub").apply { mkdirs() }
        File(dir, "a.bin").apply { writeBytes(ByteArray(300)) }
        File(sub, "b.bin").apply { writeBytes(ByteArray(700)) }

        val folderInfo = engine.inspectDetails(listOf(entryOf(dir)), root.path)
        assertFalse(folderInfo.isMultiple)
        assertEquals(1000L, folderInfo.sizeBytes)
        assertEquals(2, folderInfo.fileCount)
        assertEquals(1, folderInfo.folderCount)

        val multiInfo = engine.inspectDetails(
            listOf(entryOf(File(dir, "a.bin")), entryOf(sub)),
            root.path,
        )
        assertTrue(multiInfo.isMultiple)
        assertEquals(1000L, multiInfo.sizeBytes)
    }
}
