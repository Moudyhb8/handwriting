package com.handscript.app

import android.graphics.*
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.document.sample.*
import com.handscript.app.document.pdf.*
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.handwriting.model.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import java.io.File
import org.junit.Test
import org.junit.Assert.*

class NotesTest {
    @Test fun confirmMathSymbolFromNotes() {
        val width=40
        val height=12
        // Locate and crop the operator in a whole page, including a notebook rule.
        val page=Bitmap.createBitmap(220,120,Bitmap.Config.ARGB_8888)
        val tile=try {
            page.eraseColor(Color.WHITE)
            val canvas=Canvas(page)
            val pen=Paint().apply { color=Color.BLACK }
            canvas.drawRect(0f,92f,220f,94f,pen)
            canvas.drawRect(50f,50f,90f,53f,pen)
            canvas.drawRect(50f,56f,90f,59f,pen)
            Notebook.lines(page,1).single()
        } finally { page.recycle() }
        assertFalse(tile.plausibleFor("m"))
        assertTrue(tile.plausibleFor("="))
        assertTrue(validLabel("√") && validLabel("π") && !validLabel("√2") && !validLabel("2=2"))
        val profile=HandwritingProfile.create("Math").learn("=",tile.sample("="))
        assertEquals(setOf('='),profile.coverage().real)
        assertFalse(profile.coverage().text)
        assertNotNull(profile.variantsFor('=').single().maskPng)
        assertFalse(NoteLine(1,width,height,ByteArray(width*height)).plausibleFor("="))
    }

    private val context=InstrumentationRegistry.getInstrumentation().targetContext
    private val dir=File(context.cacheDir,"exports").apply { mkdirs() }
    private fun uri(file:File)=FileProvider.getUriForFile(context,context.packageName+".fileprovider",file)

    @Test fun linesToPersonalPdf()=runBlocking {
        val file=File(dir,"notebook.pdf")
        val paint=Paint().apply { color=Color.BLACK; strokeWidth=4f; style=Paint.Style.STROKE }
        val doc=PdfDocument()
        try {
            repeat(3) { i ->
                val page=doc.startPage(PdfDocument.PageInfo.Builder(500,700,i+1).create())
                for(y in listOf(100f,200f)) {
                    page.canvas.drawOval(40f,y,58f,y+25f,paint)
                    page.canvas.drawOval(68f,y,86f,y+25f,paint)
                    page.canvas.drawLine(130f,y,140f,y+25f,paint)
                    page.canvas.drawLine(140f,y+25f,150f,y,paint)
                }
                doc.finishPage(page)
            }
            file.outputStream().use { doc.writeTo(it) }
        } finally { doc.close() }
        val lines=Notebook.read(context,PdfInput(context),uri(file)) { _,_-> }
        assertEquals(listOf(1,1,2,2,3,3),lines.map { it.page })
        val row=lines.first()
        assertTrue(row.regions(count=9).isEmpty())
        val tiles=row.regions().map { row.crop(it)!! }
        assertEquals(2,tiles.size)
        assertEquals(2,tiles.first().isolated("oo").size)
        assertTrue(tiles.last().isolated("ei").isEmpty())
        val separated=NoteLine(1,60,20,ByteArray(60*20) { i -> if(i%15<8) -1 else 0 })
        assertEquals(listOf("sch","ch"),separated.connections("schu").map { it.first })
        assertTrue(separated.connections("steht").isEmpty())
        val o=tiles[0].separated().first()
        val known=HandwritingProfile.create("letters").learn("o",o.sample("o"))
        assertEquals("oo",NoteMatch(known).suggest(tiles[0]))
        val a=HandwritingProfile.create("Notes").learn("oo",tiles[0].sample("oo"))
            .learn("v",tiles[1].sample("v"))
        assertEquals("oo v",NoteMatch(a).suggest(lines.last()))
        assertNull(NoteMatch(a.learn("xx",tiles[0].sample("xx"))).suggest(row))
        val guesses=LetterDrafts.create(context,a,setOf("v","z","Ö","!","√"))
        assertEquals(setOf("z","Ö","!","√"),guesses.keys)
        assertTrue(guesses.values.all { it.origin==Origin.ESTIMATE && !it.isFallback })
        val p=a.copy(approximations=guesses)
        val d=DocumentContent(body="oo v zÖ",renderVersion=2,naturalness=.8f)
        val paper=preparePaper(d,p)
        assertTrue(paper.missing.isEmpty())
        assertEquals(listOf("oo","v","z","Ö"),paper.pages.single().letters.map { it.value })
        val loaded=Json.decodeFromString<HandwritingProfile>(Json.encodeToString(p))
        assertEquals(paper.pages,preparePaper(d,loaded).pages)
        val output=PaperPainter(paper,context).export(dir) { _,_-> }
        PdfInput(context).open(uri(output)) { _,pdf -> assertEquals(1,pdf.pageCount) }
        output.delete()
        file.delete()
        Unit
    }
}
