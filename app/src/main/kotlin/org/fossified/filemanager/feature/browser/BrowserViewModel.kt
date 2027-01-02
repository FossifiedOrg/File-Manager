package org.fossified.filemanager.feature.browser

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.fossified.filemanager.core.data.BrowserPreferencesRepository
import org.fossified.filemanager.core.data.ClipboardStore
import org.fossified.filemanager.core.data.StorageRepository
import org.fossified.filemanager.core.data.TagRepository
import org.fossified.filemanager.core.model.BrowserAppSortOption
import org.fossified.filemanager.core.model.BrowserDisplayMode
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.BrowserViewMode
import org.fossified.filemanager.core.model.ConflictStrategy
import org.fossified.filemanager.core.model.DirectoryResult
import org.fossified.filemanager.core.model.FileDetailsInfo
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.model.FileEntrySorter
import org.fossified.filemanager.core.model.FileOperationType
import org.fossified.filemanager.core.model.PendingClipboard
import org.fossified.filemanager.core.model.StorageAccessState
import org.fossified.filemanager.core.model.TagColorKey
import org.fossified.filemanager.core.security.PathValidator
import org.fossified.filemanager.core.storage.ConflictDecision
import org.fossified.filemanager.core.storage.FileOperationEngine

/**
 * Unidirectional state holder for browsing files and folders inside a single mounted volume,
 * including multi-select, system-directory warnings, clipboard Copy/Move, Delete, Rename,
 * ZIP compression, offline Tags, and async Details inspection.
 */
