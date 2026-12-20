package com.handscript.app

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
            assertEquals(layout.pages[0].anchors.size,again.pages[0].anchors.size)
            assertEquals(62f,again.pages[2].at("S").y,.05f)
            assertEquals(332f,again.pages[2].at("S").x,.05f)
            assertEquals(3,Regex("Form").findAll(again.pages.last().text).count())
            input.open(uri(result)) { _,pdf ->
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
        val again=input.positioned(FileProvider.getUriForFile(context,context.packageName+".fileprovider",export)) { _,_-> }
        assertEquals(2,again.pages.size)
        assertEquals(640.5f,again.pages[1].width,.02f)
        assertEquals(402.25f,again.pages[1].height,.02f)
        for ((i,sheet) in layout.pages.withIndex()) {
            val after=again.pages[i]
            assertEquals(sheet.anchors.size,after.anchors.size)
            sheet.anchors.forEach { a ->
                assertTrue("lost anchor $a",after.anchors.any {
                    kotlin.math.abs(it.x-a.x)<.05f && kotlin.math.abs(it.y-a.y)<.05f && kotlin.math.abs(it.pt-a.pt)<.05f
                })
            }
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
