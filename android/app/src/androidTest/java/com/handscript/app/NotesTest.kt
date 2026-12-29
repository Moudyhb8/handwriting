package com.handscript.app

import android.graphics.*
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.document.sample.*
import com.handscript.app.document.pdf.*
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.handwriting.model.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import java.io.File
import org.junit.Test
import org.junit.Assert.*

class NotesTest {
    @Test fun penOutliersAreFilteredOnlyOnRenderCopiesWithAlternatives() = runBlocking {
        fun loop(label: String, thickness: Int) = NoteLine(1,70,90,ByteArray(70*90) {
            val x = it%70
            val y = it/70
            if (minOf(x,69-x,y,89-y)<thickness) -1 else 0
        }).sample(label)
        // Use an almost filled loop: the outlier threshold applies to normalized widths.
        val group = listOf(1,7,9,10,33).map { loop("o",it) }
        val thin = loop("a",1)
        val profile = HandwritingProfile.create("Weights").addSamples(group+thin)
        val original = Json.encodeToString(profile)
        val render = OpticalInk.prepare(profile,personal=true,inkflow=true)
        val kept = render.variantsFor('o')
        assertEquals(group.subList(1,4).map { it.variantId },kept.map { it.variantId })
        val broad = loop("o",26)
        val intermediate = HandwritingProfile.create("Broad")
            .addSamples(group.dropLast(1)+broad+thin)
        val normalized = OpticalInk.prepare(intermediate,personal=true,inkflow=true)
        val accepted = normalized.variantsFor('o').single { it.variantId == broad.variantId }
        assertEquals(kept.first().strokeThickness,accepted.strokeThickness,.01f)
        assertEquals(thin.variantId,render.variantsFor('a').single().variantId)
        val all = kept + render.variantsFor('a')
        assertTrue(all.all { it.strokes.isNotEmpty() && it.origin==Origin.SAMPLE })
        assertTrue(all.map { it.strokeThickness }.distinct().single() in 5f..11f)
        val doc = DocumentContent(body="ooo a",renderVersion=4,newPaper=true,pageNumbers=false)
        val paper = preparePaper(doc,profile)
        assertEquals("oooa",paper.pages.single().letters.joinToString("") { it.value })
        assertTrue(paper.pages.single().letters.all { it.glyph.origin==Origin.SAMPLE })
        val file = PaperPainter(paper,context).export(dir) { _,_ -> }
        try {
            PdfInput(context).open(uri(file)) { _,pdf -> assertEquals(1,pdf.pageCount) }
        } finally { file.delete() }
        assertEquals(original,Json.encodeToString(profile))
    }