class BrowserViewModel(
    private val volumeId: String,
    private val volumeLabel: String,
    private val rootPath: String,
    private val storageRepository: StorageRepository,
    private val browserPreferencesRepository: BrowserPreferencesRepository,
    private val clipboardStore: ClipboardStore = ClipboardStore(),
    private val fileOperationEngine: FileOperationEngine = FileOperationEngine(),
    private val tagRepository: TagRepository? = null,
    initialDirectoryPath: String? = null,
) : ViewModel() {

    private val normalizedRoot = rootPath.trimEnd('/').ifEmpty { "/" }
    private val startDirectory = initialDirectoryPath
        ?.trimEnd('/')
        ?.takeIf { it.isNotEmpty() && PathValidator.resolveWithinRoot(it, normalizedRoot) != null }
        ?: normalizedRoot

    private val _uiState = MutableStateFlow(
        BrowserUiState(
            volumeId = volumeId,
            volumeLabel = volumeLabel,
            rootPath = normalizedRoot,
            currentPath = startDirectory,
            currentTitle = if (startDirectory == normalizedRoot) volumeLabel else startDirectory.substringAfterLast('/'),
            breadcrumbs = buildBreadcrumbs(normalizedRoot, startDirectory, volumeLabel),
        ),
    )
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var childCountJob: Job? = null
    private var loadingIndicatorJob: Job? = null
    private var warningJob: Job? = null
    private var operationJob: Job? = null
    private var detailsJob: Job? = null
    private var appFolderRootPath: String? = null
    private var conflictDeferred: CompletableDeferred<ConflictDecision>? = null

    init {
        viewModelScope.launch {
            val initial = combine(
                browserPreferencesRepository.viewMode,
                browserPreferencesRepository.displayMode,
                browserPreferencesRepository.sortOption,
                browserPreferencesRepository.appSortOption,
            ) { viewMode, displayMode, sortOption, appSortOption ->
                InitialPreferences(viewMode, displayMode, sortOption, appSortOption)
            }.first()

            val effectiveMode = if (startDirectory != normalizedRoot && initial.displayMode == BrowserDisplayMode.APP) {
                BrowserDisplayMode.SYSTEM
            } else {
                initial.displayMode
            }
            _uiState.update {
                it.copy(
                    viewMode = initial.viewMode,
                    displayMode = effectiveMode,
                    sortOption = initial.sortOption,
                    appSortOption = initial.appSortOption,
                )
            }
            loadCurrent(startDirectory, effectiveMode)
            observePreferences()
        }
        observeVolumeChanges()
        observeClipboard()
        observeTags()
    }

    private data class InitialPreferences(
        val viewMode: BrowserViewMode,
        val displayMode: BrowserDisplayMode,
        val sortOption: BrowserSortOption,
        val appSortOption: BrowserAppSortOption,
    )

    fun toggleViewMode() {
        if (_uiState.value.selectionMode) return
        val next = _uiState.value.viewMode.toggled()
        _uiState.update { it.copy(viewMode = next) }
        viewModelScope.launch {
            browserPreferencesRepository.setViewMode(next)
        }
    }

    fun selectDisplayMode(mode: BrowserDisplayMode) {
        if (_uiState.value.selectionMode) return
        if (_uiState.value.displayMode == mode) return
        appFolderRootPath = null
        // Clear previous mode's items immediately so stale files never flash under App mode chrome.
        _uiState.update {
            it.copy(
                displayMode = mode,
                entries = emptyList(),
                selectedPaths = emptySet(),
                selectionMode = false,
                errorKind = null,
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            browserPreferencesRepository.setDisplayMode(mode)
        }
        val targetPath = if (mode == BrowserDisplayMode.APP) normalizedRoot else _uiState.value.currentPath
        loadCurrent(targetPath, mode)
    }

    fun selectSortOption(option: BrowserSortOption) {
        if (_uiState.value.selectionMode) return
        if (_uiState.value.sortOption == option) return
        _uiState.update { state ->
            state.copy(
                sortOption = option,
                entries = if (state.isAppModeRoot) {
                    state.entries
                } else {
                    FileEntrySorter.sort(state.entries, option)
                },
            )
        }
        viewModelScope.launch {
            browserPreferencesRepository.setSortOption(option)
        }
    }

    fun selectAppSortOption(option: BrowserAppSortOption) {
        if (_uiState.value.selectionMode) return
        if (_uiState.value.appSortOption == option) return
        _uiState.update { state ->
            state.copy(
                appSortOption = option,
                entries = if (state.isAppModeRoot) {
                    FileEntrySorter.sortAppFolders(state.entries, option)
                } else {
                    state.entries
                },
            )
        }
        viewModelScope.launch {
            browserPreferencesRepository.setAppSortOption(option)
        }
    }

    // -------------------------------------------------------------------------
    // Selection Mode & System-Directory Guard
    // -------------------------------------------------------------------------

    fun enterSelectionMode(initialEntry: FileEntry? = null) {
        if (_uiState.value.isAppModeRoot) return
        if (initialEntry != null && PathValidator.isSystemProtectedPath(initialEntry.path, normalizedRoot)) {
            _uiState.update { it.copy(selectionMode = true, selectedPaths = emptySet()) }
            showWarning(PathValidator.SYSTEM_DIR_WARNING_MESSAGE, showFolderIcon = true)
            return
        }
        _uiState.update {
            it.copy(
                selectionMode = true,
                selectedPaths = if (initialEntry != null) setOf(initialEntry.path) else emptySet(),
            )
        }
    }

    fun exitSelectionMode() {
        _uiState.update {
            it.copy(
                selectionMode = false,
                selectedPaths = emptySet(),
                activeDialog = null,
            )
        }
    }

    fun toggleSelection(entry: FileEntry) {
        if (_uiState.value.isAppModeRoot) return
        if (PathValidator.isSystemProtectedPath(entry.path, normalizedRoot)) {
            showWarning(PathValidator.SYSTEM_DIR_WARNING_MESSAGE, showFolderIcon = true)
            return
        }
        _uiState.update { state ->
            val next = if (entry.path in state.selectedPaths) {
                state.selectedPaths - entry.path
            } else {
                state.selectedPaths + entry.path
            }
            state.copy(selectionMode = true, selectedPaths = next)
        }
    }

    fun toggleSelectAll() {
        val state = _uiState.value
        if (state.isAppModeRoot) return
        val selectable = state.selectableEntries
        if (selectable.isEmpty()) {
            if (state.entries.isNotEmpty()) {
                showWarning(PathValidator.SYSTEM_DIR_WARNING_MESSAGE, showFolderIcon = true)
            }
            return
        }
        val allSelected = selectable.all { it.path in state.selectedPaths }
        val nextPaths = if (allSelected) {
            emptySet()
        } else {
            selectable.map { it.path }.toSet()
        }
        _uiState.update { it.copy(selectedPaths = nextPaths) }
    }

    fun showWarning(message: String, showFolderIcon: Boolean = false) {
        warningJob?.cancel()
        _uiState.update {
            it.copy(
                warningMessage = message,
                warningShowsFolderIcon = showFolderIcon,
            )
        }
        warningJob = viewModelScope.launch {
            delay(WARNING_DISMISS_MILLIS)
            _uiState.update { it.copy(warningMessage = null) }
        }
    }

    fun dismissWarning() {
        warningJob?.cancel()
        _uiState.update { it.copy(warningMessage = null) }
    }

    // -------------------------------------------------------------------------
    // Bottom Actions: Copy, Move, Delete
    // -------------------------------------------------------------------------

    fun queueCopySelection() {
        val selected = _uiState.value.selectedEntries
        if (selected.isEmpty()) return
        if (containsProtected(selected)) {
            showWarning(PathValidator.SYSTEM_DIR_WARNING_MESSAGE, showFolderIcon = true)
            return
        }
        clipboardStore.set(
            PendingClipboard(
                type = FileOperationType.COPY,
                items = selected,
                sourceDirectory = _uiState.value.currentPath,
                sourceVolumeRoot = normalizedRoot,
            ),
        )
        exitSelectionMode()
        showWarning("Navigate to a folder and tap Paste here", showFolderIcon = false)
    }

    fun queueMoveSelection() {
        val selected = _uiState.value.selectedEntries
        if (selected.isEmpty()) return
        if (containsProtected(selected)) {
            showWarning(PathValidator.SYSTEM_DIR_WARNING_MESSAGE, showFolderIcon = true)
            return
        }
        clipboardStore.set(
            PendingClipboard(
                type = FileOperationType.MOVE,
                items = selected,
                sourceDirectory = _uiState.value.currentPath,
                sourceVolumeRoot = normalizedRoot,
            ),
        )
        exitSelectionMode()
        showWarning("Navigate to a folder and tap Move here", showFolderIcon = false)
    }

    fun cancelClipboard() {
        clipboardStore.clear()
    }

    fun pasteClipboardHere() {
        val state = _uiState.value
        val clipboard = state.clipboard ?: return
        if (state.isAppModeRoot) {
            showWarning("Open a folder before pasting items.", showFolderIcon = false)
            return
        }
        if (state.isCurrentDirectoryProtected) {
            showWarning(PathValidator.SYSTEM_DIR_WARNING_MESSAGE, showFolderIcon = true)
            return
        }

        val destPath = state.currentPath
        if (clipboard.items.any { it.isDirectory && PathValidator.isSameOrDescendant(destPath, it.path) }) {
            showWarning("Cannot move or copy a folder into itself.", showFolderIcon = true)
            return
        }
        if (clipboard.type == FileOperationType.MOVE &&
            clipboard.sourceDirectory.trimEnd('/') == destPath.trimEnd('/')
        ) {
            showWarning("Already in this folder.", showFolderIcon = false)
            return
        }

        operationJob?.cancel()
        operationJob = viewModelScope.launch {
            try {
                val result = fileOperationEngine.copyOrMoveEntries(
                    operationType = clipboard.type,
                    items = clipboard.items,
                    sourceVolumeRoot = clipboard.sourceVolumeRoot,
                    destinationDirPath = destPath,
                    destinationVolumeRoot = normalizedRoot,
                    onProgress = { progress ->
                        _uiState.update { it.copy(operationProgress = progress) }
                    },
                    onConflict = { conflict ->
                        val deferred = CompletableDeferred<ConflictDecision>()
                        conflictDeferred = deferred
                        _uiState.update { it.copy(pendingConflict = conflict) }
                        try {
                            deferred.await()
                        } finally {
                            conflictDeferred = null
                            _uiState.update { it.copy(pendingConflict = null) }
                        }
                    },
                )
                if (result.renamedMapping.isNotEmpty()) {
                    tagRepository?.migratePaths(result.renamedMapping)
                }
                if (!result.hasFailures) {
                    clipboardStore.clear()
                }
                _uiState.update { it.copy(operationProgress = null, pendingConflict = null) }
                showWarning(result.message, showFolderIcon = false)
                refresh()
            } catch (_: CancellationException) {
                _uiState.update { it.copy(operationProgress = null, pendingConflict = null) }
                showWarning("Operation cancelled.", showFolderIcon = false)
                refresh()
            }
        }
    }

    fun resolveConflict(strategy: ConflictStrategy, applyToAll: Boolean) {
        conflictDeferred?.complete(ConflictDecision(strategy = strategy, applyToAll = applyToAll))
    }

    fun cancelActiveOperation() {
        conflictDeferred?.cancel()
        operationJob?.cancel()
        _uiState.update { it.copy(operationProgress = null, pendingConflict = null) }
    }

    fun requestDeleteDialog() {
        val selected = _uiState.value.selectedEntries
        if (selected.isEmpty()) return
        if (containsProtected(selected)) {
            showWarning(PathValidator.SYSTEM_DIR_WARNING_MESSAGE, showFolderIcon = true)
            return
        }
        _uiState.update { it.copy(activeDialog = BrowserDialogState.DeleteConfirm(selected)) }
    }

    fun confirmDelete() {
        val dialog = _uiState.value.activeDialog as? BrowserDialogState.DeleteConfirm ?: return
        _uiState.update { it.copy(activeDialog = null) }
        operationJob?.cancel()
        operationJob = viewModelScope.launch {
            try {
                val result = fileOperationEngine.deleteEntries(
                    items = dialog.items,
                    volumeRootPath = normalizedRoot,
                    onProgress = { progress ->
                        _uiState.update { it.copy(operationProgress = progress) }
                    },
                )
                if (result.deletedPaths.isNotEmpty()) {
                    tagRepository?.removePaths(result.deletedPaths)
                }
                _uiState.update { it.copy(operationProgress = null) }
                exitSelectionMode()
                showWarning(result.message, showFolderIcon = false)
                refresh()
            } catch (_: CancellationException) {
                _uiState.update { it.copy(operationProgress = null) }
                showWarning("Delete cancelled.", showFolderIcon = false)
                refresh()
            }
        }
    }

    // -------------------------------------------------------------------------
    // More Menu Actions: Compress, Rename, Tags, Details
    // -------------------------------------------------------------------------

    fun requestCompressDialog() {
        val selected = _uiState.value.selectedEntries
        if (selected.isEmpty()) return
        if (containsProtected(selected)) {
            showWarning(PathValidator.SYSTEM_DIR_WARNING_MESSAGE, showFolderIcon = true)
            return
        }
        _uiState.update { it.copy(activeDialog = BrowserDialogState.Compress(selected)) }
    }

    fun confirmCompress(archiveName: String) {
        val dialog = _uiState.value.activeDialog as? BrowserDialogState.Compress ?: return
        _uiState.update { it.copy(activeDialog = null) }
        operationJob?.cancel()
        operationJob = viewModelScope.launch {
            try {
                val result = fileOperationEngine.compressToZip(
                    items = dialog.items,
                    destinationDirPath = _uiState.value.currentPath,
                    rawArchiveName = archiveName,
                    volumeRootPath = normalizedRoot,
                    onProgress = { progress ->
                        _uiState.update { it.copy(operationProgress = progress) }
                    },
                )
                _uiState.update { it.copy(operationProgress = null) }
                if (!result.hasFailures) {
                    exitSelectionMode()
                }
                showWarning(result.message, showFolderIcon = false)
                refresh()
            } catch (_: CancellationException) {
                _uiState.update { it.copy(operationProgress = null) }
                showWarning("Compression cancelled.", showFolderIcon = false)
                refresh()
            }
        }
    }

    fun requestRenameDialog() {
        val selected = _uiState.value.selectedEntries
        if (selected.size != 1) return
        val single = selected.first()
        if (PathValidator.isSystemProtectedPath(single.path, normalizedRoot)) {
            showWarning(PathValidator.SYSTEM_DIR_WARNING_MESSAGE, showFolderIcon = true)
            return
        }
        _uiState.update { it.copy(activeDialog = BrowserDialogState.Rename(single)) }
    }

    fun confirmRename(newName: String) {
        val dialog = _uiState.value.activeDialog as? BrowserDialogState.Rename ?: return
        _uiState.update { it.copy(activeDialog = null) }
        viewModelScope.launch {
            val result = fileOperationEngine.renameEntry(
                entry = dialog.entry,
                newName = newName,
                volumeRootPath = normalizedRoot,
            )
            if (result.renamedMapping.isNotEmpty()) {
                tagRepository?.migratePaths(result.renamedMapping)
            }
            if (!result.hasFailures) {
                exitSelectionMode()
            }
            showWarning(result.message, showFolderIcon = false)
            refresh()
        }
    }

    fun requestTagsDialog() {
        val paths = _uiState.value.selectedPaths
        if (paths.isEmpty()) return
        _uiState.update { it.copy(activeDialog = BrowserDialogState.Tags(paths)) }
    }

    fun toggleTagForSelection(tagId: String, assign: Boolean) {
        val dialog = _uiState.value.activeDialog as? BrowserDialogState.Tags ?: return
        viewModelScope.launch {
            tagRepository?.setTagAssigned(dialog.selectedPaths, tagId, assign)
        }
    }

    fun createCustomTag(name: String, colorKey: TagColorKey) {
        viewModelScope.launch {
            val created = tagRepository?.createCustomTag(name, colorKey)
            if (created == null) {
                showWarning("Tag name is empty or already exists.", showFolderIcon = false)
            }
        }
    }

    fun deleteCustomTag(tagId: String) {
        viewModelScope.launch {
            tagRepository?.deleteCustomTag(tagId)
        }
    }

    fun requestDetailsDialog() {
        val selected = _uiState.value.selectedEntries
        if (selected.isEmpty()) return

        detailsJob?.cancel()
        val assignedIds = if (selected.size == 1) {
            _uiState.value.tagsForPath(selected.first().path).map { it.id }.toSet()
        } else {
            emptySet()
        }
        val initialInfo = FileDetailsInfo(
            isMultiple = selected.size > 1,
            displayName = if (selected.size == 1) selected.first().name else "${selected.size} items selected",
            path = _uiState.value.currentPath,
            typeLabel = if (selected.size == 1) {
                if (selected.first().isDirectory) "Folder" else "File"
            } else {
                "Calculating…"
            },
            isCalculatingSize = true,
            lastModifiedMillis = selected.singleOrNull()?.lastModifiedMillis,
        )
        _uiState.update {
            it.copy(activeDialog = BrowserDialogState.Details(initialInfo, assignedIds))
        }

        detailsJob = viewModelScope.launch {
            val info = fileOperationEngine.inspectDetails(selected, normalizedRoot)
            _uiState.update { state ->
                if (state.activeDialog is BrowserDialogState.Details) {
                    state.copy(activeDialog = BrowserDialogState.Details(info, assignedIds))
                } else {
                    state
                }
            }
        }
    }

    fun dismissDialog() {
        detailsJob?.cancel()
        _uiState.update { it.copy(activeDialog = null) }
    }

    // -------------------------------------------------------------------------
    // Navigation & Loading
    // -------------------------------------------------------------------------

    fun openFolder(entry: FileEntry) {
        if (_uiState.value.selectionMode) {
            toggleSelection(entry)
            return
        }
        if (!entry.isDirectory) return
        if (_uiState.value.isAppModeRoot) {
            appFolderRootPath = entry.path.trimEnd('/')
            loadDirectory(
                targetPath = entry.path,
                displayMode = BrowserDisplayMode.APP,
                overrideTitle = entry.name,
            )
        } else {
            loadCurrent(entry.path, _uiState.value.displayMode)
        }
    }

    fun navigateToBreadcrumb(path: String) {
        if (_uiState.value.selectionMode) exitSelectionMode()
        if (path == _uiState.value.currentPath) return
        if (path == normalizedRoot && _uiState.value.displayMode == BrowserDisplayMode.APP) {
            appFolderRootPath = null
        }
        loadCurrent(path, _uiState.value.displayMode)
    }

    /**
     * Back button precedence:
     * 1. Dismiss open dialog.
     * 2. Exit selection mode & clear selection.
     * 3. Navigate up one folder (or return to App mode hub).
     * 4. Return `false` at volume root so host pops back to Dashboard.
     */
    fun navigateUp(): Boolean {
        if (_uiState.value.activeDialog != null) {
            dismissDialog()
            return true
        }
        if (_uiState.value.selectionMode) {
            exitSelectionMode()
            return true
        }

        val current = _uiState.value.currentPath.trimEnd('/').ifEmpty { "/" }
        if (current == normalizedRoot) return false

        val appRoot = appFolderRootPath
        if (appRoot != null && _uiState.value.displayMode == BrowserDisplayMode.APP && current == appRoot) {
            appFolderRootPath = null
            loadCurrent(normalizedRoot, BrowserDisplayMode.APP)
            return true
        }

        val parent = File(current).parent ?: return false
        val safeParent = if (parent.length < normalizedRoot.length) normalizedRoot else parent
        loadCurrent(safeParent, _uiState.value.displayMode)
        return true
    }

    fun refresh() {
        loadCurrent(_uiState.value.currentPath, _uiState.value.displayMode)
    }

    fun onPermissionChecked(accessState: StorageAccessState) {
        if (accessState == StorageAccessState.GRANTED) {
            _uiState.update { it.copy(permissionDialogState = null) }
            if (_uiState.value.errorKind == BrowserErrorKind.PERMISSION_DENIED) {
                loadCurrent(_uiState.value.currentPath, _uiState.value.displayMode)
            }
        } else {
            cancelJobs()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    entries = emptyList(),
                    errorKind = BrowserErrorKind.PERMISSION_DENIED,
                    errorMessage = "Storage permission is required to view files.",
                )
            }
        }
    }

    fun showPermissionDialog(accessState: StorageAccessState) {
        _uiState.update { it.copy(permissionDialogState = accessState) }
    }

    fun dismissPermissionDialog() {
        _uiState.update { it.copy(permissionDialogState = null) }
    }

    private fun containsProtected(items: List<FileEntry>): Boolean {
        return items.any { PathValidator.isSystemProtectedPath(it.path, normalizedRoot) }
    }

    private fun observeClipboard() {
        viewModelScope.launch {
            clipboardStore.clipboard.collect { clip ->
                _uiState.update { it.copy(clipboard = clip) }
            }
        }
    }

    private fun observeTags() {
        val repo = tagRepository ?: return
        viewModelScope.launch {
            repo.tags.collect { tagList ->
                _uiState.update { it.copy(availableTags = tagList) }
            }
        }
        viewModelScope.launch {
            repo.assignments.collect { map ->
                _uiState.update { it.copy(tagAssignments = map) }
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            browserPreferencesRepository.viewMode.collect { mode ->
                _uiState.update { it.copy(viewMode = mode) }
            }
        }
        viewModelScope.launch {
            browserPreferencesRepository.sortOption.collect { option ->
                _uiState.update { state ->
                    if (state.sortOption == option) {
                        state
                    } else {
                        state.copy(
                            sortOption = option,
                            entries = if (state.isAppModeRoot) {
                                state.entries
                            } else {
                                FileEntrySorter.sort(state.entries, option)
                            },
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            browserPreferencesRepository.appSortOption.collect { option ->
                _uiState.update { state ->
                    if (state.appSortOption == option) {
                        state
                    } else {
                        state.copy(
                            appSortOption = option,
                            entries = if (state.isAppModeRoot) {
                                FileEntrySorter.sortAppFolders(state.entries, option)
                            } else {
                                state.entries
                            },
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            browserPreferencesRepository.displayMode.collect { mode ->
                if (_uiState.value.displayMode != mode && !_uiState.value.selectionMode) {
                    selectDisplayMode(mode)
                }
            }
        }
    }

    private fun observeVolumeChanges() {
        viewModelScope.launch {
            storageRepository.observeVolumeChanges().collect {
                val volumes = storageRepository.getMountedVolumes()
                val stillMounted = volumes.any { it.rootPath.trimEnd('/') == normalizedRoot }
                if (!stillMounted && volumeId != "primary") {
                    cancelJobs()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            entries = emptyList(),
                            selectedPaths = emptySet(),
                            selectionMode = false,
                            errorKind = BrowserErrorKind.NOT_FOUND,
                            errorMessage = "$volumeLabel was disconnected.",
                        )
                    }
                } else if (_uiState.value.errorKind == BrowserErrorKind.NOT_FOUND && stillMounted) {
                    loadCurrent(normalizedRoot, _uiState.value.displayMode)
                }
            }
        }
    }

    private fun loadCurrent(targetPath: String, displayMode: BrowserDisplayMode) {
        val normalizedTarget = targetPath.trimEnd('/').ifEmpty { "/" }
        if (displayMode == BrowserDisplayMode.APP && normalizedTarget == normalizedRoot) {
            loadAppFolders()
        } else {
            loadDirectory(targetPath = normalizedTarget, displayMode = displayMode)
        }
    }

    private fun loadAppFolders() {
        cancelJobs()
        _uiState.update {
            it.copy(
                currentPath = normalizedRoot,
                currentTitle = volumeLabel,
                breadcrumbs = buildBreadcrumbs(normalizedRoot, normalizedRoot, volumeLabel),
                selectionMode = false,
                selectedPaths = emptySet(),
                errorKind = null,
                errorMessage = null,
            )
        }

        loadingIndicatorJob = viewModelScope.launch {
            delay(150L)
            _uiState.update { it.copy(isLoading = true) }
        }

        loadJob = viewModelScope.launch {
            val result = storageRepository.listAppFolders(allowedRootPath = normalizedRoot)
            loadingIndicatorJob?.cancel()
            handleDirectoryResult(
                result = result,
                showHiddenForCounts = false,
                isAppModeRoot = true,
            )
        }
    }

    private fun loadDirectory(
        targetPath: String,
        displayMode: BrowserDisplayMode,
        overrideTitle: String? = null,
    ) {
        cancelJobs()
        val normalizedTarget = targetPath.trimEnd('/').ifEmpty { "/" }
        val newTitle = overrideTitle ?: if (normalizedTarget == normalizedRoot) {
            volumeLabel
        } else {
            normalizedTarget.substringAfterLast('/')
        }
        val breadcrumbs = buildBreadcrumbs(normalizedRoot, normalizedTarget, volumeLabel)
        val showHidden = displayMode == BrowserDisplayMode.SYSTEM

        _uiState.update {
            it.copy(
                currentPath = normalizedTarget,
                currentTitle = newTitle,
                breadcrumbs = breadcrumbs,
                errorKind = null,
                errorMessage = null,
            )
        }

        loadingIndicatorJob = viewModelScope.launch {
            delay(150L)
            _uiState.update { it.copy(isLoading = true) }
        }

        loadJob = viewModelScope.launch {
            val result = storageRepository.listDirectory(
                directoryPath = normalizedTarget,
                allowedRootPath = normalizedRoot,
                showHidden = showHidden,
                displayMode = displayMode,
            )
            loadingIndicatorJob?.cancel()
            handleDirectoryResult(
                result = result,
                showHiddenForCounts = showHidden,
                isAppModeRoot = false,
            )
        }
    }

    private fun handleDirectoryResult(
        result: DirectoryResult,
        showHiddenForCounts: Boolean,
        isAppModeRoot: Boolean,
    ) {
        when (result) {
            is DirectoryResult.Success -> {
                _uiState.update { state ->
                    val sorted = if (isAppModeRoot) {
                        FileEntrySorter.sortAppFolders(result.entries, state.appSortOption)
                    } else {
                        FileEntrySorter.sort(result.entries, state.sortOption)
                    }
                    val validPaths = sorted.map { it.path }.toSet()
                    val retainedSelection = state.selectedPaths.intersect(validPaths)
                    state.copy(
                        entries = sorted,
                        selectedPaths = retainedSelection,
                        isLoading = false,
                        errorKind = null,
                        errorMessage = null,
                    )
                }
                if (!isAppModeRoot) {
                    loadChildCountsAsync(result.path, result.entries, showHiddenForCounts)
                }
            }
            is DirectoryResult.Restricted -> {
                _uiState.update {
                    it.copy(
                        entries = emptyList(),
                        selectedPaths = emptySet(),
                        isLoading = false,
                        errorKind = BrowserErrorKind.RESTRICTED,
                        errorMessage = "Android restricts direct access to this system folder on Android 11 and later.",
                    )
                }
            }
            DirectoryResult.PermissionDenied -> {
                _uiState.update {
                    it.copy(
                        entries = emptyList(),
                        selectedPaths = emptySet(),
                        isLoading = false,
                        errorKind = BrowserErrorKind.PERMISSION_DENIED,
                        errorMessage = "Storage permission is required to view files.",
                    )
                }
            }
            is DirectoryResult.NotFound -> {
                _uiState.update {
                    it.copy(
                        entries = emptyList(),
                        selectedPaths = emptySet(),
                        isLoading = false,
                        errorKind = BrowserErrorKind.NOT_FOUND,
                        errorMessage = "This folder is no longer available.",
                    )
                }
            }
            is DirectoryResult.Error -> {
                _uiState.update {
                    it.copy(
                        entries = emptyList(),
                        selectedPaths = emptySet(),
                        isLoading = false,
                        errorKind = BrowserErrorKind.GENERIC,
                        errorMessage = result.message,
                    )
                }
            }
        }
    }

    private fun loadChildCountsAsync(
        directoryPath: String,
        entries: List<FileEntry>,
        showHidden: Boolean,
    ) {
        val pendingDirs = entries.filter { it.isDirectory && it.childCount == null }
        if (pendingDirs.isEmpty()) return

        childCountJob = viewModelScope.launch {
            val semaphore = Semaphore(4)
            val batchUpdates = ConcurrentHashMap<String, Int>()

            fun flushBatch() {
                if (batchUpdates.isEmpty()) return
                val snapshot = HashMap<String, Int>(batchUpdates.size)
                val keys = batchUpdates.keys.toList()
                for (key in keys) {
                    val value = batchUpdates.remove(key) ?: continue
                    snapshot[key] = value
                }
                if (snapshot.isEmpty()) return
                _uiState.update { state ->
                    if (state.currentPath != directoryPath || state.isAppModeRoot) {
                        state
                    } else {
                        state.copy(
                            entries = state.entries.map { existing ->
                                val count = snapshot[existing.path]
                                if (count != null && existing.childCount != count) {
                                    existing.copy(childCount = count)
                                } else {
                                    existing
                                }
                            },
                        )
                    }
                }
            }

            // Flush accumulated counts every ~80ms to avoid O(N²) StateFlow/LazyList diffs.
            val flusher = launch {
                while (isActive) {
                    delay(CHILD_COUNT_FLUSH_MILLIS)
                    flushBatch()
                }
            }

            val workers = pendingDirs.map { dir ->
                launch {
                    val count = semaphore.withPermit {
                        storageRepository.countDirectChildren(
                            directoryPath = dir.path,
                            allowedRootPath = normalizedRoot,
                            showHidden = showHidden,
                        )
                    } ?: return@launch
                    batchUpdates[dir.path] = count
                }
            }

            workers.joinAll()
            flusher.cancel()
            flushBatch()
        }
    }

    private fun cancelJobs() {
        loadJob?.cancel()
        childCountJob?.cancel()
        loadingIndicatorJob?.cancel()
    }

    companion object {
        private const val WARNING_DISMISS_MILLIS = 2600L
        private const val CHILD_COUNT_FLUSH_MILLIS = 80L

        internal fun buildBreadcrumbs(
            rootPath: String,
            currentPath: String,
            volumeLabel: String,
        ): List<BreadcrumbItem> {
            val root = rootPath.trimEnd('/').ifEmpty { "/" }
            val current = currentPath.trimEnd('/').ifEmpty { "/" }
            val items = mutableListOf(BreadcrumbItem(label = volumeLabel, path = root))
            if (current == root || !current.startsWith(root)) return items

            val relative = current.removePrefix(root).trimStart('/')
            if (relative.isEmpty()) return items

            var runningPath = root
            relative.split('/').filter { it.isNotEmpty() }.forEach { segment ->
                runningPath = "$runningPath/$segment"
                items += BreadcrumbItem(label = segment, path = runningPath)
            }
            return items
        }

        fun factory(
            volumeId: String,
            volumeLabel: String,
            rootPath: String,
            storageRepository: StorageRepository,
            browserPreferencesRepository: BrowserPreferencesRepository,
            clipboardStore: ClipboardStore,
            fileOperationEngine: FileOperationEngine,
            tagRepository: TagRepository,
            initialDirectoryPath: String? = null,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return BrowserViewModel(
                    volumeId = volumeId,
                    volumeLabel = volumeLabel,
                    rootPath = rootPath,
                    storageRepository = storageRepository,
                    browserPreferencesRepository = browserPreferencesRepository,
                    clipboardStore = clipboardStore,
                    fileOperationEngine = fileOperationEngine,
                    tagRepository = tagRepository,
                    initialDirectoryPath = initialDirectoryPath,
                ) as T
            }
        }
    }
}
