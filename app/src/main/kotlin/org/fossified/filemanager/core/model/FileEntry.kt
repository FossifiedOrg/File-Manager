package org.fossified.filemanager.core.model

/**
 * Coarse visual category for rendering file badges in the browser list.
 */
enum class FileCategory {
    FOLDER,
    IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT,
    APK,
    ARCHIVE,
    TEXT,
    UNKNOWN;

    companion object {
        private val imageExts = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "avif", "svg")
        private val videoExts = setOf("mp4", "mkv", "webm", "mov", "avi", "3gp", "m4v", "ts")
        private val audioExts = setOf("mp3", "m4a", "aac", "ogg", "opus", "flac", "wav", "amr", "mid")
        private val docExts = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp", "rtf", "epub")
        private val archiveExts = setOf("zip", "tar", "gz", "tgz", "bz2", "xz", "7z", "rar", "zst")
        private val textExts = setOf("txt", "md", "json", "xml", "csv", "log", "kt", "java", "py", "js", "html", "css", "yaml", "yml", "toml", "ini", "sh")

        fun fromFileName(name: String, isDirectory: Boolean): FileCategory {
            if (isDirectory) return FOLDER
            val ext = name.substringAfterLast('.', missingDelimiterValue = "").lowercase()
            return when (ext) {
                "apk", "apks", "xapk", "aab" -> APK
                in imageExts -> IMAGE
                in videoExts -> VIDEO
                in audioExts -> AUDIO
                in docExts -> DOCUMENT
                in archiveExts -> ARCHIVE
                in textExts -> TEXT
                else -> UNKNOWN
            }
        }
    }
}

/**
 * Visual badge drawn on yellow folder faces in [BrowserDisplayMode.APP].
 */
enum class AppFolderBadge {
    ALBUMS,
    SCREENSHOTS,
    WHATSAPP,
    WHATSAPP_BUSINESS,
    TELEGRAM,
    INSTAGRAM,
    DOWNLOADS,
    MUSIC,
    VIDEOS,
    DOCUMENTS,
    PHONE_SERVICES,
    ARCHIVES,
    GENERIC,
}

/**
 * Pure Kotlin representation of a single file or directory entry.
 */
data class FileEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val childCount: Int? = null,
    val category: FileCategory = FileCategory.fromFileName(name, isDirectory),
    val isHidden: Boolean = name.startsWith('.'),
    val appBadge: AppFolderBadge? = null,
)
