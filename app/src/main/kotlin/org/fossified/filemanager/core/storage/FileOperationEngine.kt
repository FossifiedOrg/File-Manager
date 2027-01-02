package org.fossified.filemanager.core.storage

import android.os.StatFs
import android.webkit.MimeTypeMap
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.fossified.filemanager.core.common.AppDispatchers
import org.fossified.filemanager.core.common.FileNameValidator
import org.fossified.filemanager.core.model.ConflictStrategy
import org.fossified.filemanager.core.model.FileDetailsInfo
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.model.FileOperationType
import org.fossified.filemanager.core.model.OperationConflict
import org.fossified.filemanager.core.model.OperationProgress
import org.fossified.filemanager.core.model.OperationResult
import org.fossified.filemanager.core.security.PathValidator

data class ConflictDecision(
    val strategy: ConflictStrategy,
    val applyToAll: Boolean,
)

/**
 * Offline filesystem mutation engine executing delete, rename, copy, move, ZIP compression,
 * and recursive metadata inspection with strict [PathValidator] containment, cancellation
 * cleanup, and zero filename logging.
 */
class FileOperationEngine(
    private val dispatchers: AppDispatchers = AppDispatchers(),
    private val freeSpaceProvider: (File) -> Long? = ::queryUsableSpaceBytes,
) {
    suspend fun deleteEntries(
        items: List<FileEntry>,
        volumeRootPath: String,
        onProgress: (OperationProgress) -> Unit = {},
    ): OperationResult = withContext(dispatchers.io) {
        if (items.isEmpty()) {
            return@withContext OperationResult(
                type = FileOperationType.DELETE,
                message = "No items selected.",
            )
        }

        var succeeded = 0
        var skipped = 0
        var failed = 0
        val deletedPaths = linkedSetOf<String>()

        items.forEachIndexed { index, entry ->
            coroutineContext.ensureActive()
            onProgress(
                OperationProgress(
                    type = FileOperationType.DELETE,
                    currentIndex = index + 1,
                    totalItems = items.size,
                    currentName = entry.name,
                ),
            )

            if (PathValidator.isSystemProtectedPath(entry.path, volumeRootPath)) {
                skipped++
                return@forEachIndexed
            }

            val safeTarget = PathValidator.resolveWithinRoot(entry.path, volumeRootPath)
            if (safeTarget == null || !safeTarget.exists()) {
                failed++
                return@forEachIndexed
            }

            val deleted = deleteTreeSafely(safeTarget, volumeRootPath)
            if (deleted) {
                succeeded++
                deletedPaths += entry.path
            } else {
                failed++
            }
        }

        val message = when {
            failed == 0 && skipped == 0 ->
                if (succeeded == 1) "Deleted 1 item" else "Deleted $succeeded items"
            succeeded > 0 ->
                "Deleted $succeeded, skipped $skipped, failed $failed"
            skipped > 0 && failed == 0 ->
                PathValidator.SYSTEM_DIR_WARNING_MESSAGE
            else ->
                "Could not delete selected items."
        }

        OperationResult(
            type = FileOperationType.DELETE,
            succeededCount = succeeded,
            skippedCount = skipped,
            failedCount = failed,
            message = message,
            deletedPaths = deletedPaths,
        )
    }

    suspend fun renameEntry(
        entry: FileEntry,
        newName: String,
        volumeRootPath: String,
    ): OperationResult = withContext(dispatchers.io) {
        if (PathValidator.isSystemProtectedPath(entry.path, volumeRootPath)) {
            return@withContext OperationResult(
                type = FileOperationType.RENAME,
                failedCount = 1,
                message = PathValidator.SYSTEM_DIR_WARNING_MESSAGE,
            )
        }

        val safeSource = PathValidator.resolveWithinRoot(entry.path, volumeRootPath)
            ?: return@withContext OperationResult(
                type = FileOperationType.RENAME,
                failedCount = 1,
                message = "Invalid source path.",
            )
        if (!safeSource.exists()) {
            return@withContext OperationResult(
                type = FileOperationType.RENAME,
                failedCount = 1,
                message = "This item no longer exists.",
            )
        }

        val parentDir = safeSource.parentFile
            ?: return@withContext OperationResult(
                type = FileOperationType.RENAME,
                failedCount = 1,
                message = "Cannot rename a root directory.",
            )

        val siblingNames = parentDir.list()?.toSet().orEmpty()
        val validation = FileNameValidator.validate(
            name = newName,
            existingNames = siblingNames,
            currentName = safeSource.name,
        )
        if (validation is FileNameValidator.ValidationResult.Invalid) {
            return@withContext OperationResult(
                type = FileOperationType.RENAME,
                failedCount = 1,
                message = validation.message,
            )
        }

        if (newName == safeSource.name) {
            return@withContext OperationResult(
                type = FileOperationType.RENAME,
                succeededCount = 1,
                message = "Name unchanged.",
                outputPath = safeSource.path,
            )
        }

        val targetFile = PathValidator.resolveChildSafe(parentDir, newName, volumeRootPath)
            ?: return@withContext OperationResult(
                type = FileOperationType.RENAME,
                failedCount = 1,
                message = "Invalid target name.",
            )

        val isCaseOnlyRename = newName.equals(safeSource.name, ignoreCase = true)
        val renamed = try {
            if (isCaseOnlyRename) {
                renameCaseOnly(safeSource, targetFile, parentDir)
            } else {
                safeSource.renameTo(targetFile)
            }
        } catch (_: SecurityException) {
            false
        } catch (_: IOException) {
            false
        }

        if (!renamed) {
            return@withContext OperationResult(
                type = FileOperationType.RENAME,
                failedCount = 1,
                message = "Could not rename item. Check storage write access.",
            )
        }

        OperationResult(
            type = FileOperationType.RENAME,
            succeededCount = 1,
            message = "Renamed to $newName",
            outputPath = targetFile.path,
            renamedMapping = mapOf(entry.path to targetFile.path),
        )
    }

    suspend fun copyOrMoveEntries(
        operationType: FileOperationType,
        items: List<FileEntry>,
        sourceVolumeRoot: String,
        destinationDirPath: String,
        destinationVolumeRoot: String,
        onProgress: (OperationProgress) -> Unit = {},
        onConflict: suspend (OperationConflict) -> ConflictDecision,
    ): OperationResult = withContext(dispatchers.io) {
        require(operationType == FileOperationType.COPY || operationType == FileOperationType.MOVE)

        if (items.isEmpty()) {
            return@withContext OperationResult(type = operationType, message = "No items selected.")
        }

        if (PathValidator.isAndroidRestrictedPath(destinationDirPath) ||
            isProtectedDestination(destinationDirPath, destinationVolumeRoot)
        ) {
            return@withContext OperationResult(
                type = operationType,
                failedCount = items.size,
                message = PathValidator.SYSTEM_DIR_WARNING_MESSAGE,
            )
        }

        val destDir = PathValidator.resolveWithinRoot(destinationDirPath, destinationVolumeRoot)
            ?: return@withContext OperationResult(
                type = operationType,
                failedCount = items.size,
                message = "Destination folder is invalid.",
            )

        if (!destDir.exists() || !destDir.isDirectory) {
            return@withContext OperationResult(
                type = operationType,
                failedCount = items.size,
                message = "Destination folder is no longer available.",
            )
        }

        val isCrossVolume = !sameRoot(sourceVolumeRoot, destinationVolumeRoot)
        val totalBytesEstimate = if (operationType == FileOperationType.COPY || isCrossVolume) {
            items.sumOf { entry ->
                coroutineContext.ensureActive()
                val safeSrc = PathValidator.resolveWithinRoot(entry.path, sourceVolumeRoot)
                if (safeSrc != null && safeSrc.exists()) computeTreeBytes(safeSrc, sourceVolumeRoot) else 0L
            }
        } else {
            0L
        }

        if ((operationType == FileOperationType.COPY || isCrossVolume) && totalBytesEstimate > 0L) {
            val freeBytes = freeSpaceProvider(destDir)
            if (freeBytes != null && totalBytesEstimate > freeBytes) {
                return@withContext OperationResult(
                    type = operationType,
                    failedCount = items.size,
                    message = "Not enough free space in destination folder.",
                )
            }
        }

        var succeeded = 0
        var skipped = 0
        var failed = 0
        var bytesDone = 0L
        var applyAllStrategy: ConflictStrategy? = null
        val renamedMapping = linkedMapOf<String, String>()

        items.forEachIndexed { index, entry ->
            coroutineContext.ensureActive()
            onProgress(
                OperationProgress(
                    type = operationType,
                    currentIndex = index + 1,
                    totalItems = items.size,
                    currentName = entry.name,
                    bytesDone = bytesDone,
                    totalBytes = totalBytesEstimate,
                ),
            )

            if (PathValidator.isSystemProtectedPath(entry.path, sourceVolumeRoot)) {
                skipped++
                return@forEachIndexed
            }

            val sourceFile = PathValidator.resolveWithinRoot(entry.path, sourceVolumeRoot)
            if (sourceFile == null || !sourceFile.exists()) {
                failed++
                return@forEachIndexed
            }

            if (sourceFile.isDirectory && PathValidator.isSameOrDescendant(destDir.path, sourceFile.path)) {
                failed++
                return@forEachIndexed
            }

            val sameParent = sourceFile.parentFile?.canonicalPath == destDir.canonicalPath
            if (operationType == FileOperationType.MOVE && sameParent) {
                skipped++
                return@forEachIndexed
            }

            var targetFile = PathValidator.resolveChildSafe(destDir, sourceFile.name, destinationVolumeRoot)
            if (targetFile == null) {
                failed++
                return@forEachIndexed
            }

            if (targetFile.exists()) {
                val isSelfTarget = try {
                    sourceFile.canonicalPath == targetFile.canonicalPath
                } catch (_: IOException) {
                    false
                }
                if (isSelfTarget && operationType == FileOperationType.MOVE) {
                    skipped++
                    return@forEachIndexed
                }

                val strategy = if (isSelfTarget && operationType == FileOperationType.COPY) {
                    ConflictStrategy.KEEP_BOTH
                } else {
                    applyAllStrategy ?: run {
                        val decision = onConflict(
                            OperationConflict(
                                sourceName = sourceFile.name,
                                destinationPath = targetFile.path,
                                isDirectory = sourceFile.isDirectory,
                            ),
                        )
                        if (decision.applyToAll) {
                            applyAllStrategy = decision.strategy
                        }
                        decision.strategy
                    }
                }

                when (strategy) {
                    ConflictStrategy.SKIP -> {
                        skipped++
                        return@forEachIndexed
                    }
                    ConflictStrategy.KEEP_BOTH -> {
                        val siblings = destDir.list()?.toSet().orEmpty()
                        val uniqueName = FileNameValidator.generateUniqueName(
                            desiredName = sourceFile.name,
                            existingNames = siblings,
                            isDirectory = sourceFile.isDirectory,
                        )
                        targetFile = PathValidator.resolveChildSafe(destDir, uniqueName, destinationVolumeRoot)
                        if (targetFile == null) {
                            failed++
                            return@forEachIndexed
                        }
                    }
                    ConflictStrategy.REPLACE -> {
                        if (isSelfTarget) {
                            skipped++
                            return@forEachIndexed
                        }
                        val removed = deleteTreeSafely(targetFile, destinationVolumeRoot)
                        if (!removed) {
                            failed++
                            return@forEachIndexed
                        }
                    }
                }
            }

            val ok = try {
                if (operationType == FileOperationType.MOVE && !isCrossVolume) {
                    if (sourceFile.renameTo(targetFile)) {
                        renamedMapping[entry.path] = targetFile.path
                        true
                    } else {
                        // Fallback if renameTo fails across mount boundaries within the same path prefix.
                        val copied = copyTreeWithVerify(
                            source = sourceFile,
                            sourceRoot = sourceVolumeRoot,
                            target = targetFile,
                            targetRoot = destinationVolumeRoot,
                            onBytes = { delta ->
                                bytesDone += delta
                                onProgress(
                                    OperationProgress(
                                        type = operationType,
                                        currentIndex = index + 1,
                                        totalItems = items.size,
                                        currentName = entry.name,
                                        bytesDone = bytesDone,
                                        totalBytes = totalBytesEstimate,
                                    ),
                                )
                            },
                        )
                        if (copied && deleteTreeSafely(sourceFile, sourceVolumeRoot)) {
                            renamedMapping[entry.path] = targetFile.path
                            true
                        } else {
                            false
                        }
                    }
                } else {
                    val copied = copyTreeWithVerify(
                        source = sourceFile,
                        sourceRoot = sourceVolumeRoot,
                        target = targetFile,
                        targetRoot = destinationVolumeRoot,
                        onBytes = { delta ->
                            bytesDone += delta
                            onProgress(
                                OperationProgress(
                                    type = operationType,
                                    currentIndex = index + 1,
                                    totalItems = items.size,
                                    currentName = entry.name,
                                    bytesDone = bytesDone,
                                    totalBytes = totalBytesEstimate,
                                ),
                            )
                        },
                    )
                    if (!copied) {
                        false
                    } else if (operationType == FileOperationType.MOVE) {
                        val deleted = deleteTreeSafely(sourceFile, sourceVolumeRoot)
                        if (deleted) {
                            renamedMapping[entry.path] = targetFile.path
                        }
                        deleted
                    } else {
                        true
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: IOException) {
                false
            } catch (_: SecurityException) {
                false
            }

            if (ok) {
                succeeded++
            } else {
                failed++
            }
        }

        val verbPast = if (operationType == FileOperationType.MOVE) "Moved" else "Copied"
        val message = when {
            succeeded > 0 && failed == 0 && skipped == 0 ->
                if (succeeded == 1) "$verbPast 1 item" else "$verbPast $succeeded items"
            succeeded > 0 && failed == 0 ->
                "$verbPast $succeeded items ($skipped skipped)"
            succeeded > 0 ->
                "$verbPast $succeeded, skipped $skipped, failed $failed"
            skipped > 0 && failed == 0 ->
                if (operationType == FileOperationType.MOVE && items.size == skipped) {
                    "Already in this folder"
                } else {
                    "Skipped $skipped items"
                }
            else ->
                "Operation failed. Check destination folder permissions."
        }

        OperationResult(
            type = operationType,
            succeededCount = succeeded,
            skippedCount = skipped,
            failedCount = failed,
            message = message,
            renamedMapping = renamedMapping,
        )
    }

    suspend fun compressToZip(
        items: List<FileEntry>,
        destinationDirPath: String,
        rawArchiveName: String,
        volumeRootPath: String,
        onProgress: (OperationProgress) -> Unit = {},
    ): OperationResult = withContext(dispatchers.io) {
        if (items.isEmpty()) {
            return@withContext OperationResult(
                type = FileOperationType.COMPRESS,
                failedCount = 1,
                message = "No items selected.",
            )
        }

        val archiveName = FileNameValidator.ensureZipExtension(rawArchiveName)
        val destDir = PathValidator.resolveWithinRoot(destinationDirPath, volumeRootPath)
            ?: return@withContext OperationResult(
                type = FileOperationType.COMPRESS,
                failedCount = 1,
                message = "Destination folder is invalid.",
            )

        val siblings = destDir.list()?.toSet().orEmpty()
        val validation = FileNameValidator.validate(archiveName, siblings)
        if (validation is FileNameValidator.ValidationResult.Invalid) {
            return@withContext OperationResult(
                type = FileOperationType.COMPRESS,
                failedCount = 1,
                message = validation.message,
            )
        }

        val outputFile = PathValidator.resolveChildSafe(destDir, archiveName, volumeRootPath)
            ?: return@withContext OperationResult(
                type = FileOperationType.COMPRESS,
                failedCount = 1,
                message = "Invalid archive name.",
            )

        val totalBytes = items.sumOf { entry ->
            coroutineContext.ensureActive()
            val safeFile = PathValidator.resolveWithinRoot(entry.path, volumeRootPath)
            if (safeFile != null && safeFile.exists() && !PathValidator.isSystemProtectedPath(entry.path, volumeRootPath)) {
                computeTreeBytes(safeFile, volumeRootPath)
            } else {
                0L
            }
        }

        var bytesDone = 0L
        var addedCount = 0
        var completed = false

        try {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(outputFile), IO_BUFFER_SIZE)).use { zos ->
                val buffer = ByteArray(IO_BUFFER_SIZE)
                items.forEachIndexed { index, entry ->
                    coroutineContext.ensureActive()
                    onProgress(
                        OperationProgress(
                            type = FileOperationType.COMPRESS,
                            currentIndex = index + 1,
                            totalItems = items.size,
                            currentName = entry.name,
                            bytesDone = bytesDone,
                            totalBytes = totalBytes,
                        ),
                    )

                    if (PathValidator.isSystemProtectedPath(entry.path, volumeRootPath)) {
                        return@forEachIndexed
                    }

                    val sourceFile = PathValidator.resolveWithinRoot(entry.path, volumeRootPath)
                        ?: return@forEachIndexed
                    if (!sourceFile.exists() || isSymlink(sourceFile)) return@forEachIndexed

                    addToZipSafely(
                        zos = zos,
                        file = sourceFile,
                        entryRelativePath = sanitizeZipPath(sourceFile.name),
                        volumeRootPath = volumeRootPath,
                        buffer = buffer,
                        onBytes = { delta ->
                            bytesDone += delta
                            onProgress(
                                OperationProgress(
                                    type = FileOperationType.COMPRESS,
                                    currentIndex = index + 1,
                                    totalItems = items.size,
                                    currentName = entry.name,
                                    bytesDone = bytesDone,
                                    totalBytes = totalBytes,
                                ),
                            )
                        },
                    )
                    addedCount++
                }
            }
            if (addedCount == 0) {
                outputFile.delete()
                return@withContext OperationResult(
                    type = FileOperationType.COMPRESS,
                    failedCount = 1,
                    message = PathValidator.SYSTEM_DIR_WARNING_MESSAGE,
                )
            }
            completed = true
        } catch (cancel: CancellationException) {
            if (!completed) outputFile.delete()
            throw cancel
        } catch (_: IOException) {
            if (!completed) outputFile.delete()
            return@withContext OperationResult(
                type = FileOperationType.COMPRESS,
                failedCount = 1,
                message = "Could not create ZIP archive.",
            )
        } catch (_: SecurityException) {
            if (!completed) outputFile.delete()
            return@withContext OperationResult(
                type = FileOperationType.COMPRESS,
                failedCount = 1,
                message = "Permission denied while creating archive.",
            )
        }

        OperationResult(
            type = FileOperationType.COMPRESS,
            succeededCount = addedCount,
            message = "Created $archiveName",
            outputPath = outputFile.path,
            createdPath = outputFile.path,
        )
    }

    suspend fun inspectDetails(
        items: List<FileEntry>,
        volumeRootPath: String,
    ): FileDetailsInfo = withContext(dispatchers.io) {
        if (items.size == 1) {
            val item = items.first()
            val safeFile = PathValidator.resolveWithinRoot(item.path, volumeRootPath)
            val ext = item.name.substringAfterLast('.', missingDelimiterValue = "").lowercase()
            val mimeType = if (item.isDirectory || ext.isEmpty()) {
                null
            } else {
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            }

            if (safeFile == null || !safeFile.exists()) {
                return@withContext FileDetailsInfo(
                    isMultiple = false,
                    displayName = item.name,
                    path = item.path,
                    typeLabel = if (item.isDirectory) "Folder" else (ext.uppercase().ifEmpty { "File" }),
                    mimeType = mimeType,
                    sizeBytes = item.sizeBytes,
                    lastModifiedMillis = item.lastModifiedMillis,
                    isHidden = item.isHidden,
                )
            }

            var totalBytes = 0L
            var fileCount = 0
            var folderCount = 0

            if (safeFile.isDirectory) {
                val counts = walkTreeStats(safeFile, volumeRootPath)
                totalBytes = counts.bytes
                fileCount = counts.files
                folderCount = counts.folders
            } else {
                totalBytes = safeFile.length()
                fileCount = 1
            }

            FileDetailsInfo(
                isMultiple = false,
                displayName = safeFile.name,
                path = safeFile.parent ?: volumeRootPath,
                typeLabel = if (safeFile.isDirectory) "Folder" else (ext.uppercase().ifEmpty { "File" } + " file"),
                mimeType = mimeType,
                itemCount = 1,
                fileCount = fileCount,
                folderCount = folderCount,
                sizeBytes = totalBytes,
                isCalculatingSize = false,
                lastModifiedMillis = safeFile.lastModified(),
                isReadable = safeFile.canRead(),
                isWritable = safeFile.canWrite(),
                isHidden = safeFile.name.startsWith('.'),
            )
        } else {
            var totalBytes = 0L
            var fileCount = 0
            var folderCount = 0
            items.forEach { entry ->
                coroutineContext.ensureActive()
                val safeFile = PathValidator.resolveWithinRoot(entry.path, volumeRootPath) ?: return@forEach
                if (!safeFile.exists()) return@forEach
                if (safeFile.isDirectory) {
                    folderCount++
                    val stats = walkTreeStats(safeFile, volumeRootPath)
                    totalBytes += stats.bytes
                    fileCount += stats.files
                    folderCount += stats.folders
                } else {
                    fileCount++
                    totalBytes += safeFile.length()
                }
            }
            val commonParent = items.firstOrNull()?.path?.substringBeforeLast('/', volumeRootPath) ?: volumeRootPath
            FileDetailsInfo(
                isMultiple = true,
                displayName = "${items.size} items selected",
                path = commonParent,
                typeLabel = "$folderCount folders, $fileCount files",
                itemCount = items.size,
                fileCount = fileCount,
                folderCount = folderCount,
                sizeBytes = totalBytes,
                isCalculatingSize = false,
            )
        }
    }

    private fun isProtectedDestination(destPath: String, volumeRootPath: String): Boolean {
        val root = volumeRootPath.replace('\\', '/').trimEnd('/')
        val target = destPath.replace('\\', '/').trimEnd('/')
        if (target == "$root/Android" || target.startsWith("$root/Android/data") || target.startsWith("$root/Android/obb")) {
            return true
        }
        return false
    }

    private fun sameRoot(a: String, b: String): Boolean {
        return a.replace('\\', '/').trimEnd('/') == b.replace('\\', '/').trimEnd('/')
    }

    private fun renameCaseOnly(source: File, target: File, parentDir: File): Boolean {
        val tempFile = File(parentDir, ".fossified_tmp_${UUID.randomUUID()}")
        if (!source.renameTo(tempFile)) return false
        return if (tempFile.renameTo(target)) {
            true
        } else {
            tempFile.renameTo(source)
            false
        }
    }

    private fun deleteTreeSafely(target: File, volumeRootPath: String): Boolean {
        val safeTarget = PathValidator.resolveWithinRoot(target.path, volumeRootPath) ?: return false
        if (safeTarget.path == File(volumeRootPath).canonicalPath) return false
        if (!safeTarget.isDirectory || isSymlink(safeTarget)) {
            return safeTarget.delete()
        }

        val stack = ArrayDeque<File>()
        val postOrder = ArrayList<File>()
        stack.addLast(safeTarget)

        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            postOrder.add(current)
            if (current.isDirectory && !isSymlink(current)) {
                val children = current.listFiles() ?: continue
                for (child in children) {
                    val safeChild = PathValidator.resolveWithinRoot(child.path, volumeRootPath) ?: continue
                    stack.addLast(safeChild)
                }
            }
        }

        var allDeleted = true
        for (i in postOrder.indices.reversed()) {
            if (!postOrder[i].delete()) {
                allDeleted = false
            }
        }
        return allDeleted
    }

    private suspend fun copyTreeWithVerify(
        source: File,
        sourceRoot: String,
        target: File,
        targetRoot: String,
        onBytes: (Long) -> Unit,
    ): Boolean {
        if (isSymlink(source)) return false
        if (source.isDirectory) {
            if (!target.exists() && !target.mkdirs()) return false
            val children = source.listFiles() ?: return true
            for (child in children) {
                coroutineContext.ensureActive()
                val safeChild = PathValidator.resolveWithinRoot(child.path, sourceRoot) ?: continue
                val childTarget = PathValidator.resolveChildSafe(target, safeChild.name, targetRoot) ?: return false
                if (!copyTreeWithVerify(safeChild, sourceRoot, childTarget, targetRoot, onBytes)) {
                    return false
                }
            }
            return true
        }

        val expectedSize = source.length()
        var completed = false
        try {
            val buffer = ByteArray(IO_BUFFER_SIZE)
            BufferedInputStream(FileInputStream(source), IO_BUFFER_SIZE).use { input ->
                BufferedOutputStream(FileOutputStream(target), IO_BUFFER_SIZE).use { output ->
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        onBytes(read.toLong())
                    }
                    output.flush()
                }
            }
            val verified = target.exists() && target.length() == expectedSize
            if (verified) {
                completed = true
                target.setLastModified(source.lastModified())
            }
            return verified
        } finally {
            if (!completed) {
                target.delete()
            }
        }
    }

    private suspend fun addToZipSafely(
        zos: ZipOutputStream,
        file: File,
        entryRelativePath: String,
        volumeRootPath: String,
        buffer: ByteArray,
        onBytes: (Long) -> Unit,
    ) {
        coroutineContext.ensureActive()
        if (isSymlink(file)) return
        val safePath = sanitizeZipPath(entryRelativePath)
        if (safePath.isEmpty()) return

        if (file.isDirectory) {
            val dirEntryName = if (safePath.endsWith('/')) safePath else "$safePath/"
            zos.putNextEntry(ZipEntry(dirEntryName))
            zos.closeEntry()
            val children = file.listFiles() ?: return
            for (child in children) {
                coroutineContext.ensureActive()
                val safeChild = PathValidator.resolveWithinRoot(child.path, volumeRootPath) ?: continue
                addToZipSafely(
                    zos = zos,
                    file = safeChild,
                    entryRelativePath = "$safePath/${safeChild.name}",
                    volumeRootPath = volumeRootPath,
                    buffer = buffer,
                    onBytes = onBytes,
                )
            }
        } else {
            val entry = ZipEntry(safePath).apply { time = file.lastModified() }
            zos.putNextEntry(entry)
            BufferedInputStream(FileInputStream(file), IO_BUFFER_SIZE).use { input ->
                while (true) {
                    coroutineContext.ensureActive()
                    val read = input.read(buffer)
                    if (read <= 0) break
                    zos.write(buffer, 0, read)
                    onBytes(read.toLong())
                }
            }
            zos.closeEntry()
        }
    }

    private fun sanitizeZipPath(raw: String): String {
        return raw.replace('\\', '/')
            .trimStart('/')
            .split('/')
            .filter { it.isNotEmpty() && it != "." && it != ".." }
            .joinToString("/")
    }

    private data class TreeStats(val bytes: Long, val files: Int, val folders: Int)

    private suspend fun walkTreeStats(root: File, allowedRootPath: String): TreeStats {
        var bytes = 0L
        var files = 0
        var folders = 0
        val stack = ArrayDeque<File>()
        if (root.isDirectory && !isSymlink(root)) {
            stack.addLast(root)
        } else if (root.isFile) {
            return TreeStats(root.length(), 1, 0)
        }
        while (stack.isNotEmpty()) {
            coroutineContext.ensureActive()
            val current = stack.removeLast()
            val children = current.listFiles() ?: continue
            for (child in children) {
                val safeChild = PathValidator.resolveWithinRoot(child.path, allowedRootPath) ?: continue
                if (isSymlink(safeChild)) continue
                if (safeChild.isDirectory) {
                    folders++
                    stack.addLast(safeChild)
                } else {
                    files++
                    bytes += safeChild.length()
                }
            }
        }
        return TreeStats(bytes, files, folders)
    }

    private fun computeTreeBytes(file: File, allowedRootPath: String): Long {
        if (!file.exists() || isSymlink(file)) return 0L
        if (!file.isDirectory) return file.length()
        var total = 0L
        val stack = ArrayDeque<File>()
        stack.addLast(file)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            val children = current.listFiles() ?: continue
            for (child in children) {
                val safeChild = PathValidator.resolveWithinRoot(child.path, allowedRootPath) ?: continue
                if (isSymlink(safeChild)) continue
                if (safeChild.isDirectory) {
                    stack.addLast(safeChild)
                } else {
                    total += safeChild.length()
                }
            }
        }
        return total
    }

    private fun isSymlink(file: File): Boolean {
        return try {
            Files.isSymbolicLink(file.toPath())
        } catch (_: Throwable) {
            false
        }
    }

    companion object {
        private const val IO_BUFFER_SIZE = 64 * 1024

        private fun queryUsableSpaceBytes(directory: File): Long? {
            return try {
                StatFs(directory.path).availableBytes
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: SecurityException) {
                null
            }
        }
    }
}
