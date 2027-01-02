package org.fossified.filemanager.feature.browser

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.fossified.filemanager.core.data.BrowserPreferencesRepository
import org.fossified.filemanager.core.data.StorageRepository
import org.fossified.filemanager.core.model.StorageAccessState
import org.fossified.filemanager.core.storage.StoragePermissionManager
import org.fossified.filemanager.core.ui.StoragePermissionDialog

@Composable
fun BrowserRoute(
    volumeId: String,
    volumeLabel: String,
    rootPath: String,
    storageRepository: StorageRepository,
    browserPreferencesRepository: BrowserPreferencesRepository,
    onExitToDashboard: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasRequestedLegacy by rememberSaveable { mutableStateOf(false) }

    val viewModel: BrowserViewModel = viewModel(
        key = "browser|$volumeId|$rootPath",
        factory = BrowserViewModel.factory(
            volumeId = volumeId,
            volumeLabel = volumeLabel,
            rootPath = rootPath,
            storageRepository = storageRepository,
            browserPreferencesRepository = browserPreferencesRepository,
        ),
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (result.values.all { it }) {
            viewModel.onPermissionChecked(StorageAccessState.GRANTED)
        } else {
            val activity = context as? Activity
            val permanentlyDenied = activity != null &&
                hasRequestedLegacy &&
                StoragePermissionManager.legacyPermissions.any { perm ->
                    !ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)
                }
            val next = if (permanentlyDenied) {
                StorageAccessState.PERMANENTLY_DENIED
            } else {
                StorageAccessState.NEEDS_LEGACY_PERMISSION
            }
            viewModel.onPermissionChecked(next)
            viewModel.showPermissionDialog(next)
        }
    }

    // Re-verify permission on resume (e.g., if granted or revoked in System Settings).
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onPermissionChecked(StoragePermissionManager.currentAccessState(context))
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val handleBack = {
        if (!viewModel.navigateUp()) {
            onExitToDashboard()
        }
    }

    BackHandler(onBack = handleBack)

    BrowserScreen(
        uiState = uiState,
        onBackClick = handleBack,
        onBreadcrumbClick = viewModel::navigateToBreadcrumb,
        onEntryClick = viewModel::openFolder,
        onRetry = viewModel::refresh,
        onGrantPermission = {
            viewModel.showPermissionDialog(StoragePermissionManager.currentAccessState(context))
        },
        onToggleViewMode = viewModel::toggleViewMode,
        onSelectDisplayMode = viewModel::selectDisplayMode,
        onSelectSortOption = viewModel::selectSortOption,
        onSelectAppSortOption = viewModel::selectAppSortOption,
    )

    val dialogState = uiState.permissionDialogState
    if (dialogState != null) {
        StoragePermissionDialog(
            accessState = dialogState,
            volumeLabel = volumeLabel,
            onConfirm = {
                when (dialogState) {
                    StorageAccessState.NEEDS_ALL_FILES_ACCESS,
                    StorageAccessState.PERMANENTLY_DENIED,
                    -> {
                        StoragePermissionManager.launchPermissionSettings(context)
                    }
                    StorageAccessState.NEEDS_LEGACY_PERMISSION -> {
                        hasRequestedLegacy = true
                        legacyPermissionLauncher.launch(StoragePermissionManager.legacyPermissions)
                    }
                    StorageAccessState.GRANTED -> {
                        viewModel.onPermissionChecked(StorageAccessState.GRANTED)
                    }
                }
            },
            onDismiss = viewModel::dismissPermissionDialog,
        )
    }
}
