package org.fossified.filemanager.core.designsystem.icon

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared lightweight vector glyphs reusable across multiple features without cross-feature imports.
 */
@Composable
fun SearchGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val strokeWidth = this.size.minDimension * 0.1f
                val stroke = Stroke(width = strokeWidth)
                val radius = this.size.minDimension * 0.29f
                val center = Offset(this.size.width * 0.43f, this.size.height * 0.43f)
                val handleStart = Offset(center.x + radius * 0.72f, center.y + radius * 0.72f)
                val handleEnd = Offset(this.size.width * 0.84f, this.size.height * 0.84f)
                onDrawBehind {
                    drawCircle(color = tint, radius = radius, center = center, style = stroke)
                    drawLine(tint, handleStart, handleEnd, strokeWidth, StrokeCap.Round)
                }
            },
    )
}

@Composable
fun ChevronRightGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val path = Path().apply {
                    moveTo(w * 0.35f, h * 0.20f)
                    lineTo(w * 0.68f, h * 0.50f)
                    lineTo(w * 0.35f, h * 0.80f)
                }
                val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    drawPath(path = path, color = tint, style = stroke)
                }
            },
    )
}
