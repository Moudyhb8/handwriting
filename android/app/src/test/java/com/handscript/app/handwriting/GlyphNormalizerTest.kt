package com.handscript.app.handwriting

import com.handscript.app.handwriting.model.Stroke
import com.handscript.app.handwriting.model.StrokePoint
import com.handscript.app.handwriting.normalize.GlyphNormalizer
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class GlyphNormalizerTest {

    private val normalizer = GlyphNormalizer(targetHeight = 100f)

    @Test
    fun normalize_scalesToTargetHeight() {
        val strokes = listOf(
            Stroke(
                listOf(
                    StrokePoint(10f, 10f, 0),
                    StrokePoint(10f, 60f, 10),
                    StrokePoint(40f, 60f, 20),
                )
            )
        )
        val glyph = normalizer.normalize('A', strokes)
        assertThat(glyph.height).isWithin(1f).of(100f)
        assertThat(glyph.boundingBox.minX).isAtLeast(0f)
        assertThat(glyph.boundingBox.minY).isAtLeast(0f)
        assertThat(glyph.characterId).isEqualTo("U+0041")
        assertThat(glyph.advanceWidth).isGreaterThan(glyph.width)
    }

    @Test
    fun normalize_preservesStrokeCount() {
        val strokes = listOf(
            line(0f, 0f, 0f, 50f),
            line(0f, 25f, 30f, 25f),
            line(30f, 0f, 30f, 50f),
        )
        val glyph = normalizer.normalize('H', strokes)
        assertThat(glyph.strokes).hasSize(3)
    }

    @Test(expected = IllegalArgumentException::class)
    fun normalize_rejectsEmptyStrokes() {
        normalizer.normalize('X', emptyList())
    }

    private fun line(x1: Float, y1: Float, x2: Float, y2: Float): Stroke {
        return Stroke(
            (0..10).map { i ->
                val t = i / 10f
                StrokePoint(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, i * 5L)
            }
        )
    }
}
