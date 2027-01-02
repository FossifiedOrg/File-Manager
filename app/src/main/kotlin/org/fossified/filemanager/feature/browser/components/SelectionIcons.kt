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
import org.fossified.filemanager.core.designsystem.theme.DashboardFilesActiveYellow

private val FolderWarnMain = Color(0xFFFFDA5E)
private val FolderWarnTab = Color(0xFFF3C842)

@Composable
fun SelectionCheckboxGlyph(
    checked: Boolean,
    uncheckedBorderColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    fillColor: Color = DashboardFilesActiveYellow,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val cr = CornerRadius(w * 0.22f)
                val borderStroke = Stroke(width = w * 0.085f)
                val checkStroke = Stroke(
                    width = w * 0.125f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                val checkPath = Path().apply {
                    moveTo(w * 0.25f, h * 0.52f)
                    lineTo(w * 0.43f, h * 0.70f)
                    lineTo(w * 0.76f, h * 0.33f)
                }
                onDrawBehind {
                    if (checked) {
                        drawRoundRect(
                            color = fillColor,
                            topLeft = Offset(w * 0.06f, h * 0.06f),
                            size = Size(w * 0.88f, h * 0.88f),
                            cornerRadius = cr,
                        )
                        drawPath(checkPath, color = Color.White, style = checkStroke)
                    } else {
                        drawRoundRect(
                            color = uncheckedBorderColor,
                            topLeft = Offset(w * 0.09f, h * 0.09f),
                            size = Size(w * 0.82f, h * 0.82f),
                            cornerRadius = cr,
                            style = borderStroke,
                        )
                    }
                }
            },
    )
}

@Composable
fun CloseGlyph(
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
                val sw = w * 0.09f
                onDrawBehind {
                    drawLine(tint, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.78f), sw, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.22f, h * 0.78f), sw, StrokeCap.Round)
                }
            },
    )
}

@Composable
fun ShareActionGlyph(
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
                val sw = w * 0.085f
                val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val box = Path().apply {
                    moveTo(w * 0.56f, h * 0.18f)
                    lineTo(w * 0.22f, h * 0.18f)
                    quadraticTo(w * 0.14f, h * 0.18f, w * 0.14f, h * 0.26f)
                    lineTo(w * 0.14f, h * 0.78f)
                    quadraticTo(w * 0.14f, h * 0.86f, w * 0.22f, h * 0.86f)
                    lineTo(w * 0.74f, h * 0.86f)
                    quadraticTo(w * 0.82f, h * 0.86f, w * 0.82f, h * 0.78f)
                    lineTo(w * 0.82f, h * 0.44f)
                }
                val arrowHead = Path().apply {
                    moveTo(w * 0.64f, h * 0.16f)
                    lineTo(w * 0.86f, h * 0.16f)
                    lineTo(w * 0.86f, h * 0.38f)
                }
                onDrawBehind {
                    drawPath(box, color = tint, style = stroke)
                    drawLine(tint, Offset(w * 0.46f, h * 0.54f), Offset(w * 0.84f, h * 0.18f), sw, StrokeCap.Round)
                    drawPath(arrowHead, color = tint, style = stroke)
                }
            },
    )
}

@Composable
fun CopyActionGlyph(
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
                val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val cr = CornerRadius(w * 0.13f)
                val backPath = Path().apply {
                    moveTo(w * 0.32f, h * 0.28f)
                    lineTo(w * 0.32f, h * 0.22f)
                    quadraticTo(w * 0.32f, h * 0.14f, w * 0.40f, h * 0.14f)
                    lineTo(w * 0.78f, h * 0.14f)
                    quadraticTo(w * 0.86f, h * 0.14f, w * 0.86f, h * 0.22f)
                    lineTo(w * 0.86f, h * 0.62f)
                    quadraticTo(w * 0.86f, h * 0.70f, w * 0.78f, h * 0.70f)
                    lineTo(w * 0.70f, h * 0.70f)
                }
                onDrawBehind {
                    drawPath(backPath, color = tint, style = stroke)
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(w * 0.14f, h * 0.30f),
                        size = Size(w * 0.55f, h * 0.56f),
                        cornerRadius = cr,
                        style = stroke,
                    )
                }
            },
    )
}

