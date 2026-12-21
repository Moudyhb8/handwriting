package com.handscript.app

import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*
import org.junit.Assert.*
import org.junit.Test
import java.util.Base64

class NightWritingTest {
    private val engine=HandwritingEngine()
    private val s=Glyph(Glyph.idFor('s'),115,emptyList(),BoundingBox.EMPTY,70f,52f,70f,60f,4f,4f,variantId="one")
    private val single=HandwritingProfile.create("sample").withGlyph(s)
    private val multi=single.withGlyph(s.copy(variantId="two",width=54f)).withGlyph(s.copy(variantId="three",width=51f))

    private fun fixed(body:String,advance:Float):DocumentContent {
        val page=TextPage(550f,730f,body,body.mapIndexed { i,_ -> Anchor(i,40f+advance*i,50f,16f,advance,0f,.7f) })
        val layout=TextLayout(listOf(page))
        return DocumentContent(body=body,originalLayout=Base64.getEncoder().encodeToString(layout.pack()),
            naturalness=.8f,renderVersion=2)
    }

    @Test fun v3RhythmAndAnchors() {
        val d=fixed("s".repeat(22),9f).copy(renderVersion=3)
        fun page(doc:DocumentContent)=engine.layout(doc,multi).pages.single()
        val p=page(d)
        assertTrue(p.fitNotes.none { it.overflow })
        assertEquals(p,page(DocumentContent.fromJson(d.toJson())))
        assertNotEquals(p,page(d.copy(seed=97)))
        assertTrue(p.letters.map { it.baseline }.distinct().size>10)
        assertTrue(p.letters.zipWithNext().all { (a,b) -> kotlin.math.abs(a.baseline-b.baseline)<.16f })
        assertTrue(page(d.copy(naturalness=0f)).letters.all { it.baseline==50f && it.pose==Pose() })
        assertTrue(page(fixed("sss",3f).copy(renderVersion=3)).fitNotes.any { it.overflow })
    }

    @Test fun v3PrefersConfirmedNeighboursAndFitsBeforeJoining() {
        val word="ass"
        val forms=WordForms(word,"de")
        val interior=s.inWord(word,1)
        val options=listOf(s.inWord("ast",1),interior,s.inWord(word,2))
        assertEquals(listOf(interior),forms.contextual(options,1))
        assertEquals(listOf(options.last()),forms.contextual(options,2))
        val d=fixed("ss",8f).copy(renderVersion=3)
        fun letters(width:Float)=engine.layout(d,single.copy(joins=mapOf("ss" to
            listOf(s.copy(width=width,variantId="pair"))))).pages.single().letters
        assertEquals(listOf("ss"),letters(96f).map { it.value })
        assertEquals(listOf("s","s"),letters(270f).map { it.value })
        val both=single.copy(joins=mapOf("ss" to listOf(s.copy(width=270f,variantId="large"),
            s.copy(width=96f,variantId="fits"))))
        assertEquals("fits",engine.layout(d,both).pages.single().letters.single().glyph!!.variantId)
    }

    @Test fun v3KeepsMissingDigitsInsideNumber() {
        val d=fixed("19:30",9f).copy(renderVersion=3)
        val profile="1:30".fold(HandwritingProfile.create("digits")) { p,ch ->
            p.withGlyph(s.copy(unicode=ch.code,characterId=Glyph.idFor(ch),variantId=ch.toString()))
        }
        val paper=engine.layout(d,profile)
        assertEquals(setOf("9"),paper.missing)
        val page=paper.pages.single()
        assertTrue(page.fitNotes.none { it.overflow })
        assertEquals(d.body,page.letters.joinToString("") { it.value })
        val fallback=page.letters[1]
        assertEquals(Origin.FALLBACK,fallback.glyph.origin)
        assertTrue(fallback.x+fallback.advance<page.letters[2].x)
    }

    @Test fun reloadAndShuffleBothModes() {
        val text="s".repeat(36)
        for(p in listOf(single,multi)) for(d in listOf(fixed(text,9f),DocumentContent(body="$text\n$text",renderVersion=2,naturalness=.8f))) {
            fun letters(doc:DocumentContent)=engine.layout(doc,p).pages.flatMap { it.letters }
            val run=letters(d)
            assertEquals(run,letters(DocumentContent.fromJson(d.toJson())))
            assertNotEquals(run,letters(d.copy(seed=874576345L)))
            assertTrue(run.map { it.pose }.distinct().size>12)
            if (p==multi) assertEquals(3,run.map { it.glyph!!.variantId }.distinct().size)
            if (d.originalLayout==null) assertNotEquals(run.take(36).map { it.pose },run.drop(36).map { it.pose })
            else assertTrue(run.all { it.fitted!=null && it.fitted!!>0f })
        }
    }

