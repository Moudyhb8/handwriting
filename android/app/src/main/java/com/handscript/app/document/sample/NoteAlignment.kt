package com.handscript.app.document.sample

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.atan
import kotlin.math.roundToInt

/** Deskew only when at least three long, parallel paper rules agree. */
internal object NoteAlignment {
    fun straighten(page: Bitmap): Boolean {
        val width = page.width
        val height = page.height
        if (width < 240 || height < 240) return false
        val column = IntArray(height)
        val marks = Array(48) { sample ->
            val x = ((sample + .5f) * width / 48).toInt()
            page.getPixels(column, 0, 1, x, 0, 1, height)
            for (y in column.indices) column[y] = InkMask.light(column[y])
            buildList {
                for (y in 5 until height - 5) {
                    val level = column[y]
                    if (level < column[y - 1] && level <= column[y + 1] &&
                        level + 32 < minOf(column[y - 5], column[y + 5])) add(y)
                }
            }.toIntArray()
        }
        val rise = estimateRise(width, height, marks)
        if (rise == 0) return false
        val angle = Math.toDegrees(atan(rise.toDouble() / width)).toFloat()
        val copy = page.copy(Bitmap.Config.ARGB_8888, false)
        try {
            page.eraseColor(Color.WHITE)
            val canvas = Canvas(page)
            val radians = Math.toRadians(angle.toDouble())
            val cos = kotlin.math.cos(radians)
            val sin = kotlin.math.abs(kotlin.math.sin(radians))
            val fit = minOf(width / (width * cos + height * sin), height / (height * cos + width * sin)).toFloat()
            canvas.scale(fit, fit, width / 2f, height / 2f)
            canvas.rotate(-angle, width / 2f, height / 2f)
            canvas.drawBitmap(copy, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        } finally { copy.recycle() }
        return true
    }

    /** Project local minima onto the middle column for slopes up to about six degrees. */
    internal fun estimateRise(width: Int, height: Int, marks: Array<IntArray>): Int {
        val votes = IntArray(height)
        var bestScore = 0
        var bestRise = 0
        for (rise in -width/10..width/10) {
            votes.fill(0)
            marks.forEachIndexed { index, ys ->
                val shift = (((index + .5f) / marks.size - .5f) * rise).roundToInt()
                for (y in ys) {
                    val center = y - shift
                    if (center in votes.indices) votes[center]++
                }
            }
            var count = 0
            var score = 0
            var y = 1
            while (y < height - 1) {
                val support = votes[y - 1] + votes[y] + votes[y + 1]
                if (support >= marks.size * .72f && votes[y] >= maxOf(votes[y-1],votes[y+1])) {
                    score += support + votes[y]
                    count++
                    y += 14
                } else y++
            }
            if (count >= 3 && score > bestScore) {
                bestScore = score
                bestRise = rise
            }
        }
        return if (kotlin.math.abs(bestRise) < 2) 0 else bestRise
    }
}
