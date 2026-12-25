package com.handscript.app

import android.graphics.*
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.handwriting.model.*
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.Base64
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class ProfilePdfTest {
    private val instrumentation=InstrumentationRegistry.getInstrumentation()
    private val context=instrumentation.targetContext
    private val dir=File(context.cacheDir,"exports").apply { mkdirs() }
    private val input=PdfInput(context)
    private fun uri(file:File)=FileProvider.getUriForFile(context,context.packageName+".fileprovider",file)
    private suspend fun sheet(book:Workbook,include:(Char)->Boolean):List<Glyph> {
        val file=File(dir,"sheet-test.pdf")
        file.outputStream().use { out ->
            CompactSheet.write(out,book) { c,i ->
                val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize=33f; textAlign=Paint.Align.CENTER }
                for(cell in CompactSheet.cells(i)) if(include(cell.char))
                    c.drawText(cell.char.toString(),cell.x+cell.w/2f,cell.y+cell.baseline,pen)
            }
        }
        return try { input.samples(uri(file)) { _,_-> }.mapNotNull { it.glyph } }
            finally { file.delete() }
    }

    @Test fun extendAndEstimate()=runBlocking {
        val german=sheet(Workbook.FULL) { it.isLetter() && it !in "äq" && it in CompactSheet.LOWER+CompactSheet.UPPER }
        val original=HandwritingProfile.create("A").addSamples(german)
        assertTrue(original.usable())
        val p=LetterDrafts.complete(context,original)
        assertEquals("personal-umlaut",p.approximations["ä"]?.source)
        assertEquals(Origin.ESTIMATE,p.approximations["q"].origin)
        assertEquals(Origin.ESTIMATE,p.approximations["√"]?.origin)
        assertFalse(p.approximations["√"]!!.isFallback)
        val enriched=p.addSamples(sheet(Workbook.MATH) { true })
        assertTrue(enriched.hasCharacter('√'))
        assertEquals(original.variantsFor('a'),enriched.variantsFor('a'))
        val doc=DocumentContent(body="äq√",renderVersion=2)
        val paper=preparePaper(doc,enriched)
        assertEquals(listOf(Origin.ESTIMATE,Origin.ESTIMATE,Origin.SAMPLE),
            paper.pages.single().letters.map { it.glyph.origin })
        val file=PaperPainter(paper).export(dir) { _,_-> }
        assertTrue(file.length()>300)
        file.delete()
        val own=enriched.addSamples(sheet(Workbook.FULL) { it=='ä' })
        assertEquals(Origin.SAMPLE,preparePaper(doc,own).pages.first().letters.first().glyph.origin)
        assertFalse(own.approximations.containsKey("ä"))
        Unit
    }

    @Test fun freeNotesRequireDifferentSeparableLetters() {
        val label="abcdefghi"
        val image=Bitmap.createBitmap(700,300,Bitmap.Config.ARGB_8888)
        image.eraseColor(Color.WHITE)
        val c=Canvas(image)
        val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize=40f }
        label.forEachIndexed { i,ch -> c.drawText(ch.toString(),20f+42*i,80f,pen) }
        val row=Notebook.lines(image,1).single()
        val samples=row.isolated(label).filter { it.second.plausibleLetter() }
        val p=HandwritingProfile.create("free")
        assertTrue(p.addSamples(samples.map { (ch,tile) -> tile.sample(ch) }).usable())
        assertFalse(p.addSamples(samples.map { it.second.sample("s") }).usable())
        assertTrue(row.isolated("abcd").isEmpty())
        c.drawLine(18f,70f,400f,70f,pen.apply { strokeWidth=6f })
        assertTrue(Notebook.lines(image,1).single().isolated(label).isEmpty())
        image.recycle()
    }

    @Test fun keepSourceForBothModes()=runBlocking {
        val profile=HandwritingProfile.create("Example").addSamples(sheet(Workbook.FULL) { true })
        val id=UUID.randomUUID().toString()
        val file=File(dir,"layers-test.pdf")
        instrumentation.context.assets.open("layers.pdf").use { src -> file.outputStream().use { src.copyTo(it) } }
        try {
            val (layout,status)=input.layered(uri(file),id) { _,_-> }
            val doc=DocumentContent(body=layout.body,pageKinds=status,originalLayout=Base64.getEncoder().encodeToString(layout.pack()),
                layerId=id,originalScale=.65f,renderVersion=2,inkArgb=0xff204198.toInt(),pageBackground="SQUARED")
            for(flow in listOf(false,true)) {
                val restored=DocumentContent.fromJson(doc.copy(newPaper=flow).toJson())
                val page=preparePaper(restored,profile)
                assertEquals(if(flow) null else id,page.layerId)
                assertEquals(if(flow) 1 else layout.pages.size,page.pages.size)
                assertEquals(doc.inkArgb,page.inkArgb)
                assertTrue(page.pages.flatMap { it.fitNotes }.none { it.overflow })
                val exported=PaperPainter(page,context).export(dir) { _,_-> }
                input.open(uri(exported)) { _,pdf -> assertEquals(page.pages.size,pdf.pageCount) }
                exported.delete()
            }
        } finally { file.delete();layerFile(context,id).delete() }
        Unit
    }
}
