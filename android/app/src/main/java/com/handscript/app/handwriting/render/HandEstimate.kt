package com.handscript.app.handwriting.render

import com.handscript.app.handwriting.model.*
import kotlin.math.abs
import kotlin.math.max

internal data class InkStyle(
    val slant: Float,
    val pen: Float,
    val gap: Float,
    val ratio: Float,
)

internal fun HandwritingProfile.inkStyle(): InkStyle {
    val samples = glyphs.values.flatten().filter { it.usableSample } +
        words.values.flatten() + joins.values.flatten()
    val gap = samples.map { it.advanceWidth - it.width }.average().toFloat().let {
        if (it.isFinite()) it.coerceIn(5f, 14f) else letterSpacing.coerceIn(5f, 14f)
    }
    val widths = samples.filter { it.char in "acenosuvxz" }.map { it.width / 50f }
    val ratio = widths.sorted().getOrNull(widths.size / 2)?.coerceIn(.73f, 1.3f) ?: 1f
    val pens = samples.map { it.strokeThickness }.filter { it in 1.2f..13f }
    val pen = (pens.sorted().getOrNull(pens.size / 2) ?: strokeThickness).coerceIn(2.4f, 11f)
    val slant = (writingAngleDegrees / 90f).coerceIn(-.28f, .36f).let { stored ->
        if (abs(stored) > .02f) stored else .08f
    }
    return InkStyle(slant, pen, gap, ratio)
}

/** Only characters that look like the same handwritten form may donate their ink. */
private val donors = mapOf(
    '0' to "Oo", 'O' to "0o", 'o' to "0O",
    '1' to "lI|", 'l' to "1I", 'I' to "1l",
    'x' to "×X", 'X' to "×x", '×' to "xX",
    '.' to ",", ',' to ".",
    '-' to "–—", '–' to "-", '—' to "-",
    '“' to "\"", '”' to "\"", '„' to ",", '"' to "“",
    '\'' to "’", '’' to "'",
    '(' to ")", ')' to "(", '[' to "]", ']' to "[", '{' to "}", '}' to "{",
)

internal fun HandwritingProfile.estimate(ch: Char): Glyph {
    analog(ch)?.let { return styled(it, ch) }
    composed(ch)?.let { return styled(it, ch) }
    return traced(ch, inkStyle())
}

private fun HandwritingProfile.analog(ch: Char): Glyph? {
    val options = donors[ch] ?: return null
    for (donor in options) {
        val sample = variantsFor(donor).firstOrNull { it.usableSample }
            ?: approximations[donor.toString()]?.takeIf { it.origin == Origin.ESTIMATE }
        if (sample != null) return sample
    }
    if (ch in ")]}") {
        val open = when (ch) { ')' -> '('; ']' -> '['; else -> '{' }
        variantsFor(open).firstOrNull { it.usableSample }?.let { return mirrored(it) }
    }
    return null
}

private fun HandwritingProfile.composed(ch: Char): Glyph? {
    fun sample(c: Char) = variantsFor(c).firstOrNull { it.usableSample }
    val style = inkStyle()
    return when (ch) {
        '=' -> sample('-')?.let { minus ->
            val bar = emBar(minus) ?: return@let null
            placed(ch, bar + bar.map { stroke ->
                stroke.copy(points = stroke.points.map { it.copy(y = it.y + 16f) })
            }, minus.strokeThickness, style)
        }
        '+' -> sample('-')?.let { minus ->
            val bar = emBar(minus) ?: return@let null
            val vertical = sample('1') ?: sample('l') ?: sample('I')
            val stem = emStem(vertical) ?: traced('|', style).strokes.map { stroke ->
                stroke.copy(points = stroke.points.map { it.copy(x = it.x + 16f, y = it.y - 24f) })
            }
            placed(ch, bar + stem, minus.strokeThickness, style)
        }
        ':' -> sample('.')?.let { dot ->
            val marks = emDot(dot) ?: return@let null
            placed(ch, marks + marks.map { stroke ->
                stroke.copy(points = stroke.points.map { it.copy(y = it.y + 28f) })
            }, dot.strokeThickness, style)
        }
        '!' -> {
            val stemSample = sample('l') ?: sample('1') ?: sample('I') ?: return null
            val stem = emStem(stemSample, top = 8f, bottom = 70f) ?: return null
            val marks = sample('.')?.let(::emDot) ?: traced('.', style).strokes
            placed(ch, stem + marks.map { stroke ->
                stroke.copy(points = stroke.points.map { it.copy(x = it.x + 6f, y = it.y + 78f) })
            }, stemSample.strokeThickness, style)
        }
        else -> null
    }
}