    @Test fun smallDotVisibleInBothPreviewAndExport() = runBlocking {
        val mask = ByteArray(12*64) { i ->
            val x = i%12
            val y = i/12
            if (x in 5..6 && y < 2 || x in 3..8 && y >= 21) -1 else 0
        }
        val profile = HandwritingProfile.create("Dots").learn("i",NoteLine(1,12,64,mask).sample("i"))
        val original = profile.variantsFor('i').single().maskPng
        val doc = DocumentContent(body="i",renderVersion=4,pageNumbers=false,
            pageBackground="BLANK",newPaper=true,sizePt=28f)
        val paper = preparePaper(doc,profile)
        val glyph = requireNotNull(paper.pages.single().letters.single().glyph)
        assertEquals(Origin.SAMPLE,glyph.origin)
        assertEquals(2,glyph.strokes.size)
        val painter = PaperPainter(paper,context)
        val file = painter.export(dir) { _,_ -> }
        try {
            PdfInput(context).open(uri(file)) { _,pdf ->
                pdf.openPage(0).use { page ->
                    val image = Bitmap.createBitmap(page.width*3,page.height*3,Bitmap.Config.ARGB_8888)
                    try {
                        fun bands(): List<Int> {
                            val row = IntArray(image.width)
                            val starts = mutableListOf<Int>()
                            var last = -2
                            for (y in 0 until image.height) {
                                image.getPixels(row,0,image.width,0,y,image.width,1)
                                if (row.none { InkMask.light(it)<170 }) continue
                                if (y-last>1) starts += y
                                last = y
                            }
                            return starts
                        }
                        image.eraseColor(Color.WHITE)
                        painter.draw(Canvas(image).apply { scale(3f,3f) },0)
                        val preview = bands()
                        assertEquals("dot and stem in preview",2,preview.size)
                        image.eraseColor(Color.WHITE)
                        page.render(image,null,null,android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val saved = bands()
                        assertEquals("dot and stem in PDF",2,saved.size)
                        assertTrue(preview.zip(saved).all { (a,b) -> kotlin.math.abs(a-b)<=2 })
                    } finally { image.recycle() }
                }
            }
        } finally { file.delete() }
        assertEquals(original,profile.variantsFor('i').single().maskPng)
    }

    @Test fun smallPenDisplacementRequiresAnUnambiguousMatch() {
        fun shape(shift: Int) = NoteLine(1,48,48,ByteArray(48*48) { pos ->
            val x = pos%48
            val y = pos/48
            if (x in 12+shift..15+shift || x in 36+shift..39+shift ||
                y in 20..23 || y in 0..3 && x in 12..39) -1 else 0
        })
        val first = shape(0)
        val shifted = shape(2)
        val profile = HandwritingProfile.create("Offsets").learn("a",first.sample("a"))
        assertEquals("a",NoteMatch(profile).suggest(shifted))
        val ambiguous = profile.learn("b",first.sample("b"))
        assertNull(NoteMatch(ambiguous).suggest(shifted))
    }

    @Test fun visualWidthCorrectionMustNotChangeTheShapeUsedForRecognition() {
        val ink=ByteArray(36*48) { i ->
            val x=i%36; val y=i/36
            if (x in 3..6 || y in 42..45 || y in 6..9 && x<25) -1 else 0
        }
        val tile=NoteLine(1,36,48,ink)
        val sample=tile.sample("E")
        val profile=HandwritingProfile.create("Width").learn("E",sample.copy(width=sample.width*2.5f))
        val loaded=Json.decodeFromString<HandwritingProfile>(Json.encodeToString(profile))
        val lighter=NoteLine(1,36,48,ByteArray(ink.size) { if(ink[it].toInt()!=0) 150.toByte() else 0 })
        assertEquals("E",NoteMatch(loaded).suggest(lighter))
        assertNull(NoteMatch(loaded).suggest(NoteLine(1,36,48,ByteArray(36*48))))
        assertNull(NoteMatch(loaded.learn("L",tile.sample("L"))).suggest(lighter))
    }

    @Test fun joinedInkIsRecognizedOnlyWithAnUnambiguousSavedLabel() {
        val mask = ByteArray(72*46) { i ->
            val x = i%72
            val y = i/72
            if (x in 6..10 && y in 17..40 || x in 6..10 && y in 3..7 ||
                x in 43..48 && y in 0..45 || x in 31..65 && y in 15..18 ||
                x in 0..71 && y in 36..40) -1 else 0
        }
        val tile = NoteLine(1,72,46,mask)
        assertTrue(tile.isolated("it").isEmpty())
        val empty = HandwritingProfile.create("Joined")
        assertNull(NoteMatch(empty).suggest(tile))
        val learned = empty.learn("it",tile.sample("it"),part=true)
        val loaded = Json.decodeFromString<HandwritingProfile>(Json.encodeToString(learned))
        assertEquals("it",NoteMatch(loaded).suggest(tile))
        assertTrue(loaded.glyphs.isEmpty() && loaded.words.isEmpty())
        val conflict = loaded.learn("tt",tile.sample("tt"),part=true)
        assertNull(NoteMatch(conflict).suggest(tile))
        val paper = preparePaper(DocumentContent(body="mit",renderVersion=4),loaded)
        val page = paper.pages.single()
        assertEquals("mit",page.letters.joinToString("") { it.value })
        val pair = page.letters.single { it.value=="it" }
        assertEquals(Origin.SAMPLE,pair.glyph.origin)
        // OpticalInk traces the confirmed mask into pen strokes for render version 4.
        val drawn = requireNotNull(pair.glyph)
        assertEquals(tile.fingerprint(),drawn.inkGrid)
        assertEquals("scan-centerline",drawn.form)
        assertTrue(drawn.strokes.isNotEmpty())
        runBlocking {
            val file = PaperPainter(paper,context).export(dir) { _,_ -> }
            try {
                PdfInput(context).open(uri(file)) { _,pdf -> assertEquals(1,pdf.pageCount) }
            } finally { file.delete() }
        }
    }

    @Test fun trapezoidDoesNotIntroduceSpuriousWordBoundaries() {
        val source = Bitmap.createBitmap(1200,1800,Bitmap.Config.ARGB_8888)
        val image = Bitmap.createBitmap(1200,1800,Bitmap.Config.ARGB_8888)
        try {
            source.eraseColor(Color.WHITE)
            assertFalse(NotePerspective.rectify(source))
            val canvas = Canvas(source)
            val pen = Paint().apply { color = Color.LTGRAY; strokeWidth = 2f }
            for (y in 50 until 1800 step 64) canvas.drawLine(0f,y.toFloat(),1200f,y.toFloat(),pen)
            pen.color = Color.BLACK
            for (y in listOf(180f,550f)) for (x in listOf(90f,240f,390f)) {
                canvas.drawRect(x,y,x+100f,y+44f,pen)
            }
            val matrix = Matrix()
            assertTrue(matrix.setPolyToPoly(floatArrayOf(0f,0f,1200f,0f,1200f,1800f,0f,1800f),0,
                floatArrayOf(185f,143f,1025f,70f,1150f,1720f,54f,1680f),0,4))
            image.eraseColor(Color.DKGRAY)
            Canvas(image).drawBitmap(source,matrix,Paint(Paint.FILTER_BITMAP_FLAG))
            assertTrue(NotePerspective.rectify(image))
            val lines = Notebook.lines(image,1,deskewed=true)
            assertEquals(2,lines.size)
            for (line in lines) {
                assertTrue("line width ${line.width}",line.width in 395..406)
                val words = line.regions().map { requireNotNull(line.crop(it)) }
                assertEquals(3,words.size)
                assertTrue(words.all { it.width in 95..106 })
            }
        } finally { source.recycle(); image.recycle() }
    }

    @Test fun twoLinesSurviveRotatedSquaredPaper() {
        for (angle in listOf(-2.5f, 0f, 2.5f)) {
            val page = Bitmap.createBitmap(1200,1800,Bitmap.Config.ARGB_8888)
            try {
                page.eraseColor(Color.WHITE)
                val canvas = Canvas(page)
                canvas.rotate(angle,600f,900f)
                val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    strokeWidth = 2f
                    color = Color.rgb(159,159,159)
                }
                for (x in 25 until 1200 step 54) canvas.drawLine(x.toFloat(),0f,x.toFloat(),1800f,pen)
                for (y in 25 until 1800 step 54) canvas.drawLine(0f,y.toFloat(),1200f,y.toFloat(),pen)
                pen.color = Color.BLACK
                for (y in listOf(170f,350f)) for (x in 200..520 step 20) {
                    canvas.drawRect(x.toFloat(),y,x+6f,y+44f,pen)
                }
                val aligned = NoteAlignment.straighten(page)
                assertEquals(angle != 0f,aligned)
                val lines = Notebook.lines(page,1,deskewed=aligned)
                assertEquals("angle $angle",2,lines.size)
                for (row in lines) {
                    assertTrue("angle $angle, width ${row.width}",row.width in 295..330)
                    assertTrue(row.height in 38..48)
                }
            } finally { page.recycle() }
        }
    }

