package org.fossified.filemanager.feature.browser.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossified.filemanager.core.designsystem.icon.ChevronRightGlyph
import org.fossified.filemanager.core.designsystem.theme.DashboardFilesActiveYellow
import org.fossified.filemanager.feature.browser.BreadcrumbItem

@Composable
fun BrowserBreadcrumbBar(
    breadcrumbs: List<BreadcrumbItem>,
    onBreadcrumbClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    highlightParents: Boolean = false,
) {
    val scrollState = rememberScrollState()

    LaunchedEffect(breadcrumbs.size) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        breadcrumbs.forEachIndexed { index, item ->
            val isLast = index == breadcrumbs.lastIndex
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = !isLast) { onBreadcrumbClick(item.path) }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.label,
                    color = when {
                        isLast -> MaterialTheme.colorScheme.onSurface
                        highlightParents -> DashboardFilesActiveYellow
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontSize = 13.sp,
                    fontWeight = if (isLast || highlightParents) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                )
                if (breadcrumbs.size == 1 && index == 0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    InfoCircleGlyph(
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 14.dp,
                    )
                }
            }
            if (!isLast) {
                if (highlightParents) {
                    BreadcrumbTriangleGlyph(
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        size = 9.dp,
                        modifier = Modifier.padding(horizontal = 3.dp),
                    )
                } else {
                    ChevronRightGlyph(
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        size = 12.dp,
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BreadcrumbTriangleGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 9.dp,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val path = Path().apply {
                    moveTo(w * 0.22f, h * 0.14f)
                    lineTo(w * 0.84f, h * 0.50f)
                    lineTo(w * 0.22f, h * 0.86f)
                    close()
                }
                onDrawBehind {
                    drawPath(path = path, color = tint)
                }
            },
    )
}
