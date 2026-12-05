package com.handscript.app.document.importer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class ImportedDocument(
    val uri: Uri,
    val mimeType: String,
    val pageCount: Int,
    val previewBitmaps: List<Bitmap>,
    val extractedText: String?,
)

/**
 * Imports images and PDFs via SAF / Photo Picker / share intents.
 * Full OCR/multimodal analysis is handled by the backend AI path.
 */
@Singleton
class DocumentImporter @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun import(uri: Uri, mimeType: String?): ImportedDocument = withContext(Dispatchers.IO) {
        val type = mimeType ?: context.contentResolver.getType(uri).orEmpty()
        when {
            type == "application/pdf" || uri.toString().endsWith(".pdf", true) -> importPdf(uri)
            type.startsWith("image/") -> importImage(uri, type)
            else -> throw IllegalArgumentException("Unsupported file type: $type")
        }
    }

    private fun importImage(uri: Uri, mimeType: String): ImportedDocument {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Cannot open image")
        val original = stream.use { BitmapFactory.decodeStream(it) }
            ?: throw IllegalArgumentException("Invalid image")
        val preview = scaleDown(original, 1280)
        return ImportedDocument(
            uri = uri,
            mimeType = mimeType,
            pageCount = 1,
            previewBitmaps = listOf(preview),
            extractedText = null,
        )
    }

    private fun importPdf(uri: Uri): ImportedDocument {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IllegalArgumentException("Cannot open PDF")
        descriptor.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val count = renderer.pageCount.coerceAtMost(MAX_PREVIEW_PAGES)
                val previews = mutableListOf<Bitmap>()
                for (i in 0 until count) {
                    renderer.openPage(i).use { page ->
                        val bitmap = Bitmap.createBitmap(
                            page.width.coerceAtMost(1240),
                            page.height.coerceAtMost(1754),
                            Bitmap.Config.ARGB_8888,
                        )
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        previews += bitmap
                    }
                }
                return ImportedDocument(
                    uri = uri,
                    mimeType = "application/pdf",
                    pageCount = renderer.pageCount,
                    previewBitmaps = previews,
                    extractedText = null,
                )
            }
        }
    }

    fun compressForUpload(bitmap: Bitmap, maxBytes: Int = 1_500_000): File {
        val out = File(context.cacheDir, "upload_${System.currentTimeMillis()}.jpg")
        var quality = 92
        do {
            FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.JPEG, quality, it) }
            quality -= 8
        } while (out.length() > maxBytes && quality > 40)
        return out
    }

    private fun scaleDown(bitmap: Bitmap, maxSide: Int): Bitmap {
        val max = maxOf(bitmap.width, bitmap.height)
        if (max <= maxSide) return bitmap
        val scale = maxSide.toFloat() / max
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    }

    companion object {
        const val MAX_PREVIEW_PAGES = 5
        const val MAX_UPLOAD_PAGES = 20
    }
}
