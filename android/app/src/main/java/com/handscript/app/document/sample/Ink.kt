package com.handscript.app.document.sample

import kotlin.math.*

enum class Quality { OK, EMPTY, EDGE, UNCLEAR }
data class Ink(val alpha: ByteArray, val left: Int, val top: Int, val width: Int, val height: Int, val quality: Quality)

object InkMask {
    fun light(color: Int) = ((color shr 16 and 255)*30 + (color shr 8 and 255)*59 + (color and 255)*11)/100

    /** Eight-connected islands. Preserve separated dots, suppress isolated raster noise. */
    fun extract(w: Int, h: Int, pixels: IntArray, blank: IntArray, ch: Char): Ink {
        require(pixels.size == w*h && blank.size == pixels.size)
        val mask = ByteArray(w*h) { i ->
            val l = light(pixels[i])
            if (l < 155 && light(blank[i]) - l > 35) ((175-l)*2).coerceAtMost(255).toByte() else 0
        }
        var x0 = w
        var y0 = h
        var x1 = -1
        var y1 = -1
        var area = 0
        var parts = 0
        var largest = 0
        val queue = IntArray(mask.size)
        val visited = BooleanArray(mask.size)
        for (start in mask.indices) {
            if (visited[start] || mask[start].toInt() == 0) continue
            queue[0] = start
            visited[start] = true
            var end = 1
            var head = 0
            while (head < end) {
                val k = queue[head++]
                val x = k % w
                val y = k / w
                for (j in max(0,y-1)..min(h-1,y+1)) for (i in max(0,x-1)..min(w-1,x+1)) {
                    val pos = j*w+i
                    if (!visited[pos] && mask[pos].toInt() != 0) {
                        visited[pos] = true
                        queue[end++] = pos
                    }
                }
            }
            if (end < 5) {
                for (i in 0 until end) mask[queue[i]] = 0
                continue
            }
            parts++
            area += end
            largest = max(largest,end)
            for (i in 0 until end) {
                val x = queue[i]%w
                val y = queue[i]/w
                x0 = min(x0,x); x1 = max(x1,x)
                y0 = min(y0,y); y1 = max(y1,y)
            }
        }
        if (area < 10) return Ink(ByteArray(0),0,0,0,0,Quality.EMPTY)
        val cw = x1-x0+1
        val glyph = ByteArray(cw*(y1-y0+1)) { mask[(it/cw+y0)*w+x0+it%cw] }
        val quality = when {
            minOf(x0,y0,w-1-x1,h-1-y1) < 4 -> Quality.EDGE
            parts > 5 || area > w*h*.38 || cw > w*.9 -> Quality.UNCLEAR
            parts == 2 && ch in "„“”\"" && cw < w*.6f && cw < (y1-y0+1)*4 -> Quality.OK
            parts > 1 && largest < area*.65 && ch !in "ÄÖÜäöü:;!?%=+itfj÷±≤≥≠≈" -> Quality.UNCLEAR
            ch.isLetterOrDigit() && (y1-y0 < h*.10 || cw > (y1-y0)*3) -> Quality.UNCLEAR
            else -> Quality.OK
        }
        return Ink(glyph,x0,y0,cw,y1-y0+1,quality)
    }
}

data class Point(val x: Float, val y: Float)
data class Registration(val page: Int, val corners: List<Point>, val version: Int=1) {
    fun map(x: Float, y: Float): Point {
        val (a,b,_,d) = corners
        val u = (x-24)/547
        val v = (y-24)/794
        return Point(a.x+(b.x-a.x)*u+(d.x-a.x)*v, a.y+(b.y-a.y)*u+(d.y-a.y)*v)
    }
}

object Register {
    /** Input is a low resolution rendering of the visible crop box. */
    fun find(w: Int, h: Int, pixels: IntArray): Registration {
        require(min(w,h) in 460..740 && max(w,h) in 680..1050)
        fun dark(x: Int,y: Int) = x in 0 until w && y in 0 until h && InkMask.light(pixels[y*w+x]) < 100
        val found = listOf(0 to 0, w-75 to 0, w-75 to h-75, 0 to h-75).map { (sx,sy) ->
            var sumX = 0
            var sumY = 0
            var count = 0
            for (y in sy+4 until sy+71) for (x in sx+4 until sx+71) {
                if (dark(x,y) && (-4..4).all { dy -> (-4..4).all { dx -> dark(x+dx,y+dy) } }) {
                    sumX += x; sumY += y; count++
                }
            }
            require(count in 6..130)
            Point(sumX.toFloat()/count+.5f,sumY.toFloat()/count+.5f)
        }
        for (turn in 0..3) {
            val reg = Registration(0,List(4) { found[(it+turn)%4] })
            val (a,b,c,d) = reg.corners
            val dx = hypot(a.x-b.x,a.y-b.y)/547
            val dy = hypot(a.x-d.x,a.y-d.y)/794
            if (dx !in .8f..1.23f || abs(dx-dy) > .035f) continue
            val check = reg.map(571f,818f)
            if (hypot(check.x-c.x,check.y-c.y)>3f) continue
            var code = 0
            for (i in 0..11) {
                val p = reg.map(236.5f+i*11,24.5f)
                if (dark(p.x.toInt(),p.y.toInt())) code = code or (1 shl i)
            }
            val compact=CompactSheet.codes.indexOf(code)
            if (compact>=0) return reg.copy(page=compact,version=2)
            val index = Sheet.sets.indices.find { Sheet.code(it) == code }
            if (index != null) return reg.copy(page = index)
        }
        throw IllegalArgumentException("template")
    }
}
