package org.fossified.filemanager.core.security

import java.io.File
import java.io.IOException

/**
 * Guards filesystem operations against path traversal (`..`), null bytes,
 * and escaping outside allowed mounted storage volume roots.
 */
object PathValidator {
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
}
