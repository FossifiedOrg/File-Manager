package org.fossified.filemanager.core.security

import java.io.File
import java.io.IOException

/**
 * Guards filesystem operations against path traversal (`..`), null bytes,
 * and escaping outside allowed mounted storage volume roots.
 */
object PathValidator {
    /**
     * Constant user-facing warning shown when a protected system directory operation is attempted.
     */
    const val SYSTEM_DIR_WARNING_MESSAGE =
        "Folders under the system directory do not support this operation"

    private val protectedRootNames = setOf(
        "android",
        "lost.dir",
        "system volume information",
    )

    /**
     * Resolves [targetPath] and verifies its canonical path equals or resides
     * strictly inside [allowedRootPath]. Returns `null` if invalid or unsafe.
     */
    fun resolveWithinRoot(
        targetPath: String,
        allowedRootPath: String,
    ): File? {
        if (targetPath.isBlank() || allowedRootPath.isBlank()) return null
        if (targetPath.contains('\u0000') || allowedRootPath.contains('\u0000')) return null
        return try {
            val root = File(allowedRootPath).canonicalFile
            val target = File(targetPath).canonicalFile
            val rootPrefix = root.path.trimEnd(File.separatorChar) + File.separatorChar
            if (target.path == root.path || target.path.startsWith(rootPrefix)) {
                target
            } else {
                null
            }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    /**
     * Returns true for Android 11+ (API 30+) OS-restricted app-private external directories
     * (`Android/data` and `Android/obb`) where direct access is blocked even with
     * `MANAGE_EXTERNAL_STORAGE`.
     */
    fun isAndroidRestrictedPath(path: String): Boolean {
        val normalized = path.replace('\\', '/').trimEnd('/')
        val segments = normalized.split('/')
        for (i in 0 until segments.size - 1) {
            if (segments[i] == "Android" && (segments[i + 1] == "data" || segments[i + 1] == "obb")) {
                return true
            }
        }
        return false
    }

    /**
     * Returns true for root system directories that must stay unchecked on Select All
     * and cannot be deleted, moved, renamed, or compressed directly:
     * `<volumeRoot>/Android`, `<volumeRoot>/Android/data` (and descendants),
     * `<volumeRoot>/Android/obb` (and descendants), `<volumeRoot>/LOST.DIR`,
     * and `<volumeRoot>/System Volume Information`.
     */
    fun isSystemProtectedPath(targetPath: String, volumeRootPath: String): Boolean {
        if (targetPath.isBlank() || volumeRootPath.isBlank()) return false
        if (isAndroidRestrictedPath(targetPath)) return true

        val root = volumeRootPath.replace('\\', '/').trimEnd('/')
        val target = targetPath.replace('\\', '/').trimEnd('/')
        if (root.isEmpty() || target.isEmpty()) return false
        if (target.equals(root, ignoreCase = true)) return true

        val prefix = "$root/"
        if (!target.startsWith(prefix, ignoreCase = true)) return false

        val relative = target.substring(prefix.length)
        val segments = relative.split('/').filter { it.isNotEmpty() }
        if (segments.isEmpty()) return true

        val first = segments[0].lowercase()
        return (first in protectedRootNames && segments.size == 1) ||
            first == "lost.dir" ||
            first == "system volume information"
    }

    /**
     * Returns true if [candidatePath] equals [parentPath] or resides anywhere beneath it.
     * Uses canonical path comparison to avoid prefix lookalikes (`/foo` vs `/foobar`).
     */
    fun isSameOrDescendant(candidatePath: String, parentPath: String): Boolean {
        if (candidatePath.isBlank() || parentPath.isBlank()) return false
        if (candidatePath.contains('\u0000') || parentPath.contains('\u0000')) return false
        return try {
            val parent = File(parentPath).canonicalFile.path.trimEnd(File.separatorChar)
            val candidate = File(candidatePath).canonicalFile.path.trimEnd(File.separatorChar)
            candidate == parent || candidate.startsWith("$parent${File.separatorChar}")
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    /**
     * Safely resolves a direct child [childName] inside [parentDir], rejecting path separators,
     * traversal segments, null bytes, and any canonical escape outside [allowedRootPath].
     */
    fun resolveChildSafe(
        parentDir: File,
        childName: String,
        allowedRootPath: String,
    ): File? {
        if (childName.isBlank() || childName == "." || childName == "..") return null
        if (childName.contains('/') || childName.contains('\\') || childName.contains('\u0000')) {
            return null
        }
        val safeParent = resolveWithinRoot(parentDir.path, allowedRootPath) ?: return null
        val candidate = File(safeParent, childName)
        return resolveWithinRoot(candidate.path, allowedRootPath)
    }
}
