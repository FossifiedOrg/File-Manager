package org.fossified.filemanager.feature.browser.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossified.filemanager.core.common.ByteSizeFormatter
import org.fossified.filemanager.core.common.DateFormatter
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.designsystem.icon.ChevronRightGlyph

@Composable
fun BrowserEntryRow(
    entry: FileEntry,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAppItem: Boolean = false,
) {
    val formattedDate = remember(entry.lastModifiedMillis) {
        DateFormatter.formatTimestamp(entry.lastModifiedMillis)
    }
    val formattedSize = remember(entry.isDirectory, entry.sizeBytes) {
        if (entry.isDirectory) null else ByteSizeFormatter.format(entry.sizeBytes)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = entry.isDirectory, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (entry.isDirectory) {
            FolderRowIcon(
                folderName = entry.name,
                size = 42.dp,
                appBadge = entry.appBadge,
            )
        } else {
            FileRowIcon(category = entry.category, isDark = isDark, size = 42.dp)
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.name,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!isAppItem) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formattedDate,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                    if (formattedSize != null) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = formattedSize,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (entry.isDirectory) {
            Spacer(modifier = Modifier.width(8.dp))
            if (entry.childCount != null) {
                Text(
                    text = entry.childCount.toString(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            ChevronRightGlyph(
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                size = 13.dp,
            )
        }
    }
}
