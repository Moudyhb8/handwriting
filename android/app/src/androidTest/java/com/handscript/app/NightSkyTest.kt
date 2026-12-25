package com.handscript.app

import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.Base64
import java.util.UUID

/** Optional local fixture in cache/exports. Private documents stay outside the APK. */
class NightSkyTest {
    private val test=InstrumentationRegistry.getInstrumentation()
    private val ctx=test.targetContext
    private val dir=File(ctx.cacheDir,"exports").apply { mkdirs() }
    private fun uri(file:File)=FileProvider.getUriForFile(ctx,ctx.packageName+".fileprovider",file)

    @Test fun opticalBoundsAndWeight() {
        // A wide crop used to hit the width limit and lose most of its height.
        val wide=Ink(ByteArray(120*30) { -1 },0,0,120,30,Quality.OK).glyph('m')
        assertEquals(74f,wide.height,.001f)
        assertEquals(74f,wide.baseline,.001f)
        assertTrue(wide.width<=98f)
        fun ring(stroke:Int):Glyph {
            val mask=ByteArray(80*100) { i ->
                val x=i%80-15
                val y=i/80-15
                if(x in 0..49 && y in 0..69 && minOf(x,49-x,y,69-y)<stroke) -1 else 0
            }
            return Ink(mask,0,0,80,100,Quality.OK).glyph('o')
        }
        val normal=ring(6)
        val heavy=ring(21)
        val profile=HandwritingProfile.create("Edges").addSamples(listOf(normal,ring(7),heavy))
        val variants=OpticalInk.prepare(profile).variantsFor('o')
        assertEquals(3,profile.variantsFor('o').size)
        assertEquals(2,variants.size)
        val g=variants.first { it.variantId==normal.variantId }
        val bytes=Base64.getDecoder().decode(g.maskPng)
        val image=BitmapFactory.decodeByteArray(bytes,0,bytes.size)
        assertEquals(50,image.width)
        assertEquals(70,image.height)
        assertEquals(0,Color.alpha(image.getPixel(25,35)))
        assertEquals(74f,g.baseline,.001f)
        val small=NoteLine(1,12,12,ByteArray(144) { if(it%12 in 3..8 && it/12 in 3..8) 0 else -1 })
        val note=HandwritingProfile.create("Notes").learn("o",small.sample("o"))
        val refined=OpticalInk.prepare(note).variantsFor('o').single()
        val data=Base64.getDecoder().decode(refined.maskPng)
        val enlarged=BitmapFactory.decodeByteArray(data,0,data.size)
        assertTrue(enlarged.height>=32)
        assertEquals(0,Color.alpha(enlarged.getPixel(enlarged.width/2,enlarged.height/2)))
        assertEquals(g.height,refined.height,.01f)
        assertEquals(74f,inkMetrics('g').baseline,.001f)
        assertTrue(inkMetrics('g').height>inkMetrics('g').baseline)
        assertTrue(inkMetrics('Ä').height>inkMetrics('A').height)
        assertTrue(validLabel(":") && validLabel("9") && !validLabel("19:30"))
    }

