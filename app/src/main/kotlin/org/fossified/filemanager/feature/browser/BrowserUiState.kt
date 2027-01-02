package org.fossified.filemanager.feature.browser

import androidx.compose.runtime.Immutable
import org.fossified.filemanager.core.model.BrowserAppSortOption
import org.fossified.filemanager.core.model.BrowserDisplayMode
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.BrowserViewMode
import org.fossified.filemanager.core.model.FileDetailsInfo
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.model.FileTag
import org.fossified.filemanager.core.model.OperationConflict
import org.fossified.filemanager.core.model.OperationProgress
import org.fossified.filemanager.core.model.PendingClipboard
import org.fossified.filemanager.core.model.StorageAccessState
import org.fossified.filemanager.core.security.PathValidator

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

sealed interface BrowserDialogState {
    data class DeleteConfirm(val items: List<FileEntry>) : BrowserDialogState
    data class Rename(val entry: FileEntry) : BrowserDialogState
    data class Compress(val items: List<FileEntry>) : BrowserDialogState
    data class Tags(val selectedPaths: Set<String>) : BrowserDialogState
    data class Details(val info: FileDetailsInfo, val assignedTagIds: Set<String>) : BrowserDialogState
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
    // Selection & operations state
    val selectionMode: Boolean = false,
    val selectedPaths: Set<String> = emptySet(),
    val warningMessage: String? = null,
    val warningShowsFolderIcon: Boolean = true,
    val clipboard: PendingClipboard? = null,
    val activeDialog: BrowserDialogState? = null,
    val operationProgress: OperationProgress? = null,
    val pendingConflict: OperationConflict? = null,
    val availableTags: List<FileTag> = emptyList(),
    val tagAssignments: Map<String, Set<String>> = emptyMap(),
) {
    /** True when showing the top-level virtual app folders list in App mode. */
    val isAppModeRoot: Boolean
        get() = displayMode == BrowserDisplayMode.APP && currentPath == rootPath

    val selectedCount: Int
        get() = selectedPaths.size

    val selectableEntries: List<FileEntry>
        get() = entries.filterNot { PathValidator.isSystemProtectedPath(it.path, rootPath) }

    val allSelectableSelected: Boolean
        get() {
            if (selectedPaths.isEmpty() || entries.isEmpty()) return false
            var selectableCount = 0
            for (entry in entries) {
                if (PathValidator.isSystemProtectedPath(entry.path, rootPath)) continue
                selectableCount++
                if (entry.path !in selectedPaths) return false
            }
            return selectableCount > 0
        }

    val selectedEntries: List<FileEntry>
        get() = entries.filter { it.path in selectedPaths }

    val isCurrentDirectoryProtected: Boolean
        get() = PathValidator.isAndroidRestrictedPath(currentPath) ||
            currentPath.trimEnd('/') == "${rootPath.trimEnd('/')}/Android"

    fun tagsForPath(path: String): List<FileTag> {
        val ids = tagAssignments[path.replace('\\', '/').trimEnd('/')] ?: return emptyList()
        return availableTags.filter { it.id in ids }
    }
}
