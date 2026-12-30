package org.fossified.filemanager.core.storage

import android.os.Build
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import org.fossified.filemanager.core.model.DirectoryResult
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.security.PathValidator

/**
 * Direct filesystem data source for reading directories and counting children off the main thread.
 */
class FileSystemDataSource(
    private val sdkInt: Int = Build.VERSION.SDK_INT,
) {
    private val childCountCache = ConcurrentHashMap<String, CachedCount>()

    fun listDirectory(
        directoryPath: String,
        allowedRootPath: String,
        showHidden: Boolean = true,
    ): DirectoryResult {
        val resolved = PathValidator.resolveWithinRoot(directoryPath, allowedRootPath)
            ?: return DirectoryResult.Error(directoryPath, "Path is outside the selected storage volume.")

        if (sdkInt >= Build.VERSION_CODES.R && PathValidator.isAndroidRestrictedPath(resolved.path)) {
            return DirectoryResult.Restricted(resolved.path)
        }

        if (!resolved.exists()) {
            return DirectoryResult.NotFound(resolved.path)
        }
        if (!resolved.isDirectory) {
            return DirectoryResult.Error(resolved.path, "Selected path is not a folder.")
        }

        val rawFiles = try {
            resolved.listFiles()
        } catch (_: SecurityException) {
            return if (sdkInt >= Build.VERSION_CODES.R && PathValidator.isAndroidRestrictedPath(resolved.path)) {
                DirectoryResult.Restricted(resolved.path)
            } else {
                DirectoryResult.PermissionDenied
            }
        }

        if (rawFiles == null) {
            return if (sdkInt >= Build.VERSION_CODES.R && PathValidator.isAndroidRestrictedPath(resolved.path)) {
                DirectoryResult.Restricted(resolved.path)
            } else {
                DirectoryResult.Error(resolved.path, "Unable to read this folder.")
            }
        }

        val entries = rawFiles
            .asSequence()
            .filter { file -> showHidden || !file.name.startsWith('.') }
            .map { file ->
                val isDir = file.isDirectory
                val lastMod = file.lastModified()
                val cachedCount = if (isDir) {
                    lookupCachedCount(file.path, lastMod, showHidden)
                } else {
                    null
                }
                FileEntry(
                    name = file.name,
                    path = file.path,
                    isDirectory = isDir,
                    sizeBytes = if (isDir) 0L else file.length().coerceAtLeast(0L),
                    lastModifiedMillis = lastMod,
                    childCount = cachedCount,
                )
            }
            .sortedWith(DEFAULT_COMPARATOR)
            .toList()

        return DirectoryResult.Success(path = resolved.path, entries = entries)
    }

    /** Counts direct entries inside [directoryPath] and caches by `(path, lastModified, showHidden)`. */
    fun countDirectChildren(
        directoryPath: String,
        allowedRootPath: String,
        showHidden: Boolean = true,
    ): Int? {
        val resolved = PathValidator.resolveWithinRoot(directoryPath, allowedRootPath) ?: return null
        if (sdkInt >= Build.VERSION_CODES.R && PathValidator.isAndroidRestrictedPath(resolved.path)) {
            return null
        }
        val lastMod = resolved.lastModified()
        lookupCachedCount(resolved.path, lastMod, showHidden)?.let { return it }

        val count = try {
            val names = resolved.list() ?: return null
            if (showHidden) {
                names.size
            } else {
                names.count { !it.startsWith('.') }
            }
        } catch (_: SecurityException) {
            null
        }

        if (count != null) {
            childCountCache[cacheKey(resolved.path, showHidden)] = CachedCount(lastMod, count)
        }
        return count
    }

    private fun lookupCachedCount(path: String, lastModified: Long, showHidden: Boolean): Int? {
        val cached = childCountCache[cacheKey(path, showHidden)] ?: return null
        return if (cached.lastModified == lastModified) cached.count else null
    }

    private fun cacheKey(path: String, showHidden: Boolean): String = "$showHidden|$path"

    private data class CachedCount(
        val lastModified: Long,
        val count: Int,
    )

    companion object {
        /** Folders first, then case-insensitive natural numeric order (e.g., `file2` before `file10`). */
        val DEFAULT_COMPARATOR: Comparator<FileEntry> = Comparator { a, b ->
            when {
                a.isDirectory && !b.isDirectory -> -1
                !a.isDirectory && b.isDirectory -> 1
                else -> compareNaturalIgnoreCase(a.name, b.name)
            }
        }

        internal fun compareNaturalIgnoreCase(a: String, b: String): Int {
            var i = 0
            var j = 0
            while (i < a.length && j < b.length) {
                val ca = a[i]
                val cb = b[j]
                if (ca.isDigit() && cb.isDigit()) {
                    val startA = i
                    val startB = j
                    while (i < a.length && a[i].isDigit()) i++
                    while (j < b.length && b[j].isDigit()) j++
                    val numA = a.substring(startA, i).trimStart('0').ifEmpty { "0" }
                    val numB = b.substring(startB, j).trimStart('0').ifEmpty { "0" }
                    if (numA.length != numB.length) return numA.length - numB.length
                    val cmp = numA.compareTo(numB)
                    if (cmp != 0) return cmp
                } else {
                    val cmp = ca.lowercaseChar().compareTo(cb.lowercaseChar())
                    if (cmp != 0) return cmp
                    i++
                    j++
                }
            }
            return a.length - b.length
        }
    }
}
