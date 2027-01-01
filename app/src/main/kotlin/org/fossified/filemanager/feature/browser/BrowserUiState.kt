package org.fossified.filemanager.feature.browser

import androidx.compose.runtime.Immutable
import org.fossified.filemanager.core.model.BrowserAppSortOption
import org.fossified.filemanager.core.model.BrowserDisplayMode
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.BrowserViewMode
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.model.StorageAccessState

@Immutable
data class BreadcrumbItem(
    val label: String,
    val path: String,
)

enum class BrowserErrorKind {
    RESTRICTED,
    PERMISSION_DENIED,
    NOT_FOUND,
    GENERIC,
}

@Immutable
data class BrowserUiState(
    val volumeId: String,
    val volumeLabel: String,
    val rootPath: String,
    val currentPath: String,
    val currentTitle: String,
    val breadcrumbs: List<BreadcrumbItem>,
    val entries: List<FileEntry> = emptyList(),
    val viewMode: BrowserViewMode = BrowserViewMode.DEFAULT,
    val displayMode: BrowserDisplayMode = BrowserDisplayMode.DEFAULT,
    val sortOption: BrowserSortOption = BrowserSortOption.DEFAULT,
    val appSortOption: BrowserAppSortOption = BrowserAppSortOption.DEFAULT,
    val isLoading: Boolean = false,
    val errorKind: BrowserErrorKind? = null,
    val errorMessage: String? = null,
    val permissionDialogState: StorageAccessState? = null,
) {
    /** True when showing the top-level virtual app folders list in App mode. */
    val isAppModeRoot: Boolean
        get() = displayMode == BrowserDisplayMode.APP && currentPath == rootPath
}
