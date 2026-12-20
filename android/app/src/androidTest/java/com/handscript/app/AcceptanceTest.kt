package com.handscript.app

import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.HandwritingProfile
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.Base64
import java.util.UUID

/** Device measurements and artifacts. Uses only synthetic fixtures in the test APK. */
class AcceptanceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    private val input = PdfInput(context)
    private fun uri(file: File) = FileProvider.getUriForFile(context, context.packageName+".fileprovider", file)
    private fun fixture(name: String): File = File(dir, name).also { file ->
        instrumentation.context.assets.open(name).use { src -> file.outputStream().use { src.copyTo(it) } }
    }
    private suspend fun demo(): HandwritingProfile {
        val fields = input.samples(uri(fixture("demo-accept.pdf"))) { _,_ -> }
        return HandwritingProfile.create("Demo").addSamples(fields.mapNotNull { it.glyph }).also {
            assertEquals(3, it.variantsFor('s').size)
        }
    }

    private fun fixed(layout: TextLayout, status: List<String>, id: String) = DocumentContent(
        body=layout.body, renderVersion=2, seed=35L, naturalness=.8f, pageCount=status.size,
        originalLayout=Base64.getEncoder().encodeToString(layout.pack()), originalScale=.90f,
        pageKinds=status, layerId=id, pageBackground="BLANK", pageNumbers=false)

    private fun render(file: File): Bitmap {
        val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        return PdfRenderer(fd).use { pdf -> pdf.openPage(0).use { page ->
            Bitmap.createBitmap(page.width*2,page.height*2,Bitmap.Config.ARGB_8888).also {
                it.eraseColor(Color.WHITE)
                page.render(it,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            }
        } }
    }

    @Test fun comparison() = runBlocking {
        val profile = demo()
        val id = UUID.randomUUID().toString()
        try {
            val (layout,status) = input.layered(uri(fixture("quality.pdf")),id) { _,_ -> }
            assertEquals(listOf("text"), status)
            assertEquals("So sieht es aus. So schreibe ich. Sie steht still.", layout.body)
            val positioned = fixed(layout,status,id)
            val flow = positioned.copy(originalLayout=null,layerId=null,pageKinds=emptyList(),sizePt=16f)
            val single = profile.copy(glyphs=profile.glyphs.mapValues { it.value.take(1) })
            val report = mutableListOf("mode,setting,count_s,distinct_s,adjustments,overflow")
            for ((mode,doc) in listOf("Flow" to flow,"Layout" to positioned)) {
                var previous: Bitmap? = null
                for (i in 0..2) {
                    val setting = listOf("Fest","Proben","Natuerlich")[i]
                    val p = profile.copy(stylePreferences=profile.stylePreferences.copy(enableVariantRotation=i!=0))
                    val d = doc.copy(naturalness=if(i==2) .8f else 0f)
                    val paper = preparePaper(d,p)
                    assertTrue(paper.missing.toString(),paper.missing.isEmpty())
                    val page = paper.pages.single()
                    assertFalse(page.fitNotes.toString(),page.fitNotes.any { it.overflow })
                    val letters = page.letters.filter { it.value=="s" }
                    val distinct = letters.map { it.glyph!!.variantId }.distinct().size
                    if (i==0) assertEquals(1,distinct) else assertTrue(distinct>1)
                    assertEquals(i==2,letters.any { it.pose.width!=1f })
                    report.add("$mode,$setting,${letters.size},$distinct,${page.fitNotes.size},0")
                    val loaded = preparePaper(DocumentContent.fromJson(d.toJson()),p)
                    assertEquals(page.letters,loaded.pages.single().letters)
                    val result = PaperPainter(paper,context).export(dir) { _,_ -> }
                    val saved = File(dir,"$mode-$setting.pdf")
                    result.copyTo(saved,true)
                    result.delete()
                    val copy = PaperPainter(loaded,context).export(dir) { _,_ -> }
                    val a = render(saved)
                    val b = render(copy)
                    assertTrue(a.sameAs(b))
                    previous?.let { assertFalse(it.sameAs(a)); it.recycle() }
                    previous = a
                    b.recycle()
                    copy.delete()
                    val ones = preparePaper(d,single).pages.single()
                    assertEquals(1,ones.letters.filter { it.value=="s" }.map { it.glyph!!.variantId }.distinct().size)
                    assertFalse(ones.fitNotes.any { it.overflow })
                }
                previous?.recycle()
            }
            File(dir,"comparison.csv").writeText(report.joinToString("\n")+"\n")
        } finally { layerFile(context,id).delete() }
        Unit
    }

    @Test fun freshSheetsAndReflow() = runBlocking {
        val profile=demo()
        for(name in listOf("rc-layout","layers")) {
            val id=UUID.randomUUID().toString()
            try {
                val (layout,status)=input.layered(uri(fixture("$name.pdf")),id) { _,_-> }
                val d=fixed(layout,status,id).copy(originalScale=.72f)
                if(name=="rc-layout") {
                    val text=layout.pages[0].readingText()
                    assertTrue(text,text.indexOf("LinkeSeite3") in 0 until text.indexOf("RechteSeite0"))
                    assertEquals("mixed",status[1])
                    assertTrue(layout.pages[1].anchors.any { it.pt==12f && it.y==109f })
                }
                val paper=preparePaper(d,profile)
                assertFalse(paper.pages.any { page -> page.fitNotes.any { it.overflow } })
                val fixedFile=PaperPainter(paper,context).export(dir) { _,_ -> }
                fixedFile.copyTo(File(dir,"rc-$name-original.pdf"),true)
                fixedFile.delete()
                for((n,bg) in listOf("BLANK","LINED","SQUARED","DOTTED").withIndex()) {
                    val flow=d.copy(newPaper=true,pageSize=if(n%2==0) "A4" else "LETTER",
                        pageBackground=bg,marginMm=if(n<2) 8f else 35f,sizePt=23f)
                    val output=preparePaper(flow,profile)
                    assertEquals(bg,output.config.background.name)
                    assertEquals(if(n%2==0) 595.27f else 612f,output.config.pageWidthPt,.1f)
                    assertTrue(output.pages.all { page -> page.letters.all { it.x>=flow.marginMm*72f/25.4f-.1f } })
                    val file=PaperPainter(output,context).export(dir) { _,_ -> }
                    input.open(uri(file)) { _,pdf -> assertEquals(output.pages.size,pdf.pageCount) }
                    file.copyTo(File(dir,"rc-$name-$bg.pdf"),true)
                    file.delete()
                }
            } finally { layerFile(context,id).delete() }
        }
        Unit
    }

    @Test fun clipping() = runBlocking {
        val source = fixture("clip-ink.pdf")
        val id = UUID.randomUUID().toString()
        try {
            val (layout,status) = input.layered(uri(source),id) { _,_ -> }
            assertEquals(listOf("clip"),status)
            val paper = preparePaper(fixed(layout,status,id),HandwritingProfile.create("unused"))
            assertTrue(paper.pages.single().letters.isEmpty())
            val result = PaperPainter(paper,context).export(dir) { _,_ -> }
            val a = render(source)
            val b = render(result)
            assertTrue(a.sameAs(b))
            val pixels = IntArray(a.width*a.height)
            a.getPixels(pixels,0,a.width,0,0,a.width,a.height)
            assertTrue(pixels.count { Color.red(it)<80 && Color.blue(it)>180 } in 500..20000)
            result.delete()
        } finally { layerFile(context,id).delete() }
        Unit
    }

    @Test fun longerDocument() = runBlocking {
        val profile = demo()
        val file = fixture("pages24.pdf")
        val id = UUID.randomUUID().toString()
        val background = layerFile(context,id)
        fun leftovers() = (context.cacheDir.listFiles().orEmpty().filter { it.name.startsWith("hw_in_") } +
            listOf(dir,background.parentFile!!).flatMap { folder -> folder.listFiles().orEmpty().filter { it.extension=="part" } }).toSet()
        val before = leftovers()
        try {
            val cancelled = async {
                input.layered(uri(file),id) { n,_ -> if (n==0) throw CancellationException() }
            }
            cancelled.join()
            assertTrue(cancelled.isCancelled)
            assertFalse(background.exists())
            assertEquals(before,leftovers())
            val start = SystemClock.elapsedRealtime()
            val (layout,status) = input.layered(uri(file),id) { _,_ -> }
            val imported = SystemClock.elapsedRealtime()
            assertEquals(24,status.size)
            assertTrue(status.all { it=="mixed" })
            val d = fixed(layout,status,id)
            val paper = preparePaper(d,profile)
            val bitmap = render(background)
            val canvas = Canvas(bitmap)
            canvas.scale(2f,2f)
            PaperPainter(paper,context).draw(canvas,0)
            val preview = SystemClock.elapsedRealtime()
            bitmap.recycle()
            assertTrue(paper.missing.isEmpty())
            assertFalse(paper.pages.any { page -> page.fitNotes.any { it.overflow } })
            val stop = async {
                PaperPainter(paper,context).export(dir) { page,_ -> if(page==3) throw CancellationException() }
            }
            stop.join()
            assertTrue(stop.isCancelled)
            assertEquals(before,leftovers())
            file.delete()
            val reopened = preparePaper(DocumentContent.fromJson(d.toJson()),profile)
            assertEquals(paper.pages,reopened.pages)
            val begin = SystemClock.elapsedRealtime()
            val output = PaperPainter(reopened,context).export(dir) { _,_ -> }
            val finish = SystemClock.elapsedRealtime()
            input.open(uri(output)) { _,pdf -> assertEquals(24,pdf.pageCount) }
            assertEquals(before,leftovers())
            val metrics = "importMs=${imported-start} previewFromStartMs=${preview-start} exportMs=${finish-begin} " +
                "layerBytes=${background.length()} outputBytes=${output.length()}"
            File(dir,"timings.txt").writeText(metrics+"\n")
            output.copyTo(File(dir,"pages24-output.pdf"),true)
            output.delete()
        } finally { background.delete() }
        Unit
    }
}
