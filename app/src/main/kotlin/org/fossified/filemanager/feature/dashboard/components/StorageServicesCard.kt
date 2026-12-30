package org.fossified.filemanager.feature.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossified.filemanager.core.designsystem.theme.StoragePhoneBlue
import org.fossified.filemanager.core.designsystem.theme.StorageSdPurple
import org.fossified.filemanager.feature.dashboard.StorageServiceIcon
import org.fossified.filemanager.feature.dashboard.StorageServiceItem
import org.fossified.filemanager.feature.dashboard.StorageVolumeItem

@Composable
fun StorageServicesCard(
    volumes: List<StorageVolumeItem>,
    services: List<StorageServiceItem>,
    modifier: Modifier = Modifier,
    onVolumeClick: (StorageVolumeItem) -> Unit = {},
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 6.dp),
        ) {
            Text(
                text = "Storage and services",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
            )

            volumes.forEach { volume ->
                StorageVolumeRow(
                    volume = volume,
                    onClick = { onVolumeClick(volume) },
                )
            }

            if (volumes.isNotEmpty() && services.isNotEmpty()) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }

            services.forEachIndexed { index, item ->
                StorageServiceRow(item = item)
                if (index < services.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun StorageVolumeRow(
    volume: StorageVolumeItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val barColor: Color = when (volume.icon) {
        StorageServiceIcon.PHONE_STORAGE -> StoragePhoneBlue
        StorageServiceIcon.SD_CARD -> StorageSdPurple
        StorageServiceIcon.RECENTLY_DELETED -> MaterialTheme.colorScheme.primary
    }
    val progressFraction = (volume.usedPercent.coerceIn(0, 100)) / 100f

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StorageServiceGlyph(
            icon = volume.icon,
            tint = MaterialTheme.colorScheme.onSurface,
            size = 24.dp,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = volume.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = volume.availabilityText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(barColor),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${volume.usedPercent}%",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        ChevronRightGlyph(
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            size = 14.dp,
        )
    }
}

@Composable
private fun StorageServiceRow(
    item: StorageServiceItem,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StorageServiceGlyph(
            icon = item.icon,
            tint = MaterialTheme.colorScheme.onSurface,
            size = 24.dp,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = item.title,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        if (item.trailingText != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = item.trailingText,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        ChevronRightGlyph(
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            size = 14.dp,
        )
    }
}
