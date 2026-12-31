package com.handscript.app

import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*
import java.util.Base64
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class LetterGeometryTest {
    private val empty = HandwritingProfile.create("Geometry")
    private val profile = empty.withGlyph(empty.estimate('e').copy(source = "trace", strokeThickness = 7f))

    @Test fun penMeetsBaselineAndTailsRemainBelowIt() {
        for (c in ('a'..'z') + ('A'..'Z') + "äöüÄÖÜß".toList()) {
            val g = empty.estimate(c)
            val bounds = BoundingBox.fromStrokes(g.strokes)
            val depth = bounds.maxY - g.baseline
            if (c in "gjpqy") assertTrue("$c $depth", depth in 20f..30f)
            else assertTrue("$c $depth", abs(depth) <= 5f)
            if (c in "acemnorsuvwxz") assertTrue("$c ${bounds.height}", bounds.height in 62f..72f)
        }
    }

    @Test fun marksLeaveBodyOnTheSameLine() {
        for ((plain, dotted) in "aouAOU".zip("äöüÄÖÜ")) {
            val p = empty.estimate(plain)
            val d = empty.estimate(dotted)
            val body = d.strokes.dropLast(2)
            assertEquals(p.strokes.size, body.size)
            for ((a, b) in p.strokes.zip(body)) {
                assertEquals(a.points.size, b.points.size)
                for ((x, y) in a.points.zip(b.points)) {
                    assertEquals(x.y - p.baseline, y.y - d.baseline, .01f)
                }
            }
            assertTrue(d.strokes.takeLast(2).all { it.bounds().maxY + 10f < BoundingBox.fromStrokes(body).minY })
        }
    }

    @Test fun oldEstimatesAreRefittedWithoutEditingSamples() {
        val old = empty.estimate('ä').copy(variantId = "est-" + Glyph.idFor('ä'), baseline = 127f)
        val authored = empty.estimate('ü').copy(source = "trace-estimate", variantId = "own")
        val stored = profile.copy(approximations = mapOf("ä" to old, "ü" to authored))
        val fixed = stored.readyForRender()
        assertTrue(fixed.variantsFor('ä').single().let { abs(it.baseline - BoundingBox.fromStrokes(it.strokes).maxY) <= 5f })
        assertEquals(old, stored.approximations["ä"])
        assertEquals(authored, fixed.variantsFor('ü').single())
        assertEquals(profile.variantsFor('e'), fixed.variantsFor('e'))
        assertEquals(fixed, fixed.readyForRender())
    }

    @Test fun spacingSurvivesVariationAndBothPageModes() {
        val text = "erwärmt müde Wolken"
        val anchors = text.indices.filterNot { text[it].isWhitespace() }.map {
            Anchor(it, 25f + it * 9f, 60f, 16f, 9f, 0f, .7f)
        }
        val layout = TextLayout(listOf(TextPage(300f, 160f, text, anchors)))
        val packed = Base64.getEncoder().encodeToString(layout.pack())
        for (seed in 0L..11L) for (original in listOf(true, false)) {
            val doc = DocumentContent(body = text, seed = seed, renderVersion = 4,
                naturalness = .9f, originalLayout = if (original) packed else null)
            val paper = HandwritingEngine().layout(doc, profile)
            val letters = paper.pages.single().letters
            assertEquals(text.filterNot { it.isWhitespace() }, letters.joinToString("") { it.value })
            for ((index, pair) in letters.zipWithNext().withIndex()) {
                val (a, b) = pair
                val em = a.fitted ?: (paper.size / 100f)
                fun left(l: Letter): Float {
                    val g = requireNotNull(l.glyph)
                    return l.x / em + g.inkEdges(l.pose).left * l.widthFit + if (original) 0f else g.leftBearing
                }
                val gap = left(b) - left(a) - a.glyph!!.inkEdges(a.pose).width * a.widthFit
                val space = anchors[index + 1].offset > anchors[index].offset + 1
                val message = "Seed $seed original=$original ${a.value} -> ${b.value} gap=$gap"
                if (space) assertTrue(message, gap > 30f)
                else assertTrue(message, gap in 1f..18f)
            }
        }
    }
}