    @Test fun confirmMathSymbolFromNotes() {
        val width=40
        val height=12
        // Locate and crop the operator in a whole page, including a notebook rule.
        val page=Bitmap.createBitmap(220,120,Bitmap.Config.ARGB_8888)
        val tile=try {
            page.eraseColor(Color.WHITE)
            val canvas=Canvas(page)
            val pen=Paint().apply { color=Color.BLACK }
            canvas.drawRect(0f,92f,220f,94f,pen)
            canvas.drawRect(50f,50f,90f,53f,pen)
            canvas.drawRect(50f,56f,90f,59f,pen)
            Notebook.lines(page,1).single()
        } finally { page.recycle() }
        assertFalse(tile.plausibleFor("m"))
        assertTrue(tile.plausibleFor("="))
        assertTrue(validLabel("√") && validLabel("π") && !validLabel("√2") && !validLabel("2=2"))
        val profile=HandwritingProfile.create("Math").learn("=",tile.sample("="))
        assertEquals(setOf('='),profile.coverage().real)
        assertFalse(profile.coverage().text)
        val fromDisk=Json.decodeFromString<HandwritingProfile>(Json.encodeToString(profile))
        val saved=fromDisk.variantsFor('=').single()
        assertNotNull(saved.maskPng)
        assertEquals(profile.variantsFor('=').single(),saved)
        val paper=preparePaper(DocumentContent(body="=",renderVersion=4),fromDisk)
        assertEquals(Origin.SAMPLE,paper.pages.single().letters.single().glyph.origin)
        assertFalse(NoteLine(1,width,height,ByteArray(width*height)).plausibleFor("="))
    }

