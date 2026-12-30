package org.fossified.filemanager.feature.dashboard

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.fossified.filemanager.core.common.ByteSizeFormatter
import org.fossified.filemanager.core.data.StorageRepository
import org.fossified.filemanager.core.model.StorageAccessState
import org.fossified.filemanager.core.model.StorageVolumeInfo
import org.fossified.filemanager.core.model.StorageVolumeKind
import org.fossified.filemanager.core.storage.StoragePermissionManager
import org.fossified.filemanager.core.ui.StoragePermissionDialog

/**
 * Stateful Dashboard entry point wiring real storage volumes and version-aware permission gating.
 */
@Composable
fun DashboardRoute(
    storageRepository: StorageRepository,
    onOpenVolume: (volumeId: String, label: String, rootPath: String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var mountedVolumes by remember { mutableStateOf<List<StorageVolumeInfo>>(emptyList()) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var hasRequestedLegacy by rememberSaveable { mutableStateOf(false) }

    var pendingId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRootPath by rememberSaveable { mutableStateOf<String?>(null) }
    var dialogAccessStateName by rememberSaveable { mutableStateOf<String?>(null) }

    fun clearPending() {
        pendingId = null
        pendingTitle = null
        pendingRootPath = null
        dialogAccessStateName = null
    }

    // Async discovery after first frame keeps cold launch fast.
    LaunchedEffect(refreshTrigger) {
        mountedVolumes = storageRepository.getMountedVolumes()
    }

    LaunchedEffect(storageRepository) {
        storageRepository.observeVolumeChanges().collect {
            refreshTrigger++
        }
    }

    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val allGranted = result.values.all { it }
        val id = pendingId
        val title = pendingTitle
        val root = pendingRootPath
        if (allGranted && id != null && title != null && root != null) {
            clearPending()
            refreshTrigger++
            onOpenVolume(id, title, root)
        } else if (id != null && title != null && root != null) {
            val activity = context as? Activity
            val permanentlyDenied = activity != null &&
                hasRequestedLegacy &&
                StoragePermissionManager.legacyPermissions.any { perm ->
                    !ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)
                }
            dialogAccessStateName = if (permanentlyDenied) {
                StorageAccessState.PERMANENTLY_DENIED.name
            } else {
                StorageAccessState.NEEDS_LEGACY_PERMISSION.name
            }
        }
    }

    // Re-check permission & mounted volumes when returning from System Settings.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTrigger++
                val id = pendingId
                val title = pendingTitle
                val root = pendingRootPath
                if (id != null && title != null && root != null &&
                    StoragePermissionManager.hasStorageAccess(context)
                ) {
                    clearPending()
                    onOpenVolume(id, title, root)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val displayVolumes = remember(mountedVolumes) {
        if (mountedVolumes.isEmpty()) {
            DashboardSampleData.storageVolumes
        } else {
            mountedVolumes.map { it.toVolumeItem() }
        }
    }

    DashboardScreen(
        volumes = displayVolumes,
        onVolumeClick = { clicked ->
            val resolvedRoot = clicked.rootPath.ifBlank {
                mountedVolumes.firstOrNull { it.id == clicked.id }?.rootPath.orEmpty()
            }
            if (resolvedRoot.isBlank()) {
                return@DashboardScreen
            }
            val accessState = StoragePermissionManager.currentAccessState(context)
            if (accessState == StorageAccessState.GRANTED) {
                onOpenVolume(clicked.id, clicked.title, resolvedRoot)
            } else {
                pendingId = clicked.id
                pendingTitle = clicked.title
                pendingRootPath = resolvedRoot
                dialogAccessStateName = accessState.name
            }
        },
    )

    val activeState = dialogAccessStateName?.let { name ->
        StorageAccessState.entries.firstOrNull { it.name == name }
    }
    val activeTitle = pendingTitle
    val activeId = pendingId
    val activeRoot = pendingRootPath
    if (activeState != null && activeTitle != null && activeId != null && activeRoot != null) {
        StoragePermissionDialog(
            accessState = activeState,
            volumeLabel = activeTitle,
            onConfirm = {
                when (activeState) {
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
                        clearPending()
                        onOpenVolume(activeId, activeTitle, activeRoot)
                    }
                }
            },
            onDismiss = ::clearPending,
        )
    }
}

private fun StorageVolumeInfo.toVolumeItem(): StorageVolumeItem {
    val availability = if (totalBytes > 0L) {
        "Available: ${ByteSizeFormatter.formatCapacity(availableBytes)} / ${ByteSizeFormatter.formatCapacity(totalBytes)}"
    } else {
        "Mounted"
    }
    return StorageVolumeItem(
        id = id,
        title = label,
        availabilityText = availability,
        usedPercent = usedPercent,
        icon = when (kind) {
            StorageVolumeKind.INTERNAL -> StorageServiceIcon.PHONE_STORAGE
            StorageVolumeKind.SD_CARD,
            StorageVolumeKind.USB,
            -> StorageServiceIcon.SD_CARD
        },
        rootPath = rootPath,
    )
}
