package org.fossified.filemanager.feature.browser

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.fossified.filemanager.core.designsystem.theme.FileManagerTheme
import org.fossified.filemanager.core.model.AppFolderBadge
import org.fossified.filemanager.core.model.BrowserAppSortOption
import org.fossified.filemanager.core.model.BrowserDisplayMode
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.BrowserViewMode
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.model.ThemeMode
import org.fossified.filemanager.core.security.PathValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BrowserScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersBrowserChromeFoldersAndFiles() {
        val entries = listOf(
            FileEntry("Alarms", "/storage/emulated/0/Alarms", true, 0L, 1_791_685_000_000L, childCount = 0),
            FileEntry("DCIM", "/storage/emulated/0/DCIM", true, 0L, 1_793_170_000_000L, childCount = 4),
            FileEntry("binary64.bin", "/storage/emulated/0/binary64.bin", false, 277_000L, 1_793_812_680_000L),
        )

        composeRule.setContent {
            FileManagerTheme(themeMode = ThemeMode.LIGHT) {
                BrowserScreen(
                    uiState = BrowserUiState(
                        volumeId = "primary",
                        volumeLabel = "Phone storage",
                        rootPath = "/storage/emulated/0",
                        currentPath = "/storage/emulated/0",
                        currentTitle = "Phone storage",
                        breadcrumbs = listOf(BreadcrumbItem("Phone storage", "/storage/emulated/0")),
                        entries = entries,
                    ),
                    onBackClick = {},
                    onBreadcrumbClick = {},
                    onEntryClick = {},
                    onRetry = {},
                    onGrantPermission = {},
                )
            }
        }

        composeRule.onNodeWithText("System mode").assertIsDisplayed()
        composeRule.onNodeWithText("By name").assertIsDisplayed()
        composeRule.onNodeWithText("Alarms").assertIsDisplayed()
        composeRule.onNodeWithText("DCIM").assertIsDisplayed()
        composeRule.onNodeWithText("4").assertIsDisplayed()
        composeRule.onNodeWithText("binary64.bin").assertIsDisplayed()
        composeRule.onNodeWithText("277 KB").assertIsDisplayed()
    }

    @Test
    fun rendersEmptyAndRestrictedStates() {
        composeRule.setContent {
            FileManagerTheme(themeMode = ThemeMode.LIGHT) {
                BrowserScreen(
                    uiState = BrowserUiState(
                        volumeId = "primary",
                        volumeLabel = "Phone storage",
                        rootPath = "/storage/emulated/0",
                        currentPath = "/storage/emulated/0/Android/data",
                        currentTitle = "data",
                        breadcrumbs = listOf(
                            BreadcrumbItem("Phone storage", "/storage/emulated/0"),
                            BreadcrumbItem("Android", "/storage/emulated/0/Android"),
                            BreadcrumbItem("data", "/storage/emulated/0/Android/data"),
                        ),
                        errorKind = BrowserErrorKind.RESTRICTED,
                        errorMessage = "Android restricts direct access to this system folder on Android 11 and later.",
                    ),
                    onBackClick = {},
                    onBreadcrumbClick = {},
                    onEntryClick = {},
                    onRetry = {},
                    onGrantPermission = {},
                )
            }
        }

        composeRule.onNodeWithText("Restricted system folder").assertIsDisplayed()
        composeRule.onNodeWithText("Android").assertIsDisplayed()
    }

    @Test
    fun rendersGridViewAndInvokesToggleCallback() {
        var toggled = false
        val entries = listOf(
            FileEntry(".vivocrash", "/storage/emulated/0/.vivocrash", true, 0L, 1_793_139_060_000L, childCount = 3),
            FileEntry("DCIM", "/storage/emulated/0/DCIM", true, 0L, 1_793_170_000_000L, childCount = 4),
            FileEntry("binary64.bin", "/storage/emulated/0/binary64.bin", false, 277_000L, 1_793_812_680_000L),
        )

        composeRule.setContent {
            FileManagerTheme(themeMode = ThemeMode.LIGHT) {
                BrowserScreen(
                    uiState = BrowserUiState(
                        volumeId = "primary",
                        volumeLabel = "Phone storage",
                        rootPath = "/storage/emulated/0",
                        currentPath = "/storage/emulated/0",
                        currentTitle = "Phone storage",
                        breadcrumbs = listOf(BreadcrumbItem("Phone storage", "/storage/emulated/0")),
                        entries = entries,
                        viewMode = BrowserViewMode.GRID,
                    ),
                    onBackClick = {},
                    onBreadcrumbClick = {},
                    onEntryClick = {},
                    onRetry = {},
                    onGrantPermission = {},
                    onToggleViewMode = { toggled = true },
                )
            }
        }

        composeRule.onNodeWithText(".vivocrash").assertIsDisplayed()
        composeRule.onNodeWithText("3").assertIsDisplayed()
        composeRule.onNodeWithText("DCIM").assertIsDisplayed()
        composeRule.onNodeWithText("4").assertIsDisplayed()
        composeRule.onNodeWithText("binary64.bin").assertIsDisplayed()
        composeRule.onNodeWithText("277 KB").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Switch to list view").performClick()
        assertTrue(toggled)
    }

    @Test
    fun opensSortDropdownAndSelectsOption() {
        var selectedOption: BrowserSortOption? = null

        composeRule.setContent {
            FileManagerTheme(themeMode = ThemeMode.LIGHT) {
                BrowserScreen(
                    uiState = BrowserUiState(
                        volumeId = "primary",
                        volumeLabel = "Phone storage",
                        rootPath = "/storage/emulated/0",
                        currentPath = "/storage/emulated/0",
                        currentTitle = "Phone storage",
                        breadcrumbs = listOf(BreadcrumbItem("Phone storage", "/storage/emulated/0")),
                        entries = listOf(
                            FileEntry("Notes.txt", "/storage/emulated/0/Notes.txt", false, 128L, 1_793_170_000_000L),
                        ),
                        sortOption = BrowserSortOption.BY_NAME,
                    ),
                    onBackClick = {},
                    onBreadcrumbClick = {},
                    onEntryClick = {},
                    onRetry = {},
                    onGrantPermission = {},
                    onSelectSortOption = { selectedOption = it },
                )
            }
        }

        composeRule.onNodeWithText("By name").performClick()
        composeRule.onNodeWithText("By type").assertIsDisplayed()
        composeRule.onNodeWithText("Smallest first").assertIsDisplayed()
        composeRule.onNodeWithText("Largest first").assertIsDisplayed()
        composeRule.onNodeWithText("Oldest first").assertIsDisplayed()
        composeRule.onNodeWithText("Newest first").assertIsDisplayed()

        composeRule.onNodeWithText("Largest first").performClick()
        assertEquals(BrowserSortOption.LARGEST_FIRST, selectedOption)
    }

    @Test
    fun opensDisplayModeDropdownAndSelectsAppMode() {
        var selectedMode: BrowserDisplayMode? = null
        val appEntries = listOf(
            FileEntry("Albums", "/storage/emulated/0/DCIM", true, 0L, 0L, childCount = 746, appBadge = AppFolderBadge.ALBUMS),
            FileEntry("Instagram", "/storage/emulated/0/Pictures/Instagram", true, 0L, 0L, childCount = 11, appBadge = AppFolderBadge.INSTAGRAM),
        )

        composeRule.setContent {
            FileManagerTheme(themeMode = ThemeMode.LIGHT) {
                BrowserScreen(
                    uiState = BrowserUiState(
                        volumeId = "primary",
                        volumeLabel = "Phone storage",
                        rootPath = "/storage/emulated/0",
                        currentPath = "/storage/emulated/0",
                        currentTitle = "Phone storage",
                        breadcrumbs = listOf(BreadcrumbItem("Phone storage", "/storage/emulated/0")),
                        entries = appEntries,
                        viewMode = BrowserViewMode.GRID,
                        displayMode = BrowserDisplayMode.APP,
                        appSortOption = BrowserAppSortOption.BY_ITEM_COUNT,
                    ),
                    onBackClick = {},
                    onBreadcrumbClick = {},
                    onEntryClick = {},
                    onRetry = {},
                    onGrantPermission = {},
                    onSelectDisplayMode = { selectedMode = it },
                )
            }
        }

        composeRule.onNodeWithText("Albums").assertIsDisplayed()
        composeRule.onNodeWithText("746").assertIsDisplayed()
        composeRule.onNodeWithText("By item count").assertIsDisplayed()

        composeRule.onNodeWithText("App mode").performClick()
        composeRule.onNodeWithText("Featured mode").assertIsDisplayed()
        composeRule.onNodeWithText("System mode").assertIsDisplayed()
        composeRule.onNodeWithText("Featured mode").performClick()
        assertEquals(BrowserDisplayMode.FEATURED, selectedMode)
    }

    @Test
    fun rendersSelectionBarsWarningPillAndMoreOverflowMenu() {
        val entries = listOf(
            FileEntry("Android", "/storage/emulated/0/Android", true, 0L, 1_791_700_000_000L, childCount = 3),
            FileEntry("DCIM", "/storage/emulated/0/DCIM", true, 0L, 1_793_170_000_000L, childCount = 4),
        )

        composeRule.setContent {
            FileManagerTheme(themeMode = ThemeMode.LIGHT) {
                BrowserScreen(
                    uiState = BrowserUiState(
                        volumeId = "primary",
                        volumeLabel = "Phone storage",
                        rootPath = "/storage/emulated/0",
                        currentPath = "/storage/emulated/0",
                        currentTitle = "Phone storage",
                        breadcrumbs = listOf(BreadcrumbItem("Phone storage", "/storage/emulated/0")),
                        entries = entries,
                        viewMode = BrowserViewMode.GRID,
                        selectionMode = true,
                        selectedPaths = setOf("/storage/emulated/0/DCIM"),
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

        composeRule.onNodeWithText("1 selected").assertIsDisplayed()
        composeRule.onNodeWithText(PathValidator.SYSTEM_DIR_WARNING_MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithText("Share").assertIsDisplayed()
        composeRule.onNodeWithText("Copy").assertIsDisplayed()
        composeRule.onNodeWithText("Move").assertIsDisplayed()
        composeRule.onNodeWithText("Delete").assertIsDisplayed()
        composeRule.onNodeWithText("More").assertIsDisplayed()

        composeRule.onNodeWithText("More").performClick()
        composeRule.onNodeWithText("Compress").assertIsDisplayed()
        composeRule.onNodeWithText("Rename").assertIsDisplayed()
        composeRule.onNodeWithText("Tags").assertIsDisplayed()
        composeRule.onNodeWithText("Home screen shortcuts").assertIsDisplayed()
        composeRule.onNodeWithText("Details").assertIsDisplayed()
    }

    @Test
    fun rendersEmptyFolderNoContentAndRefreshButton() {
        var refreshed = false

        composeRule.setContent {
            FileManagerTheme(themeMode = ThemeMode.LIGHT) {
                BrowserScreen(
                    uiState = BrowserUiState(
                        volumeId = "primary",
                        volumeLabel = "Phone storage",
                        rootPath = "/storage/emulated/0",
                        currentPath = "/storage/emulated/0/Podcasts",
                        currentTitle = "Podcasts",
                        breadcrumbs = listOf(
                            BreadcrumbItem("Phone storage", "/storage/emulated/0"),
                            BreadcrumbItem("Podcasts", "/storage/emulated/0/Podcasts"),
                        ),
                        entries = emptyList(),
                        displayMode = BrowserDisplayMode.SYSTEM,
                    ),
                    onBackClick = {},
                    onBreadcrumbClick = {},
                    onEntryClick = {},
                    onRetry = { refreshed = true },
                    onGrantPermission = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription("Search").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("New folder").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Clean").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Select items").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Switch to grid view").assertDoesNotExist()
        composeRule.onNodeWithText("System mode").assertDoesNotExist()
        composeRule.onNodeWithText("By name").assertDoesNotExist()

        composeRule.onNodeWithText("Phone storage").assertIsDisplayed()
        composeRule.onNodeWithText("No content").assertIsDisplayed()
        composeRule.onNodeWithText("Refresh").assertIsDisplayed().performClick()
        assertTrue(refreshed)
    }

    @Test
    fun rendersRenameDialogWithClearButtonOkAndCancel() {
        val target = FileEntry("OldFolder", "/storage/emulated/0/OldFolder", true, 0L, 1_793_170_000_000L)
        var renamedTo: String? = null

        composeRule.setContent {
            FileManagerTheme(themeMode = ThemeMode.LIGHT) {
                BrowserScreen(
                    uiState = BrowserUiState(
                        volumeId = "primary",
                        volumeLabel = "Phone storage",
                        rootPath = "/storage/emulated/0",
                        currentPath = "/storage/emulated/0",
                        currentTitle = "Phone storage",
                        breadcrumbs = listOf(BreadcrumbItem("Phone storage", "/storage/emulated/0")),
                        entries = listOf(target),
                        selectionMode = true,
                        selectedPaths = setOf(target.path),
                        activeDialog = BrowserDialogState.Rename(target),
                    ),
                    onBackClick = {},
                    onBreadcrumbClick = {},
                    onEntryClick = {},
                    onRetry = {},
                    onGrantPermission = {},
                    onConfirmRename = { renamedTo = it },
                )
            }
        }

        composeRule.onNodeWithText("Rename").assertIsDisplayed()
        composeRule.onNodeWithText("OK").assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText("Cancel").assertIsDisplayed()

        // Clear button empties the input and disables OK.
        composeRule.onNodeWithContentDescription("Clear text").performClick()
        composeRule.onNodeWithText("OK").assertIsNotEnabled()

        // Typing a new valid name re-enables OK and confirms the rename.
        composeRule.onNodeWithText("").performTextInput("NewFolder")
        composeRule.onNodeWithText("OK").assertIsEnabled().performClick()
        assertEquals("NewFolder", renamedTo)
    }
}
