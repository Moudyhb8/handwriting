package com.handscript.app.handwriting.fallback

import com.handscript.app.handwriting.model.BoundingBox
import com.handscript.app.handwriting.model.Glyph
import com.handscript.app.handwriting.model.Stroke
import com.handscript.app.handwriting.model.StrokePoint

/**
 * Procedural fallback glyphs for characters the user has not yet captured.
 * These are clearly marked as fallback so the profile editor can highlight gaps.
 */
object FallbackGlyphLibrary {

    fun glyphFor(char: Char, targetHeight: Float = 100f): Glyph {
        val strokes = strokesFor(char, targetHeight)
        val bounds = BoundingBox.fromStrokes(strokes)
        val width = bounds.width.coerceAtLeast(targetHeight * 0.35f)
        return Glyph(
            characterId = Glyph.idFor(char),
            unicode = char.code,
            strokes = strokes,
            boundingBox = bounds,
            baseline = targetHeight * 0.85f,
            width = width,
            height = bounds.height.coerceAtLeast(1f),
            advanceWidth = width + 10f,
            leftBearing = 3f,
            rightBearing = 3f,
            strokeThickness = 1.8f,
            variantId = "fallback",
            isFallback = true,
        )
    }

    private fun strokesFor(char: Char, h: Float): List<Stroke> {
        val w = h * 0.55f
        return when {
            char.isWhitespace() -> emptyList()
            char == '.' -> listOf(dot(w / 2f, h * 0.8f))
            char == ',' -> listOf(line(w / 2f, h * 0.75f, w / 2f - 4f, h * 0.95f))
            char == '-' || char == '–' || char == '—' -> listOf(line(w * 0.15f, h * 0.5f, w * 0.85f, h * 0.5f))
            char == '=' -> listOf(
                line(w * 0.15f, h * 0.4f, w * 0.85f, h * 0.4f),
                line(w * 0.15f, h * 0.6f, w * 0.85f, h * 0.6f),
            )
            char == '+' -> listOf(
                line(w * 0.15f, h * 0.5f, w * 0.85f, h * 0.5f),
                line(w * 0.5f, h * 0.2f, w * 0.5f, h * 0.8f),
            )
            char == '×' || char == '*' -> listOf(
                line(w * 0.25f, h * 0.3f, w * 0.75f, h * 0.7f),
                line(w * 0.75f, h * 0.3f, w * 0.25f, h * 0.7f),
            )
            char == '/' || char == '÷' -> listOf(line(w * 0.7f, h * 0.2f, w * 0.3f, h * 0.8f))
            char == '(' -> listOf(curve(listOf(w * 0.65f to h * 0.1f, w * 0.2f to h * 0.5f, w * 0.65f to h * 0.9f)))
            char == ')' -> listOf(curve(listOf(w * 0.35f to h * 0.1f, w * 0.8f to h * 0.5f, w * 0.35f to h * 0.9f)))
            char == '[' -> listOf(
                line(w * 0.55f, h * 0.1f, w * 0.25f, h * 0.1f),
                line(w * 0.25f, h * 0.1f, w * 0.25f, h * 0.9f),
                line(w * 0.25f, h * 0.9f, w * 0.55f, h * 0.9f),
            )
            char == ']' -> listOf(
                line(w * 0.45f, h * 0.1f, w * 0.75f, h * 0.1f),
                line(w * 0.75f, h * 0.1f, w * 0.75f, h * 0.9f),
                line(w * 0.75f, h * 0.9f, w * 0.45f, h * 0.9f),
            )
            char == '√' -> listOf(
                line(w * 0.05f, h * 0.55f, w * 0.2f, h * 0.75f),
                line(w * 0.2f, h * 0.75f, w * 0.35f, h * 0.2f),
                line(w * 0.35f, h * 0.2f, w * 0.95f, h * 0.2f),
            )
            char.isDigit() || char.isLetter() -> boxLetter(char, w, h)
            else -> boxLetter(char, w, h)
        }
    }

    private fun boxLetter(char: Char, w: Float, h: Float): List<Stroke> {
        // Simple block glyph approximating letter proportions for missing samples.
        val top = h * 0.15f
        val bottom = h * 0.85f
        val left = w * 0.2f
        val right = w * 0.8f
        val midY = (top + bottom) / 2f
        return when (char.lowercaseChar()) {
            'o', '0' -> listOf(
                curve(
                    listOf(
                        left to midY, left to top, right to top,
                        right to midY, right to bottom, left to bottom, left to midY,
                    )
                )
            )
            'i', 'l', '1' -> listOf(line(w / 2f, top, w / 2f, bottom))
            't' -> listOf(
                line(w / 2f, top, w / 2f, bottom),
                line(left, top + h * 0.15f, right, top + h * 0.15f),
            )
            else -> listOf(
                line(left, bottom, left, top),
                line(left, top, right, top),
                line(right, top, right, bottom),
                line(left, midY, right, midY),
            )
        }
    }

    private fun line(x1: Float, y1: Float, x2: Float, y2: Float): Stroke {
        val steps = 8
        val points = (0..steps).map { i ->
            val t = i / steps.toFloat()
            StrokePoint(
                x = x1 + (x2 - x1) * t,
                y = y1 + (y2 - y1) * t,
                timestampMs = i * 10L,
            )
        }
        return Stroke(points)
    }

    private fun curve(control: List<Pair<Float, Float>>): Stroke {
        if (control.size < 2) return Stroke(emptyList())
        val points = mutableListOf<StrokePoint>()
        val segments = control.size - 1
        var time = 0L
        for (s in 0 until segments) {
            val (x1, y1) = control[s]
            val (x2, y2) = control[s + 1]
            val steps = 6
            val start = if (s == 0) 0 else 1
            for (i in start..steps) {
                val t = i / steps.toFloat()
                points.add(
                    StrokePoint(
                        x = x1 + (x2 - x1) * t,
                        y = y1 + (y2 - y1) * t,
                        timestampMs = time,
                    )
                )
                time += 8
            }
        }
        return Stroke(points)
    }

    private fun dot(x: Float, y: Float): Stroke =
        Stroke(listOf(StrokePoint(x, y, 0L), StrokePoint(x + 1f, y + 1f, 5L)))
}
