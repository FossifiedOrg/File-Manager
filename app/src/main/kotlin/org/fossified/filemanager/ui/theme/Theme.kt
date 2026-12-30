package org.fossified.filemanager.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val WhiteSurface = Color(0xFFFFFFFF)
val OnWhiteSurface = Color(0xFF1A1C1E)

private val BlankWhiteColorScheme = lightColorScheme(
    primary = OnWhiteSurface,
    onPrimary = WhiteSurface,
    background = WhiteSurface,
    onBackground = OnWhiteSurface,
    surface = WhiteSurface,
    onSurface = OnWhiteSurface,
)

@Composable
fun FileManagerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BlankWhiteColorScheme,
        content = content,
    )
}
