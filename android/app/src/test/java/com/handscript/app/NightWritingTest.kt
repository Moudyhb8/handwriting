package com.handscript.app

import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.Ink
import com.handscript.app.document.sample.Quality
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*
import org.junit.Assert.*
import org.junit.Test
import java.util.Base64

class NightWritingTest {
    @Test fun brokenZeroIsDifferentFromAClosedCounter() {
        fun zero(gap:Boolean) = Ink(ByteArray(1200) { i ->
            val x=i%30
            val y=i/30
            if ((x in 4..25 && y in 4..35) || (gap && x<5 && y in 16..18)) 0 else -1
        },0,0,30,40,Quality.OK)
        assertTrue(OpticalInk.hasCounter(zero(false)))
        assertFalse(OpticalInk.hasCounter(zero(true)))
    }

    @Test fun repeatedIsolatedLettersKeepRealAlternativesAndAvoidTripletCycles() {
        val forms = WordForms("n ".repeat(10),"de")
        val variants = listOf("start","middle","end").map { s.copy(wordForm=it,variantId=it) }
        fun render(seed:Long):List<String> {
            val style=NaturalWriting(multi,.88f)
            return (0 until 20 step 2).map { style.select(forms.contextual(variants,it),seed,it).variantId }
        }
        val run=render(81427)
        assertEquals(run,render(81427))
        assertEquals(3,run.distinct().size)
        assertTrue(run.zipWithNext().none { it.first==it.second })
        assertNotEquals(run.take(6),run.drop(3).take(6))
    }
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

    @Test fun independentBackgroundKeepsOriginalFormat() {
        val d=fixed("ssss",10f).copy(renderVersion=4,pageBackground="LINED",followRuling=false)
        val original=engine.layout(d,multi)
        assertEquals("BLANK",original.originalBackground.name)
        for(bg in PageBackground.entries) {
            val saved=DocumentContent.fromJson(d.copy(originalBackground=bg.name).toJson())
            val current=engine.layout(saved,multi)
            assertEquals(bg,current.originalBackground)
            assertEquals(original.pages,current.pages)
            assertEquals("LINED",engine.layout(saved.copy(newPaper=true),multi).config.background.name)
        }
    }

    @Test fun secondLineUsesNextClearRule() {
        val anchors=listOf(40f,40f,60f,60f,80f,80f).mapIndexed { i,y ->
            Anchor(i,40f+10*(i%2),y,12f,10f,0f,.72f)
        }
        val text=TextPage(300f,310f,"ssssss",anchors)
        val d=DocumentContent(body=text.text,renderVersion=4,naturalness=1f,originalBackground="SQUARED",
            originalLayout=Base64.getEncoder().encodeToString(TextLayout(listOf(text)).pack()))
        val p=engine.layout(d,multi).pages.single()
        val grid=PageBackground.SQUARED
        assertTrue(p.fitNotes.isEmpty())
        assertEquals(3,p.letters.map { it.baseline }.distinct().size)
        for(pair in p.letters.chunked(2)) {
            assertEquals(pair[0].baseline,pair[1].baseline,0f)
            val line=(pair.first().baseline-grid.firstRule(text.height))/grid.stepPt
            assertEquals(kotlin.math.round(line),line,.0001f)
        }
        val original=engine.layout(d.copy(followRuling=false),multi).pages.single()
        assertTrue(p.letters.first().fitted!!>original.letters.first().fitted!!*1.35f)
        assertEquals(p,engine.layout(DocumentContent.fromJson(d.toJson()),multi).pages.single())
    }

    @Test fun switchesAndRestart() {
        val d=fixed("s".repeat(12),10f).copy(renderVersion=4)
        val options=d.writing
        for(vary in listOf(false,true)) for(tilt in listOf(false,true))
            for(gap in listOf(0,4)) for(flow in listOf(false,true)) for(move in listOf(false,true)) {
                val o=options.copy(vary=vary,tracking=gap,inkflow=flow,movement=move).withTilt(tilt)
                val doc=d.copy(writing=o)
                val paper=engine.layout(doc,multi)
                val ls=paper.pages.single().letters
                assertEquals(paper,engine.layout(DocumentContent.fromJson(doc.toJson()),multi))
                assertEquals(flow,paper.inkflow)
                assertEquals(vary && gap==0 && !tilt,ls.map { it.glyph!!.variantId }.distinct().size>1)
                assertEquals(move && !tilt,ls.any { it.pose.shift!=0f })
                if(tilt) assertTrue(ls.all { kotlin.math.abs(it.pose.shear)<=.063f })
                assertEquals(vary,o.withTilt(false).copy(tracking=0).rotating)
            }
        val normal=engine.layout(d,multi).pages.single().letters
        assertTrue(normal.zipWithNext().all { (a,b) -> a.x+a.advance<b.x })
    }

