package org.fossified.filemanager.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import org.fossified.filemanager.core.model.ThemeMode

val LightColorScheme: ColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceVariant,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightOutlineVariant,
    surfaceContainerHighest = LightOutlineVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
)

val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurface,
    surfaceContainerLow = DarkSurfaceVariant,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkOutlineVariant,
    surfaceContainerHighest = DarkOutlineVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
)

val AmoledColorScheme: ColorScheme = darkColorScheme(
    primary = AmoledPrimary,
    onPrimary = AmoledOnPrimary,
    background = AmoledBackground,
    onBackground = AmoledOnBackground,
    surface = AmoledSurface,
    onSurface = AmoledOnSurface,
    surfaceVariant = AmoledSurfaceVariant,
    onSurfaceVariant = AmoledOnSurfaceVariant,
    surfaceContainerLowest = AmoledSurface,
    surfaceContainerLow = AmoledSurface,
    surfaceContainer = AmoledSurfaceVariant,
    surfaceContainerHigh = AmoledOutlineVariant,
    surfaceContainerHighest = AmoledOutlineVariant,
    outline = AmoledOutline,
    outlineVariant = AmoledOutlineVariant,
)

fun colorSchemeFor(themeMode: ThemeMode): ColorScheme = when (themeMode) {
    ThemeMode.LIGHT -> LightColorScheme
    ThemeMode.DARK -> DarkColorScheme
    ThemeMode.AMOLED -> AmoledColorScheme
}

@Composable
fun FileManagerTheme(
    themeMode: ThemeMode = ThemeMode.DEFAULT,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = colorSchemeFor(themeMode),
        content = content,
    )
}
