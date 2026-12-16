package com.handscript.app

import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*
import org.junit.Assert.*
import org.junit.Test
import java.util.Base64

class AnchorTest {
    private val anchors=listOf(Anchor(0,44.5f,37.25f,22f,12f,0f,.7f),
        Anchor(1,56.5f,37.25f,22f,12f,0f,.7f),Anchor(3,350f,100f,8f,6f,90f,.7f))
    private val page=TextPage(400.5f,500.25f,"ss s",anchors)
    private val input=TextLayout(listOf(page,TextPage(720f,540f,"",emptyList())))
    private val doc=DocumentContent(body=input.body,originalLayout=Base64.getEncoder().encodeToString(input.pack()),naturalness=1f)
    private val s=Glyph(Glyph.idFor('s'),115,emptyList(),BoundingBox.EMPTY,70f,60f,70f,69f,variantId="one")
    private val profile=HandwritingProfile.create("test").withGlyph(s).withGlyph(s.copy(variantId="two"))
    private val engine=HandwritingEngine()

    @Test fun keepsAnchorsWhenChangingStyle() {
        val fixed=engine.layout(DocumentContent.fromJson(doc.toJson()),profile)
        assertEquals(2,fixed.pages.size)
        assertEquals(720f,fixed.dimensions(1).pageWidthPt,.001f)
        assertTrue(fixed.pages[1].letters.isEmpty())
        assertFalse(fixed.numbered)
        val letters=fixed.pages.first().letters
        assertNotEquals(letters[0].glyph,letters[1].glyph)
        assertEquals(anchors,letters.map { it.anchor })
        assertTrue(letters.all { it.pose.shift==0f && it.pose.height==1f && it.pose.degrees==0f })
        assertEquals(anchors,engine.layout(doc.copy(marginMm=30f,sizePt=30f,naturalness=0f),profile)
            .pages.first().letters.map { it.anchor })
    }

    @Test fun rejectsMismatchedOrDamagedLayouts() {
        assertTrue(runCatching { engine.layout(doc.copy(body="different"),profile) }.isFailure)
        assertTrue(runCatching { TextLayout.unpack(input.pack().copyOf(12)) }.isFailure)
        assertTrue(runCatching { TextLayout(listOf(page.copy(width=Float.NaN))) }.isFailure)
        assertTrue(runCatching { TextLayout(listOf(page.copy(anchors=anchors.reversed()))) }.isFailure)
        assertNull(DocumentContent.fromJson("""{"body":"old"}""").originalLayout)
    }
}
