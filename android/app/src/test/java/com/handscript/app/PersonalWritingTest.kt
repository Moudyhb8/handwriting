package com.handscript.app

import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Test
import java.util.Base64

class PersonalWritingTest {
    private val engine=HandwritingEngine()
    private fun shape(s:String,w:Float=12f)=writtenForm(s,listOf(Stroke(listOf(StrokePoint(0f,0f,0),StrokePoint(w,20f,3)))))
    private val p=HandwritingProfile.create("notes").learn("sch",shape("sch"),true)
        .learn("ch",shape("ch"),true).learn("st",shape("st"),true)
        .learn("ei",shape("ei"),true).learn("schön",shape("schön"))

    @Test fun exactCaseAndLongestConnection() {
        val d=DocumentContent(body="schön, schönste Schule ei st ch",renderVersion=2)
        val paper=engine.layout(d,p)
        assertEquals(listOf("schön",",","sch","ö","n","st","e","S","ch","u","l","e","ei","st","ch"),
            paper.pages.single().letters.map { it.value })
        assertTrue(paper.missing.isEmpty())
        assertEquals(Origin.ESTIMATE, paper.pages.single().letters.first { it.value=="S" }.glyph.origin)
        assertEquals(Origin.SAMPLE, paper.pages.single().letters.first { it.value=="schön" }.glyph.origin)
        assertTrue(engine.layout(d.copy(renderVersion=1),p).pages.single().letters.all { it.value.length==1 })
    }
    @Test fun replaceAndRoundTrip() {
        val a=p.learn("schön",shape("schön",15f))
        val b=a.learn("schön",shape("schön",18f),replace=true)
        assertEquals(2,a.words["schön"]!!.size)
        assertEquals(1,b.words["schön"]!!.size)
        assertEquals(b,Json.decodeFromString<HandwritingProfile>(Json.encodeToString(b)))
        val old=Json.decodeFromString<HandwritingProfile>("""{"id":"old","name":"Old"}""")
        assertTrue(old.words.isEmpty() && old.joins.isEmpty() && old.approximations.isEmpty())
        var many=p
        repeat(8) { many=many.learn("ei",shape("ei",5f+it),true) }
        assertEquals(5,many.joins["ei"]!!.size)
    }
    @Test fun rotatedAndSeparatedAnchors() {
        fun run(gap:Float):Paper {
            val text="schön"
            val page=TextPage(300f,400f,text,text.indices.map { i ->
                Anchor(i,40f,40f+i*10f+(if(i>=1) gap else 0f),14f,10f,90f,.7f)
            })
            val d=DocumentContent(body=text,originalLayout=Base64.getEncoder().encodeToString(TextLayout(listOf(page)).pack()),renderVersion=2)
            return engine.layout(d,p)
        }
        val clean=run(0f).pages.single()
        assertEquals(50f,clean.letters.single().advance)
        assertTrue(clean.fitNotes.none { it.overflow })
        assertEquals(listOf("s","ch","ö","n"),run(60f).pages.single().letters.map { it.value })
    }
    @Test fun explicitEstimateYieldsToOwnSample() {
        val estimated=p.copy(approximations=mapOf("z" to shape("z")))
        val d=DocumentContent(body="z",renderVersion=2)
        assertEquals(Origin.ESTIMATE, engine.layout(d,p).pages.first().letters.single().glyph.origin)
        assertTrue(engine.layout(d,p).missing.isEmpty())
        assertTrue(engine.layout(d,estimated).missing.isEmpty())
        val typed=estimated.withGlyph(shape("z",15f))
        assertTrue(typed.approximations.isEmpty())
        assertEquals(typed.variantsFor('z').single(),engine.layout(d,typed).pages.first().letters.single().glyph)
    }
}
