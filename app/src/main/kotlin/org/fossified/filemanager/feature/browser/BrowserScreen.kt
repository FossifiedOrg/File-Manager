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
    onSelectSortOption: (BrowserSortOption) -> Unit = {},
) {
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var lastAppliedSort by remember { mutableStateOf(uiState.sortOption) }

    // Scroll back to top whenever sort order changes so LazyColumn/LazyVerticalGrid
    // doesn't stay anchored to the previously first keyed item.
    LaunchedEffect(uiState.sortOption) {
        if (lastAppliedSort != uiState.sortOption) {
            lastAppliedSort = uiState.sortOption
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(containerColor)
            .navigationBarsPadding(),
    ) {
        BrowserTopBar(
            title = uiState.currentTitle,
            onBackClick = onBackClick,
        )
        BrowserToolbar(
            viewMode = uiState.viewMode,
            sortOption = uiState.sortOption,
            onToggleViewMode = onToggleViewMode,
            onSelectSortOption = onSelectSortOption,
        )
        BrowserBreadcrumbBar(
            breadcrumbs = uiState.breadcrumbs,
            onBreadcrumbClick = onBreadcrumbClick,
        )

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
                    BrowserEmptyFolderState()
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

private val previewEntries = listOf(
    FileEntry(".vivocrash", "/storage/emulated/0/.vivocrash", true, 0L, 1793059200000L, childCount = 3),
    FileEntry(".yuetu_unlock", "/storage/emulated/0/.yuetu_unlock", true, 0L, 1796601600000L, childCount = 101),
    FileEntry("Alarms", "/storage/emulated/0/Alarms", true, 0L, 1791685000000L, childCount = 0),
    FileEntry("Android", "/storage/emulated/0/Android", true, 0L, 1791685000000L, childCount = 3),
    FileEntry("Apps", "/storage/emulated/0/Apps", true, 0L, 1798156800000L, childCount = 12),
    FileEntry("Audiobooks", "/storage/emulated/0/Audiobooks", true, 0L, 1791685000000L, childCount = 0),
    FileEntry("cache", "/storage/emulated/0/cache", true, 0L, 1798502400000L, childCount = 3),
    FileEntry("DCIM", "/storage/emulated/0/DCIM", true, 0L, 1793170000000L, childCount = 4),
    FileEntry("Documents", "/storage/emulated/0/Documents", true, 0L, 1795597000000L, childCount = 1),
    FileEntry("binary64.bin", "/storage/emulated/0/binary64.bin", false, 277_000L, 1793812680000L),
)

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun BrowserListLightPreview() {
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
                viewMode = BrowserViewMode.LIST,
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
private fun BrowserGridLightPreview() {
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
private fun BrowserGridAmoledPreview() {
    FileManagerTheme(themeMode = ThemeMode.AMOLED) {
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
            ),
            onBackClick = {},
            onBreadcrumbClick = {},
            onEntryClick = {},
            onRetry = {},
            onGrantPermission = {},
        )
    }
}
