package com.handscript.app.document.sample

import kotlin.math.min
import kotlin.math.roundToInt

/** Estimate the paper level locally so a gradual shadow does not become a solid ink region. */
internal object NoteInk {
    private const val TILE = 48

    // A pale cyan or pink pen can have almost the same luminance as paper.
    // Use the same color response for the paper estimate and for the ink.
    private fun tone(color: Int): Int {
        val darkest = minOf(color shr 16 and 255, color shr 8 and 255, color and 255)
        return (InkMask.light(color) + 2 * darkest) / 3
    }

    fun extract(pixels: IntArray, width: Int, height: Int, deskewed: Boolean = false): ByteArray {
        require(width > 0 && height > 0 && pixels.size == width * height)
        val columns = (width + TILE - 1) / TILE
        val rows = (height + TILE - 1) / TILE
        val background = IntArray(columns * rows)
        val histogram = IntArray(256)
        for (row in 0 until rows) for (col in 0 until columns) {
            histogram.fill(0)
            val left = col * TILE
            val top = row * TILE
            val right = min(width, left + TILE)
            val bottom = min(height, top + TILE)
            for (y in top until bottom) for (x in left until right) {
                histogram[tone(pixels[y * width + x])]++
            }
            // The lightest fifth includes paper even when a tile contains several strokes.
            var remaining = (right - left) * (bottom - top) / 5
            var level = 255
            while (level > 0 && remaining >= histogram[level]) {
                remaining -= histogram[level]
                level--
            }
            background[row * columns + col] = level
        }
        // Interpolation across a hard shadow can produce an artificial stroke
        // tens of pixels wide. Look for a second, much darker paper level in
        // neighbouring tiles. Only reject pixels close to that paper level.
        val shade = IntArray(background.size) { index ->
            val x = index % columns
            val y = index / columns
            var darkest = background[index]
            for (row in maxOf(0,y-1)..min(rows-1,y+1)) {
                for (col in maxOf(0,x-1)..min(columns-1,x+1)) {
                    darkest = min(darkest,background[row * columns + col])
                }
            }
            darkest
        }
        val ink = ByteArray(pixels.size)
        val horizontal = IntArray(height)
        val vertical = IntArray(width)
        val levels = FloatArray(columns)
        for (y in 0 until height) {
            val row = ((y + .5f) / TILE - .5f).coerceIn(0f, rows - 1f)
            val first = row.toInt() * columns
            val second = min(first + columns, background.size - columns)
            for (col in levels.indices) {
                val upper = background[first + col]
                levels[col] = upper + (background[second + col] - upper) * (row - row.toInt())
            }
            for (x in 0 until width) {
                val col = ((x + .5f) / TILE - .5f).coerceIn(0f, columns - 1f)
                val left = levels[col.toInt()]
                val paper = left + (levels[min(col.toInt() + 1, columns - 1)] - left) * (col - col.toInt())
                val pos = y * width + x
                val level = tone(pixels[pos])
                val contrast = paper - level
                if (contrast < 36f) continue
                val shadow = shade[(y / TILE) * columns + x / TILE]
                if (shadow >= 48 && paper - shadow >= 30 && kotlin.math.abs(level - shadow) <= 12 &&
                    (shadeAround(pixels,width,height,x,y,shadow,12) || shadeAround(pixels,width,height,x,y,shadow,20))) continue
                ink[pos] = ((contrast - 24f) * 2.5f).roundToInt().coerceAtMost(255).toByte()
                horizontal[y]++
                vertical[x]++
            }
        }
        // Remove page-spanning rules as bands. Keep crossings only where a stroke
        // continues on both sides. A crossing of two grid lines alone is blank.
        val ruledRows = ruleBands(horizontal, width, deskewed)
        val ruledColumns = ruleBands(vertical, height, deskewed)
        suppressRules(ink, ruledRows, ruledColumns, width, 1)
        suppressRules(ink, ruledColumns, ruledRows, 1, width)
        normalizeInk(ink, width, height)
        return ink
    }

