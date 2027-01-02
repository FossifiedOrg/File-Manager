package org.fossified.filemanager.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.fossified.filemanager.core.data.BrowserPreferencesRepository
import org.fossified.filemanager.core.data.ClipboardStore
import org.fossified.filemanager.core.data.StorageRepository
import org.fossified.filemanager.core.data.TagRepository
import org.fossified.filemanager.core.storage.FileOperationEngine
import org.fossified.filemanager.core.storage.ShortcutTarget
import org.fossified.filemanager.feature.browser.browserScreen
import org.fossified.filemanager.feature.browser.navigateToBrowser
import org.fossified.filemanager.feature.dashboard.DashboardRoute

private const val DASHBOARD_ROUTE = "dashboard"

@Composable
fun FileManagerNavHost(
    storageRepository: StorageRepository,
    browserPreferencesRepository: BrowserPreferencesRepository,
    clipboardStore: ClipboardStore,
    fileOperationEngine: FileOperationEngine,
    tagRepository: TagRepository,
    pendingShortcutTarget: ShortcutTarget? = null,
    onShortcutConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()

    LaunchedEffect(pendingShortcutTarget) {
        val target = pendingShortcutTarget ?: return@LaunchedEffect
        navController.navigateToBrowser(
            volumeId = target.volumeId,
            label = target.volumeLabel,
            rootPath = target.rootPath,
            initialDirectoryPath = target.initialDirectoryPath,
        )
        onShortcutConsumed()
    }

    NavHost(
        navController = navController,
        startDestination = DASHBOARD_ROUTE,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) {
        composable(DASHBOARD_ROUTE) {
            DashboardRoute(
                storageRepository = storageRepository,
                onOpenVolume = { volumeId, label, rootPath ->
                    navController.navigateToBrowser(
                        volumeId = volumeId,
                        label = label,
                        rootPath = rootPath,
                    )
                },
            )
        }

        browserScreen(
            storageRepository = storageRepository,
            browserPreferencesRepository = browserPreferencesRepository,
            clipboardStore = clipboardStore,
            fileOperationEngine = fileOperationEngine,
            tagRepository = tagRepository,
            onExitToDashboard = { navController.popBackStack() },
        )
    }
}
