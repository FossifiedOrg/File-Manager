package org.fossified.filemanager.feature.browser.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossified.filemanager.core.designsystem.theme.DashboardFilesActiveYellow
import org.fossified.filemanager.core.model.BrowserAppSortOption
import org.fossified.filemanager.core.model.BrowserDisplayMode
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.BrowserViewMode

/**
 * Toolbar chrome matching the reference screenshots for System, Featured, and App modes.
 */
@Composable
fun BrowserToolbar(
    viewMode: BrowserViewMode,
    displayMode: BrowserDisplayMode,
    sortOption: BrowserSortOption,
    appSortOption: BrowserAppSortOption,
    isAppModeRoot: Boolean,
    onToggleViewMode: () -> Unit,
    onSelectDisplayMode: (BrowserDisplayMode) -> Unit,
    onSelectSortOption: (BrowserSortOption) -> Unit,
    onSelectAppSortOption: (BrowserAppSortOption) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showDropdowns: Boolean = true,
    showViewToggle: Boolean = true,
) {
    val toggleDescription = if (viewMode == BrowserViewMode.LIST) {
        "Switch to grid view"
    } else {
        "Switch to list view"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .padding(start = 18.dp, end = 6.dp, top = 2.dp, bottom = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (showDropdowns) {
                ToolbarDropdown(
                    selectedLabel = displayMode.label,
                    contentDesc = "Display mode: ${displayMode.label}",
                    items = BrowserDisplayMode.entries,
                    itemLabel = { it.label },
                    isSelected = { it == displayMode },
                    onSelect = onSelectDisplayMode,
                    enabled = enabled,
                )

                if (isAppModeRoot) {
                    ToolbarDropdown(
                        selectedLabel = appSortOption.label,
                        contentDesc = "Sort options: ${appSortOption.label}",
                        items = BrowserAppSortOption.entries,
                        itemLabel = { it.label },
                        isSelected = { it == appSortOption },
                        onSelect = onSelectAppSortOption,
                        enabled = enabled,
                    )
                } else {
                    ToolbarDropdown(
                        selectedLabel = sortOption.label,
                        contentDesc = "Sort options: ${sortOption.label}",
                        items = BrowserSortOption.entries,
                        itemLabel = { it.label },
                        isSelected = { it == sortOption },
                        onSelect = onSelectSortOption,
                        enabled = enabled,
                    )
                }
            }
        }

        if (!isAppModeRoot) {
            IconButton(
                onClick = {},
                enabled = enabled,
                modifier = Modifier.semantics { contentDescription = "New folder" },
            ) {
                NewFolderGlyph(
                    tint = MaterialTheme.colorScheme.onSurface,
                    size = 20.dp,
                )
            }
        }

        if (showViewToggle) {
            IconButton(
                onClick = onToggleViewMode,
                enabled = enabled,
                modifier = Modifier.semantics { contentDescription = toggleDescription },
            ) {
                if (viewMode == BrowserViewMode.LIST) {
                    GridViewGlyph(
                        tint = MaterialTheme.colorScheme.onSurface,
                        size = 18.dp,
                    )
                } else {
                    ListViewGlyph(
                        tint = MaterialTheme.colorScheme.onSurface,
                        size = 19.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> ToolbarDropdown(
    selectedLabel: String,
    contentDesc: String,
    items: List<T>,
    itemLabel: (T) -> String,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = enabled) { expanded = true }
                .padding(horizontal = 2.dp, vertical = 6.dp)
                .semantics { contentDescription = contentDesc },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = selectedLabel,
                color = if (expanded) {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(3.dp))
            SortChevronPairGlyph(
                tint = if (expanded) {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                size = 13.dp,
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            offset = DpOffset(x = 0.dp, y = 4.dp),
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
            modifier = Modifier.widthIn(min = 212.dp),
        ) {
            items.forEachIndexed { index, option ->
                val active = isSelected(option)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            expanded = false
                            if (!active) {
                                onSelect(option)
                            }
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = itemLabel(option),
                        color = if (active) {
                            DashboardFilesActiveYellow
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        fontSize = 15.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    if (active) {
                        Spacer(modifier = Modifier.width(12.dp))
                        CheckGlyph(
                            tint = DashboardFilesActiveYellow,
                            size = 18.dp,
                        )
                    }
                }
                if (index < items.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }
    }
}