private fun emBar(sample: Glyph): List<Stroke>? {
    if (sample.strokes.isEmpty()) return null
    val box = BoundingBox.fromStrokes(sample.strokes)
    val scale = 46f / box.width.coerceAtLeast(8f)
    val mid = (box.minY + box.maxY) / 2f
    return sample.strokes.map { stroke ->
        Stroke(stroke.points.map { p ->
            p.copy(x = (p.x - box.minX) * scale, y = 52f + (p.y - mid) * scale)
        }, stroke.strokeIndex)
    }
}

private fun emStem(sample: Glyph?, top: Float = 28f, bottom: Float = 76f): List<Stroke>? {
    if (sample == null || sample.strokes.isEmpty()) return null
    val box = BoundingBox.fromStrokes(sample.strokes)
    val scale = (bottom - top) / box.height.coerceAtLeast(8f)
    val cx = (box.minX + box.maxX) / 2f
    return sample.strokes.map { stroke ->
        Stroke(stroke.points.map { p ->
            p.copy(x = 23f + (p.x - cx) * scale, y = top + (p.y - box.minY) * scale)
        }, stroke.strokeIndex)
    }
}

private fun emDot(sample: Glyph): List<Stroke>? {
    if (sample.strokes.isEmpty()) return null
    val box = BoundingBox.fromStrokes(sample.strokes)
    val scale = 8f / max(box.width, box.height).coerceAtLeast(2f)
    return sample.strokes.map { stroke ->
        Stroke(stroke.points.map { p ->
            p.copy(x = 10f + (p.x - box.minX) * scale, y = 36f + (p.y - box.minY) * scale)
        }, stroke.strokeIndex)
    }
}

private fun mirrored(g: Glyph): Glyph {
    if (g.strokes.isEmpty()) return g
    val width = g.width.coerceAtLeast(1f)
    return g.copy(strokes = g.strokes.map { stroke ->
        stroke.copy(points = stroke.points.map { it.copy(x = width - it.x) })
    })
}

private fun HandwritingProfile.styled(source: Glyph, ch: Char): Glyph {
    val metrics = inkMetrics(ch)
    val style = inkStyle()
    val target = opticalWidth(ch, (source.width * metrics.height / source.height.coerceAtLeast(1f))
        .coerceAtLeast(8f) * if (ch.isLetterOrDigit()) 1f else style.ratio)
    val width = target.coerceAtLeast(8f)
    val sx = width / source.width.coerceAtLeast(1f)
    val sy = metrics.height / source.height.coerceAtLeast(1f)
    val strokes = source.strokes.map { it.transformed(sx, sy, 0f, 0f) }
    return source.copy(
        characterId = Glyph.idFor(ch),
        unicode = ch.code,
        strokes = strokes,
        maskPng = source.maskPng,
        boundingBox = BoundingBox(0f, 0f, width, metrics.height),
        baseline = metrics.baseline,
        width = width,
        height = metrics.height,
        advanceWidth = width + style.gap,
        leftBearing = style.gap / 2,
        rightBearing = style.gap / 2,
        strokeThickness = source.strokeThickness.takeIf { it > 0f } ?: style.pen,
        variantId = "est2-${Glyph.idFor(ch)}",
        source = "style-estimate",
        isFallback = false,
        quality = "OK",
        inkGrid = "",
        wordForm = "",
    )
}

internal fun traced(ch: Char, style: InkStyle): Glyph {
    val metrics = inkMetrics(ch)
    val strokes = HandTraces.paths(ch).mapIndexed { i, path ->
        val pts = path.split(" ").mapIndexed { j, pair ->
            val (x, y) = pair.split(",").map(String::toFloat)
            val shifted = if (ch in ".,:;'’“”\"„" || ch == '²' || ch == '³') y + metrics.baseline - 100f else y
            StrokePoint(x, shifted, j.toLong())
        }
        Stroke(smooth(pts), i)
    }
    return placed(ch, fitLetter(ch, strokes), style.pen, style, design = true)
}

// Design coordinates differ between capitals, lowercase bodies, dots and tails.
// Fit the smoothed centre line, leaving half a typical nib at both edges. A mark
// above the body must never change where that body meets the writing line.
private fun fitLetter(ch: Char, strokes: List<Stroke>): List<Stroke> {
    if (ch !in 'a'..'z' && ch !in 'A'..'Z' && ch !in "äöüÄÖÜß") return strokes
    val metric = inkMetrics(ch)
    val marks = when (ch) {
        in "äöüÄÖÜ" -> 2
        'i', 'j' -> 1
        else -> 0
    }
    val body = strokes.dropLast(marks)
    val box = BoundingBox.fromStrokes(body)
    val inset = 4f
    val base = metric.baseline - inset
    val top = when {
        ch.isUpperCase() -> metric.baseline - 100f + inset
        ch in "bdfhkltß" -> inset
        else -> metric.baseline - 74f + inset
    }
    // A descender is a continuation below the baseline, not a larger bowl.
    val foot = when (ch) {
        'p', 'q' -> body.last().points.maxOf { it.y }
        'g', 'y' -> body.first().points.maxOf { it.y }
        'j' -> 74f
        else -> box.maxY
    }
    fun scale(y: Float): Float = if (y <= foot)
        top + (y - box.minY) * (base - top) / (foot - box.minY).coerceAtLeast(1f)
    else base + (y - foot) * (metric.height - metric.baseline) / (box.maxY - foot).coerceAtLeast(1f)
    return strokes.mapIndexed { index, stroke ->
        val mark = index >= body.size
        val first = stroke.points.first()
        stroke.copy(points = stroke.points.map { p ->
            p.copy(y = if (mark) inset + p.y - first.y else scale(p.y))
        })
    }
}

