package org.fossified.filemanager.feature.dashboard

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import org.fossified.filemanager.core.designsystem.theme.FileManagerTheme
import org.fossified.filemanager.core.model.ThemeMode
import org.junit.Rule
import org.junit.Test

class DashboardScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersAllDashboardSectionsAndItems() {
        composeRule.setContent {
            FileManagerTheme(themeMode = ThemeMode.LIGHT) {
                DashboardScreen()
            }
        }

        // Top bar
        composeRule.onNodeWithText("Search").assertIsDisplayed()

        // Categories card
        composeRule.onNodeWithText("Images").assertIsDisplayed()
        composeRule.onNodeWithText("Videos").assertIsDisplayed()
        composeRule.onNodeWithText("Audio").assertIsDisplayed()
        composeRule.onNodeWithText("Documents").assertIsDisplayed()
        composeRule.onNodeWithText("APKs").assertIsDisplayed()
        composeRule.onNodeWithText("Archives").assertIsDisplayed()
        composeRule.onNodeWithText("Tags").assertIsDisplayed()
        composeRule.onNodeWithText("Private space").assertIsDisplayed()

        // Quick access card
        composeRule.onNodeWithText("Quick access").assertIsDisplayed()
        composeRule.onNodeWithText("All").assertIsDisplayed()
        composeRule.onNodeWithText("WhatsApp").assertIsDisplayed()
        composeRule.onNodeWithText("Telegram").assertIsDisplayed()
        composeRule.onNodeWithText("Screenshots").assertIsDisplayed()
        composeRule.onNodeWithText("Apps").assertIsDisplayed()

        // Storage and services card
        composeRule.onNodeWithText("Storage and services").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Phone storage").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Available: 20.01 GB / 50 GB").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("40%").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("SD Card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Available: 32.15 GB / 64 GB").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("50%").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Recently deleted").performScrollTo().assertIsDisplayed()

        // Bottom bar
        composeRule.onNodeWithText("Recents").assertIsDisplayed()
        composeRule.onNodeWithText("Files").assertIsDisplayed()
    }
}
