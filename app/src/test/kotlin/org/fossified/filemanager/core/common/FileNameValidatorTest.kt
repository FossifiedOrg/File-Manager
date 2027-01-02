package org.fossified.filemanager.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileNameValidatorTest {
    @Test
    fun acceptsNormalFileAndFolderNames() {
        assertEquals(FileNameValidator.ValidationResult.Valid, FileNameValidator.validate("Report_2027.pdf"))
        assertEquals(FileNameValidator.ValidationResult.Valid, FileNameValidator.validate("My Folder"))
        assertEquals(FileNameValidator.ValidationResult.Valid, FileNameValidator.validate(".nomedia"))
    }

    @Test
    fun rejectsBlankReservedAndForbiddenCharacters() {
        assertTrue(FileNameValidator.validate("") is FileNameValidator.ValidationResult.Invalid)
        assertTrue(FileNameValidator.validate("   ") is FileNameValidator.ValidationResult.Invalid)
        assertTrue(FileNameValidator.validate(".") is FileNameValidator.ValidationResult.Invalid)
        assertTrue(FileNameValidator.validate("..") is FileNameValidator.ValidationResult.Invalid)
        assertTrue(FileNameValidator.validate("a/b") is FileNameValidator.ValidationResult.Invalid)
        assertTrue(FileNameValidator.validate("a\\b") is FileNameValidator.ValidationResult.Invalid)
        assertTrue(FileNameValidator.validate("file:name") is FileNameValidator.ValidationResult.Invalid)
        assertTrue(FileNameValidator.validate("bad*name?") is FileNameValidator.ValidationResult.Invalid)
        assertTrue(FileNameValidator.validate("bad\u0000name") is FileNameValidator.ValidationResult.Invalid)
        assertTrue(FileNameValidator.validate("trailing.") is FileNameValidator.ValidationResult.Invalid)
        assertTrue(FileNameValidator.validate("trailing ") is FileNameValidator.ValidationResult.Invalid)
    }

    @Test
    fun rejectsNameExceeding255Utf8Bytes() {
        val asciiLong = "a".repeat(256)
        val utf8Long = "é".repeat(128) // 256 bytes in UTF-8
        assertTrue(FileNameValidator.validate(asciiLong) is FileNameValidator.ValidationResult.Invalid)
        assertTrue(FileNameValidator.validate(utf8Long) is FileNameValidator.ValidationResult.Invalid)
    }

    @Test
    fun detectsDuplicateConflictsAndAllowsCaseOnlyRename() {
        val existing = setOf("Photo.jpg", "Documents")
        assertTrue(FileNameValidator.validate("photo.jpg", existing) is FileNameValidator.ValidationResult.Invalid)
        assertEquals(
            FileNameValidator.ValidationResult.Valid,
            FileNameValidator.validate("photo.jpg", existing, currentName = "Photo.jpg"),
        )
        assertTrue(
            FileNameValidator.validate("documents", existing, currentName = "Photo.jpg")
                is FileNameValidator.ValidationResult.Invalid,
        )
    }

    @Test
    fun computesStemSelectionEndCorrectly() {
        assertEquals(5, FileNameValidator.stemSelectionEnd("photo.jpg", isDirectory = false))
        assertEquals(11, FileNameValidator.stemSelectionEnd("archive.tar.gz", isDirectory = false))
        assertEquals(8, FileNameValidator.stemSelectionEnd(".nomedia", isDirectory = false))
        assertEquals(6, FileNameValidator.stemSelectionEnd("README", isDirectory = false))
        assertEquals(9, FileNameValidator.stemSelectionEnd("My.Folder", isDirectory = true))
    }

    @Test
    fun ensuresZipExtensionAndGeneratesUniqueNames() {
        assertEquals("backup.zip", FileNameValidator.ensureZipExtension("backup"))
        assertEquals("backup.ZIP", FileNameValidator.ensureZipExtension("backup.ZIP"))

        val existing = setOf("note.txt", "note (1).txt")
        assertEquals(
            "note (2).txt",
            FileNameValidator.generateUniqueName("note.txt", existing, isDirectory = false),
        )
        assertEquals(
            "Folder (1)",
            FileNameValidator.generateUniqueName("Folder", setOf("Folder"), isDirectory = true),
        )
    }
}
