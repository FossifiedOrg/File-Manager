package org.fossified.filemanager.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.fossified.filemanager.core.designsystem.theme.FileManagerTheme
import org.fossified.filemanager.core.model.ThemeMode
import org.fossified.filemanager.feature.dashboard.components.CategoryGridCard
import org.fossified.filemanager.feature.dashboard.components.DashboardBottomBar
import org.fossified.filemanager.feature.dashboard.components.DashboardTopBar
import org.fossified.filemanager.feature.dashboard.components.QuickAccessCard
import org.fossified.filemanager.feature.dashboard.components.StorageServicesCard

@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    volumes: List<StorageVolumeItem> = DashboardSampleData.storageVolumes,
    onVolumeClick: (StorageVolumeItem) -> Unit = {},
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            DashboardBottomBar(selectedTab = DashboardTab.FILES)
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState()),
        ) {
            DashboardTopBar()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CategoryGridCard(categories = DashboardSampleData.categories)
                QuickAccessCard(items = DashboardSampleData.quickAccess)
                StorageServicesCard(
                    volumes = volumes,
                    services = DashboardSampleData.storageServices,
                    onVolumeClick = onVolumeClick,
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DashboardLightPreview() {
    FileManagerTheme(themeMode = ThemeMode.LIGHT) {
        DashboardScreen()
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DashboardDarkPreview() {
    FileManagerTheme(themeMode = ThemeMode.DARK) {
        DashboardScreen()
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DashboardAmoledPreview() {
    FileManagerTheme(themeMode = ThemeMode.AMOLED) {
        DashboardScreen()
    }
}
