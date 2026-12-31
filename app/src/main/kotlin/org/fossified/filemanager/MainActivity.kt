package org.fossified.filemanager

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.fossified.filemanager.core.designsystem.theme.FileManagerTheme
import org.fossified.filemanager.core.model.ThemeMode
import org.fossified.filemanager.navigation.FileManagerNavHost

class MainActivity : ComponentActivity() {
    private var appliedDarkBars: Boolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applySystemBarStyle(ThemeMode.DEFAULT)

        val app = application as FileManagerApp

        setContent {
            val themeMode by app.themeRepository.themeMode.collectAsStateWithLifecycle(
                initialValue = ThemeMode.DEFAULT,
            )

            LaunchedEffect(themeMode.isDark) {
                applySystemBarStyle(themeMode)
            }

            FileManagerTheme(themeMode = themeMode) {
                FileManagerNavHost(
                    storageRepository = app.storageRepository,
                    browserPreferencesRepository = app.browserPreferencesRepository,
                )
            }
        }
    }

    private fun applySystemBarStyle(themeMode: ThemeMode) {
        val isDark = themeMode.isDark
        if (appliedDarkBars == isDark) return
        appliedDarkBars = isDark
        val barStyle = if (isDark) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        enableEdgeToEdge(
            statusBarStyle = barStyle,
            navigationBarStyle = barStyle,
        )
    }
}
