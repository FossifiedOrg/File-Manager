package org.fossified.filemanager.core.model

/**
 * Palette keys used for offline file/folder tags, decoupled from Compose Color.
 */
enum class TagColorKey(val storageKey: String) {
    RED("red"),
    BLUE("blue"),
    GREEN("green"),
    YELLOW("yellow"),
    PURPLE("purple");

    companion object {
        fun fromStorageKey(raw: String?): TagColorKey {
            return entries.firstOrNull { it.storageKey == raw } ?: YELLOW
        }
    }
}

/**
 * User-assignable offline tag persisted locally in Jetpack DataStore.
 */
data class FileTag(
    val id: String,
    val name: String,
    val colorKey: TagColorKey,
    val isPreset: Boolean = false,
)

object PresetTags {
    val IMPORTANT = FileTag(id = "preset_important", name = "Important", colorKey = TagColorKey.RED, isPreset = true)
    val WORK = FileTag(id = "preset_work", name = "Work", colorKey = TagColorKey.BLUE, isPreset = true)
    val PERSONAL = FileTag(id = "preset_personal", name = "Personal", colorKey = TagColorKey.GREEN, isPreset = true)
    val FAVORITES = FileTag(id = "preset_favorites", name = "Favorites", colorKey = TagColorKey.YELLOW, isPreset = true)

    val all: List<FileTag> = listOf(IMPORTANT, WORK, PERSONAL, FAVORITES)
}
