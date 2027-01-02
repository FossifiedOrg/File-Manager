package org.fossified.filemanager.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.fossified.filemanager.core.datastore.TagPreferencesDataSource
import org.fossified.filemanager.core.model.PresetTags
import org.fossified.filemanager.core.model.TagColorKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineTagRepositoryTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun createsDeletesAssignsMigratesAndCleansUpTags() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = TestScope(UnconfinedTestDispatcher(testScheduler)),
            produceFile = { tempFolder.newFile("tags.preferences_pb") },
        )
        val repo = OfflineTagRepository(TagPreferencesDataSource(dataStore))

        val initialTags = repo.tags.first()
        assertEquals(PresetTags.all.size, initialTags.size)

        val custom = repo.createCustomTag("Taxes", TagColorKey.PURPLE)
        assertNotNull(custom)
        assertNull(repo.createCustomTag("taxes", TagColorKey.RED)) // duplicate rejected
        assertNull(repo.createCustomTag("   ", TagColorKey.BLUE)) // blank rejected

        repo.setTagAssigned(
            paths = listOf("/vol/Docs", "/vol/Docs/2027.pdf"),
            tagId = custom!!.id,
            assigned = true,
        )
        repo.setTagAssigned(
            paths = listOf("/vol/Docs/2027.pdf"),
            tagId = PresetTags.IMPORTANT.id,
            assigned = true,
        )

        // Rename parent folder — descendant path migrates automatically.
        repo.migratePaths(mapOf("/vol/Docs" to "/vol/ArchiveDocs"))
        val afterRename = repo.assignments.first()
        assertNull(afterRename["/vol/Docs"])
        assertEquals(setOf(custom.id), afterRename["/vol/ArchiveDocs"])
        assertEquals(setOf(custom.id, PresetTags.IMPORTANT.id), afterRename["/vol/ArchiveDocs/2027.pdf"])

        // Deleting custom tag strips it from assignments while preserving preset tags.
        repo.deleteCustomTag(custom.id)
        val afterTagDelete = repo.assignments.first()
        assertNull(afterTagDelete["/vol/ArchiveDocs"])
        assertEquals(setOf(PresetTags.IMPORTANT.id), afterTagDelete["/vol/ArchiveDocs/2027.pdf"])

        // Removing folder path cleans up descendant assignments.
        repo.removePaths(listOf("/vol/ArchiveDocs"))
        assertTrue(repo.assignments.first().isEmpty())
    }
}