    private val context=InstrumentationRegistry.getInstrumentation().targetContext
    private val dir=File(context.cacheDir,"exports").apply { mkdirs() }
    private fun uri(file:File)=FileProvider.getUriForFile(context,context.packageName+".fileprovider",file)

    @Test fun linesToPersonalPdf()=runBlocking {
        val file=File(dir,"notebook.pdf")
        val paint=Paint().apply { color=Color.BLACK; strokeWidth=4f; style=Paint.Style.STROKE }
        val doc=PdfDocument()
        try {
            repeat(3) { i ->
                val page=doc.startPage(PdfDocument.PageInfo.Builder(500,700,i+1).create())
                for(y in listOf(100f,200f)) {
                    page.canvas.drawOval(40f,y,58f,y+25f,paint)
                    page.canvas.drawOval(68f,y,86f,y+25f,paint)
                    page.canvas.drawLine(130f,y,140f,y+25f,paint)
                    page.canvas.drawLine(140f,y+25f,150f,y,paint)
                }
                doc.finishPage(page)
            }
            file.outputStream().use { doc.writeTo(it) }
        } finally { doc.close() }
        val lines=Notebook.read(context,PdfInput(context),uri(file)) { _,_-> }
        assertEquals(listOf(1,1,2,2,3,3),lines.map { it.page })
        val row=lines.first()
        assertTrue(row.regions(count=9).isEmpty())
        val tiles=row.regions().map { row.crop(it)!! }
        assertEquals(2,tiles.size)
        assertEquals(2,tiles.first().isolated("oo").size)
        assertTrue(tiles.last().isolated("ei").isEmpty())
        val separated=NoteLine(1,60,20,ByteArray(60*20) { i -> if(i%15<8) -1 else 0 })
        assertEquals(listOf("sch","ch"),separated.connections("schu").map { it.first })
        assertTrue(separated.connections("steht").isEmpty())
        val o=tiles[0].separated().first()
        val known=HandwritingProfile.create("letters").learn("o",o.sample("o"))
        assertEquals("oo",NoteMatch(known).suggest(tiles[0]))
        val a=HandwritingProfile.create("Notes").learn("oo",tiles[0].sample("oo"))
            .learn("v",tiles[1].sample("v"))
        assertEquals("oo v",NoteMatch(a).suggest(lines.last()))
        assertNull(NoteMatch(a.learn("xx",tiles[0].sample("xx"))).suggest(row))
        val guesses=LetterDrafts.create(context,a,setOf("v","z","Ö","!","√"))
        assertEquals(setOf("z","Ö","!","√"),guesses.keys)
        assertTrue(guesses.values.all { it.origin==Origin.ESTIMATE && !it.isFallback })
        val p=a.copy(approximations=guesses)
        val d=DocumentContent(body="oo v zÖ",renderVersion=2,naturalness=.8f)
        val paper=preparePaper(d,p)
        assertTrue(paper.missing.isEmpty())
        assertEquals(listOf("oo","v","z","Ö"),paper.pages.single().letters.map { it.value })
        val loaded=Json.decodeFromString<HandwritingProfile>(Json.encodeToString(p))
        assertEquals(paper.pages,preparePaper(d,loaded).pages)
        val output=PaperPainter(paper,context).export(dir) { _,_-> }
        PdfInput(context).open(uri(output)) { _,pdf -> assertEquals(1,pdf.pageCount) }
        output.delete()
        file.delete()
        Unit
    }
}
