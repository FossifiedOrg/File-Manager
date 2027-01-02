package org.fossified.filemanager.feature.browser.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossified.filemanager.core.designsystem.icon.SearchGlyph

/**
 * Browser header matching `image_reference/folder.jpg`.
 * Back navigation is wired; Search, Utility, and Multi-select remain visual placeholders for later phases.
 */
@Composable
fun BrowserTopBar(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    showClean: Boolean = true,
    showMultiSelect: Boolean = true,
    onMultiSelectClick: () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 4.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.semantics { contentDescription = "Back" },
        ) {
            BackChevronGlyph(
                tint = MaterialTheme.colorScheme.onSurface,
                size = 24.dp,
            )
        }

        Spacer(modifier = Modifier.width(2.dp))

        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        IconButton(
            onClick = {},
            modifier = Modifier.semantics { contentDescription = "Search" },
        ) {
            SearchGlyph(
                tint = MaterialTheme.colorScheme.onSurface,
                size = 22.dp,
            )
        }

        if (showClean) {
            IconButton(
                onClick = {},
                modifier = Modifier.semantics { contentDescription = "Clean" },
            ) {
                CleanupGlyph(
                    tint = MaterialTheme.colorScheme.onSurface,
                    size = 22.dp,
                )
            }
        }

        if (showMultiSelect) {
            IconButton(
                onClick = onMultiSelectClick,
                modifier = Modifier.semantics { contentDescription = "Select items" },
            ) {
                MultiSelectBoxGlyph(
                    tint = MaterialTheme.colorScheme.onSurface,
                    size = 21.dp,
                )
            }
        }
    }
}
