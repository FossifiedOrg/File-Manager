package org.fossified.filemanager.feature.browser.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.fossified.filemanager.core.designsystem.theme.CategoryAudioDark
import org.fossified.filemanager.core.designsystem.theme.CategoryBlue
import org.fossified.filemanager.core.designsystem.theme.CategoryGreen
import org.fossified.filemanager.core.designsystem.theme.CategoryPink
import org.fossified.filemanager.core.designsystem.theme.CategoryTelegramBlue
import org.fossified.filemanager.core.designsystem.theme.CategoryYellow
import org.fossified.filemanager.core.model.AppFolderBadge

private val FolderYellowMain = Color(0xFFFFDA5E)
private val FolderYellowTab = Color(0xFFF3C842)
private val InstagramTop = Color(0xFF9C27B0)
private val InstagramMid = Color(0xFFE91E63)
private val InstagramBottom = Color(0xFFFF9800)

/**
 * Yellow rounded folder with optional media badge (`DCIM`/`Pictures`) or centered app badge
 * for [org.fossified.filemanager.core.model.BrowserDisplayMode.APP].
 */
@Composable
fun FolderRowIcon(
    folderName: String,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    centerBadge: Boolean = false,
    appBadge: AppFolderBadge? = null,
) {
    val resolvedBadge = appBadge ?: when {
        folderName.equals("DCIM", ignoreCase = true) ||
            folderName.equals("Pictures", ignoreCase = true) -> AppFolderBadge.ALBUMS
        else -> null
    }

    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val backPath = Path().apply {
                    moveTo(w * 0.06f, h * 0.24f)
                    quadraticTo(w * 0.06f, h * 0.16f, w * 0.14f, h * 0.16f)
                    lineTo(w * 0.36f, h * 0.16f)
                    lineTo(w * 0.45f, h * 0.26f)
                    lineTo(w * 0.86f, h * 0.26f)
                    quadraticTo(w * 0.94f, h * 0.26f, w * 0.94f, h * 0.34f)
                    lineTo(w * 0.94f, h * 0.76f)
                    quadraticTo(w * 0.94f, h * 0.86f, w * 0.84f, h * 0.86f)
                    lineTo(w * 0.16f, h * 0.86f)
                    quadraticTo(w * 0.06f, h * 0.86f, w * 0.06f, h * 0.76f)
                    close()
                }
                val isCentered = centerBadge || appBadge != null
                val badgeLeft = if (isCentered) w * 0.29f else w * 0.54f
                val badgeTop = if (isCentered) h * 0.40f else h * 0.48f
                val badgeW = if (isCentered) w * 0.42f else w * 0.44f
                val badgeH = if (isCentered) h * 0.38f else h * 0.40f

                onDrawBehind {
                    drawPath(backPath, color = FolderYellowTab)
                    drawRoundRect(
                        color = FolderYellowMain,
                        topLeft = Offset(w * 0.06f, h * 0.31f),
                        size = Size(w * 0.88f, h * 0.55f),
                        cornerRadius = CornerRadius(w * 0.10f),
                    )
                    if (resolvedBadge != null) {
                        drawFolderBadge(
                            badge = resolvedBadge,
                            left = badgeLeft,
                            top = badgeTop,
                            width = badgeW,
                            height = badgeH,
                        )
                    }
                }
            },
    )
}

