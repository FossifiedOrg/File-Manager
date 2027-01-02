package org.fossified.filemanager.feature.browser.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.storage.FileThumbnailLoader
import org.fossified.filemanager.core.storage.ThumbnailKind

/**
 * Renders an offline thumbnail preview for images, PDFs (first page), and APKs (app icon),
 * smoothly falling back to [FileRowIcon] while loading or if a file cannot be decoded.
 */
@Composable
fun FileEntryIcon(
    entry: FileEntry,
    isDark: Boolean,
    size: Dp,
    cornerRadius: Dp,
    thumbnailLoader: FileThumbnailLoader?,
    modifier: Modifier = Modifier,
) {
    val kind = remember(entry.name, entry.isDirectory) {
        FileThumbnailLoader.kindForFile(entry.name, entry.isDirectory)
    }

    if (kind == null || thumbnailLoader == null) {
        FileRowIcon(
            category = entry.category,
            isDark = isDark,
            size = size,
            modifier = modifier,
        )
        return
    }

    val targetPx = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(64)
    val cached = remember(entry.path, entry.lastModifiedMillis, targetPx) {
        thumbnailLoader.getCached(entry.path, entry.lastModifiedMillis, targetPx)
    }
    val bitmap by produceState<Bitmap?>(
        initialValue = cached,
        key1 = entry.path,
        key2 = entry.lastModifiedMillis,
        key3 = targetPx,
    ) {
        if (value == null) {
            value = thumbnailLoader.loadThumbnail(
                path = entry.path,
                name = entry.name,
                isDirectory = entry.isDirectory,
                lastModifiedMillis = entry.lastModifiedMillis,
                targetSizePx = targetPx,
            )
        }
    }

    val loaded = bitmap
    if (loaded == null) {
        FileRowIcon(
            category = entry.category,
            isDark = isDark,
            size = size,
            modifier = modifier,
        )
    } else {
        val shape = RoundedCornerShape(cornerRadius)
        val imageModifier = modifier
            .size(size)
            .clip(shape)
            .then(
                if (kind == ThumbnailKind.PDF) {
                    Modifier.border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                } else {
                    Modifier
                },
            )
        val contentScale = if (kind == ThumbnailKind.IMAGE) {
            ContentScale.Crop
        } else {
            ContentScale.Fit
        }
        val imageBitmap = remember(loaded) { loaded.asImageBitmap() }
        Image(
            bitmap = imageBitmap,
            contentDescription = null,
            contentScale = contentScale,
            modifier = imageModifier,
        )
    }
}
