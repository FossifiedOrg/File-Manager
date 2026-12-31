package org.fossified.filemanager.feature.browser.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossified.filemanager.core.model.BrowserViewMode

/**
 * Toolbar chrome matching the reference layouts.
 * View mode toggle (list/grid) is interactive and persisted; dropdowns and new folder remain placeholders for later phases.
 */
@Composable
fun BrowserToolbar(
    viewMode: BrowserViewMode,
    onToggleViewMode: () -> Unit,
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
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f),
        ) {
            DropdownLabelPlaceholder(text = "System mode")
            DropdownLabelPlaceholder(text = "By name")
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
