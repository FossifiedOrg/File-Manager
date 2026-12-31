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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.fossified.filemanager.core.data.BrowserPreferencesRepository
import org.fossified.filemanager.core.data.StorageRepository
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

    init {
        observePreferences()
        loadDirectory(normalizedRoot)
        observeVolumeChanges()
    }

    fun toggleViewMode() {
        val next = _uiState.value.viewMode.toggled()
        _uiState.update { it.copy(viewMode = next) }
        viewModelScope.launch {
            browserPreferencesRepository.setViewMode(next)
        }
    }

    fun selectSortOption(option: BrowserSortOption) {
        if (_uiState.value.sortOption == option) return
        _uiState.update { state ->
            state.copy(
                sortOption = option,
                entries = FileEntrySorter.sort(state.entries, option),
            )
        }
        viewModelScope.launch {
            browserPreferencesRepository.setSortOption(option)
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
                            entries = FileEntrySorter.sort(state.entries, option),
                        )
                    }
                }
            }
        }
    }

    fun openFolder(entry: FileEntry) {
        if (!entry.isDirectory) return
        loadDirectory(entry.path)
    }

    fun navigateToBreadcrumb(path: String) {
        if (path == _uiState.value.currentPath) return
        loadDirectory(path)
    }

    /**
     * Navigates up one folder inside the current volume.
     * Returns `true` if handled internally, `false` if already at the volume root.
     */
    fun navigateUp(): Boolean {
        val current = _uiState.value.currentPath.trimEnd('/').ifEmpty { "/" }
        if (current == normalizedRoot) return false
        val parent = File(current).parent ?: return false
        val safeParent = if (parent.length < normalizedRoot.length) normalizedRoot else parent
        loadDirectory(safeParent)
        return true
    }

    fun refresh() {
        loadDirectory(_uiState.value.currentPath)
    }

    fun onPermissionChecked(accessState: StorageAccessState) {
        if (accessState == StorageAccessState.GRANTED) {
            _uiState.update { it.copy(permissionDialogState = null) }
            if (_uiState.value.errorKind == BrowserErrorKind.PERMISSION_DENIED) {
                loadDirectory(_uiState.value.currentPath)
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
                    loadDirectory(normalizedRoot)
                }
            }
        }
    }

    private fun loadDirectory(targetPath: String) {
        cancelJobs()
        val normalizedTarget = targetPath.trimEnd('/').ifEmpty { "/" }
        val newTitle = if (normalizedTarget == normalizedRoot) {
            volumeLabel
        } else {
            normalizedTarget.substringAfterLast('/')
        }
        val breadcrumbs = buildBreadcrumbs(normalizedRoot, normalizedTarget, volumeLabel)

        _uiState.update {
            it.copy(
                currentPath = normalizedTarget,
                currentTitle = newTitle,
                breadcrumbs = breadcrumbs,
                errorKind = null,
                errorMessage = null,
            )
        }

        // Delay spinner briefly so fast directories render instantaneously without flicker.
        loadingIndicatorJob = viewModelScope.launch {
            delay(150L)
            _uiState.update { it.copy(isLoading = true) }
        }

        loadJob = viewModelScope.launch {
            val result = storageRepository.listDirectory(
                directoryPath = normalizedTarget,
                allowedRootPath = normalizedRoot,
                showHidden = true,
            )
            loadingIndicatorJob?.cancel()

            when (result) {
                is DirectoryResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            entries = FileEntrySorter.sort(result.entries, state.sortOption),
                            isLoading = false,
                            errorKind = null,
                            errorMessage = null,
                        )
                    }
                    loadChildCountsAsync(result.path, result.entries)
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
    }

    private fun loadChildCountsAsync(directoryPath: String, entries: List<FileEntry>) {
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
                            showHidden = true,
                        )
                    } ?: return@launch

                    _uiState.update { state ->
                        if (state.currentPath != directoryPath) {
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
