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

    @Test
    fun detectsSystemProtectedPaths() {
        val root = "/storage/emulated/0"
        assertTrue(PathValidator.isSystemProtectedPath("$root/Android", root))
        assertTrue(PathValidator.isSystemProtectedPath("$root/Android/data", root))
        assertTrue(PathValidator.isSystemProtectedPath("$root/Android/data/com.foo", root))
        assertTrue(PathValidator.isSystemProtectedPath("$root/Android/obb/com.foo", root))
        assertTrue(PathValidator.isSystemProtectedPath("$root/LOST.DIR", root))
        assertTrue(PathValidator.isSystemProtectedPath("$root/System Volume Information", root))
        assertTrue(PathValidator.isSystemProtectedPath(root, root))

        assertFalse(PathValidator.isSystemProtectedPath("$root/Android/media", root))
        assertFalse(PathValidator.isSystemProtectedPath("$root/Android/media/com.whatsapp", root))
        assertFalse(PathValidator.isSystemProtectedPath("$root/DCIM", root))
        assertFalse(PathValidator.isSystemProtectedPath("$root/Download", root))
        assertFalse(PathValidator.isSystemProtectedPath("$root/DCIM/Android", root))
    }

    @Test
    fun checksSameOrDescendantSafely() {
        val root = tempFolder.newFolder("vol")
        val parent = tempFolder.newFolder("vol", "Folder")
        val child = tempFolder.newFolder("vol", "Folder", "Sub")
        val lookalike = tempFolder.newFolder("vol", "Folder2")

        assertTrue(PathValidator.isSameOrDescendant(parent.path, parent.path))
        assertTrue(PathValidator.isSameOrDescendant(child.path, parent.path))
        assertFalse(PathValidator.isSameOrDescendant(lookalike.path, parent.path))
        assertFalse(PathValidator.isSameOrDescendant(root.path, parent.path))
    }

    @Test
    fun resolvesChildSafeAndRejectsTraversal() {
        val root = tempFolder.newFolder("safeRoot")
        val parent = tempFolder.newFolder("safeRoot", "docs")

        assertNotNull(PathValidator.resolveChildSafe(parent, "file.txt", root.path))
        assertNull(PathValidator.resolveChildSafe(parent, "../evil.txt", root.path))
        assertNull(PathValidator.resolveChildSafe(parent, "sub/file.txt", root.path))
        assertNull(PathValidator.resolveChildSafe(parent, ".", root.path))
        assertNull(PathValidator.resolveChildSafe(parent, "..", root.path))
    }
}
