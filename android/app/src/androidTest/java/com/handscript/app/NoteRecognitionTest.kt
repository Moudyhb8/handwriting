package com.handscript.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.document.sample.InkMask
import com.handscript.app.document.sample.NoteLine
import com.handscript.app.document.sample.NoteMatch
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.model.learn
import com.handscript.app.handwriting.model.inWord
import com.handscript.app.handwriting.model.origin
import com.handscript.app.ai.local.sheet
import com.handscript.app.ai.model.*
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Opt-in local benchmark. Only totals leave this test. Never save a user profile. */
class NoteRecognitionTest {
    private val cache get() = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir

    private fun readCrops(): List<Pair<String,NoteLine>> {
        assumeTrue(InstrumentationRegistry.getArguments().getString("recognition") == "local")
        val boxes = File(cache,"review-boxes.tsv").readLines().map { it.split('\t') }
        val crops = mutableListOf<Pair<String,NoteLine>>()
        val fd = ParcelFileDescriptor.open(File(cache,"review-notes.pdf"),ParcelFileDescriptor.MODE_READ_ONLY)
        PdfRenderer(fd).use { pdf ->
            for ((number,items) in boxes.groupBy { it[0].toInt() }) {
                pdf.openPage(number-1).use { page ->
                    val b = Bitmap.createBitmap(page.width*4,page.height*4,Bitmap.Config.ARGB_8888)
                    try {
                        b.eraseColor(Color.WHITE)
                        page.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        for (fields in items) {
                            val (x,y,right,bottom) = fields.subList(1,5).map(String::toInt)
                            val w = right-x
                            val h = bottom-y
                            val data = ByteArray(w*h) { i ->
                                val level = InkMask.light(b.getPixel(x+i%w,y+i/w))
                                if (level < 155) ((180-level)*2).coerceAtMost(255).toByte() else 0
                            }
                            crops += fields[5] to requireNotNull(NoteLine(number,w,h,data).crop(0 until w))
                        }
                    } finally { b.recycle() }
                }
            }
        }
        assertEquals(boxes.size,crops.size)
        return crops
    }

