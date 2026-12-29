package com.handscript.app.document.sample

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import kotlin.math.abs

/** Rectify a light sheet on a dark surround, only when all four edges agree. */
internal object NotePerspective {
    // For left/right edges x = slope*y + offset. Swap x and y for top/bottom.
    private data class Edge(val slope: Float, val offset: Float) {
        fun at(t: Float) = slope * t + offset
    }

    private fun edge(length: Int, depth: Int, reverse: Boolean, light: (Int, Int) -> Int): Edge? {
        val points = mutableListOf<Pair<Float,Float>>()
        for (i in 0 until 40) {
            val along = (length * (.2f + .6f * i / 39)).toInt()
            fun value(d: Int) = light(along, if (reverse) depth-1-d else d)
            val border = value(2)
            if (border > 145) continue
            for (d in 6 until depth / 4) {
                if (value(d) < maxOf(175,border+60)) continue
                if (value(d-3) < border+32 && value(d+4) > border+45) {
                    points += along.toFloat() to (if (reverse) depth-d else d).toFloat()
                }
                break
            }
        }
        if (points.size < 34) return null
        // Fit each half independently by its centroid. Reject cluttered contours
        // instead of extrapolating corners from just a few isolated marks.
        val halves = points.chunked((points.size+1)/2)
        val (a,b) = halves.map { group ->
            group.map { it.first }.average().toFloat() to group.map { it.second }.average().toFloat()
        }
        val slope = (b.second-a.second)/(b.first-a.first)
        if (abs(slope) > .25f) return null
        val edge = Edge(slope,a.second-a.first*slope)
        return edge.takeIf { points.count { (x,y) -> abs(it.at(x)-y) < 2.5f } >= 33 }
    }

    internal fun corners(w: Int, h: Int, light: (Int, Int) -> Int): FloatArray? {
        if (minOf(w,h) < 320) return null
        // Never crop a white PDF or a photo whose paper touches the outer frame.
        for (x in listOf(2,w-3)) for (y in listOf(2,h-3)) if (light(x,y) > 145) return null
        val top = edge(w,h,false,light) ?: return null
        val bottom = edge(w,h,true,light) ?: return null
        val left = edge(h,w,false) { y,x -> light(x,y) } ?: return null
        val right = edge(h,w,true) { y,x -> light(x,y) } ?: return null
        val result = FloatArray(8)
        for (i in 0..3) {
            val side = if (i == 0 || i == 3) left else right
            val end = if (i < 2) top else bottom
            val x = side.at(end.offset) / (1 - side.slope * end.slope)
            val y = end.at(x)
            if (x !in 4f..w-4f || y !in 4f..h-4f) return null
            result[2*i] = x
            result[2*i+1] = y
        }
        if (minOf(result[2]-result[0],result[4]-result[6]) < w*.6f ||
            minOf(result[7]-result[1],result[5]-result[3]) < h*.6f) return null
        return result
    }

    fun rectify(page: Bitmap): Boolean {
        val w = page.width
        val h = page.height
        val src = corners(w,h) { x,y -> InkMask.light(page.getPixel(x,y)) } ?: return false
        val right = w.toFloat()
        val bottom = h.toFloat()
        val matrix = Matrix()
        if (!matrix.setPolyToPoly(src,0,floatArrayOf(0f,0f,right,0f,right,bottom,0f,bottom),0,4)) return false
        val copy = page.copy(Bitmap.Config.ARGB_8888,false)
        try {
            page.eraseColor(Color.WHITE)
            // Exclude the resampled transition between paper and desk. Even one
            // stray pixel there can move a word boundary across the entire page.
            val canvas = Canvas(page)
            canvas.clipRect(4,4,w-4,h-4)
            canvas.drawBitmap(copy,matrix,Paint(Paint.FILTER_BITMAP_FLAG))
        } finally { copy.recycle() }
        return true
    }
}
