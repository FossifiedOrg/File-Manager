package org.fossified.filemanager.feature.browser

import android.net.Uri
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import org.fossified.filemanager.core.data.BrowserPreferencesRepository
import org.fossified.filemanager.core.data.StorageRepository

private const val ARG_VOLUME_ID = "volumeId"
private const val ARG_LABEL = "label"
private const val ARG_ROOT_PATH = "rootPath"
private const val BROWSER_ROUTE = "browser/{$ARG_VOLUME_ID}/{$ARG_LABEL}/{$ARG_ROOT_PATH}"

fun NavController.navigateToBrowser(
    volumeId: String,
    label: String,
    rootPath: String,
) {
    val encodedId = Uri.encode(volumeId)
    val encodedLabel = Uri.encode(label)
    val encodedPath = Uri.encode(rootPath)
    navigate("browser/$encodedId/$encodedLabel/$encodedPath") {
        launchSingleTop = true
    }
}

fun NavGraphBuilder.browserScreen(
    storageRepository: StorageRepository,
    browserPreferencesRepository: BrowserPreferencesRepository,
    onExitToDashboard: () -> Unit,
) {
    composable(
        route = BROWSER_ROUTE,
        arguments = listOf(
            navArgument(ARG_VOLUME_ID) { type = NavType.StringType },
            navArgument(ARG_LABEL) { type = NavType.StringType },
            navArgument(ARG_ROOT_PATH) { type = NavType.StringType },
        ),
    ) { backStackEntry ->
        val volumeId = backStackEntry.arguments?.getString(ARG_VOLUME_ID)?.let(Uri::decode).orEmpty()
        val label = backStackEntry.arguments?.getString(ARG_LABEL)?.let(Uri::decode).orEmpty()
        val rootPath = backStackEntry.arguments?.getString(ARG_ROOT_PATH)?.let(Uri::decode).orEmpty()
        BrowserRoute(
            volumeId = volumeId,
            volumeLabel = label,
            rootPath = rootPath,
            storageRepository = storageRepository,
            browserPreferencesRepository = browserPreferencesRepository,
            onExitToDashboard = onExitToDashboard,
        )
    }
}
