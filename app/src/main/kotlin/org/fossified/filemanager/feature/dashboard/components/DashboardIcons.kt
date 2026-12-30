package org.fossified.filemanager.feature.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.fossified.filemanager.core.designsystem.theme.CategoryAudioDark
import org.fossified.filemanager.core.designsystem.theme.CategoryBlue
import org.fossified.filemanager.core.designsystem.theme.CategoryGreen
import org.fossified.filemanager.core.designsystem.theme.CategoryPink
import org.fossified.filemanager.core.designsystem.theme.CategoryTelegramBlue
import org.fossified.filemanager.core.designsystem.theme.CategoryYellow
import org.fossified.filemanager.core.designsystem.theme.DashboardFilesActiveYellow
import org.fossified.filemanager.feature.dashboard.DashboardCategoryIcon
import org.fossified.filemanager.feature.dashboard.QuickAccessIcon
import org.fossified.filemanager.feature.dashboard.StorageServiceIcon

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
fun ScanGlyph(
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
                val s = w * 0.085f
                val p = w * 0.14f
                val len = w * 0.22f
                val style = Stroke(width = s, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val corners = Path().apply {
                    moveTo(p, p + len)
                    lineTo(p, p + w * 0.06f)
                    quadraticTo(p, p, p + w * 0.06f, p)
                    lineTo(p + len, p)
                    moveTo(w - p - len, p)
                    lineTo(w - p - w * 0.06f, p)
                    quadraticTo(w - p, p, w - p, p + w * 0.06f)
                    lineTo(w - p, p + len)
                    moveTo(p, h - p - len)
                    lineTo(p, h - p - w * 0.06f)
                    quadraticTo(p, h - p, p + w * 0.06f, h - p)
                    lineTo(p + len, h - p)
                    moveTo(w - p - len, h - p)
                    lineTo(w - p - w * 0.06f, h - p)
                    quadraticTo(w - p, h - p, w - p, h - p - w * 0.06f)
                    lineTo(w - p, h - p - len)
                }
                val layer = Path().apply {
                    moveTo(w * 0.5f, h * 0.30f)
                    lineTo(w * 0.72f, h * 0.43f)
                    lineTo(w * 0.5f, h * 0.55f)
                    lineTo(w * 0.28f, h * 0.43f)
                    close()
                }
                val bottomLine = Path().apply {
                    moveTo(w * 0.30f, h * 0.59f)
                    lineTo(w * 0.5f, h * 0.70f)
                    lineTo(w * 0.70f, h * 0.59f)
                }
                onDrawBehind {
                    drawPath(corners, color = tint, style = style)
                    drawPath(layer, color = tint, style = style)
                    drawPath(bottomLine, color = tint, style = style)
                }
            },
    )
}

