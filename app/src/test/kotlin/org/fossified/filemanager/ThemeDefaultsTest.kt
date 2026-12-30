package org.fossified.filemanager

import androidx.compose.ui.graphics.Color
import org.fossified.filemanager.ui.theme.WhiteSurface
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeDefaultsTest {
    @Test
    fun whiteSurfaceIsPureWhite() {
        assertEquals(Color(0xFFFFFFFF), WhiteSurface)
    }
}
