package org.fossified.filemanager.feature.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.fossified.filemanager.core.designsystem.theme.FileManagerTheme
import org.fossified.filemanager.core.model.BrowserAppSortOption
import org.fossified.filemanager.core.model.BrowserDisplayMode
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.BrowserViewMode
import org.fossified.filemanager.core.model.ConflictStrategy
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.model.TagColorKey
import org.fossified.filemanager.core.model.ThemeMode
import org.fossified.filemanager.core.security.PathValidator
import org.fossified.filemanager.core.storage.FileThumbnailLoader
import org.fossified.filemanager.feature.browser.components.BrowserBreadcrumbBar
import org.fossified.filemanager.feature.browser.components.BrowserClipboardPasteBar
import org.fossified.filemanager.feature.browser.components.BrowserEmptyFolderState
import org.fossified.filemanager.feature.browser.components.BrowserEntryGridTile
import org.fossified.filemanager.feature.browser.components.BrowserEntryRow
import org.fossified.filemanager.feature.browser.components.BrowserErrorState
import org.fossified.filemanager.feature.browser.components.BrowserFastScrollbar
import org.fossified.filemanager.feature.browser.components.BrowserGridFastScrollbar
import org.fossified.filemanager.feature.browser.components.BrowserLoadingState
import org.fossified.filemanager.feature.browser.components.BrowserSelectionBottomBar
import org.fossified.filemanager.feature.browser.components.BrowserSelectionTopBar
import org.fossified.filemanager.feature.browser.components.BrowserToolbar
import org.fossified.filemanager.feature.browser.components.BrowserTopBar
import org.fossified.filemanager.feature.browser.components.BrowserWarningPill
import org.fossified.filemanager.feature.browser.components.CompressArchiveDialog
import org.fossified.filemanager.feature.browser.components.ConflictResolutionDialog
import org.fossified.filemanager.feature.browser.components.DeleteConfirmDialog
import org.fossified.filemanager.feature.browser.components.FileDetailsDialog
import org.fossified.filemanager.feature.browser.components.OperationProgressDialog
import org.fossified.filemanager.feature.browser.components.RenameEntryDialog
import org.fossified.filemanager.feature.browser.components.TagsEditorDialog

private const val GRID_COLUMNS = 3