@Composable
fun OverflowMenuGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val stroke = Stroke(this.size.minDimension * 0.085f)
                val r = this.size.minDimension * 0.105f
                val cx = this.size.width * 0.5f
                val top = Offset(cx, this.size.height * 0.30f)
                val bottom = Offset(cx, this.size.height * 0.70f)
                onDrawBehind {
                    drawCircle(color = tint, radius = r, center = top, style = stroke)
                    drawCircle(color = tint, radius = r, center = bottom, style = stroke)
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

@Composable
fun CategoryBadgeIcon(
    icon: DashboardCategoryIcon,
    modifier: Modifier = Modifier,
) {
    val bgColor = when (icon) {
        DashboardCategoryIcon.IMAGES -> CategoryBlue
        DashboardCategoryIcon.VIDEOS -> CategoryPink
        DashboardCategoryIcon.AUDIO -> CategoryAudioDark
        DashboardCategoryIcon.DOCUMENTS -> CategoryYellow
        DashboardCategoryIcon.APKS -> CategoryGreen
        DashboardCategoryIcon.ARCHIVES -> CategoryYellow
        DashboardCategoryIcon.TAGS -> CategoryBlue
        DashboardCategoryIcon.PRIVATE_SPACE -> CategoryGreen
    }

    Box(
        modifier = modifier
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            modifier = Modifier
                .size(28.dp)
                .drawWithCache {
                    val w = this.size.width
                    val h = this.size.height
                    val cachedPath = when (icon) {
                        DashboardCategoryIcon.IMAGES -> Path().apply {
                            moveTo(w * 0.06f, h * 0.80f)
                            lineTo(w * 0.42f, h * 0.30f)
                            lineTo(w * 0.62f, h * 0.58f)
                            lineTo(w * 0.74f, h * 0.44f)
                            lineTo(w * 0.94f, h * 0.80f)
                            close()
                        }
                        DashboardCategoryIcon.VIDEOS -> Path().apply {
                            moveTo(w * 0.26f, h * 0.16f)
                            lineTo(w * 0.84f, h * 0.50f)
                            lineTo(w * 0.26f, h * 0.84f)
                            close()
                        }
                        DashboardCategoryIcon.TAGS -> Path().apply {
                            moveTo(w * 0.18f, h * 0.14f)
                            lineTo(w * 0.62f, h * 0.14f)
                            lineTo(w * 0.86f, h * 0.50f)
                            lineTo(w * 0.62f, h * 0.86f)
                            lineTo(w * 0.18f, h * 0.86f)
                            close()
                        }
                        else -> null
                    }
                    onDrawBehind {
                        when (icon) {
                            DashboardCategoryIcon.IMAGES -> {
                                drawPath(cachedPath!!, color = Color.White)
                                drawCircle(
                                    color = Color.White,
                                    radius = w * 0.11f,
                                    center = Offset(w * 0.74f, h * 0.24f),
                                )
                            }

                            DashboardCategoryIcon.VIDEOS -> {
                                drawPath(cachedPath!!, color = Color.White)
                            }

                            DashboardCategoryIcon.AUDIO -> {
                                val barW = w * 0.095f
                                drawLine(Color.White, Offset(w * 0.14f, h * 0.36f), Offset(w * 0.14f, h * 0.64f), barW, StrokeCap.Round)
                                drawLine(Color.White, Offset(w * 0.32f, h * 0.21f), Offset(w * 0.32f, h * 0.79f), barW, StrokeCap.Round)
                                drawLine(Color.White, Offset(w * 0.50f, h * 0.12f), Offset(w * 0.50f, h * 0.88f), barW, StrokeCap.Round)
                                drawLine(Color.White, Offset(w * 0.68f, h * 0.29f), Offset(w * 0.68f, h * 0.71f), barW, StrokeCap.Round)
                                drawLine(Color.White, Offset(w * 0.86f, h * 0.37f), Offset(w * 0.86f, h * 0.63f), barW, StrokeCap.Round)
                                drawCircle(CategoryPink, radius = w * 0.095f, center = Offset(w * 0.18f, h * 0.5f))
                            }

                            DashboardCategoryIcon.DOCUMENTS -> {
                                val stroke = h * 0.11f
                                drawLine(Color.White, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.60f, h * 0.26f), stroke, StrokeCap.Round)
                                drawLine(Color.White, Offset(w * 0.18f, h * 0.50f), Offset(w * 0.82f, h * 0.50f), stroke, StrokeCap.Round)
                                drawLine(Color.White, Offset(w * 0.18f, h * 0.74f), Offset(w * 0.82f, h * 0.74f), stroke, StrokeCap.Round)
                            }

                            DashboardCategoryIcon.APKS -> {
                                drawArc(Color.White, 180f, 180f, true, Offset(w * 0.12f, h * 0.28f), Size(w * 0.76f, h * 0.68f))
                                drawRect(Color.White, Offset(w * 0.12f, h * 0.62f), Size(w * 0.76f, h * 0.14f))
                                drawRoundRect(Color.White, Offset(w * 0.12f, h * 0.82f), Size(w * 0.76f, h * 0.12f), CornerRadius(w * 0.06f))
                                drawLine(Color.White, Offset(w * 0.28f, h * 0.14f), Offset(w * 0.36f, h * 0.32f), w * 0.07f, StrokeCap.Round)
                                drawLine(Color.White, Offset(w * 0.72f, h * 0.14f), Offset(w * 0.64f, h * 0.32f), w * 0.07f, StrokeCap.Round)
                                drawCircle(bgColor, radius = w * 0.055f, center = Offset(w * 0.36f, h * 0.49f))
                                drawCircle(bgColor, radius = w * 0.055f, center = Offset(w * 0.64f, h * 0.49f))
                            }

                            DashboardCategoryIcon.ARCHIVES -> {
                                for (i in 0..3) {
                                    val y = h * (0.04f + i * 0.13f)
                                    val x = if (i % 2 == 0) w * 0.42f else w * 0.50f
                                    drawRect(Color.White, Offset(x, y), Size(w * 0.12f, h * 0.085f))
                                }
                                drawRoundRect(Color.White, Offset(w * 0.36f, h * 0.54f), Size(w * 0.28f, h * 0.30f), CornerRadius(w * 0.06f))
                                drawRect(bgColor, Offset(w * 0.45f, h * 0.63f), Size(w * 0.10f, h * 0.12f))
                            }

                            DashboardCategoryIcon.TAGS -> {
                                rotate(degrees = 15f) {
                                    drawPath(cachedPath!!, color = Color.White)
                                    drawCircle(bgColor, radius = w * 0.08f, center = Offset(w * 0.38f, h * 0.34f))
                                }
                            }

                            DashboardCategoryIcon.PRIVATE_SPACE -> {
                                drawRoundRect(Color.White, Offset(w * 0.22f, h * 0.12f), Size(w * 0.56f, h * 0.14f), CornerRadius(w * 0.07f))
                                drawArc(Color.White, 0f, 180f, true, Offset(w * 0.14f, h * 0.16f), Size(w * 0.72f, h * 0.74f))
                                drawRect(Color.White, Offset(w * 0.14f, h * 0.34f), Size(w * 0.72f, h * 0.20f))
                            }
                        }
                    }
                },
        )
    }
}

