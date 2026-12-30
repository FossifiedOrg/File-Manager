package org.fossified.filemanager.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import org.fossified.filemanager.core.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ThemeDefaultsTest {
    @Test
    fun lightModeUsesSoftCanvasAndPureWhiteCards() {
        val scheme = colorSchemeFor(ThemeMode.LIGHT)
        assertEquals(LightBackground, scheme.background)
        assertEquals(Color(0xFFFFFFFF), scheme.surface)
    }

    @Test
    fun darkModeUsesNonBlackDarkSurface() {
        val scheme = colorSchemeFor(ThemeMode.DARK)
        assertEquals(DarkBackground, scheme.background)
        assertEquals(DarkSurface, scheme.surface)
        assertNotEquals(Color(0xFF000000), scheme.background)
        assertNotEquals(Color(0xFFFFFFFF), scheme.background)
    }

    @Test
    fun amoledModeUsesTrueBlackBackgroundWithDarkCards() {
        val scheme = colorSchemeFor(ThemeMode.AMOLED)
        assertEquals(Color(0xFF000000), scheme.background)
        assertEquals(AmoledSurface, scheme.surface)
    }

    @Test
    fun allThreeModesReturnDistinctBackgrounds() {
        val backgrounds = ThemeMode.entries.map { colorSchemeFor(it).background }
        assertEquals(backgrounds.size, backgrounds.toSet().size)
    }
}