    @Test fun renderComparison() = runBlocking {
        val crops = readCrops()
        val annotations = File(cache,"review-boxes.tsv").readLines().map { it.split('\t') }
            .groupBy { it[0].toInt() }.values.flatten()
        var profile = HandwritingProfile.create("Comparison")
        for ((i,entry) in crops.withIndex()) {
            val (label,tile) = entry
            val form = tile.sample(label)
            val row = annotations[i]
            profile = profile.learn(label,if (label.length==1) form.inWord(row[6],row[7].toInt()) else form,label.length>1)
        }
        val seed = 81427L
        val repeated = "ne2Z0".map { ch -> List(10) { ch.toString() }.joinToString(" ") }
        val body = (repeated + listOf(
            "nnnnnnnnnn   eeeeeeeeee   2222222222",
            "Zeit  Zeit  Zeit  0123456789  Z2Z2 Z20Z",
            "Sonne Sonne Sonne   dinner dinner",
            "Äste über Öl   Äpfel und Grüße",
            "We arrive at 19:30, 20:00 and 20:15.",
            "An einem sonnigen Morgen gingen wir gemeinsam bis zum Fluss und nahmen die kleine Brücke. Dann liefen wir langsam wieder zurück."
        )).joinToString("\n")
        val solution = SolutionDocument(documentId="fixture",detectedLanguage="de",exercises=listOf(
            ExerciseSolution("1","Summe",steps=listOf(SolutionStep(1,"Gleicher Nenner.", """\frac{1}{4}+\frac{2}{4}=\frac{3}{4}""")),finalResult="Drei Viertel."),
            ExerciseSolution("2","Wurzel",steps=listOf(SolutionStep(1,"", """\sqrt{49}=7""")),finalResult="7"),
            ExerciseSolution("3","Zeiten",finalResult="45 Minuten",table=listOf(
                listOf("Beginn","Ende","Dauer"),listOf("19:30","20:00","30 min"),listOf("20:00","20:15","15 min")
            ))
        ))
        val stats = StringBuilder("sheet\tindex\tlabel\tbase\torigin\tpaths\tthickness\tbaseline\tx\tadvance\n")
        for ((name,doc) in listOf(
            "forms" to DocumentContent(body=body,seed=seed,newPaper=true,pageNumbers=false,
                pageBackground="BLANK",renderVersion=4,sizePt=20f,naturalness=.88f),
            "math" to solution.sheet(seed).copy(renderVersion=4,pageNumbers=false,pageBackground="BLANK")
        )) {
            val paper = preparePaper(doc,profile)
            assertEquals(1,paper.pages.size)
            val page = paper.pages.single()
            val again = preparePaper(DocumentContent.fromJson(doc.toJson()),profile).pages.single()
            assertEquals(page.letters.map { it.glyph?.strokes },again.letters.map { it.glyph?.strokes })
            assertEquals(page.letters.map { it.baseline },again.letters.map { it.baseline })
            if (name=="forms") assertEquals("ne2Z0".map { it.toString().repeat(10) }.joinToString(""),
                page.letters.take(50).joinToString("") { it.value })
            else {
                assertTrue(page.tables.isNotEmpty())
                assertTrue(paper.expressionWarnings.isEmpty())
            }
            val options = mutableListOf<String>()
            for ((i,letter) in page.letters.withIndex()) {
                val g = letter.glyph
                val id = g?.variantId?.substringBefore('@') ?: "-"
                if (id !in options) options += id
                val hash = g?.strokes?.flatMap { it.points.map { p -> p.x to p.y } }?.hashCode()
                stats.appendLine(listOf(name,i,letter.value,options.indexOf(id),g.origin,hash,
                    g?.strokeThickness,letter.baseline,letter.x,letter.advance).joinToString("\t"))
            }
            val painter = PaperPainter(paper,InstrumentationRegistry.getInstrumentation().targetContext)
            val pdf = painter.export(cache) { _,_ -> }
            try { pdf.copyTo(File(cache,"comparison-$name.pdf"),overwrite=true) } finally { pdf.delete() }
            val cfg = paper.dimensions(0)
            val bmp = Bitmap.createBitmap((cfg.pageWidthPt*2).toInt(),(cfg.pageHeightPt*2).toInt(),Bitmap.Config.ARGB_8888)
            try {
                bmp.eraseColor(Color.WHITE)
                painter.draw(Canvas(bmp).apply { scale(2f,2f) },0)
                File(cache,"comparison-$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG,100,it) }
            } finally { bmp.recycle() }
        }
        File(cache,"comparison.tsv").writeText(stats.toString())
    }

    @Test fun heldOutCrops() {
        val crops = readCrops()
        val samples = crops.map { (label,tile) -> tile.sample(label) }
        var triples=0
        var alternatives=0
        var pairedCorrect=0
        var hiddenWrong=0
        var singleCorrect=0
        var singleWrong=0
        var correct = 0
        var wrong = 0
        var unknown = 0
        var novel = 0
        var wrongNovel = 0
        for ((i,entry) in crops.withIndex()) {
            var profile = HandwritingProfile.create("Evaluation")
            var seen = false
            for ((j,sample) in samples.withIndex()) {
                if (i == j || samples[i].maskPng == sample.maskPng) continue
                val label = crops[j].first
                profile = profile.learn(label,sample,part=label.length>1)
                if (label == entry.first) seen = true
            }
            if (!seen) novel++
            val matcher=NoteMatch(profile)
            val suggestion=matcher.suggest(entry.second)
            val options=matcher.choices(entry.second)
            assertEquals(suggestion,options.singleOrNull())
            if(options.size>=2) {
                if(options.size==3) triples++
                alternatives++
                if(entry.first in options) pairedCorrect++
            }
            val sparse=profile.copy(
                glyphs=profile.glyphs.mapValues { it.value.take(1) },
                joins=profile.joins.mapValues { it.value.take(1) },
                words=profile.words.mapValues { it.value.take(1) })
            when(NoteMatch(sparse).suggest(entry.second)) {
                null -> Unit
                entry.first -> singleCorrect++
                else -> singleWrong++
            }
            // No identical label or mask in this second, harder open-set control.
            val unseen=profile.copy(
                glyphs=profile.glyphs.filterValues { it.firstOrNull()?.char?.toString()!=entry.first },
                joins=profile.joins-entry.first,
                words=profile.words-entry.first)
            if(NoteMatch(unseen).suggest(entry.second)!=null) hiddenWrong++
            when (suggestion) {
                null -> unknown++
                entry.first -> correct++
                else -> {
                    wrong++
                    if (!seen) wrongNovel++
                }
            }
        }
        assertEquals(crops.size,correct+wrong+unknown)
        assertTrue(correct > 0)
        File(cache,"review-counts.txt").writeText(
            "total=${crops.size} correct=$correct wrong=$wrong unknown=$unknown unseen=$novel wrongUnseen=$wrongNovel pairs=$alternatives triples=$triples pairedCorrect=$pairedCorrect hiddenWrong=$hiddenWrong singleRight=$singleCorrect singleWrong=$singleWrong\n"
        )
    }
}
