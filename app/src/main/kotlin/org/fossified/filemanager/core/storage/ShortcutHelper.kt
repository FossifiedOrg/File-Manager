package org.fossified.filemanager.core.storage

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat
import androidx.core.graphics.toColorInt
import java.security.MessageDigest
import org.fossified.filemanager.core.model.FileCategory
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.security.PathValidator

/**
 * Target payload extracted and verified from a pinned home screen shortcut intent.
 */
data class ShortcutTarget(
    val volumeId: String,
    val volumeLabel: String,
    val rootPath: String,
    val initialDirectoryPath: String,
)

/**
 * Creates pinned home screen shortcuts via [ShortcutManagerCompat] and validates incoming
 * shortcut intents against mounted storage volumes before navigation.
 */
object ShortcutHelper {
    const val ACTION_OPEN_SHORTCUT = "org.fossified.filemanager.action.OPEN_SHORTCUT"
    const val EXTRA_VOLUME_ID = "extra_volume_id"
    const val EXTRA_VOLUME_LABEL = "extra_volume_label"
    const val EXTRA_ROOT_PATH = "extra_root_path"
    const val EXTRA_TARGET_PATH = "extra_target_path"

    sealed interface PinResult {
        data object Requested : PinResult
        data class Unsupported(val message: String) : PinResult
    }

    fun requestPinShortcut(
        context: Context,
        entry: FileEntry,
        volumeId: String,
        volumeLabel: String,
        rootPath: String,
        targetActivityClass: Class<*>,
    ): PinResult {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            return PinResult.Unsupported("Home screen shortcuts are not supported by your launcher.")
        }

        val safeTargetDir = if (entry.isDirectory) {
            entry.path
        } else {
            entry.path.substringBeforeLast('/', rootPath)
        }
        val shortcutId = buildShortcutId(entry.path)
        val launchIntent = Intent(context, targetActivityClass).apply {
            action = ACTION_OPEN_SHORTCUT
            putExtra(EXTRA_VOLUME_ID, volumeId)
            putExtra(EXTRA_VOLUME_LABEL, volumeLabel)
            putExtra(EXTRA_ROOT_PATH, rootPath)
            putExtra(EXTRA_TARGET_PATH, safeTargetDir)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val iconBitmap = renderShortcutBitmap(entry.isDirectory, entry.category)
        val shortcutInfo = ShortcutInfoCompat.Builder(context, shortcutId)
            .setShortLabel(entry.name.take(24))
            .setLongLabel(entry.name)
            .setIcon(IconCompat.createWithBitmap(iconBitmap))
            .setIntent(launchIntent)
            .build()

        val accepted = ShortcutManagerCompat.requestPinShortcut(context, shortcutInfo, null)
        return if (accepted) {
            PinResult.Requested
        } else {
            PinResult.Unsupported("Launcher declined the shortcut request.")
        }
    }

    /**
     * Parses and validates an incoming shortcut intent against currently mounted volume roots.
     * Returns `null` for malformed, forged, or unmounted targets.
     */
    fun parseValidatedTarget(
        intent: Intent?,
        mountedRoots: Set<String>,
    ): ShortcutTarget? {
        if (intent == null || intent.action != ACTION_OPEN_SHORTCUT) return null
        val volumeId = intent.getStringExtra(EXTRA_VOLUME_ID).orEmpty()
        val label = intent.getStringExtra(EXTRA_VOLUME_LABEL).orEmpty()
        val rawRoot = intent.getStringExtra(EXTRA_ROOT_PATH).orEmpty().trimEnd('/')
        val rawTarget = intent.getStringExtra(EXTRA_TARGET_PATH).orEmpty().trimEnd('/')
        if (volumeId.isBlank() || label.isBlank() || rawRoot.isBlank()) return null

        val normalizedMounted = mountedRoots.map { it.trimEnd('/') }.toSet()
        if (rawRoot !in normalizedMounted) return null

        val resolvedTarget = PathValidator.resolveWithinRoot(
            targetPath = rawTarget.ifBlank { rawRoot },
            allowedRootPath = rawRoot,
        ) ?: return null

        return ShortcutTarget(
            volumeId = volumeId,
            volumeLabel = label,
            rootPath = rawRoot,
            initialDirectoryPath = resolvedTarget.path,
        )
    }

    private fun buildShortcutId(path: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(path.toByteArray(Charsets.UTF_8))
        return "fm_" + digest.take(12).joinToString("") { "%02x".format(it) }
    }

    private fun renderShortcutBitmap(isDirectory: Boolean, category: FileCategory): Bitmap {
        val size = 192
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        if (isDirectory) {
            paint.color = "#F3C842".toColorInt()
            val tabPath = Path().apply {
                moveTo(size * 0.12f, size * 0.28f)
                quadTo(size * 0.12f, size * 0.20f, size * 0.22f, size * 0.20f)
                lineTo(size * 0.42f, size * 0.20f)
                lineTo(size * 0.50f, size * 0.30f)
                lineTo(size * 0.78f, size * 0.30f)
                quadTo(size * 0.88f, size * 0.30f, size * 0.88f, size * 0.40f)
                lineTo(size * 0.88f, size * 0.76f)
                quadTo(size * 0.88f, size * 0.84f, size * 0.78f, size * 0.84f)
                lineTo(size * 0.22f, size * 0.84f)
                quadTo(size * 0.12f, size * 0.84f, size * 0.12f, size * 0.76f)
                close()
            }
            canvas.drawPath(tabPath, paint)
            paint.color = "#FFDA5E".toColorInt()
            canvas.drawRoundRect(
                RectF(size * 0.12f, size * 0.34f, size * 0.88f, size * 0.84f),
                size * 0.09f,
                size * 0.09f,
                paint,
            )
        } else {
            val bgColor = when (category) {
                FileCategory.IMAGE -> "#3398FF"
                FileCategory.VIDEO -> "#FF4A6B"
                FileCategory.AUDIO -> "#3C3F46"
                FileCategory.APK -> "#00C853"
                FileCategory.DOCUMENT, FileCategory.ARCHIVE -> "#FFC800"
                else -> "#6B7280"
            }
            paint.color = bgColor.toColorInt()
            canvas.drawRoundRect(
                RectF(size * 0.16f, size * 0.16f, size * 0.84f, size * 0.84f),
                size * 0.18f,
                size * 0.18f,
                paint,
            )
            paint.color = Color.WHITE
            paint.strokeWidth = size * 0.06f
            paint.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(size * 0.32f, size * 0.38f, size * 0.60f, size * 0.38f, paint)
            canvas.drawLine(size * 0.32f, size * 0.52f, size * 0.68f, size * 0.52f, paint)
            canvas.drawLine(size * 0.32f, size * 0.66f, size * 0.68f, size * 0.66f, paint)
        }
        return bitmap
    }
}
