package com.handscript.app

import android.graphics.*
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.document.sample.*
import com.handscript.app.document.pdf.*
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.data.model.DocumentContent
import kotlinx.coroutines.runBlocking
import java.io.File
import org.junit.Test
import org.junit.Assert.*

class CompactTest {
    private val context=InstrumentationRegistry.getInstrumentation().targetContext
    private val dir=File(context.cacheDir,"exports").apply { mkdirs() }
    private val input=PdfInput(context)
    private fun uri(file: File)=FileProvider.getUriForFile(context,context.packageName+".fileprovider",file)

    @Test fun v2RoundTrip() = runBlocking {
        for (book in Workbook.entries) {
            val file=File(dir,book.filename+".pdf")
            file.outputStream().use { CompactSheet.write(it,book) }
            val blank=input.samples(uri(file)) { _,_-> }
            assertEquals(book.pages.sumOf { CompactSheet.cells(it).size },blank.size)
            assertTrue(blank.all { it.quality==Quality.EMPTY })
            val full=File(dir,"filled-"+book.filename+".pdf")
            full.outputStream().use { out ->
                CompactSheet.write(out,book) { c,i ->
                    val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize=33f; textAlign=Paint.Align.CENTER }
                    for (cell in CompactSheet.cells(i))
                        c.drawText(cell.char.toString(),cell.x+cell.w/2f,cell.y+cell.baseline,pen)
                }
            }
            val fields=input.samples(uri(full)) { _,_-> }
            val bad=fields.filter { it.quality!=Quality.OK }
            assertTrue("v2 "+bad.map { it.char to it.quality },bad.isEmpty())
        }
    }

    @Test fun demo() = runBlocking {
        val file=File(dir,"Demo.pdf")
        val font=Typeface.createFromAsset(context.assets,"fonts/caveat.ttf")
        file.outputStream().use { out ->
            CompactSheet.write(out,Workbook.FULL) { c,i ->
                val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign=Paint.Align.CENTER }
                for ((index,cell) in CompactSheet.cells(i).withIndex()) {
                    pen.typeface=if (cell.char.isLetter() && cell.char !in CompactSheet.MORE) font else Typeface.DEFAULT
                    pen.textSize=if (pen.typeface==font) 42f else 32f
                    pen.textSkewX=if (i==0 && index==30) -.12f else if (i==0 && index==31) .1f else 0f
                    c.drawText(cell.char.toString(),cell.x+cell.w/2f,cell.y+cell.baseline,pen)
                }
            }
        }
        val fields=input.samples(uri(file)) { _,_-> }
        val p=HandwritingProfile.create("Demo").addSamples(fields.mapNotNull { it.glyph })
        assertEquals(3,p.variantsFor('s').size)
        val doc=DocumentContent(body="so sieht es aus   ssssss\nso sieht es aus   ssssss\n\n√(9) + 2² = 7",sizePt=20f,naturalness=1f)
        val paper=preparePaper(doc,p)
        assertTrue("missing "+paper.missing,paper.missing.isEmpty())
        val result=PaperPainter(paper).export(dir) { _,_-> }
        result.copyTo(File(dir,"Varianten.pdf"),true)
        Unit
    }
}
