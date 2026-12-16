package com.handscript.app.document.sample

import android.graphics.Bitmap
import android.graphics.RectF

/** Boxes in the displayed page's coordinate system (PDF points, origin at top left). */
data class ScanPage(val preview: Bitmap, val width: Int, val height: Int, val lines: List<ScanLine>)
data class ScanLine(val text: String, val bounds: RectF)
class ScanLimit : Exception()
