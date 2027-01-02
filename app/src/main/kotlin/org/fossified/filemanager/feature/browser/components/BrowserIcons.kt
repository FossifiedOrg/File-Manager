package org.fossified.filemanager.feature.browser.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.fossified.filemanager.core.designsystem.theme.CategoryAudioDark
import org.fossified.filemanager.core.designsystem.theme.CategoryBlue
import org.fossified.filemanager.core.designsystem.theme.CategoryGreen
import org.fossified.filemanager.core.designsystem.theme.CategoryPink
import org.fossified.filemanager.core.designsystem.theme.CategoryYellow
import org.fossified.filemanager.core.model.FileCategory

private val FileUnknownBadge = Color(0xFFF0F1F4)
private val FileUnknownGlyph = Color(0xFF8E939E)

@Composable
fun BackChevronGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val path = Path().apply {
                    moveTo(w * 0.64f, h * 0.18f)
                    lineTo(w * 0.30f, h * 0.50f)
                    lineTo(w * 0.64f, h * 0.82f)
                }
                val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    drawPath(path, color = tint, style = stroke)
                }
            },
    )
}

@Composable
fun CleanupGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val body = Path().apply {
                    moveTo(w * 0.24f, h * 0.50f)
                    lineTo(w * 0.76f, h * 0.50f)
                    lineTo(w * 0.82f, h * 0.82f)
                    lineTo(w * 0.18f, h * 0.82f)
                    close()
                }
                onDrawBehind {
                    drawLine(tint, Offset(w * 0.50f, h * 0.14f), Offset(w * 0.50f, h * 0.50f), stroke.width, StrokeCap.Round)
                    drawPath(body, color = tint, style = stroke)
                    drawLine(tint, Offset(w * 0.14f, h * 0.86f), Offset(w * 0.86f, h * 0.86f), stroke.width, StrokeCap.Round)
                }
            },
    )
}

@Composable
fun MultiSelectBoxGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val check = Path().apply {
                    moveTo(w * 0.30f, h * 0.51f)
                    lineTo(w * 0.45f, h * 0.66f)
                    lineTo(w * 0.72f, h * 0.36f)
                }
                onDrawBehind {
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(w * 0.12f, h * 0.12f),
                        size = Size(w * 0.76f, h * 0.76f),
                        cornerRadius = CornerRadius(w * 0.16f),
                        style = stroke,
                    )
                    drawPath(check, color = tint, style = stroke)
                }
            },
    )
}

@Composable
fun SortChevronPairGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val up = Path().apply {
                    moveTo(w * 0.25f, h * 0.40f)
                    lineTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.75f, h * 0.40f)
                }
                val down = Path().apply {
                    moveTo(w * 0.25f, h * 0.60f)
                    lineTo(w * 0.50f, h * 0.84f)
                    lineTo(w * 0.75f, h * 0.60f)
                }
                onDrawBehind {
                    drawPath(up, color = tint, style = stroke)
                    drawPath(down, color = tint, style = stroke)
                }
            },
    )
}

@Composable
fun CheckGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val path = Path().apply {
                    moveTo(w * 0.18f, h * 0.52f)
                    lineTo(w * 0.40f, h * 0.74f)
                    lineTo(w * 0.82f, h * 0.28f)
                }
                onDrawBehind {
                    drawPath(path = path, color = tint, style = stroke)
                }
            },
    )
}

@Composable
fun NewFolderGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val outline = Path().apply {
                    moveTo(w * 0.12f, h * 0.28f)
                    quadraticTo(w * 0.12f, h * 0.20f, w * 0.22f, h * 0.20f)
                    lineTo(w * 0.42f, h * 0.20f)
                    lineTo(w * 0.50f, h * 0.30f)
                    lineTo(w * 0.82f, h * 0.30f)
                    quadraticTo(w * 0.90f, h * 0.30f, w * 0.90f, h * 0.38f)
                    lineTo(w * 0.90f, h * 0.56f)
                    moveTo(w * 0.54f, h * 0.80f)
                    lineTo(w * 0.20f, h * 0.80f)
                    quadraticTo(w * 0.12f, h * 0.80f, w * 0.12f, h * 0.72f)
                    close()
                }
                onDrawBehind {
                    drawPath(outline, color = tint, style = stroke)
                    drawLine(tint, Offset(w * 0.76f, h * 0.62f), Offset(w * 0.76f, h * 0.88f), stroke.width, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.63f, h * 0.75f), Offset(w * 0.89f, h * 0.75f), stroke.width, StrokeCap.Round)
                }
            },
    )
}

