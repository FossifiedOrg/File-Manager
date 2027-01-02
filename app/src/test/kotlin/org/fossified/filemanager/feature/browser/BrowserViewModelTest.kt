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
import org.fossified.filemanager.core.data.ClipboardStore
import org.fossified.filemanager.core.data.StorageRepository
import org.fossified.filemanager.core.model.AppFolderBadge
import org.fossified.filemanager.core.model.BrowserAppSortOption
import org.fossified.filemanager.core.model.BrowserDisplayMode
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.BrowserViewMode
import org.fossified.filemanager.core.model.DirectoryResult
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.model.FileOperationType
import org.fossified.filemanager.core.model.StorageVolumeInfo
import org.fossified.filemanager.core.security.PathValidator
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

        assertEquals(listOf("DCIM", "a.txt", "z.bin"), vm.uiState.value.entries.map { it.name })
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

    @Test
    fun selectsSortOptionReSortsAndPersists() = runTest {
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

        assertEquals(BrowserSortOption.BY_NAME, vm.uiState.value.sortOption)
        assertEquals(listOf("DCIM", "a.txt", "z.bin"), vm.uiState.value.entries.map { it.name })

        vm.selectSortOption(BrowserSortOption.LARGEST_FIRST)
        advanceUntilIdle()
        assertEquals(BrowserSortOption.LARGEST_FIRST, vm.uiState.value.sortOption)
        assertEquals(BrowserSortOption.LARGEST_FIRST, prefs.currentSort)
        assertEquals(listOf("DCIM", "z.bin", "a.txt"), vm.uiState.value.entries.map { it.name })

        vm.selectSortOption(BrowserSortOption.NEWEST_FIRST)
        advanceUntilIdle()
        assertEquals(listOf("DCIM", "a.txt", "z.bin"), vm.uiState.value.entries.map { it.name })
    }

    @Test
    fun switchesToAppModeSortsByCountAndStepsBackToHub() = runTest {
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

        vm.selectDisplayMode(BrowserDisplayMode.APP)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isAppModeRoot)
        assertEquals(BrowserDisplayMode.APP, prefs.currentDisplay)
        assertEquals(listOf("Albums", "Screenshots"), vm.uiState.value.entries.map { it.name })

        vm.selectAppSortOption(BrowserAppSortOption.BY_NAME)
        advanceUntilIdle()
        assertEquals(listOf("Albums", "Screenshots"), vm.uiState.value.entries.map { it.name })

        // Open nested app folder (depth 2) and ensure single back returns straight to App mode hub.
        vm.openFolder(vm.uiState.value.entries.last())
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isAppModeRoot)
        assertEquals("Screenshots", vm.uiState.value.currentTitle)

        assertTrue(vm.navigateUp())
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isAppModeRoot)
        assertEquals("/vol", vm.uiState.value.currentPath)
    }

    @Test
    fun selectionModeSkipsAndroidShowsWarningAndHandlesBackPrecedence() = runTest {
        val repo = FakeStorageRepository(includeAndroid = true)
        val prefs = FakeBrowserPreferencesRepository()
        val clipboard = ClipboardStore()
        val vm = BrowserViewModel(
            volumeId = "primary",
            volumeLabel = "Phone storage",
            rootPath = "/vol",
            storageRepository = repo,
            browserPreferencesRepository = prefs,
            clipboardStore = clipboard,
        )
        advanceUntilIdle()

        val androidEntry = vm.uiState.value.entries.first { it.name == "Android" }
        val dcimEntry = vm.uiState.value.entries.first { it.name == "DCIM" }

        vm.enterSelectionMode()
        assertTrue(vm.uiState.value.selectionMode)
        assertEquals(0, vm.uiState.value.selectedCount)

        // Select All selects all non-protected items; Android stays unchecked.
        vm.toggleSelectAll()
        assertFalse(androidEntry.path in vm.uiState.value.selectedPaths)
        assertTrue(dcimEntry.path in vm.uiState.value.selectedPaths)
        assertTrue(vm.uiState.value.allSelectableSelected)
        assertEquals(3, vm.uiState.value.selectedCount)

        // Tapping Android keeps it unchecked and raises the exact warning pill message.
        vm.toggleSelection(androidEntry)
        assertFalse(androidEntry.path in vm.uiState.value.selectedPaths)
        assertEquals(PathValidator.SYSTEM_DIR_WARNING_MESSAGE, vm.uiState.value.warningMessage)

        // Queue copy stores clipboard and exits selection mode.
        vm.queueCopySelection()
        assertFalse(vm.uiState.value.selectionMode)
        assertEquals(FileOperationType.COPY, clipboard.clipboard.value?.type)
        assertEquals(3, clipboard.clipboard.value?.items?.size)

        // Back exits dialog first, then selection mode before navigating up.
        vm.enterSelectionMode(dcimEntry)
        vm.requestDeleteDialog()
        assertTrue(vm.uiState.value.activeDialog is BrowserDialogState.DeleteConfirm)
        assertTrue(vm.navigateUp())
        assertEquals(null, vm.uiState.value.activeDialog)
        assertTrue(vm.uiState.value.selectionMode)
        assertTrue(vm.navigateUp())
        assertFalse(vm.uiState.value.selectionMode)
    }

    private class FakeBrowserPreferencesRepository(
        initial: BrowserViewMode = BrowserViewMode.LIST,
        initialSort: BrowserSortOption = BrowserSortOption.BY_NAME,
        initialDisplay: BrowserDisplayMode = BrowserDisplayMode.SYSTEM,
        initialAppSort: BrowserAppSortOption = BrowserAppSortOption.BY_ITEM_COUNT,
    ) : BrowserPreferencesRepository {
        private val state = MutableStateFlow(initial)
        private val sortState = MutableStateFlow(initialSort)
        private val displayState = MutableStateFlow(initialDisplay)
        private val appSortState = MutableStateFlow(initialAppSort)

        override val viewMode: Flow<BrowserViewMode> = state.asStateFlow()
        override val sortOption: Flow<BrowserSortOption> = sortState.asStateFlow()
        override val displayMode: Flow<BrowserDisplayMode> = displayState.asStateFlow()
        override val appSortOption: Flow<BrowserAppSortOption> = appSortState.asStateFlow()

        val current: BrowserViewMode get() = state.value
        val currentSort: BrowserSortOption get() = sortState.value
        val currentDisplay: BrowserDisplayMode get() = displayState.value

        override suspend fun setViewMode(mode: BrowserViewMode) {
            state.value = mode
        }

        override suspend fun setSortOption(option: BrowserSortOption) {
            sortState.value = option
        }

        override suspend fun setDisplayMode(mode: BrowserDisplayMode) {
            displayState.value = mode
        }

        override suspend fun setAppSortOption(option: BrowserAppSortOption) {
            appSortState.value = option
        }
    }

    private class FakeStorageRepository(
        private val includeAndroid: Boolean = false,
    ) : StorageRepository {
        override suspend fun getMountedVolumes(): List<StorageVolumeInfo> = emptyList()
        override fun observeVolumeChanges(): Flow<Unit> = emptyFlow()

        override suspend fun listDirectory(
            directoryPath: String,
            allowedRootPath: String,
            showHidden: Boolean,
            displayMode: BrowserDisplayMode,
        ): DirectoryResult = when (directoryPath) {
            "/vol" -> DirectoryResult.Success(
                path = "/vol",
                entries = buildList {
                    if (includeAndroid) {
                        add(FileEntry("Android", "/vol/Android", true, 0L, 500L))
                    }
                    add(FileEntry("DCIM", "/vol/DCIM", true, 0L, 1_000L))
                    add(FileEntry("a.txt", "/vol/a.txt", false, 100L, 5_000L))
                    add(FileEntry("z.bin", "/vol/z.bin", false, 900L, 2_000L))
                },
            )
            "/vol/DCIM" -> DirectoryResult.Success(
                path = "/vol/DCIM",
                entries = listOf(
                    FileEntry("photo.jpg", "/vol/DCIM/photo.jpg", false, 5_000L, 3_000L),
                ),
            )
            "/vol/Pictures/Screenshots" -> DirectoryResult.Success(
                path = "/vol/Pictures/Screenshots",
                entries = listOf(
                    FileEntry("s1.png", "/vol/Pictures/Screenshots/s1.png", false, 2_000L, 4_000L),
                ),
            )
            else -> DirectoryResult.NotFound(directoryPath)
        }

        override suspend fun listAppFolders(allowedRootPath: String): DirectoryResult =
            DirectoryResult.Success(
                path = allowedRootPath,
                entries = listOf(
                    FileEntry("Screenshots", "$allowedRootPath/Pictures/Screenshots", true, 0L, 0L, childCount = 101, appBadge = AppFolderBadge.SCREENSHOTS),
                    FileEntry("Albums", "$allowedRootPath/DCIM", true, 0L, 0L, childCount = 746, appBadge = AppFolderBadge.ALBUMS),
                ),
            )

        override suspend fun countDirectChildren(
            directoryPath: String,
            allowedRootPath: String,
            showHidden: Boolean,
        ): Int? = if (directoryPath == "/vol/DCIM") 4 else null
    }
}