@Composable
fun QuickAccessBadgeIcon(
    icon: QuickAccessIcon,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(36.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (icon) {
            QuickAccessIcon.WHATSAPP -> {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CategoryGreen),
                    contentAlignment = Alignment.Center,
                ) {
                    Spacer(
                        modifier = Modifier
                            .size(22.dp)
                            .drawWithCache {
                                val w = this.size.width
                                val h = this.size.height
                                val ringStroke = Stroke(width = w * 0.10f)
                                val handsetStroke = Stroke(width = w * 0.10f, cap = StrokeCap.Round)
                                val tail = Path().apply {
                                    moveTo(w * 0.24f, h * 0.68f)
                                    lineTo(w * 0.16f, h * 0.88f)
                                    lineTo(w * 0.38f, h * 0.78f)
                                    close()
                                }
                                onDrawBehind {
                                    drawCircle(Color.White, w * 0.37f, Offset(w * 0.50f, h * 0.46f), style = ringStroke)
                                    drawPath(tail, color = Color.White)
                                    drawArc(Color.White, 190f, 100f, false, Offset(w * 0.34f, h * 0.30f), Size(w * 0.32f, h * 0.32f), style = handsetStroke)
                                }
                            },
                    )
                }
            }

            QuickAccessIcon.TELEGRAM -> {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(CategoryTelegramBlue),
                    contentAlignment = Alignment.Center,
                ) {
                    Spacer(
                        modifier = Modifier
                            .size(20.dp)
                            .drawWithCache {
                                val w = this.size.width
                                val h = this.size.height
                                val plane = Path().apply {
                                    moveTo(w * 0.10f, h * 0.48f)
                                    lineTo(w * 0.88f, h * 0.16f)
                                    lineTo(w * 0.72f, h * 0.84f)
                                    lineTo(w * 0.44f, h * 0.60f)
                                    close()
                                }
                                onDrawBehind {
                                    drawPath(plane, color = Color.White)
                                }
                            },
                    )
                }
            }

            QuickAccessIcon.SCREENSHOTS -> {
                Spacer(
                    modifier = Modifier
                        .size(30.dp)
                        .drawWithCache {
                            val w = this.size.width
                            val h = this.size.height
                            val stroke = w * 0.11f
                            onDrawBehind {
                                drawLine(CategoryBlue, Offset(w * 0.26f, h * 0.12f), Offset(w * 0.26f, h * 0.74f), stroke, StrokeCap.Round)
                                drawLine(CategoryBlue, Offset(w * 0.26f, h * 0.74f), Offset(w * 0.88f, h * 0.74f), stroke, StrokeCap.Round)
                                drawLine(CategoryBlue, Offset(w * 0.12f, h * 0.28f), Offset(w * 0.72f, h * 0.28f), stroke, StrokeCap.Round)
                                drawLine(CategoryBlue, Offset(w * 0.72f, h * 0.28f), Offset(w * 0.72f, h * 0.88f), stroke, StrokeCap.Round)
                            }
                        },
                )
            }

            QuickAccessIcon.APPS -> {
                Spacer(
                    modifier = Modifier
                        .size(28.dp)
                        .drawWithCache {
                            val w = this.size.width
                            val h = this.size.height
                            val sq = w * 0.36f
                            val cr = CornerRadius(w * 0.09f)
                            val sqSize = Size(sq, sq)
                            val diamondSize = Size(sq * 0.90f, sq * 0.90f)
                            val diamondTopLeft = Offset(w * 0.72f - sq * 0.45f, h * 0.29f - sq * 0.45f)
                            val pivot = Offset(w * 0.72f, h * 0.29f)
                            onDrawBehind {
                                drawRoundRect(CategoryBlue, Offset(w * 0.08f, h * 0.12f), sqSize, cr)
                                drawRoundRect(CategoryBlue, Offset(w * 0.08f, h * 0.56f), sqSize, cr)
                                drawRoundRect(CategoryBlue, Offset(w * 0.52f, h * 0.56f), sqSize, cr)
                                rotate(degrees = 45f, pivot = pivot) {
                                    drawRoundRect(CategoryBlue, diamondTopLeft, diamondSize, cr)
                                }
                            }
                        },
                )
            }
        }
    }
}

