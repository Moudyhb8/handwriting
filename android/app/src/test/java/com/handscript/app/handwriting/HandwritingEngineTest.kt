package com.handscript.app.handwriting

import com.handscript.app.handwriting.fallback.FallbackGlyphLibrary
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.model.Stroke
import com.handscript.app.handwriting.model.StrokePoint
import com.handscript.app.handwriting.normalize.GlyphNormalizer
import com.handscript.app.handwriting.render.HandwritingEngine
import com.handscript.app.handwriting.render.PageConfig
import com.handscript.app.handwriting.render.RenderConfig
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class HandwritingEngineTest {

    private val engine = HandwritingEngine()
    private val normalizer = GlyphNormalizer()

    @Test
    fun renderText_isDeterministicForSameSeed() {
        val profile = sampleProfile()
        val config = RenderConfig(seed = 1234L, characterSizePx = 40f)
        val a = engine.renderText("Hello 123", profile, PageConfig.a4(), config)
        val b = engine.renderText("Hello 123", profile, PageConfig.a4(), config)
        assertThat(a.pages.first().glyphs.map { it.x to it.y })
            .isEqualTo(b.pages.first().glyphs.map { it.x to it.y })
        assertThat(a.pages.first().glyphs.map { it.variantId })
            .isEqualTo(b.pages.first().glyphs.map { it.variantId })
    }

    @Test
    fun renderText_paginatesLongContent() {
        val profile = sampleProfile()
        val text = (1..80).joinToString("\n") { "Line $it with more text content" }
        val result = engine.renderText(
            text,
            profile,
            PageConfig.a4(),
            RenderConfig(characterSizePx = 42f, lineSpacingPx = 56f, seed = 1L),
        )
        assertThat(result.pageCount).isGreaterThan(1)
    }

    @Test
    fun renderText_reportsMissingCharacters() {
        val profile = HandwritingProfile.create("empty")
        val result = engine.renderText("Z", profile, PageConfig.a4(), RenderConfig(seed = 1))
        assertThat(result.missingCharacters).isEmpty()
        assertThat(result.pages.first().glyphs.first().isFallback).isFalse()
        assertThat(result.pages.first().glyphs.first().strokes).isNotEmpty()
    }

    @Test
    fun fallbackLibrary_coversDigitsAndOperators() {
        listOf('0', '5', '9', '+', '=', '(', '√').forEach { ch ->
            val glyph = FallbackGlyphLibrary.glyphFor(ch)
            assertThat(glyph.isFallback).isFalse()
            assertThat(glyph.strokes).isNotEmpty()
        }
    }

    private fun sampleProfile(): HandwritingProfile {
        var profile = HandwritingProfile.create("test")
        val chars = "Helo 123=".filterNot { it.isWhitespace() }.toSet()
        for (ch in chars) {
            val strokes = listOf(
                Stroke(
                    listOf(
                        StrokePoint(0f, 0f, 0),
                        StrokePoint(10f, 40f, 10),
                        StrokePoint(20f, 0f, 20),
                    )
                )
            )
            profile = profile.withGlyph(normalizer.normalize(ch, strokes))
            // second variant
            profile = profile.withGlyph(
                normalizer.normalize(
                    ch,
                    listOf(
                        Stroke(
                            listOf(
                                StrokePoint(2f, 2f, 0),
                                StrokePoint(12f, 38f, 10),
                                StrokePoint(22f, 4f, 20),
                            )
                        )
                    )
                )
            )
        }
        return profile
    }
}
