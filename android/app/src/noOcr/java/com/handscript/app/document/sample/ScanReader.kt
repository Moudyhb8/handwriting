package com.handscript.app.document.sample

import android.net.Uri

object ScanReader {
    suspend fun suggest(bitmap:android.graphics.Bitmap):List<String> = emptyList()
    const val available = false
    suspend fun worksheet(page: android.graphics.pdf.PdfRenderer.Page): List<ScanLine> = emptyList()
    suspend fun read(input: PdfInput, uri: Uri, progress: (Int, Int) -> Unit): List<ScanPage> =
        error("Build without OCR")
}
