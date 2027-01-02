package org.fossified.filemanager.feature.browser.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 5-item bottom action bar shown in multi-select mode (`Share`, `Copy`, `Move`, `Delete`, `More`)
 * with the rounded 5-item overflow menu anchored above `More`.
 */
@Composable
fun BrowserSelectionBottomBar(
    selectedCount: Int,
    onShareClick: () -> Unit,
    onCopyClick: () -> Unit,
    onMoveClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onCompressClick: () -> Unit,
    onRenameClick: () -> Unit,
    onTagsClick: () -> Unit,
    onShortcutClick: () -> Unit,
    onDetailsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var moreExpanded by remember { mutableStateOf(false) }
    val hasSelection = selectedCount > 0
    val isSingleSelection = selectedCount == 1
    val barColor = MaterialTheme.colorScheme.surface
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(barColor),
    ) {
        HorizontalDivider(thickness = 0.75.dp, color = dividerColor)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SelectionBottomAction(
                label = "Share",
                enabled = hasSelection,
                onClick = onShareClick,
                modifier = Modifier.weight(1f),
            ) { tint ->
                ShareActionGlyph(tint = tint, size = 21.dp)
            }

            SelectionBottomAction(
                label = "Copy",
                enabled = hasSelection,
                onClick = onCopyClick,
                modifier = Modifier.weight(1f),
            ) { tint ->
                CopyActionGlyph(tint = tint, size = 21.dp)
            }

            SelectionBottomAction(
                label = "Move",
                enabled = hasSelection,
                onClick = onMoveClick,
                modifier = Modifier.weight(1f),
            ) { tint ->
                MoveActionGlyph(tint = tint, size = 21.dp)
            }

            SelectionBottomAction(
                label = "Delete",
                enabled = hasSelection,
                onClick = onDeleteClick,
                modifier = Modifier.weight(1f),
            ) { tint ->
                DeleteActionGlyph(tint = tint, size = 21.dp)
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                SelectionBottomAction(
                    label = "More",
                    enabled = hasSelection,
                    dimmed = moreExpanded,
                    onClick = { moreExpanded = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { tint ->
                    MoreDotsActionGlyph(tint = tint, size = 21.dp)
                }

                DropdownMenu(
                    expanded = moreExpanded && hasSelection,
                    onDismissRequest = { moreExpanded = false },
                    offset = DpOffset(x = (-8).dp, y = (-8).dp),
                    shape = RoundedCornerShape(20.dp),
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    shadowElevation = 10.dp,
                    modifier = Modifier.widthIn(min = 236.dp),
                ) {
                    MoreMenuItem(
                        label = "Compress",
                        enabled = hasSelection,
                        onClick = {
                            moreExpanded = false
                            onCompressClick()
                        },
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = dividerColor)
                    MoreMenuItem(
                        label = "Rename",
                        enabled = isSingleSelection,
                        onClick = {
                            moreExpanded = false
                            onRenameClick()
                        },
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = dividerColor)
                    MoreMenuItem(
                        label = "Tags",
                        enabled = hasSelection,
                        onClick = {
                            moreExpanded = false
                            onTagsClick()
                        },
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = dividerColor)
                    MoreMenuItem(
                        label = "Home screen shortcuts",
                        enabled = isSingleSelection,
                        onClick = {
                            moreExpanded = false
                            onShortcutClick()
                        },
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = dividerColor)
                    MoreMenuItem(
                        label = "Details",
                        enabled = hasSelection,
                        onClick = {
                            moreExpanded = false
                            onDetailsClick()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionBottomAction(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
    icon: @Composable (Color) -> Unit,
) {
    val activeTint = MaterialTheme.colorScheme.onSurface
    val effectiveAlpha = when {
        !enabled -> 0.35f
        dimmed -> 0.40f
        else -> 1f
    }

    Column(
        modifier = modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 4.dp)
            .alpha(effectiveAlpha)
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        icon(activeTint)
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = activeTint,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun MoreMenuItem(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.38f)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
