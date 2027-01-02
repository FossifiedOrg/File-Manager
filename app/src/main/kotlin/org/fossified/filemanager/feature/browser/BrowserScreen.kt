package org.fossified.filemanager.feature.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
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
import org.fossified.filemanager.core.model.AppFolderBadge
import org.fossified.filemanager.core.model.BrowserAppSortOption
import org.fossified.filemanager.core.model.BrowserDisplayMode
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.BrowserViewMode
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.model.ThemeMode
import org.fossified.filemanager.feature.browser.components.BrowserBreadcrumbBar
import org.fossified.filemanager.feature.browser.components.BrowserEmptyFolderState
import org.fossified.filemanager.feature.browser.components.BrowserEntryGridTile
import org.fossified.filemanager.feature.browser.components.BrowserEntryRow
import org.fossified.filemanager.feature.browser.components.BrowserErrorState
import org.fossified.filemanager.feature.browser.components.BrowserFastScrollbar
import org.fossified.filemanager.feature.browser.components.BrowserGridFastScrollbar
import org.fossified.filemanager.feature.browser.components.BrowserLoadingState
import org.fossified.filemanager.feature.browser.components.BrowserToolbar
import org.fossified.filemanager.feature.browser.components.BrowserTopBar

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
) {
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var lastAppliedKey by remember {
        mutableStateOf(Triple(uiState.displayMode, uiState.sortOption, uiState.appSortOption))
    }

    // Scroll back to top whenever display mode or sort order changes so lists
    // don't stay anchored to the previously first keyed item.
    LaunchedEffect(uiState.displayMode, uiState.sortOption, uiState.appSortOption) {
        val currentKey = Triple(uiState.displayMode, uiState.sortOption, uiState.appSortOption)
        if (lastAppliedKey != currentKey) {
            lastAppliedKey = currentKey
            listState.scrollToItem(0)
            gridState.scrollToItem(0)
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = if (isDark) {
        MaterialTheme.colorScheme.background
    } else {
        MaterialTheme.colorScheme.surface
    }
    val isAppRoot = uiState.isAppModeRoot

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(containerColor)
            .navigationBarsPadding(),
    ) {
        BrowserTopBar(
            title = uiState.currentTitle,
            onBackClick = onBackClick,
            showMultiSelect = !isAppRoot,
        )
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
        )
        if (!isAppRoot) {
            BrowserBreadcrumbBar(
                breadcrumbs = uiState.breadcrumbs,
                onBreadcrumbClick = onBreadcrumbClick,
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
                        )
                    } else {
                        BrowserEmptyFolderState()
                    }
                }
                uiState.viewMode == BrowserViewMode.LIST -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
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
                                onClick = { onEntryClick(entry) },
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
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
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
                                onClick = { onEntryClick(entry) },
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
        }
    }
}

private val previewAppEntries = listOf(
    FileEntry("Albums", "/storage/emulated/0/DCIM", true, 0L, 0L, childCount = 746, appBadge = AppFolderBadge.ALBUMS),
    FileEntry("Screenshots", "/storage/emulated/0/Pictures/Screenshots", true, 0L, 0L, childCount = 101, appBadge = AppFolderBadge.SCREENSHOTS),
    FileEntry("Phone Services", "/storage/emulated/0/Recordings", true, 0L, 0L, childCount = 46, appBadge = AppFolderBadge.PHONE_SERVICES),
    FileEntry("WhatsApp Business", "/storage/emulated/0/Android/media/com.whatsapp.w4b/WhatsApp Business", true, 0L, 0L, childCount = 14, appBadge = AppFolderBadge.WHATSAPP_BUSINESS),
    FileEntry("Instagram", "/storage/emulated/0/Pictures/Instagram", true, 0L, 0L, childCount = 11, appBadge = AppFolderBadge.INSTAGRAM),
)

private val previewFeaturedEntries = listOf(
    FileEntry("DCIM", "/storage/emulated/0/DCIM", true, 0L, 1793170000000L, childCount = 4),
    FileEntry("Documents", "/storage/emulated/0/Documents", true, 0L, 1795597000000L, childCount = 1),
    FileEntry("Download", "/storage/emulated/0/Download", true, 0L, 1798848000000L, childCount = 26),
    FileEntry("Movies", "/storage/emulated/0/Movies", true, 0L, 1798675200000L, childCount = 5),
    FileEntry("Music", "/storage/emulated/0/Music", true, 0L, 1795824000000L, childCount = 3),
    FileEntry("Pictures", "/storage/emulated/0/Pictures", true, 0L, 1798135000000L, childCount = 30),
    FileEntry("Camera.zip", "/storage/emulated/0/Camera.zip", false, 1_680_000_000L, 1798761600000L),
)

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun BrowserAppModePreview() {
    FileManagerTheme(themeMode = ThemeMode.LIGHT) {
        BrowserScreen(
            uiState = BrowserUiState(
                volumeId = "primary",
                volumeLabel = "Phone storage",
                rootPath = "/storage/emulated/0",
                currentPath = "/storage/emulated/0",
                currentTitle = "Phone storage",
                breadcrumbs = listOf(BreadcrumbItem("Phone storage", "/storage/emulated/0")),
                entries = previewAppEntries,
                viewMode = BrowserViewMode.GRID,
                displayMode = BrowserDisplayMode.APP,
            ),
            onBackClick = {},
            onBreadcrumbClick = {},
            onEntryClick = {},
            onRetry = {},
            onGrantPermission = {},
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun BrowserFeaturedModePreview() {
    FileManagerTheme(themeMode = ThemeMode.LIGHT) {
        BrowserScreen(
            uiState = BrowserUiState(
                volumeId = "primary",
                volumeLabel = "Phone storage",
                rootPath = "/storage/emulated/0",
                currentPath = "/storage/emulated/0",
                currentTitle = "Phone storage",
                breadcrumbs = listOf(BreadcrumbItem("Phone storage", "/storage/emulated/0")),
                entries = previewFeaturedEntries,
                viewMode = BrowserViewMode.GRID,
                displayMode = BrowserDisplayMode.FEATURED,
            ),
            onBackClick = {},
            onBreadcrumbClick = {},
            onEntryClick = {},
            onRetry = {},
            onGrantPermission = {},
        )
    }
}
