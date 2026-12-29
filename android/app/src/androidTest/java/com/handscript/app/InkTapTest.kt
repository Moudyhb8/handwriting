package com.handscript.app

import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.document.sample.*
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.cos.*
import com.tom_roush.pdfbox.pdmodel.PDDocument
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File

class InkTapTest {
    @Test fun anInkListDotSurvivesOnlyAsPartOfARealLetter() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        PDFBoxResourceLoader.init(context)
        val file = File.createTempFile("ink-taps-", ".pdf", File(context.cacheDir,"exports").apply { mkdirs() })
        try {
            val sheet = ByteArrayOutputStream().also { Sheet.write(it) }
            val i = Sheet.cells(0).first { it.char == 'i' }
            val a = Sheet.cells(0).first { it.char == 'a' }
            fun path(cell: Cell, vararg xy: Int) = COSArray().apply {
                xy.forEachIndexed { index, n ->
                    add(COSFloat(if (index % 2 == 0) cell.x + n.toFloat() else Sheet.HEIGHT - cell.y - n.toFloat()))
                }
            }
            PDDocument.load(sheet.toByteArray()).use { document ->
                val ink = COSDictionary().apply {
                    setName(COSName.TYPE, "Annot")
                    setName(COSName.SUBTYPE, "Ink")
                    setItem(COSName.RECT, path(a, 0, a.h, i.x-a.x+i.w, 0))
                    setItem(COSName.getPDFName("InkList"),COSArray().apply {
                        add(path(i, 76, 80, 74, 103, 78, 123))
                        add(path(i, 78, 57))
                        add(path(a, 48, 41))
                        add(path(a, 73, 97))
                        add(path(i, 24, 42, 30))
                    })
                }
                document.getPage(0).cosObject.setItem(COSName.ANNOTS, COSArray().apply { add(ink) })
                document.save(file)
            }
            val parts = PdfWorker.read(context,file,PdfWorker.INK)
            assertEquals(4,parts.getInt("0"))
            assertArrayEquals(floatArrayOf(i.x+78f,i.y+57f),parts.getFloatArray("0/1"),.01f)
            val uri = FileProvider.getUriForFile(context,context.packageName+".fileprovider",file)
            val samples = PdfInput(context).samples(uri) { _,_ -> }
            try {
                val glyph = requireNotNull(samples.first { it.char=='i' }.glyph)
                assertEquals("pdf-ink",glyph.source)
                assertEquals(listOf(3,1),glyph.strokes.map { it.points.size })
                assertTrue(glyph.strokes.last().points.single().y < glyph.strokes.first().points.first().y)
                assertNotEquals("pdf-ink",samples.first { it.char=='a' }.glyph?.source)
            } finally { samples.forEach { it.crop?.recycle() } }
        } finally { file.delete() }
    }
}
