package org.fossified.filemanager.feature.dashboard

import androidx.compose.runtime.Immutable

enum class DashboardCategoryIcon {
    IMAGES,
    VIDEOS,
    AUDIO,
    DOCUMENTS,
    APKS,
    ARCHIVES,
    TAGS,
    PRIVATE_SPACE,
}

enum class QuickAccessIcon {
    WHATSAPP,
    TELEGRAM,
    SCREENSHOTS,
    APPS,
}

enum class StorageServiceIcon {
    PHONE_STORAGE,
    SD_CARD,
    RECENTLY_DELETED,
}

enum class DashboardTab {
    RECENTS,
    FILES,
}

@Immutable
data class DashboardCategoryItem(
    val id: String,
    val label: String,
    val count: String?,
    val icon: DashboardCategoryIcon,
)

@Immutable
data class QuickAccessItem(
    val id: String,
    val label: String,
    val count: String,
    val icon: QuickAccessIcon,
)

@Immutable
data class StorageVolumeItem(
    val id: String,
    val title: String,
    val availabilityText: String,
    val usedPercent: Int,
    val icon: StorageServiceIcon,
    val rootPath: String = "",
)

@Immutable
data class StorageServiceItem(
    val id: String,
    val title: String,
    val trailingText: String?,
    val icon: StorageServiceIcon,
)

/**
 * Static placeholder data matching the dashboard visual reference.
 * No live storage queries or interactive behavior are wired yet.
 */
object DashboardSampleData {
    val categories: List<DashboardCategoryItem> = listOf(
        DashboardCategoryItem("images", "Images", "1,032", DashboardCategoryIcon.IMAGES),
        DashboardCategoryItem("videos", "Videos", "16", DashboardCategoryIcon.VIDEOS),
        DashboardCategoryItem("audio", "Audio", "615", DashboardCategoryIcon.AUDIO),
        DashboardCategoryItem("documents", "Documents", "706", DashboardCategoryIcon.DOCUMENTS),
        DashboardCategoryItem("apks", "APKs", "3", DashboardCategoryIcon.APKS),
        DashboardCategoryItem("archives", "Archives", "4", DashboardCategoryIcon.ARCHIVES),
        DashboardCategoryItem("tags", "Tags", "0", DashboardCategoryIcon.TAGS),
        DashboardCategoryItem("private_space", "Private space", null, DashboardCategoryIcon.PRIVATE_SPACE),
    )

    val quickAccess: List<QuickAccessItem> = listOf(
        QuickAccessItem("whatsapp", "WhatsApp", "2,236", QuickAccessIcon.WHATSAPP),
        QuickAccessItem("telegram", "Telegram", "0", QuickAccessIcon.TELEGRAM),
        QuickAccessItem("screenshots", "Screenshots", "82", QuickAccessIcon.SCREENSHOTS),
        QuickAccessItem("apps", "Apps", "4", QuickAccessIcon.APPS),
    )

    val storageVolumes: List<StorageVolumeItem> = listOf(
        StorageVolumeItem(
            id = "phone_storage",
            title = "Phone storage",
            availabilityText = "Available: 20.01 GB / 50 GB",
            usedPercent = 40,
            icon = StorageServiceIcon.PHONE_STORAGE,
        ),
        StorageVolumeItem(
            id = "sd_card",
            title = "SD Card",
            availabilityText = "Available: 32.15 GB / 64 GB",
            usedPercent = 50,
            icon = StorageServiceIcon.SD_CARD,
        ),
    )

    val storageServices: List<StorageServiceItem> = listOf(
        StorageServiceItem(
            id = "recently_deleted",
            title = "Recently deleted",
            trailingText = "0",
            icon = StorageServiceIcon.RECENTLY_DELETED,
        ),
    )
}
