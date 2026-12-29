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

    @Test fun focusedWorkbookKeepsSlotIdentity() = runBlocking {
        val known=CompactSheet.alphabet.toSet()-setOf('n','Q')
        val missing=CompactSheet.missingFor(Workbook.FULL,known)
        assertEquals(setOf('n','Q'),missing)
        assertEquals(listOf(1),CompactSheet.pagesFor(Workbook.FULL,setOf('Q')))
        // A remaining symbol must be offered even after all frequent letters are known.
        assertEquals(setOf('€'),CompactSheet.missingFor(Workbook.FULL,CompactSheet.alphabet.toSet()-'€'))
        assertTrue(CompactSheet.missingFor(Workbook.QUICK,CompactSheet.sets.first().toSet()).isEmpty())
        val file=File(dir,"focused-roundtrip.pdf")
        file.outputStream().use { out ->
            CompactSheet.write(out,Workbook.FULL,missing) { canvas,page ->
                val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize=32f; textAlign=Paint.Align.CENTER }
                for(cell in CompactSheet.cells(page).filter { it.char in missing })
                    canvas.drawText(cell.char.toString(),cell.x+cell.w/2f,cell.y+cell.baseline,pen)
            }
        }
        val fields=input.samples(uri(file)) { _,_-> }
        assertEquals(missing,fields.filter { it.quality==Quality.OK }.map { it.char }.toSet())
        assertTrue(fields.filter { it.char !in missing }.all { it.quality==Quality.EMPTY })
    }

    private suspend fun compareExports(profile: HandwritingProfile) {
        val s="s".repeat(32)
        val free=DocumentContent(body=s,renderVersion=2,sizePt=20f,naturalness=.8f)
        val anchors=s.indices.map { Anchor(it,20f+it*14,60f,18f,14f,0f,.72f) }
        val layout=TextLayout(listOf(TextPage(500f,180f,s,anchors)))
        val fixed=free.copy(originalLayout=java.util.Base64.getEncoder().encodeToString(layout.pack()))
        suspend fun rendered(d:DocumentContent):Bitmap {
            val paper=preparePaper(d,profile)
            val letters=paper.pages.single().letters
            assertEquals(32,letters.size)
            assertEquals(profile.variantsFor('s').size,letters.map { it.glyph!!.variantId }.distinct().size)
            val file=PaperPainter(paper).export(dir) { _,_-> }
            try {
                return input.open(uri(file)) { _,pdf ->
                    pdf.openPage(0).use { page ->
                        Bitmap.createBitmap(page.width,page.height,Bitmap.Config.ARGB_8888).also {
                            it.eraseColor(Color.WHITE)
                            page.render(it,null,null,1)
                        }
                    }
                }
            } finally { file.delete() }
        }
        for (d in listOf(free,fixed)) {
            val first=rendered(d)
            val second=rendered(DocumentContent.fromJson(d.toJson()))
            val changed=rendered(d.copy(seed=97L))
            assertTrue(first.sameAs(second))
            assertFalse(first.sameAs(changed))
            listOf(first,second,changed).forEach { it.recycle() }
        }
    }

    @Test fun demo() = runBlocking {
        val file=File(dir,"Demo.pdf")
        writeDemoSheet(context,file)
        val fields=input.samples(uri(file)) { _,_-> }
        val p=HandwritingProfile.create("Demo").addSamples(fields.mapNotNull { it.glyph })
        assertEquals(3,p.variantsFor('s').size)
        val doc=DocumentContent(body="so sieht es aus   ssssss\nso sieht es aus   ssssss\n\n√(9) + 2² = 7",sizePt=20f,naturalness=1f)
        val paper=preparePaper(doc,p)
        assertTrue("missing "+paper.missing,paper.missing.isEmpty())
        val result=PaperPainter(paper).export(dir) { _,_-> }
        result.copyTo(File(dir,"Varianten.pdf"),true)
        compareExports(p)
        compareExports(HandwritingProfile.create("Single").withGlyph(p.variantsFor('s').first()))
        Unit
    }
}

internal fun writeDemoSheet(context:android.content.Context,file:File) {
    val font=Typeface.createFromAsset(context.assets,"fonts/caveat.ttf")
    file.outputStream().use { out ->
        CompactSheet.write(out,Workbook.FULL) { c,i ->
            val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign=Paint.Align.CENTER }
            for ((index,cell) in CompactSheet.cells(i).withIndex()) {
                pen.typeface=if ((cell.char.isLetterOrDigit() || cell.char in ":.,;?!") && cell.char !in CompactSheet.MORE) font else Typeface.DEFAULT
                pen.textSize=if (pen.typeface==font) 42f else 32f
                pen.textSkewX=if (i==0 && index==30) -.12f else if (i==0 && index==31) .1f else 0f
                c.drawText(cell.char.toString(),cell.x+cell.w/2f,cell.y+cell.baseline,pen)
            }
        }
    }
}
