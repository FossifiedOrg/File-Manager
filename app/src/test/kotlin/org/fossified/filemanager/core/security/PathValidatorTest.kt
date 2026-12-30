package org.fossified.filemanager.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PathValidatorTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun allowsRootAndNestedPathsInsideRoot() {
        val root = tempFolder.newFolder("storage")
        val child = tempFolder.newFolder("storage", "DCIM", "Camera")

        assertEquals(root.canonicalFile, PathValidator.resolveWithinRoot(root.path, root.path))
        assertEquals(child.canonicalFile, PathValidator.resolveWithinRoot(child.path, root.path))
        assertNotNull(PathValidator.resolveWithinRoot("${root.path}/DCIM/../DCIM/Camera", root.path))
    }

    @Test
    fun rejectsTraversalAndPrefixLookalikeOutsideRoot() {
        val root = tempFolder.newFolder("storage")
        val sibling = tempFolder.newFolder("storage2")

        assertNull(PathValidator.resolveWithinRoot("${root.path}/../storage2", root.path))
        assertNull(PathValidator.resolveWithinRoot(sibling.path, root.path))
        assertNull(PathValidator.resolveWithinRoot("${root.path}\u0000evil", root.path))
        assertNull(PathValidator.resolveWithinRoot("", root.path))
    }

    @Test
    fun detectsAndroidRestrictedPaths() {
        assertTrue(PathValidator.isAndroidRestrictedPath("/storage/emulated/0/Android/data"))
        assertTrue(PathValidator.isAndroidRestrictedPath("/storage/emulated/0/Android/data/com.example/files"))
        assertTrue(PathValidator.isAndroidRestrictedPath("/storage/5442-17FA/Android/obb"))
        assertFalse(PathValidator.isAndroidRestrictedPath("/storage/emulated/0/Android"))
        assertFalse(PathValidator.isAndroidRestrictedPath("/storage/emulated/0/Android/media"))
        assertFalse(PathValidator.isAndroidRestrictedPath("/storage/emulated/0/data"))
    }
}
