package com.handscript.app

import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.render.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.data.model.DocumentContent
import org.junit.Test
import org.junit.Assert.*

class WritingTest {
    private val engine=HandwritingEngine()
    private val s=Glyph(Glyph.idFor('s'),115,emptyList(),BoundingBox.EMPTY,70f,60f,70f,69f,variantId="one")
    private val p=HandwritingProfile.create("demo").withGlyph(s)
    private val d=DocumentContent(body="ss ss\nss ss",seed=35L,naturalness=1f)

    @Test fun naturalAndReproducible() {
        val a=engine.layout(d,p).pages.first().letters
        assertEquals(a,engine.layout(DocumentContent.fromJson(d.toJson()),p).pages.first().letters)
        assertEquals(8,a.map { it.pose }.distinct().size)
        assertTrue(a.all { it.pose.width in .94f..1.06f && it.pose.height in .96f..1.04f })
        assertTrue(engine.layout(d.copy(naturalness=0f),p).pages.first().letters.all { it.pose==Pose() })
        assertEquals(0f,DocumentContent.fromJson("{}").naturalness,0f)
    }
    @Test fun preferDifferentSamples() {
        val multi=p.withGlyph(s.copy(variantId="second",width=69f))
        val a=engine.layout(d.copy(body="s".repeat(12)),multi).pages.first().letters
        assertTrue(a.zipWithNext().all { it.first.glyph!=it.second.glyph })
        assertEquals(.06f,NaturalWriting(multi,1f).widthRange,.001f)
        for (symbol in CompactSheet.sets[2])
            assertEquals(Pose(),NaturalWriting(multi,1f).pose(symbol,9,0,0))
    }
    @Test fun workbook() {
        assertEquals(3,CompactSheet.sets.first().count { it=='s' })
        assertTrue(Sheet.alphabet.all { it in CompactSheet.alphabet })
        for (i in CompactSheet.sets.indices) {
            val cells=CompactSheet.cells(i)
            assertTrue(cells.all { it.y+it.h<715 && it.x+it.w<570 })
        }
        assertTrue("()[]{}√²³∑π±=≤≥".all { it in CompactSheet.sets[2] })
    }
}
