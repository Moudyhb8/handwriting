package com.handscript.app

import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfRenderer
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.presentation.studio.*
import java.io.File
import java.security.MessageDigest
import java.util.Base64
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.*
import org.junit.Assert.*

/** Opt-in test on a disposable device. No private page or transcription is bundled. */
class PersonalExportTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private val args=InstrumentationRegistry.getArguments()
    private val ctx=InstrumentationRegistry.getInstrumentation().targetContext
    private val dir=File(ctx.cacheDir,"exports")
    private fun file(name:String)=File(dir,"personal-$name")
    private fun uri(f:File)=FileProvider.getUriForFile(ctx,ctx.packageName+".fileprovider",f)

    // Coordinates and labels are manual annotations of the input scan, never output positions.
    private suspend fun confirmed():HandwritingProfile {
        var p=HandwritingProfile.create("Notizen")
        val boxes=file("boxes.tsv").readLines().map { it.split('\t') }
        PdfInput(ctx).open(uri(file("notes.pdf"))) { _,pdf ->
            for((number,items) in boxes.groupBy { it[0].toInt() }) {
                pdf.openPage(number-1).use { page ->
                    val b=Bitmap.createBitmap(page.width*4,page.height*4,Bitmap.Config.ARGB_8888)
                    b.eraseColor(Color.WHITE)
                    page.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    for(fields in items) {
                        val (x,y,right,bottom)=fields.subList(1,5).map(String::toInt)
                        val w=right-x
                        val h=bottom-y
                        val label=fields[5]
                        val alpha=ByteArray(w*h) { i ->
                            val brightness=InkMask.light(b.getPixel(x+i%w,y+i/w))
                            if(brightness<155) ((180-brightness)*2).coerceAtMost(255).toByte() else 0
                        }
                        val cut=requireNotNull(NoteLine(number,w,h,alpha).crop(0 until w)) { fields }
                        val g=cut.sample(label)
                        val confirmed=if(label.length>1) g else g.inWord(fields[6],fields[7].toInt())
                        p=p.learn(label,confirmed,part=label.length>1)
                    }
                    b.recycle()
                }
            }
        }
        file("samples.json").writeText(Json.encodeToString(HandwritingProfile.serializer(),p))
        return p
    }

    private fun digest(mask:String?):String {
        if(mask==null) return "-"
        val bytes=Base64.getDecoder().decode(mask)
        val b=BitmapFactory.decodeByteArray(bytes,0,bytes.size)
        val alpha=ByteArray(b.width*b.height) { Color.alpha(b.getPixel(it%b.width,it/b.width)).toByte() }
        b.recycle()
        return MessageDigest.getInstance("SHA-256").digest(alpha).joinToString("") { "%02x".format(it) }
    }

    @androidx.test.filters.SdkSuppress(minSdkVersion=29)
    @Test fun sharePreviewSave() {
        Assume.assumeTrue(args.getString("personal")=="yes")
        val vm=ui.runOnUiThread { ViewModelProvider(ui.activity)[StudioModel::class.java] }
        val mode=args.getString("example") ?: "main"
        val skip=tr("Ohne Anmeldung starten","Start without signing in")
        val start=tr("Getippte PDF wählen","Choose typed PDF")
        ui.waitUntil(20000) { listOf(skip,start,tr("Handschrift einrichten","Set up handwriting")).any { ui.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() } }
        if(ui.onAllNodesWithText(skip).fetchSemanticsNodes().isNotEmpty()) ui.onNodeWithText(skip).performScrollTo().performClick()
        val trace=args.getString("trace")=="yes"
        if(trace && args.getString("reuse")!="yes") {
            val stream=uri(file("profile.json"))
            ui.runOnUiThread { vm.importProfile(stream) {} }
            ui.waitUntil(30000) { vm.busy.value==null }
            assertTrue(vm.notice.value?.text,vm.store.activeProfile()?.glyphs?.values?.flatten()?.any { it.traced }==true)
        } else if(args.getString("reuse")!="yes") {
            val p=runBlocking { confirmed() }
            ui.runOnUiThread { vm.saveProfile(p) {} }
            ui.waitUntil(30000) { vm.busy.value==null }
            assertEquals(vm.notice.value?.text,p.id,vm.store.activeProfile()?.id)
        }
        val resolver=ctx.contentResolver
        val source=requireNotNull(resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            android.content.ContentValues().apply {
                put("_display_name","source-$mode.pdf")
                put("mime_type","application/pdf")
            }))
        file("$mode.pdf").inputStream().use { input -> resolver.openOutputStream(source)!!.use { input.copyTo(it) } }
        ui.runOnUiThread {
            ui.activity.startActivity(Intent(ui.activity,MainActivity::class.java).apply {
                action=Intent.ACTION_SEND
                type="application/pdf"
                putExtra(Intent.EXTRA_STREAM,source)
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            })
        }
        ui.waitUntil(30000) { vm.draft.value!=null && vm.busy.value==null }
        val version=if(args.getString("control")=="yes") 2 else if(trace) 4 else 3
        assertEquals(4,vm.draft.value!!.doc.renderVersion)
        ui.runOnUiThread { vm.change(vm.draft.value!!.doc.copy(seed=35L,renderVersion=version)) }
        resolver.delete(source,null,null)
        val squared=args.getString("squared")=="yes"
        if(squared) {
            val initial=vm.draft.value!!
            ui.waitUntil(30000) { vm.preview.value?.key==vm.layoutKey(initial) }
            val placement=requireNotNull(vm.preview.value?.paper).pages
            ui.onNodeWithText(tr("Stil ändern","Change style")).performClick()
            for((label,value) in listOf(tr("Liniert","Lined") to "LINED",tr("Punkte","Dots") to "DOTTED",
                "Original" to "BLANK",tr("Kariert","Grid") to "SQUARED")) {
                ui.onNodeWithText(label).performScrollTo().performClick()
                ui.waitUntil(20000) { vm.preview.value?.paper?.originalBackground?.name==value }
                val updated=requireNotNull(vm.preview.value?.paper)
                if(value=="BLANK" || value=="DOTTED") assertEquals(placement,updated.pages)
                else {
                    val pattern=updated.originalBackground
                    val part=updated.pages.single()
                    val first=pattern.firstRule(requireNotNull(part.source).height)
                    assertTrue(part.letters.all { l ->
                        val index=(l.baseline-first)/pattern.stepPt
                        kotlin.math.abs(index-kotlin.math.round(index))<.001f
                    })
                    assertTrue(part.letters.first().fitted!!>placement.single().letters.first().fitted!!)
                }
                assertFalse(vm.draft.value!!.doc.newPaper)
            }
            ui.onNodeWithText(tr("Fertig","Done")).performClick()
        }
        val draft=vm.draft.value!!
        assertEquals(version,draft.doc.renderVersion)
        assertFalse(draft.doc.newPaper)
        ui.waitUntil(30000) { vm.preview.value?.key==vm.layoutKey(draft) }
        val paper=requireNotNull(vm.preview.value?.paper)
        val page=paper.pages.single()
        val errors=page.fitNotes.filter { it.overflow }
        val cache=mutableMapOf<String,String>()
        file("$mode.tsv").printWriter().use { out ->
            out.println("offset\ttext\tx\ty\tpt\tleft\tbaseline\tadvance\torigin\tsource\tvariant\tmask\tw\th\tshift\tshear")
            for(l in page.letters) {
                val a=l.anchor!!
                val g=l.glyph
                val id=g?.variantId ?: "-"
                out.println(listOf(a.offset,l.value,a.x,a.y,a.pt,l.x,l.baseline,a.advance,g.origin,g?.source ?: "system",id,
                    cache.getOrPut(id) { digest(g?.maskPng) },(g?.width ?: 0f)*(l.fitted ?: 0f)*l.widthFit*l.pose.width,
                    (g?.height ?: 0f)*(l.fitted ?: 0f)*l.pose.height,l.pose.shift,l.pose.shear).joinToString("\t"))
            }
        }
        file("$mode.txt").writeText(listOf(draft.profile.id,draft.profile.revision,draft.doc.seed,
            paper.missing,errors,draft.doc.body).joinToString("\n"))
        if(trace) {
            assertTrue(paper.missing.toString(),paper.missing.isEmpty())
            val grid=requireNotNull(page.source).grids.single()
            file("$mode-grid.txt").writeText(grid.toString())
            assertEquals(if(mode=="main") 3 else 4,grid.xs.size)
            assertEquals(5,grid.ys.size)
            if(mode=="main") {
                val times=Regex("""\d\d:\d\d""").findAll(draft.doc.body).toList()
                assertEquals(listOf("19:30","20:00","20:15"),times.map { it.value })
                for((row,time) in times.withIndex()) {
                    val cell=page.letters.filter { it.anchor!!.offset in time.range }
                    assertEquals(time.value,cell.joinToString("") { it.value })
                    assertTrue(cell.all { it.glyph?.traced==true && it.x>grid.xs[0] &&
                        it.x+it.advance<grid.xs[1] && it.baseline in grid.ys[row+1]..grid.ys[row+2] })
                }
            }
        }
        assertTrue(errors.toString(),errors.isEmpty())
        assertEquals(draft.doc.body.filterNot { it.isWhitespace() },page.letters.joinToString("") { it.value })
        val repeat=preparePaper(draft.doc,draft.profile)
        assertEquals(page.letters,repeat.pages.single().letters)
        val save=ui.onNodeWithText(tr("PDF speichern","Save PDF"))
        if(paper.missing.isNotEmpty()) {
            save.assertIsNotEnabled()
            ui.onNodeWithText(tr("Ersatzschrift erlauben","Allow fallback font"),substring=true)
                .performScrollTo().performClick()
            ui.waitUntil(5000) { vm.draft.value?.doc?.fallbackAllowed==true }
        }
        save.assertIsEnabled()
        if(args.getString("picker")=="yes") {
            save.performClick()
            // The host drives DocumentsUI, then signals that the file is visible.
            val done=file("$mode.done")
            val deadline=android.os.SystemClock.elapsedRealtime()+150000
            while(!done.exists() && android.os.SystemClock.elapsedRealtime()<deadline) Thread.sleep(500)
            assertTrue(done.exists())
        } else {
            var chosen=false
            ui.runOnUiThread { vm.publish(paper,choose={ chosen=true }) }
            ui.waitUntil(30000) { vm.busy.value==null }
            assertTrue(vm.notice.value?.text,chosen)
            val result=file("$mode-out.pdf")
            ui.runOnUiThread { vm.finishSave(uri(result)) }
            ui.waitUntil(20000) { vm.busy.value==null }
            assertTrue(result.length()>0)
            if(trace) {
                val fd=android.os.ParcelFileDescriptor.open(result,android.os.ParcelFileDescriptor.MODE_READ_ONLY)
                PdfRenderer(fd).use { r -> r.openPage(0).use { pg ->
                    val bm=Bitmap.createBitmap(pg.width*2,pg.height*2,Bitmap.Config.ARGB_8888)
                    bm.eraseColor(Color.WHITE)
                    pg.render(bm,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    file("$mode-viewer.png").outputStream().use { bm.compress(Bitmap.CompressFormat.PNG,100,it) }
                    bm.recycle()
                } }
                if(mode=="main" && !squared) {
                    val w=draft.doc.writing.copy(vary=false,movement=false,inkflow=false)
                    val styles=mapOf("plain" to w,"vary" to w.copy(vary=true),
                        "ink" to w.copy(inkflow=true),"tilt" to w.copy(vary=true).withTilt(true),
                        "space" to w.copy(vary=true,tracking=4))
                    for((name,opt) in styles) {
                        val adjusted=preparePaper(draft.doc.copy(writing=opt),draft.profile)
                        val part=adjusted.pages.single()
                        assertTrue("$name "+part.fitNotes,part.fitNotes.none { it.overflow })
                        if(name=="space" || name=="tilt")
                            assertEquals(1,part.letters.filter { it.value=="s" }.map { it.glyph?.variantId }.distinct().size)
                        if(name=="tilt") assertTrue(part.letters.all { it.pose.shift==0f })
                        val output=runBlocking { PaperPainter(adjusted,ctx).export(dir) { _,_-> } }
                        output.copyTo(file("$name.pdf"),true)
                        output.delete()
                    }
                }
            }
        }
    }
}
