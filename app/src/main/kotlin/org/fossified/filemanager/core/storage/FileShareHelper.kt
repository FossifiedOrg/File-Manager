package org.fossified.filemanager.core.storage

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.security.PathValidator

/**
 * Builds safely scoped `FileProvider` share intents (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)
 * with zero raw `file://` URI exposure.
 */
object FileShareHelper {
    const val MAX_SHARE_ITEMS = 500

    sealed interface ShareResult {
        data object Launched : ShareResult
        data class Blocked(val message: String, val suggestCompress: Boolean = false) : ShareResult
    }

    fun resolveMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        if (ext.isEmpty()) return "*/*"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
    }

    fun resolveCommonMimeType(fileNames: List<String>): String {
        if (fileNames.isEmpty()) return "*/*"
        val mimes = fileNames.map(::resolveMimeType).distinct()
        if (mimes.size == 1) return mimes.first()
        val prefixes = mimes.map { it.substringBefore('/') }.distinct()
        return if (prefixes.size == 1 && prefixes.first() != "*") {
            "${prefixes.first()}/*"
        } else {
            "*/*"
        }
    }

    fun shareEntries(
        context: Context,
        items: List<FileEntry>,
        volumeRootPath: String,
    ): ShareResult {
        if (items.isEmpty()) {
            return ShareResult.Blocked("Select at least one file to share.")
        }
        if (items.any { it.isDirectory }) {
            return ShareResult.Blocked(
                message = "Folders cannot be shared directly. Compress them to ZIP first.",
                suggestCompress = true,
            )
        }
        if (items.size > MAX_SHARE_ITEMS) {
            return ShareResult.Blocked("You can share up to $MAX_SHARE_ITEMS files at once.")
        }

        val authority = "${context.packageName}.fileprovider"
        val uris = ArrayList<Uri>(items.size)
        for (entry in items) {
            val safeFile = PathValidator.resolveWithinRoot(entry.path, volumeRootPath) ?: continue
            if (!safeFile.exists() || !safeFile.isFile) continue
            val uri = try {
                FileProvider.getUriForFile(context, authority, safeFile)
            } catch (_: IllegalArgumentException) {
                null
            } ?: continue
            uris.add(uri)
        }

        if (uris.isEmpty()) {
            return ShareResult.Blocked("Selected files cannot be shared.")
        }

        val intent = if (uris.size == 1) {
            val mime = resolveMimeType(items.first().name)
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uris.first())
                clipData = ClipData.newRawUri(items.first().name, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            val mime = resolveCommonMimeType(items.map { it.name })
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                val clip = ClipData.newRawUri(items.first().name, uris.first())
                for (i in 1 until uris.size) {
                    clip.addItem(ClipData.Item(uris[i]))
                }
                clipData = clip
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        return try {
            val chooser = Intent.createChooser(intent, "Share").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            ShareResult.Launched
        } catch (_: ActivityNotFoundException) {
            ShareResult.Blocked("No app available to share these files.")
        }
    }
}