@Composable
fun BrowserScreen(
    uiState: BrowserUiState,
    onBackClick: () -> Unit,
    onBreadcrumbClick: (String) -> Unit,
    onEntryClick: (FileEntry) -> Unit,
    onRetry: () -> Unit,
    onGrantPermission: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleViewMode: () -> Unit = {},
    onSelectDisplayMode: (BrowserDisplayMode) -> Unit = {},
    onSelectSortOption: (BrowserSortOption) -> Unit = {},
    onSelectAppSortOption: (BrowserAppSortOption) -> Unit = {},
    // Selection & operations callbacks
    onEnterSelectionMode: () -> Unit = {},
    onExitSelectionMode: () -> Unit = {},
    onEntryLongClick: (FileEntry) -> Unit = {},
    onToggleSelectAll: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onCopyClick: () -> Unit = {},
    onMoveClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onCompressClick: () -> Unit = {},
    onRenameClick: () -> Unit = {},
    onTagsClick: () -> Unit = {},
    onShortcutClick: () -> Unit = {},
    onDetailsClick: () -> Unit = {},
    onPasteHereClick: () -> Unit = {},
    onCancelClipboardClick: () -> Unit = {},
    onConfirmDelete: () -> Unit = {},
    onConfirmRename: (String) -> Unit = {},
    onConfirmCompress: (String) -> Unit = {},
    onToggleTag: (String, Boolean) -> Unit = { _, _ -> },
    onCreateTag: (String, TagColorKey) -> Unit = { _, _ -> },
    onDeleteCustomTag: (String) -> Unit = {},
    onResolveConflict: (ConflictStrategy, Boolean) -> Unit = { _, _ -> },
    onCancelOperation: () -> Unit = {},
    onDismissDialog: () -> Unit = {},
    thumbnailLoader: FileThumbnailLoader? = null,
) {
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var lastAppliedKey by remember {
        mutableStateOf(Triple(uiState.displayMode, uiState.sortOption, uiState.appSortOption))
    }

    LaunchedEffect(uiState.displayMode, uiState.sortOption, uiState.appSortOption) {
        val currentKey = Triple(uiState.displayMode, uiState.sortOption, uiState.appSortOption)
        if (lastAppliedKey != currentKey) {
            lastAppliedKey = currentKey
            listState.scrollToItem(0)
            gridState.scrollToItem(0)
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val tagsByPath = remember(uiState.availableTags, uiState.tagAssignments) {
        if (uiState.tagAssignments.isEmpty() || uiState.availableTags.isEmpty()) {
            emptyMap()
        } else {
            val tagById = uiState.availableTags.associateBy { it.id }
            buildMap(uiState.tagAssignments.size) {
                uiState.tagAssignments.forEach { (path, ids) ->
                    val resolved = ids.mapNotNull { tagById[it] }
                    if (resolved.isNotEmpty()) {
                        put(path, resolved)
                    }
                }
            }
        }
    }
    val containerColor = if (isDark) {
        MaterialTheme.colorScheme.background
    } else {
        MaterialTheme.colorScheme.surface
    }
    val isAppRoot = uiState.isAppModeRoot
    val isEmptyFolder = !uiState.isLoading &&
        uiState.errorKind == null &&
        uiState.entries.isEmpty() &&
        !isAppRoot &&
        !uiState.selectionMode
    // Keep the mode dropdown accessible in Featured mode so users can still reveal hidden dotfiles.
    val hideEmptyDropdowns = isEmptyFolder && uiState.displayMode == BrowserDisplayMode.SYSTEM
    val showBottomBar = uiState.selectionMode || uiState.clipboard != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(containerColor)
            .navigationBarsPadding(),
    ) {
        if (uiState.selectionMode) {
            BrowserSelectionTopBar(
                selectedCount = uiState.selectedCount,
                allSelectableSelected = uiState.allSelectableSelected,
                onToggleSelectAll = onToggleSelectAll,
                onCloseClick = onExitSelectionMode,
            )
        } else {
            BrowserTopBar(
                title = uiState.currentTitle,
                onBackClick = onBackClick,
                showClean = !isEmptyFolder,
                showMultiSelect = !isAppRoot && !isEmptyFolder,
                onMultiSelectClick = onEnterSelectionMode,
            )
        }

        BrowserToolbar(
            viewMode = uiState.viewMode,
            displayMode = uiState.displayMode,
            sortOption = uiState.sortOption,
            appSortOption = uiState.appSortOption,
            isAppModeRoot = isAppRoot,
            onToggleViewMode = onToggleViewMode,
            onSelectDisplayMode = onSelectDisplayMode,
            onSelectSortOption = onSelectSortOption,
            onSelectAppSortOption = onSelectAppSortOption,
            enabled = !uiState.selectionMode,
            showDropdowns = !hideEmptyDropdowns,
            showViewToggle = !isEmptyFolder,
        )

        if (!isAppRoot) {
            BrowserBreadcrumbBar(
                breadcrumbs = uiState.breadcrumbs,
                onBreadcrumbClick = onBreadcrumbClick,
                highlightParents = isEmptyFolder,
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            when {
                uiState.isLoading && uiState.entries.isEmpty() -> {
                    BrowserLoadingState()
                }
                uiState.errorKind != null -> {
                    BrowserErrorState(
                        errorKind = uiState.errorKind,
                        message = uiState.errorMessage,
                        onRetry = onRetry,
                        onGrantPermission = onGrantPermission,
                    )
                }
                uiState.entries.isEmpty() -> {
                    if (isAppRoot) {
                        BrowserEmptyFolderState(
                            title = "No app folders found",
                            subtitle = "Files created by apps will appear here automatically.",
                            onRefresh = onRetry,
                        )
                    } else {
                        BrowserEmptyFolderState(onRefresh = onRetry)
                    }
                }
                uiState.viewMode == BrowserViewMode.LIST -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = 4.dp, bottom = if (showBottomBar) 24.dp else 16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(
                            items = uiState.entries,
                            key = { it.path },
                            contentType = { if (it.isDirectory) "folder" else "file" },
                        ) { entry ->
                            BrowserEntryRow(
                                entry = entry,
                                isDark = isDark,
                                isAppItem = isAppRoot,
                                selectionMode = uiState.selectionMode,
                                isSelected = entry.path in uiState.selectedPaths,
                                itemTags = tagsByPath[entry.path].orEmpty(),
                                thumbnailLoader = thumbnailLoader,
                                onClick = { onEntryClick(entry) },
                                onLongClick = { onEntryLongClick(entry) },
                            )
                        }
                    }

                    BrowserFastScrollbar(
                        listState = listState,
                        itemCount = uiState.entries.size,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(GRID_COLUMNS),
                        state = gridState,
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 12.dp,
                            bottom = if (showBottomBar) 24.dp else 16.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        gridItems(
                            items = uiState.entries,
                            key = { it.path },
                            contentType = { if (it.isDirectory) "folder" else "file" },
                        ) { entry ->
                            BrowserEntryGridTile(
                                entry = entry,
                                isDark = isDark,
                                isAppItem = isAppRoot,
                                selectionMode = uiState.selectionMode,
                                isSelected = entry.path in uiState.selectedPaths,
                                itemTags = tagsByPath[entry.path].orEmpty(),
                                thumbnailLoader = thumbnailLoader,
                                onClick = { onEntryClick(entry) },
                                onLongClick = { onEntryLongClick(entry) },
                            )
                        }
                    }

                    BrowserGridFastScrollbar(
                        gridState = gridState,
                        itemCount = uiState.entries.size,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
            }

            BrowserWarningPill(
                message = uiState.warningMessage,
                showFolderIcon = uiState.warningShowsFolderIcon,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
            )
        }

        if (uiState.selectionMode) {
            BrowserSelectionBottomBar(
                selectedCount = uiState.selectedCount,
                onShareClick = onShareClick,
                onCopyClick = onCopyClick,
                onMoveClick = onMoveClick,
                onDeleteClick = onDeleteClick,
                onCompressClick = onCompressClick,
                onRenameClick = onRenameClick,
                onTagsClick = onTagsClick,
                onShortcutClick = onShortcutClick,
                onDetailsClick = onDetailsClick,
            )
        } else if (uiState.clipboard != null) {
            BrowserClipboardPasteBar(
                clipboard = uiState.clipboard,
                pasteEnabled = !isAppRoot && !uiState.isCurrentDirectoryProtected && uiState.errorKind == null,
                onCancelClick = onCancelClipboardClick,
                onPasteClick = onPasteHereClick,
            )
        }
    }

    val siblingNames = remember(uiState.entries) { uiState.entries.map { it.name }.toSet() }
    when (val dialog = uiState.activeDialog) {
        is BrowserDialogState.DeleteConfirm -> {
            DeleteConfirmDialog(
                items = dialog.items,
                onConfirm = onConfirmDelete,
                onDismiss = onDismissDialog,
            )
        }
        is BrowserDialogState.Rename -> {
            RenameEntryDialog(
                entry = dialog.entry,
                siblingNames = siblingNames,
                onConfirm = onConfirmRename,
                onDismiss = onDismissDialog,
            )
        }
        is BrowserDialogState.Compress -> {
            CompressArchiveDialog(
                items = dialog.items,
                siblingNames = siblingNames,
                onConfirm = onConfirmCompress,
                onDismiss = onDismissDialog,
            )
        }
        is BrowserDialogState.Tags -> {
            TagsEditorDialog(
                selectedPaths = dialog.selectedPaths,
                allTags = uiState.availableTags,
                assignments = uiState.tagAssignments,
                onToggleTag = onToggleTag,
                onCreateTag = onCreateTag,
                onDeleteCustomTag = onDeleteCustomTag,
                onDismiss = onDismissDialog,
            )
        }
        is BrowserDialogState.Details -> {
            val tagList = remember(dialog.assignedTagIds, uiState.availableTags) {
                uiState.availableTags.filter { it.id in dialog.assignedTagIds }
            }
            FileDetailsDialog(
                details = dialog.info,
                assignedTags = tagList,
                onDismiss = onDismissDialog,
            )
        }
        null -> Unit
    }

    val conflict = uiState.pendingConflict
    if (conflict != null) {
        ConflictResolutionDialog(
            conflict = conflict,
            onResolve = onResolveConflict,
            onCancelAll = onCancelOperation,
        )
    } else if (uiState.operationProgress != null) {
        OperationProgressDialog(
            progress = uiState.operationProgress,
            onCancel = onCancelOperation,
        )
    }
}

private val previewEntries = listOf(
    FileEntry(".hidden", "/storage/emulated/0/.hidden", true, 0L, 1793170000000L, childCount = 3),
    FileEntry("Android", "/storage/emulated/0/Android", true, 0L, 1791700000000L, childCount = 3),
    FileEntry("DCIM", "/storage/emulated/0/DCIM", true, 0L, 1793170000000L, childCount = 4),
    FileEntry("Documents", "/storage/emulated/0/Documents", true, 0L, 1795597000000L, childCount = 1),
    FileEntry("Download", "/storage/emulated/0/Download", true, 0L, 1798848000000L, childCount = 26),
    FileEntry("Camera.zip", "/storage/emulated/0/Camera.zip", false, 1_680_000_000L, 1798761600000L),
)

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun BrowserSelectionModePreview() {
    FileManagerTheme(themeMode = ThemeMode.LIGHT) {
        BrowserScreen(
            uiState = BrowserUiState(
                volumeId = "primary",
                volumeLabel = "Phone storage",
                rootPath = "/storage/emulated/0",
                currentPath = "/storage/emulated/0",
                currentTitle = "Phone storage",
                breadcrumbs = listOf(BreadcrumbItem("Phone storage", "/storage/emulated/0")),
                entries = previewEntries,
                viewMode = BrowserViewMode.GRID,
                displayMode = BrowserDisplayMode.SYSTEM,
                selectionMode = true,
                selectedPaths = setOf(
                    "/storage/emulated/0/.hidden",
                    "/storage/emulated/0/DCIM",
                    "/storage/emulated/0/Documents",
                    "/storage/emulated/0/Download",
                    "/storage/emulated/0/Camera.zip",
                ),
                warningMessage = PathValidator.SYSTEM_DIR_WARNING_MESSAGE,
                warningShowsFolderIcon = true,
            ),
            onBackClick = {},
            onBreadcrumbClick = {},
            onEntryClick = {},
            onRetry = {},
            onGrantPermission = {},
        )
    }
}
