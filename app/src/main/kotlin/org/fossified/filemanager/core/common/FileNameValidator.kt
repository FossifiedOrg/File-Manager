package org.fossified.filemanager.core.common

/**
 * Pure Kotlin filename validator guarding create, rename, and archive operations
 * against path separators, traversal names, null bytes, FAT32/exFAT forbidden characters,
 * and UTF-8 byte-length overflow on Linux/Android filesystems.
 */
object FileNameValidator {
    const val MAX_UTF8_BYTES = 255
    private val forbiddenChars = setOf('/', '\\', ':', '*', '?', '"', '<', '>', '|', '\u0000')

    sealed interface ValidationResult {
        data object Valid : ValidationResult
        data class Invalid(val message: String) : ValidationResult
    }

    /**
     * Validates a candidate single file or folder name (not a full path).
     *
     * @param name Candidate name entered by the user.
     * @param existingNames Optional sibling names in the target directory (case-insensitive check).
     * @param currentName Optional current item name when renaming (allows case-only renames).
     */
    fun validate(
        name: String,
        existingNames: Set<String> = emptySet(),
        currentName: String? = null,
    ): ValidationResult {
        if (name.isEmpty() || name.isBlank()) {
            return ValidationResult.Invalid("Name cannot be empty.")
        }
        if (name == "." || name == "..") {
            return ValidationResult.Invalid("This name is reserved.")
        }
        if (name.any { it in forbiddenChars || it.code < 0x20 }) {
            return ValidationResult.Invalid("Name contains invalid characters.")
        }
        if (name.endsWith('.') || name.endsWith(' ')) {
            return ValidationResult.Invalid("Name cannot end with a dot or space.")
        }
        if (name.toByteArray(Charsets.UTF_8).size > MAX_UTF8_BYTES) {
            return ValidationResult.Invalid("Name is too long (maximum 255 bytes).")
        }

        val isCaseOnlyChange = currentName != null &&
            name != currentName &&
            name.equals(currentName, ignoreCase = true)

        if (!isCaseOnlyChange) {
            val conflict = existingNames.any { existing ->
                val isSelf = currentName != null && existing == currentName
                !isSelf && existing.equals(name, ignoreCase = true)
            }
            if (conflict) {
                return ValidationResult.Invalid("An item with this name already exists.")
            }
        }

        return ValidationResult.Valid
    }

    /**
     * Ensures an archive filename ends with `.zip` (case-insensitive).
     */
    fun ensureZipExtension(rawName: String): String {
        val trimmed = rawName.trim()
        return if (trimmed.lowercase().endsWith(".zip")) {
            trimmed
        } else {
            "$trimmed.zip"
        }
    }

    /**
     * Computes the character range of the editable stem before the last file extension dot.
     * Returns full length for folders, dotfiles without an extra extension, or extensionless files.
     */
    fun stemSelectionEnd(name: String, isDirectory: Boolean): Int {
        if (isDirectory) return name.length
        val lastDot = name.lastIndexOf('.')
        return if (lastDot > 0) lastDot else name.length
    }

    /**
     * Generates a non-conflicting sibling name such as `photo (1).jpg` or `Folder (2)`.
     */
    fun generateUniqueName(
        desiredName: String,
        existingNames: Set<String>,
        isDirectory: Boolean,
    ): String {
        val lowerExisting = existingNames.map { it.lowercase() }.toSet()
        if (desiredName.lowercase() !in lowerExisting) return desiredName

        val splitIndex = stemSelectionEnd(desiredName, isDirectory)
        val stem = desiredName.substring(0, splitIndex)
        val ext = desiredName.substring(splitIndex)

        var counter = 1
        while (counter <= 10_000) {
            val suffix = " ($counter)"
            val candidate = truncateStemToFit(stem, suffix, ext)
            if (candidate.lowercase() !in lowerExisting) {
                return candidate
            }
            counter++
        }
        return "${stem}_${System.currentTimeMillis()}$ext"
    }

    private fun truncateStemToFit(stem: String, suffix: String, ext: String): String {
        val reservedBytes = (suffix + ext).toByteArray(Charsets.UTF_8).size
        val maxStemBytes = (MAX_UTF8_BYTES - reservedBytes).coerceAtLeast(1)
        var currentStem = stem
        while (currentStem.toByteArray(Charsets.UTF_8).size > maxStemBytes && currentStem.isNotEmpty()) {
            currentStem = currentStem.dropLast(1)
        }
        return "$currentStem$suffix$ext"
    }
}