    // A shadow covers a patch of paper. An isolated thin stroke of the same
    // colour on the lit side should not be erased along with the shadow.
    private fun shadeAround(pixels: IntArray, width: Int, height: Int, x: Int, y: Int, shade: Int, distance: Int): Boolean {
        var support = 0
        var available = 0
        for (dy in -distance..distance step distance) for (dx in -distance..distance step distance) {
            if (dx == 0 && dy == 0 || x + dx !in 0 until width || y + dy !in 0 until height) continue
            available++
            if (kotlin.math.abs(tone(pixels[(y+dy)*width + x+dx]) - shade) <= 12) support++
        }
        return support >= minOf(3, (available + 2) / 3)
    }

    // Estimate a local pen level after removing the grid. A bright stroke under
    // a shadow should be as legible as a dark stroke on the same line.
    private fun normalizeInk(ink: ByteArray, width: Int, height: Int) {
        val columns = (width + TILE - 1) / TILE
        val rows = (height + TILE - 1) / TILE
        val peaks = IntArray(columns * rows)
        for (y in 0 until height) for (x in 0 until width) {
            val tile = (y / TILE) * columns + x / TILE
            peaks[tile] = maxOf(peaks[tile], ink[y * width + x].toInt() and 255)
        }
        for (y in 0 until height) for (x in 0 until width) {
            val pos = y * width + x
            val alpha = ink[pos].toInt() and 255
            if (alpha == 0 || alpha == 255) continue
            val peak = peaks[(y / TILE) * columns + x / TILE]
            // Bound gain for noise and leave dark pen strokes unchanged.
            if (peak < 226) ink[pos] = (alpha * 226 / maxOf(peak, 68)).toByte()
        }
    }

    private fun ruleBands(density: IntArray, length: Int, deskewed: Boolean): BooleanArray {
        val rules = BooleanArray(density.size)
        // Rotating a raster spreads a one-pixel rule over adjacent rows. Remove
        // its narrow fringe as well, retaining pen strokes across the entire band.
        val radius = if (deskewed) 2 else 0
        val minimum = length * if (deskewed) .42f else .78f
        for (i in density.indices) {
            if (density[i] <= minimum) continue
            for (near in maxOf(0,i-radius)..minOf(rules.lastIndex,i+radius)) rules[near] = true
        }
        return rules
    }

    private fun suppressRules(ink: ByteArray, rules: BooleanArray, perpendicular: BooleanArray,
                              lineStep: Int, pixelStep: Int) {
        val peaks = IntArray(256)
        var line = 0
        while (line < rules.size) {
            val start = line
            line++
            if (!rules[start]) continue
            while (line < rules.size && rules[line]) line++
            // The core of a dark pen can end on a lighter rule (for example
            // an i-dot). Estimate the rule itself from the other crossings.
            peaks.fill(0)
            var samples = 0
            for (cross in perpendicular.indices) {
                if (perpendicular[cross]) continue
                var peak = 0
                for (i in start until line) {
                    peak = maxOf(peak, ink[cross * pixelStep + i * lineStep].toInt() and 255)
                }
                if (peak > 0) {
                    peaks[peak]++
                    samples++
                }
            }
            var reference = 255
            var tail = samples / 5
            while (reference > 0 && tail >= peaks[reference]) {
                tail -= peaks[reference]
                reference--
            }
            val limit = if (samples > 0) reference + 42 else 255
            for (cross in perpendicular.indices) {
                val pos = cross * pixelStep
                val through = !perpendicular[cross] && start > 0 && line < rules.size &&
                    ink[pos + (start - 1) * lineStep].toInt() != 0 && ink[pos + line * lineStep].toInt() != 0
                if (!through) for (i in start until line) {
                    val index = pos + i * lineStep
                    if ((ink[index].toInt() and 255) <= limit) ink[index] = 0
                }
            }
        }
    }
}