    @Test fun wrapOnlyInsideCellAndRetainGrid() {
        val text="ssss ssss\ns"
        val grid=Grid(listOf(10f,70f,130f),listOf(10f,34f,58f))
        val anchors=text.indices.filter { !text[it].isWhitespace() }.map {
            Anchor(it,if(it==10) 80f else 16f+it*5f,if(it==10) 50f else 26f,16f,5f,0f,.7f)
        }
        val source=TextPage(160f,150f,text,anchors,listOf(grid))
        val packed=TextLayout(listOf(source)).pack()
        assertEquals(source,TextLayout.unpack(packed).pages.single())
        val d=DocumentContent(body=text,renderVersion=4,originalLayout=Base64.getEncoder().encodeToString(packed))
        val page=engine.layout(d,single).pages.single()
        assertTrue(page.fitNotes.toString(),page.fitNotes.none { it.overflow })
        val layout=page.source!!.grids.single()
        assertTrue(layout.ys[1]>34)
        assertTrue(page.letters.take(8).all { it.x+it.advance<70 && it.baseline<layout.ys[1] })
        assertTrue(page.letters.last().baseline>layout.ys[1])
        assertEquals(2,page.letters.take(8).map { it.baseline }.distinct().size)
    }

    @Test fun portableProfileKeepsPenTapsAlongsideTheStem() {
        fun read(strokes:String) = TraceProfile.read("""{"format":"handwriting/1","name":"local",
            "slant":0,"gap":7,"space":40,"pen":9,"forms":[{"label":"i","sample":1,
            "estimated":false,"word":"in","index":0,"baseline":95,"strokes":[$strokes]}]}""".byteInputStream())
        val profile = read("[11,1,1],[9,28,1,7,93,1]")
        val glyph = profile.variantsFor('i').single()
        assertTrue(glyph.usableSample)
        assertEquals(listOf(1,2),glyph.strokes.map { it.points.size })
        assertEquals(0f,glyph.strokes.first().points.single().y,0f)
        assertEquals(94f,glyph.baseline,0f)
        assertEquals("n",glyph.nextLetter)
        for (invalid in listOf("[11,1,1],[10,50,1]","[],[9,28,1,7,93,1]","[11,1],[9,28,1,7,93,1]")) {
            assertTrue(runCatching { read(invalid) }.isFailure)
        }
    }

    @Test fun profileLimits() {
        val sample="""{"format":"handwriting/1","name":"local","slant":0,"gap":7,"space":40,"pen":9,
            "forms":[{"label":"s","sample":1,"estimated":false,"word":"sun","index":0,
            "baseline":61,"strokes":[[0,0,1,44,55,1]]}]}"""
        fun decode(s:String)=TraceProfile.read(s.byteInputStream())
        val p=decode(sample)
        assertNotEquals(p.id,decode(sample).id)
        assertEquals("u",p.variantsFor('s').single().nextLetter)
        for(bad in listOf(sample.replace("44,55","44,99999"),sample.replace("sun","six".reversed()),
            sample.replace("handwriting/1","handwriting/9")," ".repeat(1048577)))
            assertTrue(runCatching { decode(bad) }.isFailure)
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
        assertTrue(paper.missing.isEmpty())
        val page=paper.pages.single()
        assertTrue(page.fitNotes.none { it.overflow })
        assertEquals(d.body,page.letters.joinToString("") { it.value })
        val estimated=page.letters[1]
        assertEquals("9", estimated.value)
        assertEquals(Origin.ESTIMATE,estimated.glyph.origin)
        assertTrue(estimated.x<page.letters[2].x)
        assertTrue(estimated.glyph!!.strokes.isNotEmpty() || estimated.glyph!!.maskPng!=null)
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
        assertTrue(paper.missing.isEmpty())
        assertEquals(Origin.ESTIMATE, run.first { it.value=="S" }.glyph.origin)
        assertEquals("start",run.first { it.value=="s" }.glyph!!.variantId)
        assertEquals("one",run.filter { it.value=="s" }[1].glyph!!.variantId)
    }
}
