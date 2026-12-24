package com.handscript.app.document.sample

import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.*
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.*

object ScanReader {
    // The sample reader supplies its own rendered page. Only return candidate labels.
    suspend fun suggest(bitmap:Bitmap):List<String> {
        val recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            val result=kotlin.coroutines.suspendCoroutine<com.google.mlkit.vision.text.Text> { continuation ->
                recognizer.process(InputImage.fromBitmap(bitmap,0))
                    .addOnSuccessListener { continuation.resume(it) }
                    .addOnFailureListener { continuation.resumeWithException(it) }
                    .addOnCanceledListener { continuation.resumeWithException(CancellationException()) }
            }
            result.textBlocks.flatMap { it.lines }.sortedBy { it.boundingBox?.top }.map { it.text.trim() }
        } catch(e:CancellationException) { throw e }
        catch(_:Exception) { emptyList() }
        finally { recognizer.close() }
    }

    const val available = true

    suspend fun worksheet(page: PdfRenderer.Page): List<ScanLine> {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val (bitmap, lines) = recognize(page, recognizer)
            return try { verifyTableRows(bitmap, page.width, page.height, lines) }
                finally { bitmap.recycle() }
        } finally { recognizer.close() }
    }

    private suspend fun recognize(page: PdfRenderer.Page, recognizer: com.google.mlkit.vision.text.TextRecognizer):
        Pair<Bitmap, List<ScanLine>> {
        val w = page.width
        val h = page.height
        require(w in 50..3000 && h in 50..3000)
        val scale = min(3f, 1920f / max(w,h))
        val bitmap = Bitmap.createBitmap((w*scale).roundToInt(), (h*scale).roundToInt(), Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.WHITE)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        val task = recognizer.process(InputImage.fromBitmap(bitmap, 0))
        val result = suspendCancellableCoroutine { continuation ->
            task.addOnSuccessListener { continuation.resume(it) }
            task.addOnFailureListener { continuation.resumeWithException(it) }
            task.addOnCanceledListener { continuation.cancel() }
        }
        val lines = result.textBlocks.flatMap { it.lines }.map { line ->
            val rect = requireNotNull(line.boundingBox)
            val sx = w.toFloat()/bitmap.width
            val sy = h.toFloat()/bitmap.height
            ScanLine(line.text, RectF(rect.left*sx, rect.top*sy, rect.right*sx, rect.bottom*sy))
        }
        return bitmap to lines
    }


    suspend fun read(input: PdfInput, uri: Uri, progress: (Int, Int) -> Unit): List<ScanPage> =
        input.open(uri) { _, pdf ->
            if (pdf.pageCount > 6) throw ScanLimit()
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                var remaining = 50000
                progress(0, pdf.pageCount)
                List(pdf.pageCount) { index ->
                    currentCoroutineContext().ensureActive()
                    pdf.openPage(index).use { page ->
                        val w = page.width
                        val h = page.height
                        val (bitmap, lines) = recognize(page, recognizer)
                        remaining -= lines.sumOf { it.text.length + 1 }
                        require(remaining >= 0)
                        val small = 800f/max(bitmap.width,bitmap.height)
                        val thumb = Bitmap.createScaledBitmap(bitmap, (bitmap.width*small).roundToInt(),
                            (bitmap.height*small).roundToInt(), true)
                        if (thumb !== bitmap) bitmap.recycle()
                        progress(index+1, pdf.pageCount)
                        ScanPage(thumb, w, h, lines)
                    }
                }
            } finally { recognizer.close() }
        }
}
