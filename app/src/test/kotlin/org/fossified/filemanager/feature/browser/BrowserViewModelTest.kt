package org.fossified.filemanager.feature.browser

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.fossified.filemanager.core.data.BrowserPreferencesRepository
import org.fossified.filemanager.core.data.StorageRepository
import org.fossified.filemanager.core.model.BrowserViewMode
import org.fossified.filemanager.core.model.DirectoryResult
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.model.StorageVolumeInfo
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BrowserViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun buildsRootAndNestedBreadcrumbs() {
        val rootCrumbs = BrowserViewModel.buildBreadcrumbs(
            rootPath = "/storage/emulated/0",
            currentPath = "/storage/emulated/0",
            volumeLabel = "Phone storage",
        )
        assertEquals(listOf(BreadcrumbItem("Phone storage", "/storage/emulated/0")), rootCrumbs)

        val nestedCrumbs = BrowserViewModel.buildBreadcrumbs(
            rootPath = "/storage/emulated/0",
            currentPath = "/storage/emulated/0/DCIM/Camera",
            volumeLabel = "Phone storage",
        )
        assertEquals(
            listOf(
                BreadcrumbItem("Phone storage", "/storage/emulated/0"),
                BreadcrumbItem("DCIM", "/storage/emulated/0/DCIM"),
                BreadcrumbItem("Camera", "/storage/emulated/0/DCIM/Camera"),
            ),
            nestedCrumbs,
        )
    }

    @Test
    fun navigatesIntoFolderPopulatesCountsAndNavigatesUp() = runTest {
        val repo = FakeStorageRepository()
        val prefs = FakeBrowserPreferencesRepository()
        val vm = BrowserViewModel(
            volumeId = "primary",
            volumeLabel = "Phone storage",
            rootPath = "/vol",
            storageRepository = repo,
            browserPreferencesRepository = prefs,
        )
        advanceUntilIdle()

        assertEquals(listOf("DCIM", "notes.txt"), vm.uiState.value.entries.map { it.name })
        assertEquals(4, vm.uiState.value.entries.first().childCount)

        vm.openFolder(vm.uiState.value.entries.first())
        advanceUntilIdle()
        assertEquals("/vol/DCIM", vm.uiState.value.currentPath)
        assertEquals("DCIM", vm.uiState.value.currentTitle)

        assertTrue(vm.navigateUp())
        advanceUntilIdle()
        assertEquals("/vol", vm.uiState.value.currentPath)
        assertFalse(vm.navigateUp())
    }

    @Test
    fun togglesAndPersistsViewMode() = runTest {
        val repo = FakeStorageRepository()
        val prefs = FakeBrowserPreferencesRepository(initial = BrowserViewMode.GRID)
        val vm = BrowserViewModel(
            volumeId = "primary",
            volumeLabel = "Phone storage",
            rootPath = "/vol",
            storageRepository = repo,
            browserPreferencesRepository = prefs,
        )
        advanceUntilIdle()

        assertEquals(BrowserViewMode.GRID, vm.uiState.value.viewMode)

        vm.toggleViewMode()
        advanceUntilIdle()
        assertEquals(BrowserViewMode.LIST, vm.uiState.value.viewMode)
        assertEquals(BrowserViewMode.LIST, prefs.current)

        vm.toggleViewMode()
        advanceUntilIdle()
        assertEquals(BrowserViewMode.GRID, vm.uiState.value.viewMode)
        assertEquals(BrowserViewMode.GRID, prefs.current)
    }

    private class FakeBrowserPreferencesRepository(
        initial: BrowserViewMode = BrowserViewMode.LIST,
    ) : BrowserPreferencesRepository {
        private val state = MutableStateFlow(initial)
        override val viewMode: Flow<BrowserViewMode> = state.asStateFlow()
        val current: BrowserViewMode get() = state.value

        override suspend fun setViewMode(mode: BrowserViewMode) {
            state.value = mode
        }
    }

    private class FakeStorageRepository : StorageRepository {
        override suspend fun getMountedVolumes(): List<StorageVolumeInfo> = emptyList()
        override fun observeVolumeChanges(): Flow<Unit> = emptyFlow()

        override suspend fun listDirectory(
            directoryPath: String,
            allowedRootPath: String,
            showHidden: Boolean,
        ): DirectoryResult = when (directoryPath) {
            "/vol" -> DirectoryResult.Success(
                path = "/vol",
                entries = listOf(
                    FileEntry("DCIM", "/vol/DCIM", true, 0L, 1_000L),
                    FileEntry("notes.txt", "/vol/notes.txt", false, 120L, 2_000L),
                ),
            )
            "/vol/DCIM" -> DirectoryResult.Success(
                path = "/vol/DCIM",
                entries = listOf(
                    FileEntry("photo.jpg", "/vol/DCIM/photo.jpg", false, 5_000L, 3_000L),
                ),
            )
            else -> DirectoryResult.NotFound(directoryPath)
        }

        override suspend fun countDirectChildren(
            directoryPath: String,
            allowedRootPath: String,
            showHidden: Boolean,
        ): Int? = if (directoryPath == "/vol/DCIM") 4 else null
    }
}
