package org.fossified.filemanager.core.data

import kotlinx.coroutines.flow.Flow
import org.fossified.filemanager.core.model.FileTag
import org.fossified.filemanager.core.model.TagColorKey

/**
 * Repository managing offline file/folder tags and keeping path assignments synchronized
 * across rename, move, and delete operations.
 */
interface TagRepository {
    val tags: Flow<List<FileTag>>
    val assignments: Flow<Map<String, Set<String>>>

    suspend fun createCustomTag(name: String, colorKey: TagColorKey): FileTag?
    suspend fun deleteCustomTag(tagId: String)
    suspend fun setTagAssigned(paths: Collection<String>, tagId: String, assigned: Boolean)
    suspend fun migratePaths(oldToNewPaths: Map<String, String>)
    suspend fun removePaths(paths: Collection<String>)
}