@Composable
fun GridViewGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = w * 0.085f)
                val cell = Size(w * 0.31f, h * 0.31f)
                val cr = CornerRadius(w * 0.07f)
                onDrawBehind {
                    drawRoundRect(tint, Offset(w * 0.12f, h * 0.12f), cell, cr, style = stroke)
                    drawRoundRect(tint, Offset(w * 0.57f, h * 0.12f), cell, cr, style = stroke)
                    drawRoundRect(tint, Offset(w * 0.12f, h * 0.57f), cell, cr, style = stroke)
                    drawRoundRect(tint, Offset(w * 0.57f, h * 0.57f), cell, cr, style = stroke)
                }
            },
    )
}

@Composable
fun ListViewGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val strokeWidth = h * 0.09f
                val dotRadius = w * 0.055f
                val rows = floatArrayOf(0.24f, 0.50f, 0.76f)
                onDrawBehind {
                    rows.forEach { fy ->
                        val y = h * fy
                        drawCircle(
                            color = tint,
                            radius = dotRadius,
                            center = Offset(w * 0.16f, y),
                        )
                        drawLine(
                            color = tint,
                            start = Offset(w * 0.34f, y),
                            end = Offset(w * 0.88f, y),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            },
    )
}

@Composable
fun InfoCircleGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 15.dp,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = w * 0.09f)
                onDrawBehind {
                    drawCircle(tint, radius = w * 0.41f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                    drawCircle(tint, radius = w * 0.055f, center = Offset(w * 0.5f, h * 0.32f))
                    drawLine(tint, Offset(w * 0.5f, h * 0.47f), Offset(w * 0.5f, h * 0.71f), stroke.width, StrokeCap.Round)
                }
            },
    )
}

