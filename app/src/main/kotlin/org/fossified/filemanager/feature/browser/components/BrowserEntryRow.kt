package org.fossified.filemanager.feature.browser.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossified.filemanager.core.common.ByteSizeFormatter
import org.fossified.filemanager.core.common.DateFormatter
import org.fossified.filemanager.core.designsystem.icon.ChevronRightGlyph
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.model.FileTag
import org.fossified.filemanager.core.storage.FileThumbnailLoader

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BrowserEntryRow(
    entry: FileEntry,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAppItem: Boolean = false,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    itemTags: List<FileTag> = emptyList(),
    thumbnailLoader: FileThumbnailLoader? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val formattedDate = remember(entry.lastModifiedMillis) {
        DateFormatter.formatTimestamp(entry.lastModifiedMillis)
    }
    val formattedSize = remember(entry.isDirectory, entry.sizeBytes) {
        if (entry.isDirectory) null else ByteSizeFormatter.format(entry.sizeBytes)
    }
    val clickEnabled = selectionMode || entry.isDirectory
    val longClickEnabled = !isAppItem && !selectionMode && onLongClick != null

    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                enabled = clickEnabled || longClickEnabled,
                onClick = { if (clickEnabled) onClick() },
                onLongClick = if (longClickEnabled) onLongClick else null,
            )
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
            FileEntryIcon(
                entry = entry,
                isDark = isDark,
                size = 42.dp,
                cornerRadius = 6.dp,
                thumbnailLoader = thumbnailLoader,
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.name,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = if (entry.isDirectory) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (itemTags.isNotEmpty() && !isAppItem) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        itemTags.take(3).forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(tag.colorKey.toComposeColor()),
                            )
                        }
                    }
                }
            }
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

        if (selectionMode) {
            Spacer(modifier = Modifier.width(10.dp))
            SelectionCheckboxGlyph(
                checked = isSelected,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                size = 21.dp,
                modifier = Modifier.semantics {
                    contentDescription = if (isSelected) "${entry.name} selected" else "${entry.name} not selected"
                },
            )
        } else if (entry.isDirectory) {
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