private fun DrawScope.drawFolderBadge(
    badge: AppFolderBadge,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
) {
    val cr = CornerRadius(width * 0.22f)
    val innerPad = width * 0.10f
    val innerLeft = left + innerPad
    val innerTop = top + innerPad
    val innerW = width - innerPad * 2f
    val innerH = height - innerPad * 2f
    val innerCr = CornerRadius(width * 0.15f)
    val cx = left + width / 2f
    val cy = top + height / 2f

    // Crisp white sticker backing like the reference screenshots.
    drawRoundRect(Color.White, Offset(left, top), Size(width, height), cr)

    when (badge) {
        AppFolderBadge.ALBUMS -> {
            drawRoundRect(CategoryBlue, Offset(innerLeft, innerTop), Size(innerW, innerH), innerCr)
            val mountain = Path().apply {
                moveTo(innerLeft + innerW * 0.08f, innerTop + innerH * 0.88f)
                lineTo(innerLeft + innerW * 0.38f, innerTop + innerH * 0.38f)
                lineTo(innerLeft + innerW * 0.59f, innerTop + innerH * 0.68f)
                lineTo(innerLeft + innerW * 0.73f, innerTop + innerH * 0.52f)
                lineTo(innerLeft + innerW * 0.94f, innerTop + innerH * 0.88f)
                close()
            }
            drawPath(mountain, Color.White)
            drawCircle(Color.White, innerW * 0.11f, Offset(innerLeft + innerW * 0.72f, innerTop + innerH * 0.28f))
        }
        AppFolderBadge.SCREENSHOTS -> {
            drawRoundRect(CategoryBlue, Offset(innerLeft, innerTop), Size(innerW, innerH), innerCr)
            val stroke = Stroke(width = innerW * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            // Stylized crop/capture corner frame
            drawLine(Color.White, Offset(innerLeft + innerW * 0.24f, innerTop + innerH * 0.22f), Offset(innerLeft + innerW * 0.24f, innerTop + innerH * 0.70f), stroke.width, StrokeCap.Round)
            drawLine(Color.White, Offset(innerLeft + innerW * 0.24f, innerTop + innerH * 0.70f), Offset(innerLeft + innerW * 0.76f, innerTop + innerH * 0.70f), stroke.width, StrokeCap.Round)
            drawLine(Color.White, Offset(innerLeft + innerW * 0.20f, innerTop + innerH * 0.32f), Offset(innerLeft + innerW * 0.74f, innerTop + innerH * 0.32f), stroke.width, StrokeCap.Round)
            drawLine(Color.White, Offset(innerLeft + innerW * 0.74f, innerTop + innerH * 0.32f), Offset(innerLeft + innerW * 0.74f, innerTop + innerH * 0.80f), stroke.width, StrokeCap.Round)
        }
        AppFolderBadge.WHATSAPP, AppFolderBadge.WHATSAPP_BUSINESS -> {
            drawRoundRect(CategoryGreen, Offset(innerLeft, innerTop), Size(innerW, innerH), innerCr)
            val ring = Stroke(width = innerW * 0.11f)
            drawCircle(Color.White, innerW * 0.30f, Offset(cx, cy - innerH * 0.03f), style = ring)
            val tail = Path().apply {
                moveTo(cx - innerW * 0.20f, cy + innerH * 0.15f)
                lineTo(cx - innerW * 0.30f, cy + innerH * 0.34f)
                lineTo(cx - innerW * 0.06f, cy + innerH * 0.24f)
                close()
            }
            drawPath(tail, Color.White)
            if (badge == AppFolderBadge.WHATSAPP_BUSINESS) {
                drawLine(Color.White, Offset(cx - innerW * 0.10f, cy - innerH * 0.03f), Offset(cx + innerW * 0.10f, cy - innerH * 0.03f), innerW * 0.09f, StrokeCap.Round)
                drawLine(Color.White, Offset(cx, cy - innerH * 0.13f), Offset(cx, cy + innerH * 0.07f), innerW * 0.09f, StrokeCap.Round)
            }
        }
        AppFolderBadge.TELEGRAM -> {
            drawRoundRect(CategoryTelegramBlue, Offset(innerLeft, innerTop), Size(innerW, innerH), innerCr)
            val plane = Path().apply {
                moveTo(innerLeft + innerW * 0.14f, innerTop + innerH * 0.50f)
                lineTo(innerLeft + innerW * 0.84f, innerTop + innerH * 0.20f)
                lineTo(innerLeft + innerW * 0.70f, innerTop + innerH * 0.82f)
                lineTo(innerLeft + innerW * 0.44f, innerTop + innerH * 0.60f)
                close()
            }
            drawPath(plane, Color.White)
        }
        AppFolderBadge.INSTAGRAM -> {
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(InstagramTop, InstagramMid, InstagramBottom),
                    start = Offset(innerLeft, innerTop),
                    end = Offset(innerLeft + innerW, innerTop + innerH),
                ),
                topLeft = Offset(innerLeft, innerTop),
                size = Size(innerW, innerH),
                cornerRadius = innerCr,
            )
            val stroke = Stroke(width = innerW * 0.09f)
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(innerLeft + innerW * 0.18f, innerTop + innerH * 0.18f),
                size = Size(innerW * 0.64f, innerH * 0.64f),
                cornerRadius = CornerRadius(innerW * 0.16f),
                style = stroke,
            )
            drawCircle(Color.White, innerW * 0.14f, Offset(cx, cy), style = stroke)
            drawCircle(Color.White, innerW * 0.05f, Offset(innerLeft + innerW * 0.68f, innerTop + innerH * 0.31f))
        }
        AppFolderBadge.PHONE_SERVICES -> {
            drawRoundRect(CategoryGreen, Offset(innerLeft, innerTop), Size(innerW, innerH), innerCr)
            drawArc(
                color = Color.White,
                startAngle = 25f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(innerLeft + innerW * 0.22f, innerTop + innerH * 0.18f),
                size = Size(innerW * 0.56f, innerH * 0.60f),
                style = Stroke(width = innerW * 0.15f, cap = StrokeCap.Round),
            )
        }
        AppFolderBadge.DOWNLOADS -> {
            drawRoundRect(CategoryBlue, Offset(innerLeft, innerTop), Size(innerW, innerH), innerCr)
            val stroke = Stroke(width = innerW * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawLine(Color.White, Offset(cx, innerTop + innerH * 0.22f), Offset(cx, innerTop + innerH * 0.66f), stroke.width, StrokeCap.Round)
            val arrow = Path().apply {
                moveTo(cx - innerW * 0.20f, innerTop + innerH * 0.48f)
                lineTo(cx, innerTop + innerH * 0.68f)
                lineTo(cx + innerW * 0.20f, innerTop + innerH * 0.48f)
            }
            drawPath(arrow, Color.White, style = stroke)
            drawLine(Color.White, Offset(cx - innerW * 0.22f, innerTop + innerH * 0.78f), Offset(cx + innerW * 0.22f, innerTop + innerH * 0.78f), stroke.width, StrokeCap.Round)
        }
        AppFolderBadge.MUSIC -> {
            drawRoundRect(CategoryAudioDark, Offset(innerLeft, innerTop), Size(innerW, innerH), innerCr)
            val bw = innerW * 0.10f
            drawLine(Color.White, Offset(innerLeft + innerW * 0.24f, cy - innerH * 0.12f), Offset(innerLeft + innerW * 0.24f, cy + innerH * 0.12f), bw, StrokeCap.Round)
            drawLine(Color.White, Offset(innerLeft + innerW * 0.42f, cy - innerH * 0.26f), Offset(innerLeft + innerW * 0.42f, cy + innerH * 0.26f), bw, StrokeCap.Round)
            drawLine(Color.White, Offset(innerLeft + innerW * 0.60f, cy - innerH * 0.18f), Offset(innerLeft + innerW * 0.60f, cy + innerH * 0.18f), bw, StrokeCap.Round)
            drawLine(Color.White, Offset(innerLeft + innerW * 0.78f, cy - innerH * 0.08f), Offset(innerLeft + innerW * 0.78f, cy + innerH * 0.08f), bw, StrokeCap.Round)
        }
        AppFolderBadge.VIDEOS -> {
            drawRoundRect(CategoryPink, Offset(innerLeft, innerTop), Size(innerW, innerH), innerCr)
            val play = Path().apply {
                moveTo(innerLeft + innerW * 0.34f, innerTop + innerH * 0.22f)
                lineTo(innerLeft + innerW * 0.76f, cy)
                lineTo(innerLeft + innerW * 0.34f, innerTop + innerH * 0.78f)
                close()
            }
            drawPath(play, Color.White)
        }
        AppFolderBadge.DOCUMENTS -> {
            drawRoundRect(CategoryYellow, Offset(innerLeft, innerTop), Size(innerW, innerH), innerCr)
            val lw = innerH * 0.12f
            drawLine(Color.White, Offset(innerLeft + innerW * 0.20f, innerTop + innerH * 0.30f), Offset(innerLeft + innerW * 0.58f, innerTop + innerH * 0.30f), lw, StrokeCap.Round)
            drawLine(Color.White, Offset(innerLeft + innerW * 0.20f, cy), Offset(innerLeft + innerW * 0.80f, cy), lw, StrokeCap.Round)
            drawLine(Color.White, Offset(innerLeft + innerW * 0.20f, innerTop + innerH * 0.70f), Offset(innerLeft + innerW * 0.80f, innerTop + innerH * 0.70f), lw, StrokeCap.Round)
        }
        AppFolderBadge.ARCHIVES -> {
            drawRoundRect(CategoryYellow, Offset(innerLeft, innerTop), Size(innerW, innerH), innerCr)
            drawRect(Color.White, Offset(cx - innerW * 0.08f, innerTop + innerH * 0.16f), Size(innerW * 0.10f, innerH * 0.12f))
            drawRect(Color.White, Offset(cx - innerW * 0.02f, innerTop + innerH * 0.30f), Size(innerW * 0.10f, innerH * 0.12f))
            drawRoundRect(Color.White, Offset(cx - innerW * 0.14f, innerTop + innerH * 0.48f), Size(innerW * 0.28f, innerH * 0.32f), CornerRadius(innerW * 0.06f))
        }
        AppFolderBadge.GENERIC -> {
            drawRoundRect(CategoryBlue, Offset(innerLeft, innerTop), Size(innerW, innerH), innerCr)
            val sq = innerW * 0.24f
            drawRoundRect(Color.White, Offset(innerLeft + innerW * 0.20f, innerTop + innerH * 0.20f), Size(sq, sq), CornerRadius(sq * 0.2f))
            drawRoundRect(Color.White, Offset(innerLeft + innerW * 0.56f, innerTop + innerH * 0.20f), Size(sq, sq), CornerRadius(sq * 0.2f))
            drawRoundRect(Color.White, Offset(innerLeft + innerW * 0.20f, innerTop + innerH * 0.56f), Size(sq, sq), CornerRadius(sq * 0.2f))
            drawRoundRect(Color.White, Offset(innerLeft + innerW * 0.56f, innerTop + innerH * 0.56f), Size(sq, sq), CornerRadius(sq * 0.2f))
        }
    }
}
