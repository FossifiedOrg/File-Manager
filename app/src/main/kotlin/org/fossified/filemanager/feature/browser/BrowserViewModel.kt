package org.fossified.filemanager.feature.browser

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.fossified.filemanager.core.data.BrowserPreferencesRepository
import org.fossified.filemanager.core.data.StorageRepository
import org.fossified.filemanager.core.model.BrowserAppSortOption
import org.fossified.filemanager.core.model.BrowserDisplayMode
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.BrowserViewMode
import org.fossified.filemanager.core.model.DirectoryResult
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.model.FileEntrySorter
import org.fossified.filemanager.core.model.StorageAccessState

/**
 * Unidirectional state holder for browsing files and folders inside a single mounted volume.
 */
class BrowserViewModel(
    private val volumeId: String,
    private val volumeLabel: String,
    private val rootPath: String,
    private val storageRepository: StorageRepository,
    private val browserPreferencesRepository: BrowserPreferencesRepository,
) : ViewModel() {

    private val normalizedRoot = rootPath.trimEnd('/').ifEmpty { "/" }

    private val _uiState = MutableStateFlow(
        BrowserUiState(
            volumeId = volumeId,
            volumeLabel = volumeLabel,
            rootPath = normalizedRoot,
            currentPath = normalizedRoot,
            currentTitle = volumeLabel,
            breadcrumbs = buildBreadcrumbs(normalizedRoot, normalizedRoot, volumeLabel),
        ),
    )
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var childCountJob: Job? = null
    private var loadingIndicatorJob: Job? = null
    private var appFolderRootPath: String? = null

    init {
        viewModelScope.launch {
            val initialViewMode = browserPreferencesRepository.viewMode.first()
            val initialDisplayMode = browserPreferencesRepository.displayMode.first()
            val initialSort = browserPreferencesRepository.sortOption.first()
            val initialAppSort = browserPreferencesRepository.appSortOption.first()

            _uiState.update {
                it.copy(
                    viewMode = initialViewMode,
                    displayMode = initialDisplayMode,
                    sortOption = initialSort,
                    appSortOption = initialAppSort,
                )
            }
            loadCurrent(normalizedRoot, initialDisplayMode)
            observePreferences()
        }
        observeVolumeChanges()
    }

    fun toggleViewMode() {
        val next = _uiState.value.viewMode.toggled()
        _uiState.update { it.copy(viewMode = next) }
        viewModelScope.launch {
            browserPreferencesRepository.setViewMode(next)
        }
    }

    fun selectDisplayMode(mode: BrowserDisplayMode) {
        if (_uiState.value.displayMode == mode) return
        appFolderRootPath = null
        // Clear previous mode's items immediately so stale files never flash under App mode chrome.
        _uiState.update {
            it.copy(
                displayMode = mode,
                entries = emptyList(),
                errorKind = null,
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            browserPreferencesRepository.setDisplayMode(mode)
        }
        // App mode always shows top-level virtual app folders at volume root.
        val targetPath = if (mode == BrowserDisplayMode.APP) normalizedRoot else _uiState.value.currentPath
        loadCurrent(targetPath, mode)
    }

    fun selectSortOption(option: BrowserSortOption) {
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

    fun openFolder(entry: FileEntry) {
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
        if (path == _uiState.value.currentPath) return
        if (path == normalizedRoot && _uiState.value.displayMode == BrowserDisplayMode.APP) {
            appFolderRootPath = null
        }
        loadCurrent(path, _uiState.value.displayMode)
    }

    /**
     * Navigates up one folder inside the current volume.
     * Returns `true` if handled internally, `false` if already at the volume root.
     */
    fun navigateUp(): Boolean {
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
                if (_uiState.value.displayMode != mode) {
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
                    state.copy(
                        entries = sorted,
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
            pendingDirs.forEach { dir ->
                launch {
                    val count = semaphore.withPermit {
                        storageRepository.countDirectChildren(
                            directoryPath = dir.path,
                            allowedRootPath = normalizedRoot,
                            showHidden = showHidden,
                        )
                    } ?: return@launch

                    _uiState.update { state ->
                        if (state.currentPath != directoryPath || state.isAppModeRoot) {
                            state
                        } else {
                            state.copy(
                                entries = state.entries.map { existing ->
                                    if (existing.path == dir.path) {
                                        existing.copy(childCount = count)
                                    } else {
                                        existing
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    private fun cancelJobs() {
        loadJob?.cancel()
        childCountJob?.cancel()
        loadingIndicatorJob?.cancel()
    }

    companion object {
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
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return BrowserViewModel(
                    volumeId = volumeId,
                    volumeLabel = volumeLabel,
                    rootPath = rootPath,
                    storageRepository = storageRepository,
                    browserPreferencesRepository = browserPreferencesRepository,
                ) as T
            }
        }
    }
}
