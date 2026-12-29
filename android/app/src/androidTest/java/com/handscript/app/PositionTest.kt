package com.handscript.app

import com.handscript.app.handwriting.render.Paper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.HandwritingProfile
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.Base64

class PositionTest {
    private val instrumentation=InstrumentationRegistry.getInstrumentation()
    private val context=instrumentation.targetContext
    private val dir=File(context.cacheDir,"exports").apply { mkdirs() }
    private val input=PdfInput(context)

    private suspend fun read(name: String): TextLayout {
        val temp=File(dir,name)
        instrumentation.context.assets.open(name).use { source -> temp.outputStream().use { source.copyTo(it) } }
        return input.positioned(FileProvider.getUriForFile(context,context.packageName+".fileprovider",temp)) { _,_-> }
    }

    private fun TextPage.at(value: String): Anchor {
        val offset=text.indexOf(value)
        return anchors.singleOrNull { it.offset==offset } ?: error("Missing $value in $text")
    }

    /** The exported handwriting consists of contours. Check their positions on the rendered page. */
    private fun assertInkPositions(paper: Paper, index: Int, page: PdfRenderer.Page) {
        val scale=4f
        val width=kotlin.math.ceil(paper.dimensions(index).pageWidthPt*scale).toInt()
        val height=kotlin.math.ceil(paper.dimensions(index).pageHeightPt*scale).toInt()
        val reference=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
        val actual=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
        try {
            reference.eraseColor(Color.WHITE)
            actual.eraseColor(Color.WHITE)
            val canvas=Canvas(reference).apply { scale(scale,scale) }
            PaperPainter(paper).draw(canvas,index)
            page.render(actual,null,Matrix().apply { setScale(scale,scale) },PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            val before=IntArray(width*height)
            val after=IntArray(width*height)
            reference.getPixels(before,0,width,0,0,width,height)
            actual.getPixels(after,0,width,0,0,width,height)
            var checked=0
            for (top in 1 until height-1 step 32) for (left in 1 until width-1 step 32) {
                var dark=0
                var matched=0
                for (y in top until minOf(top+32,height-1)) for (x in left until minOf(left+32,width-1)) {
                    val pos=y*width+x
                    if (Color.red(before[pos])>=100) continue
                    dark++
                    if ((-1..1).any { dy -> (-1..1).any { dx -> Color.red(after[pos+dy*width+dx])<170 } }) matched++
                }
                if (dark>=8) {
                    assertTrue("Page $index tile ($left,$top): $matched/$dark ink pixels",matched>=dark*.85)
                    checked++
                }
            }
            assertTrue("Page $index ($width × $height), dark pixels="+before.count { Color.red(it)<100 }+", first letter="+paper.pages[index].letters.firstOrNull()?.let { listOf(it.value,it.anchor,it.fitted) },checked>0)
        } finally { reference.recycle(); actual.recycle() }
    }

    @Test fun androidPrintedTextWithPageBoundsClipIsConvertible() = runBlocking {
        val temp=File(dir,"android-page-bounds.pdf")
        val pdf=android.graphics.pdf.PdfDocument()
        try {
            val paint=android.graphics.Paint().apply { textSize=18f }
            for (index in 1..2) {
                val page=pdf.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595,842,index).create())
                if (index==2) page.canvas.clipRect(0,0,85,110)
                page.canvas.drawText("Mia mag",48f,90f,paint)
                pdf.finishPage(page)
            }
            temp.outputStream().use(pdf::writeTo)
        } finally { pdf.close() }
        val id=java.util.UUID.randomUUID().toString()
        try {
            val uri=FileProvider.getUriForFile(context,context.packageName+".fileprovider",temp)
            val (layout,status)=input.layered(uri,id) { _,_-> }
            assertEquals(listOf("text","clip"),status)
            assertEquals("Mia mag",layout.pages.first().text.trim())
        } finally { layerFile(context,id).delete(); temp.delete() }
    }

    @Test fun keepBackground() = runBlocking {
        val temp=File(dir,"layers.pdf")
        instrumentation.context.assets.open(temp.name).use { src -> temp.outputStream().use { src.copyTo(it) } }
        fun uri(f: File)=FileProvider.getUriForFile(context,context.packageName+".fileprovider",f)
        val id=java.util.UUID.randomUUID().toString()
        try {
            val (layout,status)=input.layered(uri(temp),id) { _,_-> }
            assertEquals(listOf("mixed","image","mixed","clip","form"),status)
            val doc=DocumentContent(body=layout.body,originalLayout=Base64.getEncoder().encodeToString(layout.pack()),
                layerId=id,pageKinds=status,pageCount=5)
            val paper=preparePaper(DocumentContent.fromJson(doc.toJson()),HandwritingProfile.create("Test"))
            val result=PaperPainter(paper,context).export(dir) { _,_-> }
            val again=input.positioned(uri(result)) { _,_-> }
            assertEquals(5,again.pages.size)
            assertEquals(62f,layout.pages[2].at("S").y,.05f)
            assertEquals(332f,layout.pages[2].at("S").x,.05f)
            assertEquals(3,Regex("Form").findAll(again.pages.last().text).count())
            input.open(uri(result)) { _,pdf ->
                for(index in listOf(0,2)) pdf.openPage(index).use { assertInkPositions(paper,index,it) }
                for(index in 0..1) pdf.openPage(index).use { page ->
                    val b=android.graphics.Bitmap.createBitmap(480,610,android.graphics.Bitmap.Config.ARGB_8888)
                    b.eraseColor(android.graphics.Color.WHITE)
                    page.render(b,null,null,1)
                    assertTrue(android.graphics.Color.red(b.getPixel(60,350))<100)
                    assertTrue(android.graphics.Color.red(b.getPixel(70,20))<245)
                    assertTrue((179..181).any { android.graphics.Color.red(b.getPixel(110,it))<200 })
                }
            }
        } finally { layerFile(context,id).delete() }
        Unit
    }

    @Test fun specialCases() = runBlocking {
        val temp=File(dir,"special.pdf")
        instrumentation.context.assets.open(temp.name).use { src -> temp.outputStream().use { src.copyTo(it) } }
        val id=java.util.UUID.randomUUID().toString()
        try {
            val (layout,status)=input.layered(FileProvider.getUriForFile(context,context.packageName+".fileprovider",temp),id) { _,_-> }
            assertEquals(listOf("text","unicode","image","mixed","text"),status)
            val ligature=layout.pages.first()
            assertEquals("fi",ligature.text)
            val (f,i)=ligature.anchors
            assertEquals(f.advance,i.advance,.001f)
            assertEquals(f.x+f.advance,i.x,.001f)
            assertTrue(f.advance>0)
            assertEquals("So sieht es aus. So schreibe ich.",layout.pages[3].text)
            assertEquals(248f,layout.pages[4].at("S").angle,.02f)
        } finally { layerFile(context,id).delete() }
        Unit
    }

    @Test fun coordinates() = runBlocking {
        val layout=read("positions.pdf")
        val page=layout.pages.first()
        assertEquals(2,layout.pages.size)
        assertEquals(listOf(415,238),layout.pages.map { it.anchors.size })
        assertEquals(setOf(10f,11f,13f,14f,15f,20f,34f),page.anchors.map { it.pt }.toSet())
        assertEquals(34f,page.at("Der Wasserkreislauf").pt,.01f)
        assertEquals(38f,page.at("Der Wasserkreislauf").x,.01f)
        assertEquals(111f,page.at("Der Wasserkreislauf").y,.01f)
        assertEquals(260f,page.at("Die Luft").x,.01f)
        assertEquals(240f,page.at("Die Luft").y,.01f)
        assertEquals(13f,page.at("Die Luft").pt,.01f)
        val doc=DocumentContent(body=layout.body,originalLayout=Base64.getEncoder().encodeToString(layout.pack()),naturalness=.8f)
        val reloaded=DocumentContent.fromJson(doc.toJson())
        assertEquals(layout.pages,TextLayout.fromSaved(reloaded.originalLayout!!).pages)
        val paper=preparePaper(reloaded,HandwritingProfile.create("Test"))
        assertEquals(480f,paper.dimensions(0).pageWidthPt,.01f)
        assertEquals(640.5f,paper.dimensions(1).pageWidthPt,.01f)
        assertEquals(402.25f,paper.dimensions(1).pageHeightPt,.01f)
        assertFalse(paper.numbered)
        for ((i,p) in paper.pages.withIndex()) {
            assertEquals(layout.pages[i].anchors,p.letters.map { it.anchor })
            assertTrue(p.letters.all { it.x==it.anchor!!.x && it.baseline==it.anchor!!.y })
        }
        val export=PaperPainter(paper).export(dir) { _,_-> }
        export.copyTo(File(dir,"layout-output.pdf"),true)
        val uri=FileProvider.getUriForFile(context,context.packageName+".fileprovider",export)
        input.open(uri) { file,pdf ->
            val geometry=input.positions(file,pdf.pageCount)
            assertEquals(2,pdf.pageCount)
            assertEquals(640.5f,geometry.pages[1].width,.02f)
            assertEquals(402.25f,geometry.pages[1].height,.02f)
            for (i in layout.pages.indices) pdf.openPage(i).use { assertInkPositions(paper,i,it) }
        }
        Unit
    }

    @Test fun cropRotationAndBlank() = runBlocking {
        val pages=read("geometry.pdf").pages
        assertEquals(5,pages.size)
        val expected=listOf(62f to 88f,332f to 62f,298f to 332f,88f to 298f)
        expected.forEachIndexed { index,(x,y) ->
            val page=pages[index]
            assertEquals(if(index%2==0) 360f else 420f,page.width,.01f)
            val a=page.at("A")
            assertEquals(x,a.x,.01f)
            assertEquals(y,a.y,.01f)
            assertEquals(17.5f,a.pt,.01f)
            assertEquals(index*90f,a.angle,.01f)
            assertEquals(index*90f-90f,page.at("D").angle,.01f)
        }
        assertTrue(pages.last().anchors.isEmpty())
    }
}
