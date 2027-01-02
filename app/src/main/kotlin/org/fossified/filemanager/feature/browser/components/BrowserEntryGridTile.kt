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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossified.filemanager.core.common.ByteSizeFormatter
import org.fossified.filemanager.core.common.DateFormatter
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.model.FileTag
import org.fossified.filemanager.core.storage.FileThumbnailLoader

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BrowserEntryGridTile(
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
        DateFormatter.formatShortDate(entry.lastModifiedMillis)
    }
    val detailText = remember(entry.isDirectory, entry.childCount, entry.sizeBytes) {
        if (entry.isDirectory) {
            entry.childCount?.toString()
        } else {
            ByteSizeFormatter.format(entry.sizeBytes)
        }
    }
    val clickEnabled = selectionMode || entry.isDirectory
    val longClickEnabled = !isAppItem && !selectionMode && onLongClick != null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                enabled = clickEnabled || longClickEnabled,
                onClick = { if (clickEnabled) onClick() },
                onLongClick = if (longClickEnabled) onLongClick else null,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (entry.isDirectory) {
                FolderRowIcon(
                    folderName = entry.name,
                    size = 70.dp,
                    centerBadge = true,
                    appBadge = entry.appBadge,
                )
            } else {
                FileEntryIcon(
                    entry = entry,
                    isDark = isDark,
                    size = 70.dp,
                    cornerRadius = 8.dp,
                    thumbnailLoader = thumbnailLoader,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = entry.name,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = if (isAppItem || !entry.isDirectory) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!isAppItem) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedDate,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }

            Spacer(modifier = Modifier.height(if (isAppItem) 3.dp else 1.dp))

            // Reserve line height while folder child count loads asynchronously so rows stay aligned.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = detailText.orEmpty(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = if (isAppItem) 12.sp else 11.5.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                if (itemTags.isNotEmpty() && !isAppItem) {
                    itemTags.take(3).forEach { tag ->
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(tag.colorKey.toComposeColor()),
                        )
                    }
                }
            }
        }

        if (selectionMode) {
            SelectionCheckboxGlyph(
                checked = isSelected,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                size = 20.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 4.dp)
                    .semantics {
                        contentDescription = if (isSelected) "${entry.name} selected" else "${entry.name} not selected"
                    },
            )
        }
    }
}