    @Test fun safeSpacingAndOverflow() {
        val text="s".repeat(60)
        val d=fixed(text,5f)
        fun page(doc:DocumentContent)=engine.layout(doc,single).pages.single()
        assertTrue(page(d).fitNotes.any { it.overflow })
        val smaller=page(d.copy(originalScale=.65f))
        assertFalse(smaller.fitNotes.any { it.overflow })
        for ((a,b) in smaller.letters.zipWithNext()) {
            assertTrue(a.x+s.width*a.fitted!!*a.pose.width*a.widthFit<=b.x+.001f)
        }
        val roomy=page(fixed(text,8f))
        assertTrue(roomy.letters.all { kotlin.math.abs(it.fitted!!-.112f)<.0001f })
        assertTrue(roomy.letters.last().x+52*roomy.letters.last().fitted!!*roomy.letters.last().pose.width*roomy.letters.last().widthFit<=520.01f)
    }

    @Test fun sentenceAcrossPdfPages() {
        val pages=listOf("s", "s.", "s").map {
            TextPage(300f,300f,it,listOf(Anchor(0,40f,40f,16f,10f,0f,.7f)))
        }
        val layout=TextLayout(pages)
        val doc=DocumentContent(body=layout.body,renderVersion=2,
            originalLayout=Base64.getEncoder().encodeToString(layout.pack()))
        val profile=single.withGlyph(s.copy(variantId="sentence",wordForm="sentence"))
        assertEquals(listOf("sentence","one","sentence"),
            engine.layout(doc,profile).pages.map { it.letters.single().glyph!!.variantId })
    }

    @Test fun adjacentLines() {
        for(angle in listOf(0f,90f)) {
            fun layout(pitch:Float):PaperPage {
                val page=TextPage(300f,300f,"s\ns",listOf(
                    Anchor(0,40f,40f,16f,10f,angle,.7f),
                    Anchor(2,if(angle==0f) 40f else 40f-pitch,if(angle==0f) 40f+pitch else 40f,16f,10f,angle,.7f)))
                val doc=DocumentContent(body=page.text,renderVersion=2,naturalness=.8f,
                    originalLayout=Base64.getEncoder().encodeToString(TextLayout(listOf(page)).pack()))
                return engine.layout(doc,single).pages.single()
            }
            assertTrue(layout(5f).fitNotes.any { it.overflow })
            assertFalse(layout(14f).fitNotes.any { it.overflow })
        }
    }

    @Test fun contextAndIdentity() {
        val text="So sieht es aus. So schreibe ich. „So ist es!“ z. B. Sofia\nschreibt 1.25 Seiten."
        val forms=WordForms(text,"de")
        assertEquals("sentence",forms.context(0))
        assertEquals("sentence",forms.context(text.indexOf("So schreibe")))
        assertEquals("sentence",forms.context(text.indexOf("So ist")))
        assertEquals("start",forms.context(text.indexOf("Sofia")))
        assertEquals("start",forms.context(text.indexOf("schreibt")))
        assertEquals("middle",forms.context(text.indexOf("ieht")))
        assertEquals("end",forms.context(text.indexOf("aus")+2))
        val english="Dr. Smith uses e.g. salt. “Some more?”"
        assertEquals("start",WordForms(english,"en").context(english.indexOf("Smith")))
        assertEquals("start",WordForms(english,"en").context(english.indexOf("salt")))
        val p=single.withGlyph(s.copy(wordForm="start",variantId="start"))
        val paper=engine.layout(DocumentContent(body=text,renderVersion=2),p)
        val run=paper.pages.flatMap { it.letters }
        assertEquals(text.filterNot { it.isWhitespace() },run.joinToString("") { it.value })
        assertTrue("S" in paper.missing)
        assertEquals("start",run.first { it.value=="s" }.glyph!!.variantId)
        assertEquals("one",run.filter { it.value=="s" }[1].glyph!!.variantId)
    }
}
