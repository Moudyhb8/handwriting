package com.handscript.app.handwriting.normalize

import com.handscript.app.handwriting.model.BoundingBox
import com.handscript.app.handwriting.model.Glyph
import com.handscript.app.handwriting.model.Stroke
import com.handscript.app.handwriting.model.StrokePoint
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.max

/**
 * Converts raw capture strokes into a normalized glyph while preserving
 * the writer's relative stroke dynamics (not a font outline remesh).
 */
class GlyphNormalizer(
    private val targetHeight: Float = 100f,
    private val smoothingWindow: Int = 5,
) {
    fun normalize(
        character: Char,
        rawStrokes: List<Stroke>,
        strokeThickness: Float = 1f,
        variantId: String = UUID.randomUUID().toString(),
    ): Glyph {
        require(rawStrokes.isNotEmpty()) { "Cannot normalize empty stroke list" }

        val smoothed = rawStrokes.mapIndexed { index, stroke ->
            stroke.copy(
                strokeIndex = index,
                points = smoothPoints(stroke.points, smoothingWindow),
            )
        }

        val bounds = BoundingBox.fromStrokes(smoothed)
        val height = max(bounds.height, 1f)
        // Punctuation and small marks keep relative optical size instead of forcing full EM height.
        val opticalScale = opticalHeightFactor(character)
        val widthLimit = targetHeight * if (character in "-_=") .85f else 1.65f
        val scale = minOf((targetHeight * opticalScale) / height,widthLimit / max(1f,bounds.width))

        val normalizedStrokes = smoothed.map { stroke ->
            stroke.transformed(
                scaleX = scale,
                scaleY = scale,
                translateX = -bounds.minX * scale,
                translateY = -bounds.minY * scale,
            )
        }

        val normalizedBounds = BoundingBox.fromStrokes(normalizedStrokes)
        val baseline = estimateBaseline(character, normalizedStrokes, normalizedBounds)
        val width = max(normalizedBounds.width, targetHeight * widthFloorFactor(character))
        val sideBearing = sideBearingFor(character)
        val advance = width + sideBearing * 2f + advanceSlack(character)

        val pressure = normalizedStrokes
            .flatMap { it.points }
            .map { it.pressure.coerceIn(0.05f, 1f) }
            .ifEmpty { listOf(1f) }

        return Glyph(
            characterId = Glyph.idFor(character),
            unicode = character.code,
            strokes = normalizedStrokes,
            boundingBox = normalizedBounds,
            baseline = baseline,
            width = width,
            height = normalizedBounds.height.coerceAtLeast(1f),
            advanceWidth = advance,
            leftBearing = sideBearing,
            rightBearing = sideBearing,
            pressureProfile = downsample(pressure, 16),
            strokeThickness = strokeThickness,
            variantId = variantId,
        )
    }

    private fun opticalHeightFactor(character: Char): Float = when {
        character in ".,'„“”’\"" -> 0.28f
        character in ":;" -> 0.55f
        character in "-–—_=+" -> 0.35f
        character in "°′″" -> 0.4f
        character.isLowerCase() && character in "acemnorsuvwxyz" -> 0.72f
        character.isLowerCase() && character in "bdfhiklt" -> 0.95f
        character.isLowerCase() && character in "gjpqy" -> 1.0f
        character in "()[]{}" -> 1.05f
        else -> 1.0f
    }

    private fun widthFloorFactor(character: Char): Float = when {
        character in "ilI1|.,'" -> 0.08f
        character in "mwMW@" -> 0.35f
        else -> 0.15f
    }

    private fun sideBearingFor(character: Char): Float = when {
        character in "ilI1|.,'" -> 1.2f
        character in "mwMW@" -> 2.5f
        else -> 2f
    }

    private fun advanceSlack(character: Char): Float = when {
        character in "ilI1|.,'" -> 4f
        character.isLetterOrDigit() -> 7f
        else -> 6f
    }

    private fun smoothPoints(points: List<StrokePoint>, window: Int): List<StrokePoint> {
        if (points.size < 3 || window <= 1) return points
        // Keep the kernel smaller than the stroke so short captures are not collapsed.
        val effective = window.coerceAtMost(points.size - (points.size % 2 == 0).let { if (it) 1 else 0 })
            .coerceAtMost(points.size)
            .coerceAtLeast(3)
            .let { if (it % 2 == 0) it - 1 else it }
        val half = effective / 2
        return points.mapIndexed { i, point ->
            if (i==0 || i==points.lastIndex) return@mapIndexed point
            val from = (i - half).coerceAtLeast(0)
            val to = (i + half).coerceAtMost(points.lastIndex)
            var sx = 0f
            var sy = 0f
            var count = 0
            for (j in from..to) {
                sx += points[j].x
                sy += points[j].y
                count++
            }
            point.copy(x = sx / count, y = sy / count)
        }.let { reduceNoise(it) }
    }

    /** Drop near-duplicate samples that inflate path complexity. */
    private fun reduceNoise(points: List<StrokePoint>, minDistance: Float = 0.8f): List<StrokePoint> {
        if (points.size < 2) return points
        val result = mutableListOf(points.first())
        for (i in 1 until points.size) {
            val prev = result.last()
            val curr = points[i]
            val dist = hypot((curr.x - prev.x).toDouble(), (curr.y - prev.y).toDouble()).toFloat()
            if (dist >= minDistance || i == points.lastIndex) {
                result.add(curr)
            }
        }
        return result
    }

    private fun estimateBaseline(
        character: Char,
        strokes: List<Stroke>,
        bounds: BoundingBox,
    ): Float {
        // Descenders sit below the baseline; punctuation sits near it.
        if (character in "gjpqy") {
            return bounds.minY + bounds.height * 0.68f
        }
        if (character in ".,`" ) {
            return bounds.maxY
        }
        if (character in "-–—_=+") {
            return targetHeight * .34f + bounds.height * .5f
        }
        if (character in "'’“”\"") return targetHeight * .95f
        if (character.isLetterOrDigit()) return bounds.maxY
        // Use lower quartile of end-of-stroke Y as a proxy for writing baseline.
        val endYs = strokes.mapNotNull { it.points.lastOrNull()?.y }.sorted()
        if (endYs.isEmpty()) return bounds.maxY * 0.92f
        val idx = ((endYs.size - 1) * 0.8f).toInt().coerceIn(0, endYs.lastIndex)
        return endYs[idx]
    }

    private fun downsample(values: List<Float>, count: Int): List<Float> {
        if (values.isEmpty()) return emptyList()
        if (values.size <= count) return values
        val step = (values.size - 1).toFloat() / (count - 1)
        return List(count) { i ->
            val index = (i * step).toInt().coerceIn(0, values.lastIndex)
            values[index]
        }
    }
}
