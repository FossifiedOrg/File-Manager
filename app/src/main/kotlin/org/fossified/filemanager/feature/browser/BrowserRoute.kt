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
import org.fossified.filemanager.FileManagerApp
import org.fossified.filemanager.MainActivity
import org.fossified.filemanager.core.data.BrowserPreferencesRepository
import org.fossified.filemanager.core.data.ClipboardStore
import org.fossified.filemanager.core.data.StorageRepository
import org.fossified.filemanager.core.data.TagRepository
import org.fossified.filemanager.core.model.StorageAccessState
import org.fossified.filemanager.core.storage.FileOperationEngine
import org.fossified.filemanager.core.storage.FileShareHelper
import org.fossified.filemanager.core.storage.ShortcutHelper
import org.fossified.filemanager.core.storage.StoragePermissionManager
import org.fossified.filemanager.core.ui.StoragePermissionDialog

@Composable
fun BrowserRoute(
    volumeId: String,
    volumeLabel: String,
    rootPath: String,
    storageRepository: StorageRepository,
    browserPreferencesRepository: BrowserPreferencesRepository,
    clipboardStore: ClipboardStore,
    fileOperationEngine: FileOperationEngine,
    tagRepository: TagRepository,
    onExitToDashboard: () -> Unit,
    initialDirectoryPath: String? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val thumbnailLoader = (context.applicationContext as? FileManagerApp)?.thumbnailLoader
    var hasRequestedLegacy by rememberSaveable { mutableStateOf(false) }

    val viewModel: BrowserViewModel = viewModel(
        key = "browser|$volumeId|$rootPath|${initialDirectoryPath.orEmpty()}",
        factory = BrowserViewModel.factory(
            volumeId = volumeId,
            volumeLabel = volumeLabel,
            rootPath = rootPath,
            storageRepository = storageRepository,
            browserPreferencesRepository = browserPreferencesRepository,
            clipboardStore = clipboardStore,
            fileOperationEngine = fileOperationEngine,
            tagRepository = tagRepository,
            initialDirectoryPath = initialDirectoryPath,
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
        onEnterSelectionMode = { viewModel.enterSelectionMode() },
        onExitSelectionMode = viewModel::exitSelectionMode,
        onEntryLongClick = viewModel::enterSelectionMode,
        onToggleSelectAll = viewModel::toggleSelectAll,
        onShareClick = {
            val result = FileShareHelper.shareEntries(
                context = context,
                items = uiState.selectedEntries,
                volumeRootPath = uiState.rootPath,
            )
            if (result is FileShareHelper.ShareResult.Blocked) {
                viewModel.showWarning(result.message, showFolderIcon = result.suggestCompress)
            }
        },
        onCopyClick = viewModel::queueCopySelection,
        onMoveClick = viewModel::queueMoveSelection,
        onDeleteClick = viewModel::requestDeleteDialog,
        onCompressClick = viewModel::requestCompressDialog,
        onRenameClick = viewModel::requestRenameDialog,
        onTagsClick = viewModel::requestTagsDialog,
        onShortcutClick = {
            val single = uiState.selectedEntries.singleOrNull() ?: return@BrowserScreen
            val result = ShortcutHelper.requestPinShortcut(
                context = context,
                entry = single,
                volumeId = volumeId,
                volumeLabel = volumeLabel,
                rootPath = uiState.rootPath,
                targetActivityClass = MainActivity::class.java,
            )
            when (result) {
                ShortcutHelper.PinResult.Requested -> {
                    viewModel.exitSelectionMode()
                    viewModel.showWarning("Shortcut request sent to launcher", showFolderIcon = false)
                }
                is ShortcutHelper.PinResult.Unsupported -> {
                    viewModel.showWarning(result.message, showFolderIcon = false)
                }
            }
        },
        onDetailsClick = viewModel::requestDetailsDialog,
        onPasteHereClick = viewModel::pasteClipboardHere,
        onCancelClipboardClick = viewModel::cancelClipboard,
        onConfirmDelete = viewModel::confirmDelete,
        onConfirmRename = viewModel::confirmRename,
        onConfirmCompress = viewModel::confirmCompress,
        onToggleTag = viewModel::toggleTagForSelection,
        onCreateTag = viewModel::createCustomTag,
        onDeleteCustomTag = viewModel::deleteCustomTag,
        onResolveConflict = viewModel::resolveConflict,
        onCancelOperation = viewModel::cancelActiveOperation,
        onDismissDialog = viewModel::dismissDialog,
        thumbnailLoader = thumbnailLoader,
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
