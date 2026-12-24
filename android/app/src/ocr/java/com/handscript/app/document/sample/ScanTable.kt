package com.handscript.app.document.sample

import android.graphics.*
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.*

private val possibleHeader = Regex("""[xX](?:\s+-?\d+){1,10}""")

/** A short isolated number can disappear from page OCR. Check the printed grid independently. */
internal suspend fun verifyTableRows(image: Bitmap, w: Int, h: Int, lines: List<ScanLine>): List<ScanLine> {
    val sx = image.width.toFloat()/w
    val sy = image.height.toFloat()/h
    val result = lines.toMutableList()
    for (first in lines.filter { it.text.trim().matches(possibleHeader) || it.text.trim().equals("x", true) }) {
        currentCoroutineContext().ensureActive()
        val bounds = first.bounds
        val row = lines.filter { abs(it.bounds.centerY()-bounds.centerY()) < max(it.bounds.height(),bounds.height())*.55f }
            .sortedBy { it.bounds.left }
        val text = row.joinToString(" ") { it.text.trim() }
        if (!possibleHeader.matches(text)) continue
        val cy = (bounds.centerY()*sy).roundToInt()
        val height = row.maxOf { it.bounds.height()*sy }.roundToInt().coerceIn(8,100)
        val top = max(0,cy-height)
        val end = min(image.height,cy+height)
        val borders = mutableListOf<Int>()
        var previous = -10
        for (x in 0 until image.width) {
            var dark = 0
            for (y in top until end) if (Color.green(image.getPixel(x,y)) < 205) dark++
            if (dark < (end-top)*.86f) continue
            if (x-previous > 4) borders += x
            previous = x
        }
        val start = borders.indexOfLast { it < bounds.left*sx }
        if (start < 0) continue
        val grid = borders.drop(start)
        if (grid.size !in 4..12 || grid.last() < row.last().bounds.right*sx - 3) continue
        val observed = text.lowercase().split(Regex("""\s+"""))
        if (observed.size == grid.size-1) continue
        // Never invent an index or fill a numeric gap by interpolation.
        val checked = recoverHeader(image,grid,cy,height,observed)
        result.removeAll(row.toSet())
        result += ScanLine(checked ?: "x | ?", RectF(bounds.left,bounds.top,row.last().bounds.right,bounds.bottom))
    }
    return result
}

private suspend fun recoverHeader(image: Bitmap, grid: List<Int>, cy: Int, height: Int, observed: List<String>): String? {
    val boxes = mutableListOf<Rect>()
    // Repack the actual ink from each cell, omitting ruling and excessive white space.
    for ((x0,x1) in grid.zipWithNext()) {
        val ink = Rect(x1,image.height,0,0)
        val pad = max(4,(x1-x0)/12)
        val band = (height*.9f).roundToInt()
        for (y in max(0,cy-band)..min(image.height-1,cy+band)) {
            // Skip a rule passing through the top or bottom of this band.
            if ((x0+pad until x1-pad).count { Color.green(image.getPixel(it,y)) < 185 } > (x1-x0)*.62f) continue
            for (x in x0+pad until x1-pad) if (Color.green(image.getPixel(x,y)) < 160) {
                ink.left=min(ink.left,x)
                ink.right=max(ink.right,x+1)
                ink.top=min(ink.top,y)
                ink.bottom=max(ink.bottom,y+1)
            }
        }
        if (ink.isEmpty || ink.width() >= (x1-x0)*.8f) return null
        boxes += ink
    }
    val space = max(8,height/3)
    val strip = Bitmap.createBitmap(boxes.sumOf { it.width()+space }+2*space, height*3, Bitmap.Config.ARGB_8888)
    try {
        val canvas = Canvas(strip)
        canvas.drawColor(Color.WHITE)
        var x = space
        for (box in boxes) {
            val to = Rect(box)
            to.offset(x-box.left,height*3/2-cy)
            canvas.drawBitmap(image,box,to,null)
            x += box.width()+space
        }
        val raw = ScanReader.suggest(strip).joinToString(" ").lowercase().trim()
        val compact = raw.filterNot { it.isWhitespace() }
        val value = if (compact.length == boxes.size && compact.matches(Regex("x[0-9]+")) &&
            boxes.drop(1).all { it.width()<it.height() }) compact.toList().joinToString(" ") else raw
        val tokens = value.split(Regex("""\s+"""))
        if (!possibleHeader.matches(value) || tokens.size != boxes.size) return null
        var i=0
        for (token in tokens) if (observed.getOrNull(i)==token) i++
        return value.takeIf { i==observed.size }
    } finally { strip.recycle() }
}