@Composable
fun MoveActionGlyph(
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
                val sw = w * 0.085f
                val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val frame = Path().apply {
                    moveTo(w * 0.24f, h * 0.28f)
                    lineTo(w * 0.24f, h * 0.22f)
                    quadraticTo(w * 0.24f, h * 0.15f, w * 0.32f, h * 0.15f)
                    lineTo(w * 0.78f, h * 0.15f)
                    quadraticTo(w * 0.86f, h * 0.15f, w * 0.86f, h * 0.23f)
                    lineTo(w * 0.86f, h * 0.77f)
                    quadraticTo(w * 0.86f, h * 0.85f, w * 0.78f, h * 0.85f)
                    lineTo(w * 0.32f, h * 0.85f)
                    quadraticTo(w * 0.24f, h * 0.85f, w * 0.24f, h * 0.78f)
                    lineTo(w * 0.24f, h * 0.72f)
                }
                val arrowHead = Path().apply {
                    moveTo(w * 0.48f, h * 0.36f)
                    lineTo(w * 0.64f, h * 0.50f)
                    lineTo(w * 0.48f, h * 0.64f)
                }
                onDrawBehind {
                    drawPath(frame, color = tint, style = stroke)
                    drawLine(tint, Offset(w * 0.14f, h * 0.50f), Offset(w * 0.62f, h * 0.50f), sw, StrokeCap.Round)
                    drawPath(arrowHead, color = tint, style = stroke)
                }
            },
    )
}

@Composable
fun DeleteActionGlyph(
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
                val sw = w * 0.085f
                val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val lid = Path().apply {
                    moveTo(w * 0.36f, h * 0.22f)
                    lineTo(w * 0.36f, h * 0.15f)
                    quadraticTo(w * 0.36f, h * 0.12f, w * 0.41f, h * 0.12f)
                    lineTo(w * 0.59f, h * 0.12f)
                    quadraticTo(w * 0.64f, h * 0.12f, w * 0.64f, h * 0.15f)
                    lineTo(w * 0.64f, h * 0.22f)
                }
                val bin = Path().apply {
                    moveTo(w * 0.24f, h * 0.24f)
                    lineTo(w * 0.27f, h * 0.80f)
                    quadraticTo(w * 0.27f, h * 0.87f, w * 0.35f, h * 0.87f)
                    lineTo(w * 0.65f, h * 0.87f)
                    quadraticTo(w * 0.73f, h * 0.87f, w * 0.73f, h * 0.80f)
                    lineTo(w * 0.76f, h * 0.24f)
                }
                onDrawBehind {
                    drawPath(lid, color = tint, style = stroke)
                    drawLine(tint, Offset(w * 0.16f, h * 0.24f), Offset(w * 0.84f, h * 0.24f), sw, StrokeCap.Round)
                    drawPath(bin, color = tint, style = stroke)
                    drawLine(tint, Offset(w * 0.41f, h * 0.41f), Offset(w * 0.42f, h * 0.72f), sw, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.59f, h * 0.41f), Offset(w * 0.58f, h * 0.72f), sw, StrokeCap.Round)
                }
            },
    )
}

@Composable
fun MoreDotsActionGlyph(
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
                val stroke = Stroke(width = w * 0.085f)
                val r = w * 0.135f
                onDrawBehind {
                    drawCircle(tint, radius = r, center = Offset(w * 0.50f, h * 0.31f), style = stroke)
                    drawCircle(tint, radius = r, center = Offset(w * 0.50f, h * 0.69f), style = stroke)
                }
            },
    )
}

@Composable
fun WarningFolderGlyph(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val backPath = Path().apply {
                    moveTo(w * 0.06f, h * 0.24f)
                    quadraticTo(w * 0.06f, h * 0.14f, w * 0.16f, h * 0.14f)
                    lineTo(w * 0.38f, h * 0.14f)
                    lineTo(w * 0.48f, h * 0.26f)
                    lineTo(w * 0.84f, h * 0.26f)
                    quadraticTo(w * 0.94f, h * 0.26f, w * 0.94f, h * 0.36f)
                    lineTo(w * 0.94f, h * 0.76f)
                    quadraticTo(w * 0.94f, h * 0.86f, w * 0.84f, h * 0.86f)
                    lineTo(w * 0.16f, h * 0.86f)
                    quadraticTo(w * 0.06f, h * 0.86f, w * 0.06f, h * 0.76f)
                    close()
                }
                onDrawBehind {
                    drawPath(backPath, color = FolderWarnTab)
                    drawRoundRect(
                        color = FolderWarnMain,
                        topLeft = Offset(w * 0.06f, h * 0.32f),
                        size = Size(w * 0.88f, h * 0.54f),
                        cornerRadius = CornerRadius(w * 0.12f),
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.75f),
                        start = Offset(w * 0.22f, h * 0.43f),
                        end = Offset(w * 0.62f, h * 0.43f),
                        strokeWidth = h * 0.075f,
                        cap = StrokeCap.Round,
                    )
                }
            },
    )
}