@Composable
fun StorageServiceGlyph(
    icon: StorageServiceIcon,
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
                val stroke = w * 0.085f
                val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val sdOutline = if (icon == StorageServiceIcon.SD_CARD) {
                    Path().apply {
                        moveTo(w * 0.36f, h * 0.12f)
                        lineTo(w * 0.72f, h * 0.12f)
                        quadraticTo(w * 0.80f, h * 0.12f, w * 0.80f, h * 0.20f)
                        lineTo(w * 0.80f, h * 0.80f)
                        quadraticTo(w * 0.80f, h * 0.88f, w * 0.72f, h * 0.88f)
                        lineTo(w * 0.28f, h * 0.88f)
                        quadraticTo(w * 0.20f, h * 0.88f, w * 0.20f, h * 0.80f)
                        lineTo(w * 0.20f, h * 0.30f)
                        close()
                    }
                } else {
                    null
                }
                val binOutline = if (icon == StorageServiceIcon.RECENTLY_DELETED) {
                    Path().apply {
                        moveTo(w * 0.26f, h * 0.26f)
                        lineTo(w * 0.30f, h * 0.80f)
                        lineTo(w * 0.70f, h * 0.80f)
                        lineTo(w * 0.74f, h * 0.26f)
                    }
                } else {
                    null
                }
                onDrawBehind {
                    when (icon) {
                        StorageServiceIcon.PHONE_STORAGE -> {
                            drawRoundRect(
                                color = tint,
                                topLeft = Offset(w * 0.24f, h * 0.10f),
                                size = Size(w * 0.52f, h * 0.80f),
                                cornerRadius = CornerRadius(w * 0.10f),
                                style = style,
                            )
                            drawLine(tint, Offset(w * 0.42f, h * 0.78f), Offset(w * 0.58f, h * 0.78f), stroke, StrokeCap.Round)
                        }

                        StorageServiceIcon.SD_CARD -> {
                            drawPath(sdOutline!!, color = tint, style = style)
                            // Contact pins near the chamfered top-left edge
                            drawLine(tint, Offset(w * 0.42f, h * 0.28f), Offset(w * 0.42f, h * 0.40f), stroke * 0.9f, StrokeCap.Round)
                            drawLine(tint, Offset(w * 0.55f, h * 0.28f), Offset(w * 0.55f, h * 0.40f), stroke * 0.9f, StrokeCap.Round)
                            drawLine(tint, Offset(w * 0.67f, h * 0.28f), Offset(w * 0.67f, h * 0.40f), stroke * 0.9f, StrokeCap.Round)
                        }

                        StorageServiceIcon.RECENTLY_DELETED -> {
                            drawLine(tint, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.82f, h * 0.26f), stroke, StrokeCap.Round)
                            drawRoundRect(tint, Offset(w * 0.36f, h * 0.14f), Size(w * 0.28f, h * 0.12f), CornerRadius(w * 0.05f), style = style)
                            drawPath(binOutline!!, color = tint, style = style)
                            drawLine(tint, Offset(w * 0.42f, h * 0.42f), Offset(w * 0.42f, h * 0.66f), stroke * 0.85f, StrokeCap.Round)
                            drawLine(tint, Offset(w * 0.58f, h * 0.42f), Offset(w * 0.58f, h * 0.66f), stroke * 0.85f, StrokeCap.Round)
                        }
                    }
                }
            },
    )
}

