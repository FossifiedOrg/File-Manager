package org.fossified.filemanager.feature.browser.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossified.filemanager.core.common.ByteSizeFormatter
import org.fossified.filemanager.core.common.DateFormatter
import org.fossified.filemanager.core.model.FileEntry

@Composable
fun BrowserEntryGridTile(
    entry: FileEntry,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAppItem: Boolean = false,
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = entry.isDirectory, onClick = onClick)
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
            FileRowIcon(
                category = entry.category,
                isDark = isDark,
                size = 70.dp,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = entry.name,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = if (isAppItem) 2 else 1,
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
        Text(
            text = detailText.orEmpty(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = if (isAppItem) 12.sp else 11.5.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
