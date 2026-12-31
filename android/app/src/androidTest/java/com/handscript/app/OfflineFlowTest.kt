package com.handscript.app

import android.graphics.*
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import androidx.room.Room
import com.handscript.app.data.local.HandScriptDatabase
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.data.prefs.AppPreferences
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.storage.HandwritingProfileStore
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class OfflineFlowTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val temp=File(context.cacheDir,"test-"+java.util.UUID.randomUUID()).apply { mkdirs() }
    private val isolated=object: android.content.ContextWrapper(context) {
        override fun getFilesDir(): File = temp
    }
    private val dir = File(context.cacheDir,"exports").apply { mkdirs() }
    private val input = PdfInput(context)
    private fun uri(file: File) = FileProvider.getUriForFile(context,context.packageName+".fileprovider",file)

    @Test fun synthetic() = runBlocking {
        val template = File(dir,"template-v1.pdf")
        template.outputStream().use { Sheet.write(it) }
        val empty = input.samples(uri(template)) { _,_-> }
        assertTrue(empty.all { it.quality==Quality.EMPTY })
        val sample = File(dir,"synthetic.pdf")
        sample.outputStream().use { out ->
            Sheet.write(out) { c,i ->
                if (i==0) Sheet.cells(i).forEach {
                    c.drawText(it.char.toString(),it.x+40f,it.y+it.baseline,Paint().apply { textSize=98f })
                }
            }
        }
        val fields = input.samples(uri(sample)) { _,_-> }
        assertEquals(Sheet.START,fields.filter { it.glyph!=null }.map { it.char }.joinToString(""))
        val db = Room.inMemoryDatabaseBuilder(context,HandScriptDatabase::class.java).build()
        val prefs = AppPreferences(context)
        val store = HandwritingProfileStore(isolated,prefs,db)
        var profile = HandwritingProfile.create("Synthetic")
        fields.mapNotNull { it.glyph }.forEach { profile=profile.withGlyph(it) }
        val saved = store.save(profile)
        val reopened=HandwritingProfileStore(isolated,prefs,db)
        reopened.loadAll()
        val loaded = reopened.get(saved.id,1)!!
        assertEquals(6,loaded.glyphs.size)
        val doc = DocumentContent(body="miagä?",selectedProfileId=saved.id,profileRevision=1)
        val paper = preparePaper(doc,loaded)
        assertTrue(paper.missing.isEmpty())
        val result = PaperPainter(paper).export(dir) { _,_-> }
        result.copyTo(File(dir,"result.pdf"),true)
        input.open(uri(result)) { _,pdf ->
            assertEquals(1,pdf.pageCount)
            val view=Bitmap.createBitmap(1190,1684,Bitmap.Config.ARGB_8888)
            val output=Bitmap.createBitmap(1190,1684,Bitmap.Config.ARGB_8888)
            val canvas=Canvas(view)
            canvas.scale(2f,2f)
            PaperPainter(paper).draw(canvas,0)
            pdf.openPage(0).use { it.render(output,null,null,1) }
            fun dark(b: Bitmap)= (85..160).flatMap { y -> (90..250).filter { x -> InkMask.light(b.getPixel(x,y))<130 }.map { x -> y*1190+x } }.toSet()
            val a=dark(view)
            val b=dark(output)
            assertTrue(a.size>100)
            assertTrue("overlap="+a.intersect(b).size.toFloat()/a.size,a.intersect(b).size>a.size*.75)
        }
        val typed=File(dir,"typed-route.pdf")
        val source=PdfDocument()
        val sourcePage=source.startPage(PdfDocument.PageInfo.Builder(595,842,1).create())
        sourcePage.canvas.drawText("miag",48f,90f,Paint().apply { textSize=16f })
        source.finishPage(sourcePage)
        typed.outputStream().use { source.writeTo(it) }
        source.close()
        val corrected=doc.copy(body=input.text(uri(typed)) { _,_-> }+"ä?")
        assertEquals(doc,corrected)
        for ((key,content) in listOf(doc,corrected).withIndex()) {
            db.documentDao().upsert(com.handscript.app.data.local.entity.DocumentEntity(
                "$key","Synthetic","manual","edited",content.toJson(),saved.id,1,1))
            val restored=DocumentContent.fromJson(db.documentDao().getById("$key")!!.contentJson)
            val layout=preparePaper(restored,reopened.get(saved.id,restored.profileRevision)!!)
            assertEquals("miagä?",layout.pages.single().letters.joinToString("") { it.value })
            val out=PaperPainter(layout).export(dir) { _,_-> }
            input.open(uri(out)) { _,pdf -> assertEquals(1,pdf.pageCount) }
        }
        store.delete(saved.id)
        db.close()
    }

    @Test fun typed() = runBlocking {
        val file = File(dir,"typed.pdf")
        val pdf = PdfDocument()
        repeat(2) { i ->
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(595,842,i+1).create())
            page.canvas.drawText(if (i==0) "Mia mag" else "Apfel",48f,90f,Paint().apply { textSize=18f })
            pdf.finishPage(page)
        }
        file.outputStream().use { pdf.writeTo(it) }
        pdf.close()
        assertEquals("Mia mag\n\nApfel",input.text(uri(file)) { _,_-> })
        assertEquals("Mia mag",PdfWorker.read(context,file,PdfWorker.TEXT).getString("0")?.trim())
    }
    private fun fixture(name: String): android.net.Uri {
        val file=File(dir,name)
        InstrumentationRegistry.getInstrumentation().context.assets.open(name).use { input ->
            file.outputStream().use { input.copyTo(it) }
        }
        return uri(file)
    }

    @Test fun completeAlphabet() = runBlocking {
        val file=File(dir,"alphabet.pdf")
        file.outputStream().use { out ->
            Sheet.write(out) { canvas,index ->
                val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize=if(index==0) 96f else 42f
                    textAlign=Paint.Align.CENTER
                }
                for (cell in Sheet.cells(index)) {
                    canvas.drawText(cell.char.toString(),cell.x+cell.w*.5f,cell.y+cell.baseline,pen)
                }
            }
        }
        val fields=input.samples(uri(file)) { _,_-> }
        val missed=fields.filter { it.glyph==null }
        assertEquals(Sheet.sets.sumOf { it.length },fields.size)
        assertTrue("misclassified "+missed.map { it.char to it.quality },missed.isEmpty())
        val p=HandwritingProfile.create("Alphabet").addSamples(fields.mapNotNull { it.glyph })
        assertEquals(Sheet.alphabet.length,p.coveredCharacterCount())
        val paper=preparePaper(DocumentContent(body="Heute: Äpfel, Öl und süßer Tee!"),p)
        assertTrue(paper.missing.isEmpty())
        file.delete()
        Unit
    }

    @Test fun rotatedCrop() = runBlocking {
        val fields=input.samples(fixture("turned.pdf")) { _,_-> }
        assertEquals(Sheet.START,fields.filter { it.glyph!=null }.map { it.char }.joinToString(""))
    }

    @Test fun editableInk() = runBlocking {
        val fields=input.samples(fixture("editable.pdf")) { _,_-> }
        assertEquals("path",fields.first().glyph?.form)
        assertTrue(fields.drop(1).all { it.quality==Quality.EMPTY })
    }

    @Test fun lateStorageFailure() = runBlocking {
        val document=fixture("turned.pdf")
        fun staged()=context.cacheDir.listFiles()!!.filter { it.name.startsWith("hw_in_") }.toSet()
        val original=staged()
        val low=PdfInput(context) { folder ->
            assertEquals(context.cacheDir,folder)
            assertEquals(original,staged())
            PDF_WORKSPACE_BYTES-1
        }
        assertTrue(runCatching { low.open(document) { _,_ -> Unit } }.exceptionOrNull() is InsufficientSpace)
        for (error in listOf(android.system.OsConstants.ENOSPC,android.system.OsConstants.EIO)) {
            val failure=java.io.IOException(android.system.ErrnoException("write",error))
            val caught=runCatching {
                PdfInput(context) { PDF_WORKSPACE_BYTES }.open<Unit>(document) { _,_ -> throw failure }
            }.exceptionOrNull()
            if(error==android.system.OsConstants.ENOSPC) {
                assertTrue(caught is InsufficientSpace)
                assertSame(failure,caught?.cause)
            } else assertSame(failure,caught)
            assertEquals(original,staged())
        }
        Unit
    }

    @Test fun rejectedImports() = runBlocking {
        assertTrue(runCatching {
            PdfInput(context) { 0L }.text(fixture("turned.pdf")) { _,_-> }
        }.exceptionOrNull() is InsufficientSpace)
        val bad=File(dir,"bad.pdf").apply { writeText("broken") }
        assertTrue(runCatching { input.text(uri(bad)) { _,_-> } }.isFailure)
        bad.writeBytes(byteArrayOf())
        assertTrue(runCatching { input.open(uri(bad)) { _,_-> } }.isFailure)
        java.io.RandomAccessFile(bad,"rw").use { it.setLength(32L*1024*1024+1) }
        assertTrue(runCatching { input.open(uri(bad)) { _,_-> } }.isFailure)
        bad.writeText("%PDF-broken")
        assertTrue(runCatching { input.text(uri(bad)) { _,_-> } }.isFailure)
        assertTrue(runCatching { input.text(fixture("locked.pdf")) { _,_-> } }.isFailure)
        val blank=PdfDocument()
        blank.finishPage(blank.startPage(PdfDocument.PageInfo.Builder(595,842,1).create()))
        bad.outputStream().use { blank.writeTo(it) }
        blank.close()
        assertTrue(runCatching { input.text(uri(bad)) { _,_-> } }.exceptionOrNull() is ImagePage)
        assertTrue(context.cacheDir.listFiles()!!.none { it.name.startsWith("hw_in_") })
    }

    @Test fun legacyAndRevision() = runBlocking {
        val dbName="fixture-"+java.util.UUID.randomUUID()+".db"
        val dbPath=context.getDatabasePath(dbName)
        dbPath.parentFile!!.mkdirs()
        val legacy=context.openOrCreateDatabase(dbName,0,null)
        val raw=InstrumentationRegistry.getInstrumentation().context.assets.open("1.json").bufferedReader().use { it.readText() }
        val tables=org.json.JSONObject(raw).getJSONObject("database").getJSONArray("entities")
        for (i in 0 until tables.length()) {
            val t=tables.getJSONObject(i)
            fun execute(obj: org.json.JSONObject) {
                legacy.execSQL(obj.getString("createSql").replace("\${TABLE_NAME}",t.getString("tableName")))
            }
            execute(t)
            val indices=t.getJSONArray("indices")
            for (j in 0 until indices.length()) execute(indices.getJSONObject(j))
        }
        legacy.execSQL("INSERT INTO documents VALUES ('doc','Legacy','manual','draft','{}','old',1,1)")
        legacy.version=1
        legacy.close()
        val folder=File(isolated.filesDir,"handwriting/profiles").apply { mkdirs() }
        val old=File(folder,"old.json")
        old.writeText("""{"id":"old","name":"Earlier","schemaVersion":1,"glyphs":{}}""")
        val db=Room.databaseBuilder(context,HandScriptDatabase::class.java,dbName).build()
        val store=HandwritingProfileStore(isolated,AppPreferences(context),db)
        store.loadAll()
        assertEquals("Legacy",db.documentDao().getById("doc")!!.title)
        val first=store.get("old")!!
        assertEquals(1L,first.revision)
        assertEquals(2,first.schemaVersion)
        val pinned=DocumentContent(body="miagä?",selectedProfileId="old",profileRevision=1,seed=57)
        db.documentDao().update(db.documentDao().getById("doc")!!.copy(contentJson=pinned.toJson()))
        store.save(first.copy(name="Later"))
        db.close()
        val db2=Room.databaseBuilder(context,HandScriptDatabase::class.java,dbName).build()
        val after=HandwritingProfileStore(isolated,AppPreferences(context),db2)
        after.loadAll()
        val saved=DocumentContent.fromJson(db2.documentDao().getById("doc")!!.contentJson)
        assertEquals(pinned,saved)
        assertEquals("Earlier",after.get("old",saved.profileRevision)?.name)
        assertEquals("Later",after.get("old")?.name)
        assertFalse(old.exists())
        after.delete("old")
        assertNull(after.get("old",1))
        assertTrue(folder.resolve("versions").listFiles().orEmpty().none { it.name.startsWith("old.") })
        assertNotNull(db2.documentDao().getById("doc"))
        db2.documentDao().delete("doc")
        assertNull(db2.documentDao().getById("doc"))
        db2.close()
        context.deleteDatabase(dbName)
        Unit
    }

    @Test fun thirtyPagesCancelAndRestart() = runBlocking {
        val fields=input.samples(fixture("turned.pdf")) { _,_-> }
        val profile=fields.mapNotNull { it.glyph }.fold(HandwritingProfile.create("Benchmark")) { p,g -> p.withGlyph(g) }
        assertEquals(6,profile.coveredCharacterCount())
        fun paper(n: Int)=preparePaper(DocumentContent(body=List(n*28) { "miagä? miagä? miagä? miagä?" }.joinToString("\n")),profile)
        val test=paper(30)
        assertEquals(30,test.pages.size)
        val job=launch {
            PaperPainter(test).export(dir) { i,_ -> if (i==3) cancel() }
        }
        job.join()
        assertTrue(job.isCancelled)
        assertTrue(dir.listFiles()!!.none { it.extension=="part" })
        for (n in listOf(10,30)) {
            val start=android.os.SystemClock.elapsedRealtime()
            val output=PaperPainter(paper(n)).export(dir) { _,_-> }
            val elapsed=android.os.SystemClock.elapsedRealtime()-start
            android.util.Log.i("HWBenchmark","pages=$n elapsedMs=$elapsed")
            input.open(uri(output)) { _,pdf -> assertEquals(n,pdf.pageCount) }
            output.delete()
        }
    }
}
