package com.handscript.app

import com.handscript.app.data.model.DocumentContent
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*
import org.junit.Assert.*
import org.junit.Test

class EstimateTest {
    private fun stroke(ch: Char) = Glyph(
        Glyph.idFor(ch), ch.code,
        listOf(Stroke(listOf(StrokePoint(4f, 8f, 0), StrokePoint(18f, 70f, 4), StrokePoint(36f, 20f, 8)))),
        BoundingBox(4f, 8f, 36f, 70f), 74f, 40f, 70f, 50f,
        strokeThickness = 6f, variantId = "s-$ch", source = "notes",
    )

    private val profile = HandwritingProfile.create("Probe")
        .withGlyph(stroke('o')).withGlyph(stroke('l')).withGlyph(stroke('s'))
        .withGlyph(stroke('-')).withGlyph(stroke('.'))

    @Test fun missingDigitsAndOperatorsStayHandwritten() {
        val ready = profile.readyForRender()
        for (ch in "0123456789+×÷/=√()") {
            val glyph = ready.variantsFor(ch).single()
            assertEquals(Origin.ESTIMATE, glyph.origin)
            assertFalse(glyph.isFallback)
            assertTrue(glyph.strokes.any { it.points.size >= 2 } || glyph.maskPng != null)
        }
        assertEquals(Origin.SAMPLE, ready.variantsFor('o').single().origin)
        assertEquals("style-estimate", profile.estimate('9').source)
        val nine = profile.estimate('9')
        assertTrue("height ${nine.height} width ${nine.width} box ${nine.boundingBox}", nine.height in 70f..140f && nine.width in 20f..90f)
        assertTrue(nine.strokes.flatMap { it.points }.all { it.x in -5f..120f && it.y in -5f..140f })
    }

    @Test fun estimatesFollowExistingSamples() {
        val zero = profile.estimate('0')
        assertEquals(profile.variantsFor('o').single().maskPng, zero.maskPng)
        assertTrue(profile.estimate('1').strokes.isNotEmpty())
        assertNotEquals(profile.variantsFor('s').single().strokes, profile.estimate('5').strokes)
        assertTrue(profile.estimate('5').width in 36f..72f)
        assertTrue(profile.estimate('+').strokes.size >= 2)
        assertTrue(profile.estimate('√').strokes.isNotEmpty())
        assertTrue(profile.estimate('=').width in 28f..70f)
        assertTrue(profile.estimate('+').width in 28f..70f)
        assertTrue(profile.estimate('-').height <= 100f)
        val page = HandwritingEngine().layout(DocumentContent(body = "√(9) + 2² = 7", renderVersion = 4), profile.readyForRender())
        assertTrue(page.missing.toString(), page.missing.isEmpty())
        assertTrue(page.pages.single().letters.all { it.glyph != null && !it.glyph!!.isFallback })
        assertTrue(page.pages.single().letters.filter { it.value.any(Char::isDigit) }.all { it.glyph.origin != Origin.FALLBACK })
    }

    @Test fun ownSampleBeatsEstimate() {
        val estimated = profile.readyForRender()
        val own = estimated.withGlyph(stroke('9'))
        assertEquals(Origin.SAMPLE, own.variantsFor('9').first { it.variantId == "s-9" }.origin)
    }

    @Test fun variablesAndPunctuationUseTheSamePenAsEstimatesWithoutMeasurements() {
        val empty = HandwritingProfile.create("Sample")
        val synthetic = empty.withGlyph(empty.estimate('a')).readyForRender()
        val sheet = synthetic.forSolution()
        val indicators = "ax2y+·:,"
        assertEquals(setOf(5.6f), indicators.map { sheet.variantsFor(it).single().strokeThickness }.toSet())
        assertEquals(2.4f, synthetic.variantsFor('a').single().strokeThickness, .001f)
        assertTrue(indicators.all { sheet.variantsFor(it).single().origin == Origin.ESTIMATE })
    }

    @Test fun solutionPenFollowsRealCentrelinesAndNeverReplacesRealLetters() {
        val real = stroke('x').copy(source = "trace", strokeThickness = 9f)
        val thin = stroke('z').copy(source = "trace", strokeThickness = 4f)
        val source = HandwritingProfile.create("Trace").withGlyph(real).withGlyph(thin)
            .withGlyph(stroke('a').copy(source = "trace", strokeThickness = 9f))
        val sheet = source.readyForRender().forSolution()
        assertEquals(9f, sheet.variantsFor('y').single().strokeThickness, .001f)
        assertEquals(real, sheet.variantsFor('x').single())
        assertEquals(thin, sheet.variantsFor('z').single())
        assertEquals(source.glyphs, source.readyForRender().glyphs.filterKeys { it in source.glyphs })
    }
}