    @Test fun positionsWithoutSpaceCodes() = runBlocking {
        val file=File(dir,"gap.pdf")
        val pdf=android.graphics.pdf.PdfDocument()
        try {
            val page=pdf.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(360,120,1).create())
            val pen=Paint().apply { textSize=20f }
            page.canvas.drawText("Der",20f,50f,pen)
            page.canvas.drawText("Blick",20f+pen.measureText("Der")+5f,50f,pen)
            pdf.finishPage(page)
            file.outputStream().use { pdf.writeTo(it) }
        } finally { pdf.close() }
        val page=PdfInput(ctx).positioned(uri(file)) { _,_-> }.pages.single()
        assertEquals("Der Blick",page.text)
        assertEquals(4,page.anchors[3].offset)
    }

    // Optional manual labels for a private notes fixture. Use the same row cuts as the review UI.
    private suspend fun supplement(input:PdfInput,base:HandwritingProfile):HandwritingProfile {
        val lines=Notebook.read(ctx,input,uri(File(dir,"night-notes.pdf"))) { _,_-> }
        val selection=File(dir,"night-cuts.tsv")
        if(!selection.exists()) {
            for((i,line) in lines.withIndex()) {
                File(dir,"row-$i.png").outputStream().use {
                    line.preview().compress(Bitmap.CompressFormat.PNG,100,it)
                }
            }
            return base
        }
        var result=base.copy(id="sky-with-notes",revision=2)
        for(entry in selection.readLines().filter { it.isNotBlank() }) {
            val (index,start,end,label)=entry.split('\t')
            val cut=requireNotNull(lines[index.toInt()].crop(start.toInt()..end.toInt()))
            require(cut.plausibleLetter()) { label }
            result=result.learn(label,cut.sample(label),replace=true)
        }
        return result
    }

    @Test fun originalFormat() = runBlocking {
        val input=PdfInput(ctx)
        val demo=File(dir,"sheet-sky.pdf")
        writeDemoSheet(ctx,demo)
        val fields=input.samples(uri(demo)) { _,_-> }
        val base=HandwritingProfile.create("Sky","sky-test").addSamples(fields.mapNotNull { it.glyph }).copy(revision=1)
        val source=File(dir,"night-source.pdf")
        val external=source.isFile
        val id=UUID.randomUUID().toString()
        try {
            val (layout,status)=input.layered(uri(if(external) source else File(dir,"sky-fixture.pdf").also { f ->
                test.context.assets.open("rc-layout.pdf").use { src -> f.outputStream().use { src.copyTo(it) } }
            }),id) { _,_-> }
            val args=InstrumentationRegistry.getArguments()
            val profileFile=File(dir,"night-profile.json")
            val create=args.getString("fresh")=="yes"
            val savedProfile=if(external && !create && profileFile.exists())
                Json.decodeFromString(HandwritingProfile.serializer(),profileFile.readText()) else base
            val profile=if(args.getString("notes")=="yes") supplement(input,savedProfile) else savedProfile
            if(external && (create || !profileFile.exists()))
                profileFile.writeText(Json.encodeToString(HandwritingProfile.serializer(),profile))
            if(profile!==savedProfile) File(dir,"night-extra.json").writeText(
                Json.encodeToString(HandwritingProfile.serializer(),profile))
            val seed=args.getString("seed")?.toLong() ?: 35L
            val doc=DocumentContent(body=layout.body,originalLayout=Base64.getEncoder().encodeToString(layout.pack()),
                layerId=id,pageKinds=status,pageCount=status.size,renderVersion=2,seed=seed,
                originalScale=args.getString("scale")?.toFloat() ?: if(external) 1f else .72f,
                profileRevision=profile.revision,selectedProfileId=profile.id,
                pageBackground="BLANK",pageNumbers=false,naturalness=.8f)
            val paper=preparePaper(doc,profile)
            val page=paper.pages.first()
            val problems=paper.pages.flatMap { it.fitNotes }.filter { it.overflow }
            if(external) {
                File(dir,"night.txt").writeText(layout.body+"\n"+problems.joinToString("\n"))
                File(dir,"night.tsv").printWriter().use { out ->
                    out.println("offset\ttext\tx\ty\tpt\tcap\tadvance\tleft\tbaseline\tem\torigin\tsource\twidth\theight\tbase\twidthFit\tposeWidth")
                    for(l in page.letters) {
                        val a=l.anchor!!
                        val g=l.glyph
                        out.println(listOf(a.offset,l.value,a.x,a.y,a.pt,a.cap,a.advance,l.x,l.baseline,l.fitted,
                            g.origin,g?.source,g?.width,g?.height,g?.baseline,l.widthFit,l.pose.width).joinToString("\t"))
                    }
                }
                val times=Regex("""\d\d:\d\d""").findAll(layout.body).toList()
                assertEquals(listOf("19:30","20:00","20:15"),times.map { it.value })
                assertEquals(layout.body.filterNot { it.isWhitespace() },page.letters.joinToString("") { it.value })
                for(time in times) {
                    val cell=page.letters.filter { it.anchor!!.offset in time.range }
                    assertEquals(time.value,cell.joinToString("") { it.value })
                    assertTrue(cell.all { it.glyph.origin==Origin.SAMPLE && it.glyph!!.char.toString()==it.value })
                }
                for(l in page.letters) {
                    assertEquals(l.anchor!!.y,l.baseline,.001f)
                    if(l.value.single() in "acemnorsuvwxz") {
                        assertEquals(74f,l.glyph!!.baseline,.01f)
                        assertEquals(74f,l.glyph!!.height,.01f)
                    }
                }
                val incomplete=profile.copy(glyphs=profile.glyphs-listOf(Glyph.idFor('9'),Glyph.idFor(':')))
                val gaps=preparePaper(doc,incomplete)
                assertTrue(gaps.missing.toString(),gaps.missing.isEmpty())
                assertEquals(4,gaps.pages.single().letters.count { it.glyph.origin==Origin.ESTIMATE && it.value in "9:" })
                assertTrue(gaps.pages.single().letters.filter { it.value in "9:" }.all { it.glyph!!.strokes.isNotEmpty() || it.glyph!!.maskPng!=null })
            }
            assertTrue(problems.take(5).toString(),problems.isEmpty())
            assertTrue(paper.missing.toString(),paper.missing.isEmpty())
            val reloaded=preparePaper(DocumentContent.fromJson(doc.toJson()),profile)
            assertEquals(page.letters,reloaded.pages.first().letters)
            val painter=PaperPainter(paper,ctx)
            fun image(file:File):Bitmap {
                val fd=ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY)
                return PdfRenderer(fd).use { r -> r.openPage(0).use { p ->
                    Bitmap.createBitmap(p.width*3,p.height*3,Bitmap.Config.ARGB_8888).also { bitmap ->
                        bitmap.eraseColor(Color.WHITE)
                        p.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                } }
            }
            val result=painter.export(dir) { _,_-> }
            val saved=File(dir,"night-result.pdf")
            result.copyTo(saved,true)
            result.delete()
            val actual=image(saved)
            val repeat=PaperPainter(reloaded,ctx).export(dir) { _,_-> }
            assertTrue(actual.sameAs(image(repeat)))
            repeat.delete()
            if(external) {
                val original=image(layerFile(ctx,id))
                val preview=Bitmap.createBitmap(original.width,original.height,Bitmap.Config.ARGB_8888)
                val c=Canvas(preview)
                c.scale(original.width/page.source!!.width,original.height/page.source!!.height)
                painter.draw(c,0,original)
                File(dir,"night-preview.png").outputStream().use { preview.compress(Bitmap.CompressFormat.PNG,100,it) }
                File(dir,"night-output.png").outputStream().use { actual.compress(Bitmap.CompressFormat.PNG,100,it) }
            }
        } finally { layerFile(ctx,id).delete() }
        Unit
    }
}
