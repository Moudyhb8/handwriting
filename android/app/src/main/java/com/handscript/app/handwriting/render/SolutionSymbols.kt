package com.handscript.app.handwriting.render

import com.handscript.app.handwriting.model.*

/** Render-only sketches in cap-height coordinates. Never learned or saved as samples. */
internal fun HandwritingProfile.forSolution(): HandwritingProfile {
    val available = glyphs.toMutableMap()
    for (ch in "xy") {
        val key = Glyph.idFor(ch)
        val group = available[key]
        if (group != null && group.all { it.source in setOf("caveat-estimate", "style-estimate") }) available.remove(key)
    }
    approximations.values.filterNot { it.source in setOf("caveat-estimate","style-estimate") && it.char in "xy" }
        .forEach { available.putIfAbsent(it.characterId, listOf(it)) }
    // OpticalInk can measure a different width than the stored profile default.
    // Prefer those actual centre lines. Legacy and synthetic profiles may contain
    // only 2.4-unit default estimates, too thin for points and decimal separators.
    val measured = available.values.asSequence().flatten()
        .filter { it.usableSample && it.centreLine && it.maskPng == null && it.char.isLetterOrDigit() }
        .map { it.strokeThickness }.filter { it in 2.4f..13f }.sorted().toList()
    val estimates = available.values.asSequence().flatten()
        .filter { it.source == "style-estimate" && it.maskPng == null }
        .map { it.strokeThickness }.filter { it in 4f..13f }.sorted().toList()
    val pen = measured.getOrNull(measured.size / 2)
        ?: estimates.getOrNull(estimates.size / 2)
        ?: strokeThickness.takeIf { it in 4f..13f } ?: 5.6f
    available.replaceAll { _, group ->
        group.map { g ->
            if (g.source == "style-estimate" && g.maskPng == null &&
                g.strokeThickness !in (pen * .88f)..(pen * 1.12f))
                g.copy(strokeThickness = pen)
            else g
        }
    }
    fun symbol(c: Char, vararg paths: String) {
        val key = Glyph.idFor(c)
        if (!available[key].isNullOrEmpty()) return
        val strokes = paths.mapIndexed { i, path ->
            Stroke(path.split(" ").mapIndexed { j, pair ->
                val (x,y) = pair.split(",").map(String::toFloat)
                StrokePoint(x, y, j.toLong())
            }, i)
        }
        val box = BoundingBox.fromStrokes(strokes)
        val width = box.width.coerceAtLeast(2f)
        val height = box.height.coerceAtLeast(2f)
        available[key] = listOf(Glyph(key, c.code, strokes.map { it.transformed(1f,1f,-box.minX,-box.minY) },
            BoundingBox(0f,0f,width,height), 100f-box.minY, width, height, width+pen+9f,
            pen/2, pen/2+9f, strokeThickness=pen, variantId="math-$key", source="trace-estimate", createdAtEpochMs=0))
    }
    symbol('0',"34,6 18,9 7,28 4,64 9,88 22,98 38,93 50,73 55,36 48,12 34,6")
    symbol('1',"4,32 29,7 24,98")
    symbol('2',"3,24 14,10 30,5 46,10 52,25 44,44 5,94 28,90 55,96")
    symbol('3',"4,13 22,5 44,9 47,25 34,43 20,48 42,50 51,65 45,85 23,99 5,90")
    symbol('4',"34,4 3,64 60,62","47,28 42,99")
    symbol('5',"53,6 12,7 6,47 26,40 45,46 51,64 43,85 23,98 2,93")
    symbol('6',"48,6 32,10 16,27 5,56 6,82 19,97 36,96 49,83 52,64 41,50 21,51 6,67")
    symbol('7',"2,8 56,6 29,57 14,99","10,55 44,53")
    symbol('8',"33,49 13,36 9,19 24,5 44,8 52,23 39,42 9,64 5,82 18,96 40,96 52,81 48,63 33,49")
    symbol('9',"49,33 44,12 26,5 7,18 3,42 18,56 37,50 50,31 42,69 23,99")
    symbol('x',"3,43 43,99","47,42 1,98")
    symbol('y',"2,43 8,84 22,95 44,65 49,42 38,106 22,134 2,137")
    symbol('+',"1,61 53,60","29,34 26,87")
    symbol('-',"1,61 47,60")
    symbol('=',"2,50 50,49","1,69 49,68")
    symbol('·',"3,59 4,62")
    symbol(':',"4,52 5,55","1,92 2,95")
    symbol('.',"3,96 4,98")
    symbol('/',"1,108 50,7")
    symbol('\\',"1,7 50,108")
    return copy(glyphs = available, strokeThickness = pen)
}
