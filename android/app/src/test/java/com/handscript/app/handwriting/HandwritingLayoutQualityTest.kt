package com.handscript.app.handwriting

import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.model.Stroke
import com.handscript.app.handwriting.model.StrokePoint
import com.handscript.app.handwriting.normalize.GlyphNormalizer
import com.handscript.app.handwriting.render.HandwritingEngine
import com.handscript.app.handwriting.render.PageConfig
import com.handscript.app.handwriting.render.RenderConfig
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Lightweight visual-regression-style assertions on layout metrics
 * (overlap / clipping proxies without bitmap tooling).
 */
class HandwritingLayoutQualityTest {

    private val engine = HandwritingEngine()
    private val normalizer = GlyphNormalizer()

    @Test
    fun representativePage_doesNotOverlapAdjacentGlyphs() {
        val profile = profileFor("Hello 2x+4=10")
        val result = engine.renderText(
            text = "Hello world\n2x + 4 = 10\nFractions next",
            profile = profile,
            pageConfig = PageConfig.a4(),
            renderConfig = RenderConfig(characterSizePx = 36f, seed = 7L, enablePositionJitter = false, enableBaselineJitter = false),
        )
        val glyphs = result.pages.first().glyphs.filter { it.character.isNotBlank() }
        assertThat(glyphs.size).isGreaterThan(10)

        for (i in 0 until glyphs.lastIndex) {
            val a = glyphs[i]
            val b = glyphs[i + 1]
            if (a.bounds.maxY < b.bounds.minY - 8f) continue // different lines
            // Same-line neighbors should not heavily overlap in X.
            assertThat(b.bounds.minX + 0.5f).isGreaterThan(a.x)
        }
    }

    @Test
    fun punctuation_isOpticallySmallerThanCapitals() {
        val normalizer = GlyphNormalizer()
        // Build capital and punctuation with deliberately different raw heights.
        var profile = HandwritingProfile.create("punct")
        profile = profile.withGlyph(
            normalizer.normalize(
                'A',
                listOf(
                    Stroke(
                        listOf(
                            StrokePoint(0f, 0f, 0),
                            StrokePoint(10f, 100f, 10),
                            StrokePoint(20f, 0f, 20),
                        )
                    )
                )
            )
        )
        profile = profile.withGlyph(
            normalizer.normalize(
                '.',
                listOf(
                    Stroke(
                        listOf(
                            StrokePoint(0f, 0f, 0),
                            StrokePoint(1f, 1f, 5),
                            StrokePoint(2f, 0f, 10),
                        )
                    )
                )
            )
        )
        assertThat(profile.variantsFor('.').first().height)
            .isLessThan(profile.variantsFor('A').first().height * 0.5f)
    }

    @Test
    fun mathHeavySample_paginatesWithoutEmptyPages() {
        val profile = profileFor("Integral sum matrix 0123456789")
        val text = buildString {
            appendLine("Vectors and matrices")
            repeat(30) {
                appendLine("Line $it: integral sum and roots stay readable 0123456789")
            }
        }
        val result = engine.renderText(
            text,
            profile,
            PageConfig.a4(),
            RenderConfig(characterSizePx = 34f, seed = 11L),
        )
        assertThat(result.pageCount).isGreaterThan(1)
        result.pages.forEach { page ->
            assertThat(page.glyphs).isNotEmpty()
            page.glyphs.forEach { glyph ->
                assertThat(glyph.bounds.minX).isAtLeast(-2f)
                assertThat(glyph.bounds.maxX).isAtMost(PageConfig.A4_WIDTH_PT + 2f)
            }
        }
    }

    private fun profileFor(sample: String): HandwritingProfile {
        var profile = HandwritingProfile.create("quality")
        sample.filterNot { it.isWhitespace() }.toSet().forEach { ch ->
            val strokes = listOf(
                Stroke(
                    listOf(
                        StrokePoint(0f, 10f, 0, pressure = 0.8f),
                        StrokePoint(8f, 80f, 12, pressure = 1f),
                        StrokePoint(20f, 20f, 24, pressure = 0.7f),
                    )
                )
            )
            profile = profile.withGlyph(normalizer.normalize(ch, strokes))
        }
        return profile
    }
}
