package com.handscript.app.document.sample

import android.net.Uri

object ScanReader {
    const val available = false
    suspend fun read(input: PdfInput, uri: Uri, progress: (Int, Int) -> Unit): List<ScanPage> =
        error("Build without OCR")
}
