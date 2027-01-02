package org.fossified.filemanager.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import java.util.Base64
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.fossified.filemanager.core.model.FileTag
import org.fossified.filemanager.core.model.PresetTags
import org.fossified.filemanager.core.model.TagColorKey

private const val TAG_PREFERENCES_NAME = "tag_preferences"

/** Offline DataStore instance dedicated to local file/folder tags. */
val Context.tagPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = TAG_PREFERENCES_NAME,
)

/**
 * Offline DataStore wrapper storing custom tags and path↔tag ID assignments.
 * Uses Base64 encoding for names/paths to avoid delimiter injection or escaping issues
 * with arbitrary UTF-8 filenames while requiring zero serialization compiler plugins.
 */
class TagPreferencesDataSource(
    private val dataStore: DataStore<Preferences>,
) {
    private val safeData = dataStore.data.catch { exception ->
        if (exception is IOException) {
            emit(emptyPreferences())
        } else {
            throw exception
        }
    }

    val tags: Flow<List<FileTag>> = safeData
        .map { prefs -> PresetTags.all + decodeCustomTags(prefs[CUSTOM_TAGS_KEY]) }
        .distinctUntilChanged()

    val assignments: Flow<Map<String, Set<String>>> = safeData
        .map { prefs -> decodeAssignments(prefs[ASSIGNMENTS_KEY]) }
        .distinctUntilChanged()

    suspend fun saveCustomTags(customTags: List<FileTag>) {
        dataStore.edit { prefs ->
            prefs[CUSTOM_TAGS_KEY] = encodeCustomTags(customTags)
        }
    }

    suspend fun updateAssignments(transform: (Map<String, Set<String>>) -> Map<String, Set<String>>) {
        dataStore.edit { prefs ->
            val current = decodeAssignments(prefs[ASSIGNMENTS_KEY])
            val updated = transform(current).filterValues { it.isNotEmpty() }
            prefs[ASSIGNMENTS_KEY] = encodeAssignments(updated)
        }
    }

    private fun encodeCustomTags(tags: List<FileTag>): String {
        return tags.filterNot { it.isPreset }.joinToString(RECORD_SEP) { tag ->
            listOf(encode(tag.id), encode(tag.name), tag.colorKey.storageKey).joinToString(FIELD_SEP)
        }
    }

    private fun decodeCustomTags(raw: String?): List<FileTag> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(RECORD_SEP).mapNotNull { record ->
            val parts = record.split(FIELD_SEP)
            if (parts.size != 3) return@mapNotNull null
            val id = decode(parts[0]) ?: return@mapNotNull null
            val name = decode(parts[1]) ?: return@mapNotNull null
            if (id.isBlank() || name.isBlank()) return@mapNotNull null
            FileTag(
                id = id,
                name = name,
                colorKey = TagColorKey.fromStorageKey(parts[2]),
                isPreset = false,
            )
        }
    }

    private fun encodeAssignments(map: Map<String, Set<String>>): String {
        return map.entries.joinToString(RECORD_SEP) { (path, tagIds) ->
            val encodedIds = tagIds.joinToString(ITEM_SEP) { encode(it) }
            "${encode(path)}$FIELD_SEP$encodedIds"
        }
    }

    private fun decodeAssignments(raw: String?): Map<String, Set<String>> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = linkedMapOf<String, Set<String>>()
        raw.split(RECORD_SEP).forEach { record ->
            val parts = record.split(FIELD_SEP)
            if (parts.size != 2) return@forEach
            val path = decode(parts[0]) ?: return@forEach
            val ids = parts[1].split(ITEM_SEP)
                .mapNotNull { decode(it) }
                .filter { it.isNotBlank() }
                .toSet()
            if (path.isNotBlank() && ids.isNotEmpty()) {
                result[path] = ids
            }
        }
        return result
    }

    private fun encode(value: String): String {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))
    }

    private fun decode(value: String): String? {
        return try {
            String(Base64.getUrlDecoder().decode(value), Charsets.UTF_8)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    companion object {
        private const val RECORD_SEP = "\n"
        private const val FIELD_SEP = ":"
        private const val ITEM_SEP = ","

        internal val CUSTOM_TAGS_KEY = stringPreferencesKey("custom_tags")
        internal val ASSIGNMENTS_KEY = stringPreferencesKey("tag_assignments")
    }
}