private fun smooth(points: List<StrokePoint>): List<StrokePoint> {
    if (points.size < 3) return points
    var current = points
    repeat(2) {
        if (current.size < 3) return current
        val next = ArrayList<StrokePoint>(current.size * 2)
        next += current.first()
        for (i in 0 until current.lastIndex) {
            val a = current[i]
            val b = current[i + 1]
            next += a.copy(x = a.x * .75f + b.x * .25f, y = a.y * .75f + b.y * .25f)
            next += a.copy(x = a.x * .25f + b.x * .75f, y = a.y * .25f + b.y * .75f)
        }
        next += current.last()
        current = next
    }
    return current
}

private fun placed(ch: Char, strokes: List<Stroke>, pen: Float, style: InkStyle, design: Boolean = false): Glyph {
    val metrics = inkMetrics(ch)
    val ratio = when {
        !design -> 1f
        ch in 'a'..'z' || ch in "äöüß" -> style.ratio * 1.21f
        ch in 'A'..'Z' || ch in "ÄÖÜ" -> style.ratio * 1.12f
        else -> style.ratio
    }
    val slant = if (design) style.slant else 0f
    val shifted = strokes.map { stroke ->
        Stroke(stroke.points.map { p ->
            val x = p.x * ratio
            val y = p.y
            p.copy(x = x + slant * (metrics.baseline - y), y = y)
        }, stroke.strokeIndex)
    }
    val fitted = BoundingBox.fromStrokes(shifted)
    var width = fitted.width.coerceAtLeast(4f)
    val target = opticalWidth(ch, width)
    val fit = if (width > 1f) target / width else 1f
    val normalized = shifted.map { stroke ->
        Stroke(stroke.points.map { it.copy(x = (it.x - fitted.minX) * fit) }, stroke.strokeIndex)
    }
    width = target.coerceAtLeast(4f)
    val box = BoundingBox.fromStrokes(normalized)
    return Glyph(
        characterId = Glyph.idFor(ch),
        unicode = ch.code,
        strokes = normalized,
        boundingBox = BoundingBox(0f, 0f, width, max(metrics.height, box.maxY)),
        baseline = metrics.baseline,
        width = width,
        height = max(metrics.height, box.maxY),
        advanceWidth = width + style.gap,
        leftBearing = style.gap / 2,
        rightBearing = style.gap / 2,
        strokeThickness = pen,
        variantId = "est2-${Glyph.idFor(ch)}",
        source = "style-estimate",
        isFallback = false,
        createdAtEpochMs = 0,
    )
}

internal const val ESTIMATE_CHARS =
    "abcdefghijklmnopqrstuvwxyzäöüßABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÜ" +
        "0123456789()[]+-=×÷/√²³π±·{}<>≤≥≠≈∞∑∫∆^∂θ°αβγ.,:;!?–—'’„“”\"%&@#€$|*"

internal fun HandwritingProfile.withHandEstimates(): HandwritingProfile {
    if (glyphs.isEmpty() && words.isEmpty() && joins.isEmpty()) return this
    val next = approximations.toMutableMap()
    var changed = false
    for ((label, glyph) in approximations) {
        val legacy = glyph.source == "style-estimate" && glyph.maskPng == null &&
            glyph.char.isLetter() && glyph.variantId == "est-" + Glyph.idFor(glyph.char)
        if (glyph.source == "caveat-estimate" || legacy) {
            next[label] = estimate(label.first())
            changed = true
        }
    }
    for (ch in ESTIMATE_CHARS) {
        val key = ch.toString()
        if (hasCharacter(ch) || key in next) continue
        next[key] = estimate(ch)
        changed = true
    }
    return if (changed) copy(approximations = next) else this
}

internal fun HandwritingProfile.readyForRender(): HandwritingProfile {
    val filled = withHandEstimates()
    if (filled.approximations.isEmpty()) return filled
    val available = filled.glyphs.toMutableMap()
    filled.approximations.values.forEach { glyph ->
        available.putIfAbsent(glyph.characterId, listOf(glyph))
    }
    return filled.copy(glyphs = available)
}
