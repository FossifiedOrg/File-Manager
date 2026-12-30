package org.fossified.filemanager

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.fossified.filemanager.core.designsystem.theme.FileManagerTheme
import org.fossified.filemanager.core.model.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applySystemBarStyle(ThemeMode.DEFAULT)

        val themeRepository = (application as FileManagerApp).themeRepository

        setContent {
            val themeMode by themeRepository.themeMode.collectAsStateWithLifecycle(
                initialValue = ThemeMode.DEFAULT,
            )

            LaunchedEffect(themeMode) {
                applySystemBarStyle(themeMode)
            }

            FileManagerTheme(themeMode = themeMode) {
                BlankScreen()
            }
        }
    }

    private fun applySystemBarStyle(themeMode: ThemeMode) {
        val barStyle = if (themeMode.isDark) {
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

@Composable
fun BlankScreen(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {}
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun BlankScreenLightPreview() {
    FileManagerTheme(themeMode = ThemeMode.LIGHT) {
        BlankScreen()
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun BlankScreenDarkPreview() {
    FileManagerTheme(themeMode = ThemeMode.DARK) {
        BlankScreen()
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun BlankScreenAmoledPreview() {
    FileManagerTheme(themeMode = ThemeMode.AMOLED) {
        BlankScreen()
    }
}
