package org.fossified.filemanager.feature.browser.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossified.filemanager.core.designsystem.theme.DashboardFilesActiveYellow
import org.fossified.filemanager.feature.browser.BrowserErrorKind

@Composable
fun BrowserLoadingState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.onSurface,
            strokeWidth = 2.5.dp,
        )
    }
}

/**
 * Outlined rounded document with a darker folded top-right corner triangle,
 * matching the empty-folder reference illustration.
 */
@Composable
fun EmptyDocumentGlyph(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val outlineColor = if (isDark) Color(0xFF4F535C) else Color(0xFFCACCD1)
    val foldColor = if (isDark) Color(0xFF9EA2AC) else Color(0xFF565A62)

    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val strokeWidth = w * 0.08f
                val left = w * 0.19f
                val right = w * 0.81f
                val top = h * 0.11f
                val bottom = h * 0.89f
                val foldX = w * 0.58f
                val foldY = h * 0.34f
                val r = w * 0.095f

                val bodyPath = Path().apply {
                    moveTo(left + r, top)
                    lineTo(foldX, top)
                    lineTo(right, foldY)
                    lineTo(right, bottom - r)
                    quadraticTo(right, bottom, right - r, bottom)
                    lineTo(left + r, bottom)
                    quadraticTo(left, bottom, left, bottom - r)
                    lineTo(left, top + r)
                    quadraticTo(left, top, left + r, top)
                    close()
                }
                val foldPath = Path().apply {
                    moveTo(foldX, top)
                    lineTo(right, foldY)
                    lineTo(foldX + r * 0.35f, foldY)
                    quadraticTo(foldX, foldY, foldX, foldY - r * 0.35f)
                    close()
                }
                val stroke = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                onDrawBehind {
                    drawPath(path = bodyPath, color = outlineColor, style = stroke)
                    drawPath(path = foldPath, color = foldColor)
                }
            },
    )
}

@Composable
fun BrowserEmptyFolderState(
    modifier: Modifier = Modifier,
    title: String = "No content",
    subtitle: String? = null,
    onRefresh: (() -> Unit)? = null,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val labelColor = if (isDark) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        Color(0xFFA0A3AA)
    }
    val buttonBorderColor = if (isDark) {
        MaterialTheme.colorScheme.outlineVariant
    } else {
        Color(0xFFE5E6EA)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp)
            .padding(bottom = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        EmptyDocumentGlyph(size = 76.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            color = labelColor,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
        }
        if (onRefresh != null) {
            Spacer(modifier = Modifier.height(28.dp))
            OutlinedButton(
                onClick = onRefresh,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, buttonBorderColor),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = DashboardFilesActiveYellow,
                ),
                contentPadding = PaddingValues(horizontal = 38.dp, vertical = 12.dp),
            ) {
                Text(
                    text = "Refresh",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun BrowserErrorState(
    errorKind: BrowserErrorKind,
    message: String?,
    onRetry: () -> Unit,
    onGrantPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (title, buttonLabel, action) = when (errorKind) {
        BrowserErrorKind.RESTRICTED -> Triple(
            "Restricted system folder",
            null,
            null,
        )
        BrowserErrorKind.PERMISSION_DENIED -> Triple(
            "Storage permission required",
            "Allow access",
            onGrantPermission,
        )
        BrowserErrorKind.NOT_FOUND -> Triple(
            "Folder unavailable",
            "Retry",
            onRetry,
        )
        BrowserErrorKind.GENERIC -> Triple(
            "Couldn't open folder",
            "Retry",
            onRetry,
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        if (!message.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
        }
        if (buttonLabel != null && action != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = action,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(text = buttonLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