@Composable
fun FileRowIcon(
    category: FileCategory,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
) {
    val badgeBg = when (category) {
        FileCategory.IMAGE -> CategoryBlue
        FileCategory.VIDEO -> CategoryPink
        FileCategory.AUDIO -> CategoryAudioDark
        FileCategory.DOCUMENT -> CategoryYellow
        FileCategory.APK -> CategoryGreen
        FileCategory.ARCHIVE -> CategoryYellow
        FileCategory.TEXT -> Color(0xFF6B7280)
        FileCategory.UNKNOWN, FileCategory.FOLDER -> if (isDark) Color(0xFF262930) else FileUnknownBadge
    }
    val glyphColor = when (category) {
        FileCategory.UNKNOWN, FileCategory.FOLDER -> if (isDark) Color(0xFFB0B5C0) else FileUnknownGlyph
        else -> Color.White
    }

    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = w * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val qPath = if (category == FileCategory.UNKNOWN || category == FileCategory.FOLDER) {
                    Path().apply {
                        moveTo(w * 0.40f, h * 0.38f)
                        cubicTo(w * 0.40f, h * 0.28f, w * 0.60f, h * 0.28f, w * 0.60f, h * 0.39f)
                        cubicTo(w * 0.60f, h * 0.46f, w * 0.50f, h * 0.47f, w * 0.50f, h * 0.56f)
                    }
                } else {
                    null
                }
                val mountainPath = if (category == FileCategory.IMAGE) {
                    Path().apply {
                        moveTo(w * 0.24f, h * 0.69f)
                        lineTo(w * 0.45f, h * 0.41f)
                        lineTo(w * 0.58f, h * 0.58f)
                        lineTo(w * 0.66f, h * 0.49f)
                        lineTo(w * 0.76f, h * 0.69f)
                        close()
                    }
                } else {
                    null
                }
                val playPath = if (category == FileCategory.VIDEO) {
                    Path().apply {
                        moveTo(w * 0.38f, h * 0.30f)
                        lineTo(w * 0.70f, h * 0.50f)
                        lineTo(w * 0.38f, h * 0.70f)
                        close()
                    }
                } else {
                    null
                }
                val archiveShape = if (category == FileCategory.ARCHIVE) {
                    Path().apply {
                        moveTo(w * 0.22f, h * 0.08f)
                        lineTo(w * 0.62f, h * 0.08f)
                        lineTo(w * 0.84f, h * 0.28f)
                        lineTo(w * 0.84f, h * 0.84f)
                        quadraticTo(w * 0.84f, h * 0.92f, w * 0.76f, h * 0.92f)
                        lineTo(w * 0.22f, h * 0.92f)
                        quadraticTo(w * 0.14f, h * 0.92f, w * 0.14f, h * 0.84f)
                        lineTo(w * 0.14f, h * 0.16f)
                        quadraticTo(w * 0.14f, h * 0.08f, w * 0.22f, h * 0.08f)
                        close()
                    }
                } else {
                    null
                }
                val archiveFold = if (category == FileCategory.ARCHIVE) {
                    Path().apply {
                        moveTo(w * 0.62f, h * 0.08f)
                        lineTo(w * 0.62f, h * 0.22f)
                        quadraticTo(w * 0.62f, h * 0.28f, w * 0.68f, h * 0.28f)
                        lineTo(w * 0.84f, h * 0.28f)
                        close()
                    }
                } else {
                    null
                }
                onDrawBehind {
                    if (category == FileCategory.ARCHIVE && archiveShape != null && archiveFold != null) {
                        drawPath(archiveShape, color = badgeBg)
                        drawPath(archiveFold, color = Color.White.copy(alpha = 0.45f))
                        for (i in 0..3) {
                            val y = h * (0.14f + i * 0.105f)
                            val x = if (i % 2 == 0) w * 0.39f else w * 0.48f
                            drawRect(glyphColor, Offset(x, y), Size(w * 0.10f, h * 0.07f))
                        }
                        drawRoundRect(
                            color = glyphColor,
                            topLeft = Offset(w * 0.37f, h * 0.57f),
                            size = Size(w * 0.22f, h * 0.20f),
                            cornerRadius = CornerRadius(w * 0.04f),
                        )
                        drawRect(
                            color = badgeBg,
                            topLeft = Offset(w * 0.44f, h * 0.62f),
                            size = Size(w * 0.08f, h * 0.09f),
                        )
                        return@onDrawBehind
                    }
                    drawRoundRect(
                        color = badgeBg,
                        topLeft = Offset(w * 0.08f, h * 0.08f),
                        size = Size(w * 0.84f, h * 0.84f),
                        cornerRadius = CornerRadius(w * 0.20f),
                    )
                    when (category) {
                        FileCategory.IMAGE -> {
                            drawPath(mountainPath!!, color = glyphColor)
                            drawCircle(glyphColor, radius = w * 0.06f, center = Offset(w * 0.66f, h * 0.35f))
                        }
                        FileCategory.VIDEO -> {
                            drawPath(playPath!!, color = glyphColor)
                        }
                        FileCategory.AUDIO -> {
                            val bw = w * 0.065f
                            drawLine(glyphColor, Offset(w * 0.30f, h * 0.42f), Offset(w * 0.30f, h * 0.58f), bw, StrokeCap.Round)
                            drawLine(glyphColor, Offset(w * 0.43f, h * 0.30f), Offset(w * 0.43f, h * 0.70f), bw, StrokeCap.Round)
                            drawLine(glyphColor, Offset(w * 0.56f, h * 0.35f), Offset(w * 0.56f, h * 0.65f), bw, StrokeCap.Round)
                            drawLine(glyphColor, Offset(w * 0.69f, h * 0.43f), Offset(w * 0.69f, h * 0.57f), bw, StrokeCap.Round)
                        }
                        FileCategory.DOCUMENT, FileCategory.TEXT -> {
                            val lw = w * 0.07f
                            drawLine(glyphColor, Offset(w * 0.30f, h * 0.36f), Offset(w * 0.58f, h * 0.36f), lw, StrokeCap.Round)
                            drawLine(glyphColor, Offset(w * 0.30f, h * 0.51f), Offset(w * 0.70f, h * 0.51f), lw, StrokeCap.Round)
                            drawLine(glyphColor, Offset(w * 0.30f, h * 0.66f), Offset(w * 0.70f, h * 0.66f), lw, StrokeCap.Round)
                        }
                        FileCategory.APK -> {
                            drawArc(glyphColor, 180f, 180f, true, Offset(w * 0.27f, h * 0.36f), Size(w * 0.46f, h * 0.40f))
                            drawLine(glyphColor, Offset(w * 0.36f, h * 0.26f), Offset(w * 0.41f, h * 0.39f), w * 0.05f, StrokeCap.Round)
                            drawLine(glyphColor, Offset(w * 0.64f, h * 0.26f), Offset(w * 0.59f, h * 0.39f), w * 0.05f, StrokeCap.Round)
                        }
                        FileCategory.ARCHIVE -> {
                            drawRoundRect(glyphColor, Offset(w * 0.40f, h * 0.50f), Size(w * 0.20f, h * 0.22f), CornerRadius(w * 0.05f))
                            drawRect(glyphColor, Offset(w * 0.46f, h * 0.25f), Size(w * 0.08f, h * 0.09f))
                            drawRect(glyphColor, Offset(w * 0.50f, h * 0.36f), Size(w * 0.08f, h * 0.09f))
                        }
                        FileCategory.UNKNOWN, FileCategory.FOLDER -> {
                            drawPath(qPath!!, color = glyphColor, style = stroke)
                            drawCircle(glyphColor, radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.68f))
                        }
                    }
                }
            },
    )
}
