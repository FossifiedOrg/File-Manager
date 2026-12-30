package org.fossified.filemanager

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appContextUsesExpectedPackage() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("org.fossified.filemanager", appContext.packageName)
    }

    @Test
    fun mainActivityLaunchesCleanly() {
        composeRule.waitForIdle()
        assertNotNull(composeRule.activity)
    }
}
