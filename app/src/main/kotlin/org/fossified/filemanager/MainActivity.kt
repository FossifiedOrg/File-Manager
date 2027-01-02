package org.fossified.filemanager

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.fossified.filemanager.core.designsystem.theme.FileManagerTheme
import org.fossified.filemanager.core.model.ThemeMode
import org.fossified.filemanager.core.storage.ShortcutHelper
import org.fossified.filemanager.core.storage.ShortcutTarget
import org.fossified.filemanager.navigation.FileManagerNavHost

class MainActivity : ComponentActivity() {
    private var appliedDarkBars: Boolean? = null
    private val pendingShortcut = MutableStateFlow<ShortcutTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applySystemBarStyle(ThemeMode.DEFAULT)

        val app = application as FileManagerApp
        if (savedInstanceState == null) {
            extractShortcut(intent, app)
        }

        setContent {
            val themeMode by app.themeRepository.themeMode.collectAsStateWithLifecycle(
                initialValue = ThemeMode.DEFAULT,
            )
            val shortcutTarget by pendingShortcut.collectAsStateWithLifecycle()

            LaunchedEffect(themeMode.isDark) {
                applySystemBarStyle(themeMode)
            }

            FileManagerTheme(themeMode = themeMode) {
                FileManagerNavHost(
                    storageRepository = app.storageRepository,
                    browserPreferencesRepository = app.browserPreferencesRepository,
                    clipboardStore = app.clipboardStore,
                    fileOperationEngine = app.fileOperationEngine,
                    tagRepository = app.tagRepository,
                    pendingShortcutTarget = shortcutTarget,
                    onShortcutConsumed = { pendingShortcut.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractShortcut(intent, application as FileManagerApp)
    }

    private fun extractShortcut(intent: Intent?, app: FileManagerApp) {
        if (intent?.action != ShortcutHelper.ACTION_OPEN_SHORTCUT) return
        lifecycleScope.launch {
            val mountedRoots = app.storageRepository.getMountedVolumes()
                .map { it.rootPath }
                .toSet()
            pendingShortcut.value = ShortcutHelper.parseValidatedTarget(intent, mountedRoots)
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
