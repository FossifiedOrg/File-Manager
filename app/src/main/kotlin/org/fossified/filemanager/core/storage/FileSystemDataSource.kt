package org.fossified.filemanager.core.storage

import android.os.Build
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import org.fossified.filemanager.core.model.AppFolderBadge
import org.fossified.filemanager.core.model.BrowserDisplayMode
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.DirectoryResult
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.model.FileEntrySorter
import org.fossified.filemanager.core.security.PathValidator

/**
 * Direct filesystem data source for reading directories, Featured mode filtering,
 * App mode discovery, and cached child counting off the main thread.
 */
class FileSystemDataSource(
    private val sdkInt: Int = Build.VERSION.SDK_INT,
) {
    private val childCountCache = ConcurrentHashMap<String, CachedCount>()
    private val appFoldersCache = ConcurrentHashMap<String, CachedAppFolders>()

    fun listDirectory(
        directoryPath: String,
        allowedRootPath: String,
        showHidden: Boolean = true,
        displayMode: BrowserDisplayMode = BrowserDisplayMode.SYSTEM,
    ): DirectoryResult {
        val resolved = PathValidator.resolveWithinRoot(directoryPath, allowedRootPath)
            ?: return DirectoryResult.Error(directoryPath, "Path is outside the selected storage volume.")
        val rootResolved = PathValidator.resolveWithinRoot(allowedRootPath, allowedRootPath)
            ?: return DirectoryResult.Error(allowedRootPath, "Invalid storage volume root.")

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

        val isAtVolumeRoot = resolved.path == rootResolved.path
        val effectiveShowHidden = showHidden && displayMode == BrowserDisplayMode.SYSTEM
        val entries = ArrayList<FileEntry>(rawFiles.size)

        for (file in rawFiles) {
            val name = file.name
            if (!effectiveShowHidden && name.startsWith('.')) continue
            val isDir = file.isDirectory
            if (displayMode == BrowserDisplayMode.FEATURED && isAtVolumeRoot && isDir) {
                if (name.lowercase() !in FEATURED_ROOT_FOLDERS) continue
            }
            val lastMod = file.lastModified()
            val cachedCount = if (isDir) {
                lookupCachedCount(file.path, lastMod, effectiveShowHidden)
            } else {
                null
            }
            entries.add(
                FileEntry(
                    name = name,
                    path = file.path,
                    isDirectory = isDir,
                    sizeBytes = if (isDir) 0L else file.length().coerceAtLeast(0L),
                    lastModifiedMillis = lastMod,
                    childCount = cachedCount,
                ),
            )
        }

        if (entries.size > 1) {
            entries.sortWith(FileEntrySorter.comparatorFor(BrowserSortOption.DEFAULT))
        }
        return DirectoryResult.Success(path = resolved.path, entries = entries)
    }

    /**
     * Discovers non-empty app/media folders strictly within [allowedRootPath] for [BrowserDisplayMode.APP].
     * Never reads OS-restricted `Android/data` or `Android/obb`. Uses a short in-memory TTL cache
     * so mode toggles feel instant without sacrificing freshness.
     */
    fun listAppFolders(allowedRootPath: String): DirectoryResult {
        val rootResolved = PathValidator.resolveWithinRoot(allowedRootPath, allowedRootPath)
            ?: return DirectoryResult.Error(allowedRootPath, "Invalid storage volume root.")

        if (!rootResolved.exists()) {
            return DirectoryResult.NotFound(rootResolved.path)
        }
        if (!rootResolved.isDirectory) {
            return DirectoryResult.Error(rootResolved.path, "Selected path is not a folder.")
        }

        val now = System.currentTimeMillis()
        appFoldersCache[rootResolved.path]?.let { cached ->
            if (now - cached.cachedAtMillis < APP_FOLDERS_CACHE_TTL_MS) {
                return DirectoryResult.Success(path = rootResolved.path, entries = cached.entries)
            }
        }

        val results = mutableListOf<FileEntry>()
        val seenPaths = mutableSetOf<String>()

        fun addCandidate(relativePath: String, displayName: String, badge: AppFolderBadge) {
            val candidateFile = File(rootResolved, relativePath)
            val resolved = PathValidator.resolveWithinRoot(candidateFile.path, rootResolved.path) ?: return
            if (sdkInt >= Build.VERSION_CODES.R && PathValidator.isAndroidRestrictedPath(resolved.path)) return
            if (!resolved.exists() || !resolved.isDirectory) return
            if (!seenPaths.add(resolved.path)) return

            val itemCount = countFilesRecursively(resolved, maxDepth = 3, maxCount = 10_000)
            if (itemCount <= 0) return

            results += FileEntry(
                name = displayName,
                path = resolved.path,
                isDirectory = true,
                sizeBytes = 0L,
                lastModifiedMillis = resolved.lastModified(),
                childCount = itemCount,
                appBadge = badge,
            )
        }

        // Well-known app and user media folders discovered strictly offline.
        KNOWN_APP_FOLDERS.forEach { spec ->
            addCandidate(spec.relativePath, spec.displayName, spec.badge)
        }

        // Discover any additional non-empty app folders under Android/media/<package>.
        val androidMedia = PathValidator.resolveWithinRoot(
            File(rootResolved, "Android/media").path,
            rootResolved.path,
        )
        if (androidMedia != null && androidMedia.isDirectory) {
            androidMedia.listFiles()
                ?.filter { it.isDirectory && !it.name.startsWith('.') }
                ?.forEach { pkgDir ->
                    val label = prettyPackageLabel(pkgDir.name)
                    addCandidate(
                        relativePath = "Android/media/${pkgDir.name}",
                        displayName = label,
                        badge = badgeForPackage(pkgDir.name),
                    )
                }
        }

        appFoldersCache[rootResolved.path] = CachedAppFolders(now, results)
        return DirectoryResult.Success(path = rootResolved.path, entries = results)
    }

    /** Clears cached directory and app-folder counts (call after local mutations). */
    fun invalidateCaches() {
        childCountCache.clear()
        appFoldersCache.clear()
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

    private fun countFilesRecursively(
        directory: File,
        maxDepth: Int,
        maxCount: Int,
    ): Int {
        var count = 0
        val dirStack = ArrayDeque<File>()
        val depthStack = ArrayDeque<Int>()
        dirStack.addLast(directory)
        depthStack.addLast(0)

        while (dirStack.isNotEmpty() && count < maxCount) {
            val dir = dirStack.removeLast()
            val depth = depthStack.removeLast()
            val children = try {
                dir.listFiles()
            } catch (_: SecurityException) {
                null
            } ?: continue

            for (child in children) {
                if (child.name.startsWith('.')) continue
                if (child.isDirectory) {
                    if (depth < maxDepth) {
                        dirStack.addLast(child)
                        depthStack.addLast(depth + 1)
                    }
                } else {
                    count++
                    if (count >= maxCount) break
                }
            }
        }
        return count
    }

    private fun lookupCachedCount(path: String, lastModified: Long, showHidden: Boolean): Int? {
        val cached = childCountCache[cacheKey(path, showHidden)] ?: return null
        return if (cached.lastModified == lastModified) cached.count else null
    }

    private fun cacheKey(path: String, showHidden: Boolean): String = "$showHidden|$path"

    private fun prettyPackageLabel(pkg: String): String = when {
        pkg.contains("whatsapp.w4b", ignoreCase = true) -> "WhatsApp Business"
        pkg.contains("whatsapp", ignoreCase = true) -> "WhatsApp"
        pkg.contains("telegram", ignoreCase = true) -> "Telegram"
        pkg.contains("instagram", ignoreCase = true) -> "Instagram"
        else -> {
            val tail = pkg.substringAfterLast('.')
            tail.replace('_', ' ')
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }

    private fun badgeForPackage(pkg: String): AppFolderBadge = when {
        pkg.contains("whatsapp.w4b", ignoreCase = true) -> AppFolderBadge.WHATSAPP_BUSINESS
        pkg.contains("whatsapp", ignoreCase = true) -> AppFolderBadge.WHATSAPP
        pkg.contains("telegram", ignoreCase = true) -> AppFolderBadge.TELEGRAM
        pkg.contains("instagram", ignoreCase = true) -> AppFolderBadge.INSTAGRAM
        else -> AppFolderBadge.GENERIC
    }

    private data class CachedCount(
        val lastModified: Long,
        val count: Int,
    )

    private data class CachedAppFolders(
        val cachedAtMillis: Long,
        val entries: List<FileEntry>,
    )

    private data class AppFolderSpec(
        val relativePath: String,
        val displayName: String,
        val badge: AppFolderBadge,
    )

    companion object {
        private const val APP_FOLDERS_CACHE_TTL_MS = 30_000L

        /** Standard user-facing root folders shown in [BrowserDisplayMode.FEATURED]. */
        val FEATURED_ROOT_FOLDERS: Set<String> = setOf(
            "dcim",
            "documents",
            "download",
            "movies",
            "music",
            "pictures",
        )

        private val KNOWN_APP_FOLDERS: List<AppFolderSpec> = listOf(
            AppFolderSpec("DCIM", "Albums", AppFolderBadge.ALBUMS),
            AppFolderSpec("Pictures/Screenshots", "Screenshots", AppFolderBadge.SCREENSHOTS),
            AppFolderSpec("DCIM/Screenshots", "Screenshots", AppFolderBadge.SCREENSHOTS),
            AppFolderSpec("Screen Recordings", "Screen Recordings", AppFolderBadge.SCREENSHOTS),
            AppFolderSpec("Screencasts", "Screencasts", AppFolderBadge.SCREENSHOTS),
            AppFolderSpec("Android/media/com.whatsapp/WhatsApp", "WhatsApp", AppFolderBadge.WHATSAPP),
            AppFolderSpec("WhatsApp", "WhatsApp", AppFolderBadge.WHATSAPP),
            AppFolderSpec("Android/media/com.whatsapp.w4b/WhatsApp Business", "WhatsApp Business", AppFolderBadge.WHATSAPP_BUSINESS),
            AppFolderSpec("WhatsApp Business", "WhatsApp Business", AppFolderBadge.WHATSAPP_BUSINESS),
            AppFolderSpec("Android/media/org.telegram.messenger/Telegram", "Telegram", AppFolderBadge.TELEGRAM),
            AppFolderSpec("Telegram", "Telegram", AppFolderBadge.TELEGRAM),
            AppFolderSpec("Pictures/Instagram", "Instagram", AppFolderBadge.INSTAGRAM),
            AppFolderSpec("Movies/Instagram", "Instagram", AppFolderBadge.INSTAGRAM),
            AppFolderSpec("DCIM/Instagram", "Instagram", AppFolderBadge.INSTAGRAM),
            AppFolderSpec("Recordings", "Phone Services", AppFolderBadge.PHONE_SERVICES),
            AppFolderSpec("CallRecordings", "Phone Services", AppFolderBadge.PHONE_SERVICES),
            AppFolderSpec("MIUI/sound_recorder/call_rec", "Phone Services", AppFolderBadge.PHONE_SERVICES),
            AppFolderSpec("Download", "Downloads", AppFolderBadge.DOWNLOADS),
            AppFolderSpec("Music", "Music", AppFolderBadge.MUSIC),
            AppFolderSpec("Movies", "Videos", AppFolderBadge.VIDEOS),
            AppFolderSpec("Short Videos", "Short Videos", AppFolderBadge.VIDEOS),
            AppFolderSpec("Video Songs", "Video Songs", AppFolderBadge.VIDEOS),
            AppFolderSpec("Documents", "Documents", AppFolderBadge.DOCUMENTS),
            AppFolderSpec("Ebook", "Ebook", AppFolderBadge.DOCUMENTS),
            AppFolderSpec("Pictures", "Pictures", AppFolderBadge.ALBUMS),
            AppFolderSpec("Archives", "Archives", AppFolderBadge.ARCHIVES),
        )
    }
}
