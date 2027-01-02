package org.fossified.filemanager.core.storage

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import java.io.File
import java.io.IOException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.fossified.filemanager.core.common.AppDispatchers

/**
 * Supported offline thumbnail types rendered in browser list and grid views.
 */
enum class ThumbnailKind {
    IMAGE,
    PDF,
    APK,
}

/**
 * Offline, memory-bounded thumbnail loader for images (with EXIF rotation),
 * PDF first-page previews (`PdfRenderer`), and uninstalled APK app icons (`PackageManager`).
 *
 * Zero network access, zero third-party dependencies, zero filename logging.
 */
class FileThumbnailLoader(
    private val appContext: Context,
    private val dispatchers: AppDispatchers = AppDispatchers(),
) {
    private val maxCacheBytes: Int = computeCacheSizeBytes()
    private val memoryCache = object : LruCache<String, Bitmap>(maxCacheBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val decodeSemaphore = Semaphore(MAX_CONCURRENT_DECODES)
    private val pdfMutex = Mutex()

    fun getCached(
        path: String,
        lastModifiedMillis: Long,
        targetSizePx: Int,
    ): Bitmap? {
        return memoryCache.get(buildCacheKey(path, lastModifiedMillis, targetSizePx))
    }

    suspend fun loadThumbnail(
        path: String,
        name: String,
        isDirectory: Boolean,
        lastModifiedMillis: Long,
        targetSizePx: Int,
    ): Bitmap? {
        val kind = kindForFile(name, isDirectory) ?: return null
        val safePx = targetSizePx.coerceIn(64, MAX_THUMB_PX)
        val cacheKey = buildCacheKey(path, lastModifiedMillis, safePx)
        memoryCache.get(cacheKey)?.let { return it }

        return withContext(dispatchers.io) {
            decodeSemaphore.withPermit {
                memoryCache.get(cacheKey)?.let { return@withPermit it }
                val file = File(path)
                if (!file.exists() || !file.isFile || !file.canRead()) return@withPermit null

                val bitmap = when (kind) {
                    ThumbnailKind.IMAGE -> decodeImageThumbnail(file, safePx)
                    ThumbnailKind.PDF -> renderPdfThumbnail(file, safePx)
                    ThumbnailKind.APK -> extractApkIcon(file, safePx)
                }

                if (bitmap != null) {
                    memoryCache.put(cacheKey, bitmap)
                }
                bitmap
            }
        }
    }

    fun clear() {
        memoryCache.evictAll()
    }

    /**
     * Releases half or all cached thumbnail bitmaps when Android signals memory pressure,
     * keeping background memory footprint minimal on low-RAM devices.
     */
    fun trimToFraction(fraction: Float) {
        val targetBytes = (maxCacheBytes * fraction.coerceIn(0f, 1f)).toInt()
        if (targetBytes <= 0) {
            memoryCache.evictAll()
        } else {
            memoryCache.trimToSize(targetBytes)
        }
    }

    private fun decodeImageThumbnail(file: File, targetPx: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val raw = BitmapFactory.decodeFile(file.path, options) ?: return null
            val rotated = applyExifRotation(file, raw)
            if (rotated !== raw) raw.recycle()
            scaleCenterCrop(rotated, targetPx)
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    private fun applyExifRotation(file: File, bitmap: Bitmap): Bitmap {
        val ext = file.name.substringAfterLast('.', "").lowercase()
        if (ext !in exifExtensions) return bitmap
        val orientation = try {
            ExifInterface(file.path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } catch (_: IOException) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        return try {
            val matrix = Matrix().apply { postRotate(degrees) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: OutOfMemoryError) {
            bitmap
        }
    }

    private fun scaleCenterCrop(source: Bitmap, targetPx: Int): Bitmap {
        val width = source.width
        val height = source.height
        val minSide = minOf(width, height)
        if (minSide <= 0) return source
        val outSide = minOf(minSide, targetPx * 2)
        val x = (width - minSide) / 2
        val y = (height - minSide) / 2
        if (x == 0 && y == 0 && width == outSide && height == outSide) return source
        return try {
            // Single-pass crop + downscale avoids allocating an intermediate full-size bitmap.
            val result = if (minSide > outSide) {
                val factor = outSide.toFloat() / minSide.toFloat()
                val matrix = Matrix().apply { postScale(factor, factor) }
                Bitmap.createBitmap(source, x, y, minSide, minSide, matrix, true)
            } else {
                Bitmap.createBitmap(source, x, y, minSide, minSide)
            }
            if (result !== source) source.recycle()
            result
        } catch (_: OutOfMemoryError) {
            source
        }
    }

    private suspend fun renderPdfThumbnail(file: File, targetPx: Int): Bitmap? {
        return pdfMutex.withLock {
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            var page: PdfRenderer.Page? = null
            try {
                pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = PdfRenderer(pfd)
                if (renderer.pageCount <= 0) return@withLock null
                page = renderer.openPage(0)
                if (page.width <= 0 || page.height <= 0) return@withLock null

                val scale = (targetPx.toFloat() / maxOf(page.width, page.height).toFloat())
                    .coerceAtMost(2f)
                val outW = (page.width * scale).toInt().coerceAtLeast(1)
                val outH = (page.height * scale).toInt().coerceAtLeast(1)

                val bitmap = createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                Canvas(bitmap).drawColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null
            } catch (_: IllegalStateException) {
                null
            } catch (_: OutOfMemoryError) {
                null
            } finally {
                try {
                    page?.close()
                } catch (_: Exception) {
                }
                try {
                    renderer?.close()
                } catch (_: Exception) {
                }
                try {
                    pfd?.close()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun extractApkIcon(file: File, targetPx: Int): Bitmap? {
        return try {
            val pm = appContext.packageManager
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(file.path, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(file.path, 0)
            } ?: return null

            val appInfo = packageInfo.applicationInfo ?: return null
            // Required so PackageManager resolves icon resources from the uninstalled APK file.
            appInfo.sourceDir = file.path
            appInfo.publicSourceDir = file.path

            val drawable = appInfo.loadIcon(pm) ?: return null
            drawableToBitmap(drawable, targetPx)
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    private fun drawableToBitmap(drawable: Drawable, targetPx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            return if (bmp.width > targetPx || bmp.height > targetPx) {
                bmp.scale(targetPx, targetPx)
            } else {
                bmp
            }
        }
        val bitmap = createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    companion object {
        private const val MAX_CONCURRENT_DECODES = 4
        private const val MAX_THUMB_PX = 384
        private const val MAX_CACHE_BYTES = 24 * 1024 * 1024
        private const val MIN_CACHE_BYTES = 4 * 1024 * 1024

        private val imageExtensions = setOf(
            "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "avif",
        )
        private val exifExtensions = setOf("jpg", "jpeg", "heic", "heif", "webp")

        fun kindForFile(name: String, isDirectory: Boolean): ThumbnailKind? {
            if (isDirectory) return null
            val ext = name.substringAfterLast('.', missingDelimiterValue = "").lowercase()
            return when {
                ext in imageExtensions -> ThumbnailKind.IMAGE
                ext == "pdf" -> ThumbnailKind.PDF
                ext == "apk" -> ThumbnailKind.APK
                else -> null
            }
        }

        fun calculateInSampleSize(srcWidth: Int, srcHeight: Int, reqSizePx: Int): Int {
            var inSampleSize = 1
            if (srcHeight > reqSizePx || srcWidth > reqSizePx) {
                val halfHeight = srcHeight / 2
                val halfWidth = srcWidth / 2
                while ((halfHeight / inSampleSize) >= reqSizePx && (halfWidth / inSampleSize) >= reqSizePx) {
                    inSampleSize *= 2
                }
            }
            return inSampleSize.coerceAtLeast(1)
        }

        fun buildCacheKey(path: String, lastModifiedMillis: Long, sizePx: Int): String {
            return "$path|$lastModifiedMillis|$sizePx"
        }

        private fun computeCacheSizeBytes(): Int {
            val maxMem = Runtime.getRuntime().maxMemory().coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            return (maxMem / 8).coerceIn(MIN_CACHE_BYTES, MAX_CACHE_BYTES)
        }
    }
}
