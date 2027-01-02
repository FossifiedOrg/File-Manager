package org.fossified.filemanager.core.storage

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.graphics.createBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FileThumbnailLoaderAndroidTest {
    @Test
    fun decodesRealImageAndPdfAndFailsSafelyOnCorruptFile() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val loader = FileThumbnailLoader(context)
        val dir = File(context.cacheDir, "thumb_test").apply {
            deleteRecursively()
            mkdirs()
        }

        try {
            // 1. Real PNG image
            val imgFile = File(dir, "sample.png")
            val srcBmp = createBitmap(400, 300, Bitmap.Config.ARGB_8888).apply {
                eraseColor(Color.RED)
            }
            FileOutputStream(imgFile).use { out ->
                srcBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            srcBmp.recycle()

            val imgThumb = loader.loadThumbnail(
                path = imgFile.path,
                name = imgFile.name,
                isDirectory = false,
                lastModifiedMillis = imgFile.lastModified(),
                targetSizePx = 128,
            )
            assertNotNull(imgThumb)
            assertTrue(imgThumb!!.width in 1..256)
            assertTrue(imgThumb.height in 1..256)

            // 2. Real PDF page 0
            val pdfFile = File(dir, "sample.pdf")
            val pdfDoc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(300, 420, 1).create()
            val page = pdfDoc.startPage(pageInfo)
            page.canvas.drawColor(Color.WHITE)
            val paint = Paint().apply { color = Color.BLUE; textSize = 24f }
            page.canvas.drawText("PDF Test", 40f, 80f, paint)
            pdfDoc.finishPage(page)
            FileOutputStream(pdfFile).use { out -> pdfDoc.writeTo(out) }
            pdfDoc.close()

            val pdfThumb = loader.loadThumbnail(
                path = pdfFile.path,
                name = pdfFile.name,
                isDirectory = false,
                lastModifiedMillis = pdfFile.lastModified(),
                targetSizePx = 140,
            )
            assertNotNull(pdfThumb)
            assertTrue(pdfThumb!!.height >= pdfThumb.width)

            // 3. Corrupt APK / image fail safely without throwing
            val corruptApk = File(dir, "broken.apk").apply { writeText("not an apk") }
            assertNull(
                loader.loadThumbnail(
                    path = corruptApk.path,
                    name = corruptApk.name,
                    isDirectory = false,
                    lastModifiedMillis = corruptApk.lastModified(),
                    targetSizePx = 128,
                ),
            )
        } finally {
            loader.clear()
            dir.deleteRecursively()
        }
    }
}
