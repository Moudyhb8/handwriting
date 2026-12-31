package com.handscript.app

import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*
import java.util.Base64
import org.junit.Assert.*
import org.junit.Test

class PdfOnlyTest {
    private val engine=HandwritingEngine()
    private val p=HandwritingProfile.create("sample")
    private fun columns(rows:List<Pair<String,String>>):TextPage {
        val text=StringBuilder()
        val anchors=mutableListOf<Anchor>()
        rows.forEachIndexed { index,row ->
            if(index>0) text.append('\n')
            for((col,str) in row.toList().withIndex()) {
                if(col==1) text.append(' ')
                str.forEachIndexed { x,ch ->
                    anchors+=Anchor(text.length,25f+col*290f+7f*x,45f+24f*index,12f,7f,0f,.7f)
                    text.append(ch)
                }
            }
        }
        return TextPage(595f,842f,text.toString(),anchors)
    }
    private fun source(page:TextPage) = DocumentContent(body=page.text,renderVersion=2,
        originalLayout=Base64.getEncoder().encodeToString(TextLayout(listOf(page)).pack()))

    @Test fun preservedTextDoesNotBlockMathOnlyProfile() {
        val pages=TextLayout(listOf("sin(0) = 0","Wörter im Original").map { TextPage(595f,842f,it,emptyList()) })
        val profile=com.handscript.app.handwriting.model.HandwritingProfile.create("Math")
        val doc=DocumentContent(body=pages.body,originalLayout=Base64.getEncoder().encodeToString(pages.pack()),
            pageKinds=listOf("text","clip"))
        assertFalse(com.handscript.app.presentation.studio.Draft("1",doc,profile).needsLetters)
        assertTrue(com.handscript.app.presentation.studio.Draft("2",doc.copy(pageKinds=listOf("text","mixed")),profile).needsLetters)
    }

    @Test fun columnsAndTables() {
        val rows=(1..4).map { "LinkeSeite$it" to "RechteSeite$it" }
        val page=columns(rows)
        assertEquals((rows.map { it.first }+rows.map { it.second }).joinToString("\n"),page.readingText())
        val table=columns((1..4).map { "Wert$it" to "100$it" })
        assertEquals(table.text,table.readingText())
        val d=source(page)
        val fixed=engine.layout(d,p)
        val flow=engine.layout(d.copy(newPaper=true),p)
        assertEquals(page.anchors,fixed.pages.first().letters.map { it.anchor })
        assertEquals(page.readingText().replace("\n",""),flow.pages.single().letters.joinToString("") { it.value })
        assertEquals(fixed.pages,engine.layout(DocumentContent.fromJson(d.copy(newPaper=true).toJson()).copy(newPaper=false),p).pages)
    }

    @Test fun mathNeverSubstitutesAnotherSymbol() {
        val txt="a²+√9≠A"
        val anchors=txt.indices.map { i -> Anchor(i,10f+12*i,if(i==1) 23f else 30f,if(i==1) 8f else 14f,12f,0f,.7f) }
        val d=source(TextPage(300f,160f,txt,anchors))
        val paper=engine.layout(d,p)
        assertEquals(anchors,paper.pages.first().letters.map { it.anchor })
        assertEquals(txt.map { it.toString() }.toSet(),paper.missing)
        assertTrue(paper.pages.first().letters.all { it.glyph.origin==Origin.FALLBACK })
    }

    @Test fun onlyExplicitAndFullyMappedMathIsRebuilt() {
        val symbols="x21+".fold(p) { current,ch ->
            val sample=writtenForm("x",listOf(Stroke(listOf(StrokePoint(0f,0f,0),StrokePoint(9f,16f,1)))))
            current.withGlyph(sample.copy(characterId=Glyph.idFor(ch),unicode=ch.code))
        }
        val text="""\[x^{2}+\frac{1}{2}\]"""
        val original=source(TextPage(300f,160f,text,text.indices.map { i ->
            Anchor(i,10f+9*i,30f,12f,9f,0f,.7f)
        }))
        assertNull(engine.layout(original,symbols).pages.single().formula)
        val d=original.copy(newPaper=true)
        val page=engine.layout(d,symbols).pages.single()
        assertTrue(page.letters.isEmpty())
        assertEquals("x2+12",page.formula!!.glyphs.joinToString("") { it.character })
        assertTrue(page.formula!!.structuralStrokes.isNotEmpty())
        assertEquals(text,engine.layout(d,p).pages.single().letters.joinToString("") { it.value })
    }

    @Test fun proseNeedsLettersEvenWithAReadyMathProfile() {
        val math=Coverage("012345+√".toSet())
        assertTrue(math.fits(requiresLetters("√(9) + 2² = 7")))
        assertTrue(math.fits(requiresLetters("x + y = 8")))
        assertFalse(math.fits(requiresLetters("Ich schreibe.")))
        assertFalse(math.fits(requiresLetters("7+1=8\nDas Ergebnis")))
        assertFalse(Coverage("a".toSet()).fits(true))
        assertTrue(Coverage("abcdefgh".toSet()).fits(true))
    }

    @Test fun namedFunctionsAndWorksheets() {
        for(line in listOf("sin(x) + cos(y) = 2","log_2(8)","ln x", "max(a,b)", "sqrt(9)","tan(π)")) {
            assertFalse(line,requiresLetters(line))
        }
        for(line in listOf("Aufgabe 1", "sin(x)\nBerechne y", "log in", "Sinn + 2", "Text")) {
            assertTrue(line,requiresLetters(line))
        }
    }

    @Test fun expiredGrantPreventsOpeningAndInterruptsPdfCopy() {
        val source = java.io.File.createTempFile("test", ".pdf")
        try {
            source.writeBytes(ByteArray(DEFAULT_BUFFER_SIZE * 3))
            val out = java.io.ByteArrayOutputStream()
            val denied = { throw java.util.concurrent.CancellationException("Session expired") }
            assertThrows(java.util.concurrent.CancellationException::class.java) {
                com.handscript.app.presentation.studio.writeExport(source, denied) {
                    error("Locked output was opened")
                }
            }
            assertThrows(java.util.concurrent.CancellationException::class.java) {
                com.handscript.app.presentation.studio.writeExport(source, {
                    if (out.size() > 0) denied()
                }) { out }
            }
            assertEquals(DEFAULT_BUFFER_SIZE, out.size())
        } finally { source.delete() }
    }

    @Test fun failedExportTargetPreservesSourceAndPermitsRetry() {
        val source=java.io.File.createTempFile("out",".pdf")
        try {
            source.writeText("%PDF-example")
            assertThrows(java.io.IOException::class.java) {
                com.handscript.app.presentation.studio.writeExport(source) {
                    object:java.io.OutputStream() {
                        override fun write(b:Int) { throw java.io.IOException() }
                    }
                }
            }
            val retry=java.io.ByteArrayOutputStream()
            com.handscript.app.presentation.studio.writeExport(source) { retry }
            assertEquals("%PDF-example",retry.toString())
        } finally { source.delete() }
    }

    @Test fun priorDocumentAndReadiness() {
        val legacy=DocumentContent.fromJson("""{"body":"Archiv","seed":44}""")
        assertFalse(legacy.newPaper)
        assertEquals("Archiv",engine.layout(legacy,p).pages.first().letters.joinToString("") { it.value })
        assertFalse(Coverage("ssssssssssss".toSet()).ready)
        assertTrue(Coverage("012345+√".toSet()).ready)
        assertFalse(Coverage("0123456789".toSet()).ready)
    }
}
