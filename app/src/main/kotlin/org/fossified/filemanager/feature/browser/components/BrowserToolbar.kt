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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossified.filemanager.core.designsystem.theme.DashboardFilesActiveYellow
import org.fossified.filemanager.core.model.BrowserSortOption
import org.fossified.filemanager.core.model.BrowserViewMode

/**
 * Toolbar chrome matching the reference layouts.
 * Sort dropdown and view mode toggle (list/grid) are interactive and persisted;
 * mode dropdown and new folder remain visual placeholders for later phases.
 */
@Composable
fun BrowserToolbar(
    viewMode: BrowserViewMode,
    sortOption: BrowserSortOption,
    onToggleViewMode: () -> Unit,
    onSelectSortOption: (BrowserSortOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val toggleDescription = if (viewMode == BrowserViewMode.LIST) {
        "Switch to grid view"
    } else {
        "Switch to list view"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 6.dp, top = 2.dp, bottom = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f),
        ) {
            DropdownLabelPlaceholder(text = "System mode")
            SortDropdownTrigger(
                selectedOption = sortOption,
                onSelectOption = onSelectSortOption,
            )
        }

        IconButton(
            onClick = {},
            modifier = Modifier.semantics { contentDescription = "New folder" },
        ) {
            NewFolderGlyph(
                tint = MaterialTheme.colorScheme.onSurface,
                size = 20.dp,
            )
        }

        IconButton(
            onClick = onToggleViewMode,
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

@Composable
private fun SortDropdownTrigger(
    selectedOption: BrowserSortOption,
    onSelectOption: (BrowserSortOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { expanded = true }
                .padding(horizontal = 2.dp, vertical = 6.dp)
                .semantics { contentDescription = "Sort options: ${selectedOption.label}" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = selectedOption.label,
                color = if (expanded) {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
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
            BrowserSortOption.entries.forEachIndexed { index, option ->
                val isSelected = option == selectedOption
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            expanded = false
                            if (!isSelected) {
                                onSelectOption(option)
                            }
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = option.label,
                        color = if (isSelected) {
                            DashboardFilesActiveYellow
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        fontSize = 15.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
                        Spacer(modifier = Modifier.width(12.dp))
                        CheckGlyph(
                            tint = DashboardFilesActiveYellow,
                            size = 18.dp,
                        )
                    }
                }
                if (index < BrowserSortOption.entries.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DropdownLabelPlaceholder(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(modifier = Modifier.width(3.dp))
        SortChevronPairGlyph(
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            size = 13.dp,
        )
    }
}
