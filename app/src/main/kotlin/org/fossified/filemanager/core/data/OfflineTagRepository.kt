package org.fossified.filemanager.core.data

import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.fossified.filemanager.core.datastore.TagPreferencesDataSource
import org.fossified.filemanager.core.model.FileTag
import org.fossified.filemanager.core.model.TagColorKey

class OfflineTagRepository(
    private val preferencesDataSource: TagPreferencesDataSource,
) : TagRepository {
    override val tags: Flow<List<FileTag>> = preferencesDataSource.tags
    override val assignments: Flow<Map<String, Set<String>>> = preferencesDataSource.assignments

    override suspend fun createCustomTag(name: String, colorKey: TagColorKey): FileTag? {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_TAG_NAME_LENGTH) return null
        val existing = tags.first()
        if (existing.any { it.name.equals(trimmed, ignoreCase = true) }) return null

        val newTag = FileTag(
            id = "custom_${UUID.randomUUID()}",
            name = trimmed,
            colorKey = colorKey,
            isPreset = false,
        )
        val customOnly = existing.filterNot { it.isPreset } + newTag
        preferencesDataSource.saveCustomTags(customOnly)
        return newTag
    }

    override suspend fun deleteCustomTag(tagId: String) {
        val existing = tags.first()
        val target = existing.firstOrNull { it.id == tagId && !it.isPreset } ?: return
        val remaining = existing.filterNot { it.isPreset || it.id == target.id }
        preferencesDataSource.saveCustomTags(remaining)
        preferencesDataSource.updateAssignments { current ->
            current.mapValues { (_, ids) -> ids - target.id }
        }
    }

    override suspend fun setTagAssigned(paths: Collection<String>, tagId: String, assigned: Boolean) {
        if (paths.isEmpty() || tagId.isBlank()) return
        val normalizedPaths = paths.map(::normalizePath)
        preferencesDataSource.updateAssignments { current ->
            val updated = current.toMutableMap()
            normalizedPaths.forEach { path ->
                val existingIds = updated[path].orEmpty()
                val nextIds = if (assigned) existingIds + tagId else existingIds - tagId
                if (nextIds.isEmpty()) {
                    updated.remove(path)
                } else {
                    updated[path] = nextIds
                }
            }
            updated
        }
    }

    override suspend fun migratePaths(oldToNewPaths: Map<String, String>) {
        if (oldToNewPaths.isEmpty()) return
        val normalizedMappings = oldToNewPaths.entries
            .map { normalizePath(it.key) to normalizePath(it.value) }
            .filter { (oldPath, newPath) -> oldPath != newPath && oldPath.isNotEmpty() && newPath.isNotEmpty() }
        if (normalizedMappings.isEmpty()) return

        preferencesDataSource.updateAssignments { current ->
            val updated = linkedMapOf<String, Set<String>>()
            current.forEach { (path, tagIds) ->
                val matched = normalizedMappings.firstOrNull { (oldPath, _) ->
                    path == oldPath || path.startsWith("$oldPath/")
                }
                if (matched != null) {
                    val (oldPath, newPath) = matched
                    val targetPath = if (path == oldPath) newPath else newPath + path.removePrefix(oldPath)
                    updated[targetPath] = updated[targetPath].orEmpty() + tagIds
                } else {
                    updated[path] = updated[path].orEmpty() + tagIds
                }
            }
            updated
        }
    }

    override suspend fun removePaths(paths: Collection<String>) {
        if (paths.isEmpty()) return
        val normalized = paths.map(::normalizePath).filter { it.isNotEmpty() }
        if (normalized.isEmpty()) return

        preferencesDataSource.updateAssignments { current ->
            current.filterKeys { storedPath ->
                normalized.none { deleted ->
                    storedPath == deleted || storedPath.startsWith("$deleted/")
                }
            }
        }
    }

    private fun normalizePath(raw: String): String {
        return raw.replace('\\', '/').trimEnd('/').ifEmpty { "/" }
    }

    companion object {
        const val MAX_TAG_NAME_LENGTH = 32
    }
}