@Composable
fun RecentsTabGlyph(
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
                val center = Offset(w * 0.5f, h * 0.5f)
                val radius = w * 0.40f
                val stroke = w * 0.08f
                onDrawBehind {
                    drawCircle(color = tint, radius = radius, center = center)
                    drawLine(Color.White, center, Offset(w * 0.5f, h * 0.30f), stroke, StrokeCap.Round)
                    drawLine(Color.White, center, Offset(w * 0.64f, h * 0.56f), stroke, StrokeCap.Round)
                }
            },
    )
}

@Composable
fun FilesTabGlyph(
    modifier: Modifier = Modifier,
    tint: Color = DashboardFilesActiveYellow,
    size: Dp = 24.dp,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val folder = Path().apply {
                    moveTo(w * 0.10f, h * 0.28f)
                    quadraticTo(w * 0.10f, h * 0.18f, w * 0.20f, h * 0.18f)
                    lineTo(w * 0.42f, h * 0.18f)
                    lineTo(w * 0.50f, h * 0.28f)
                    lineTo(w * 0.82f, h * 0.28f)
                    quadraticTo(w * 0.90f, h * 0.28f, w * 0.90f, h * 0.38f)
                    lineTo(w * 0.90f, h * 0.74f)
                    quadraticTo(w * 0.90f, h * 0.84f, w * 0.80f, h * 0.84f)
                    lineTo(w * 0.20f, h * 0.84f)
                    quadraticTo(w * 0.10f, h * 0.84f, w * 0.10f, h * 0.74f)
                    close()
                }
                val start = Offset(w * 0.34f, h * 0.56f)
                val end = Offset(w * 0.66f, h * 0.56f)
                val stroke = w * 0.07f
                onDrawBehind {
                    drawPath(folder, color = tint)
                    drawLine(Color.White, start, end, stroke, StrokeCap.Round)
                }
            },
    )
}
