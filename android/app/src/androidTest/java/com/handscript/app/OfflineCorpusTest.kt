package com.handscript.app

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.Debug
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.ai.local.LocalWorksheetSolver
import com.handscript.app.ai.local.WorksheetPage
import com.handscript.app.ai.local.sheet
import com.handscript.app.document.pdf.PaperPainter
import com.handscript.app.document.pdf.preparePaper
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.render.withHandEstimates
import com.handscript.app.presentation.studio.standard
import com.handscript.app.handwriting.render.estimate
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Separate local throughput run, opt in with -e corpus 100. No account, external files or telemetry. */
class OfflineCorpusTest {
    private val context=InstrumentationRegistry.getInstrumentation().targetContext
    private fun now()=SystemClock.elapsedRealtime()

    private fun makePdf(file:File,index:Int,text:String) {
        val width=if(index%3==0) 792 else 595
        val height=if(index%3==0) 612 else 842
        val pdf=PdfDocument()
        try {
            val page=pdf.startPage(PdfDocument.PageInfo.Builder(width,height,1).create())
            page.canvas.drawColor(Color.WHITE)
            val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize=16f+index%7
                color=Color.BLACK
            }
            page.canvas.drawText(text,35f+index%5*12,60f+index%9*27,paint)
            pdf.finishPage(page)
            file.outputStream().use { pdf.writeTo(it) }
        } finally { pdf.close() }
    }

    private fun emit(data:String) {
        InstrumentationRegistry.getInstrumentation().sendStatus(2,Bundle().apply {
            putString("stream","\nHW-CORPUS "+data+"\n")
        })
    }

    @Test fun digitalWorksheets() = runBlocking {
        val count=InstrumentationRegistry.getArguments().getString("corpus")?.toIntOrNull() ?: 0
        assumeTrue(count in 1..100)
        val solver=LocalWorksheetSolver()
        val profile=standard.withGlyph(standard.estimate('a')).withHandEstimates()
        val input=PdfInput(context)
        val directory=File(context.cacheDir,"exports").apply { mkdirs() }
        val digests=mutableSetOf<String>()
        val failed=mutableListOf<Int>()
        for(i in 1..count) {
            val file=File.createTempFile("corpus_",".pdf",directory)
            try {
                val n=10+i
                val b=2+(i*7)%13
                val (expression,expected)=when(i%5) {
                    0 -> "$n + $b" to n+b
                    1 -> "$n - $b" to n-b
                    2 -> "$n * $b" to n*b
                    3 -> "${n*b} / $b" to n
                    else -> "$n + 2 * $b" to n+2*b
                }
                val lang=if(i%2==0) "en" else "de"
                val intro=if(lang=="en") "Calculate" else "Berechne"
                val text="$i) $intro $expression"
                makePdf(file,i,text)
                val digest=MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
                assertTrue(digests.add(digest))
                val uri=FileProvider.getUriForFile(context,context.packageName+".fileprovider",file)
                val start=now()
                val layout=input.positioned(uri) { _,_ -> }
                val parsed=now()
                assertEquals(text,layout.body.trim())
                val solution=solver.solve(listOf(WorksheetPage(layout.body)),if(lang=="en") "de" else "en")
                val answer=solution.exercises.single()
                val doc=solution.sheet(i.toLong())
                val preview=preparePaper(doc,profile)
                val ready=now()
                val output=PaperPainter(preview,context).export(directory) { _,_ -> }
                val written=now()
                try {
                    ParcelFileDescriptor.open(output,ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                        PdfRenderer(fd).use { pdf -> assertEquals(1,pdf.pageCount) }
                    }
                    val status=when {
                        solution.detectedLanguage!=lang -> "LANG"
                        answer.exerciseId!=i.toString() -> "ID"
                        answer.finalResult.replace('−','-')!=expected.toString() -> "ANSWER"
                        preview.missing.isNotEmpty() -> "MISSING"
                        else -> "OK"
                    }
                    if(status!="OK") failed+=i
                    val pss=if(i%10==0) Debug.getPss() else 0L
                    emit("$i,$lang,$digest,$expected,$status,${parsed-start},${ready-parsed},${written-ready},${output.length()},$pss")
                } finally { output.delete() }
            } finally { file.delete() }
        }
        assertEquals(count,digests.size)
        assertTrue("Unexpected cases $failed",failed.isEmpty())
    }

    @Test fun structuredSheets() = runBlocking {
        val mode=InstrumentationRegistry.getArguments().getString("structured")
        assumeTrue(mode in listOf("yes","sample-replay"))
        val solver = LocalWorksheetSolver()
        val replay = mode=="sample-replay"
        val profile = if(replay) {
            val saved=File(context.cacheDir,"sample-replay")
            val original=com.handscript.app.data.model.DocumentContent.fromJson(File(saved,"doc.json").readText())
            kotlinx.serialization.json.Json { ignoreUnknownKeys=true }
                .decodeFromString<com.handscript.app.handwriting.model.HandwritingProfile>(File(saved,"profile.json").readText())
                .also { check(it.id==original.selectedProfileId && it.revision==original.profileRevision) }
        } else standard.withGlyph(standard.estimate('a')).withHandEstimates()
        val directory = File(context.cacheDir, "exports").apply { mkdirs() }
        val input = PdfInput(context)
        for (en in listOf(false, true)) {
            val language = if (en) "en" else "de"
            val lines = if (en) listOf(
                "1) Solve the system: 2x + y = 8; x - y = 1",
                "2) Find the mean of 2.5, 1, -3, 5.5",
                "3) Find the median of 9, 2, 4, 3"
            ) else listOf(
                "1) Löse das Gleichungssystem: 2x + y = 8; x - y = 1",
                "2) Berechne den Mittelwert von 2,5; 1; -3; 5,5",
                "3) Bestimme den Median von 9; 2; 4; 3"
            )
            val name=if (replay) "personal-$language" else "structured-$language"
            val source = File(directory, "$name.pdf")
            val pdf = PdfDocument()
            try {
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(595,842,1).create())
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 16f }
                lines.forEachIndexed { index, text ->
                    page.canvas.drawText(text, 42f, 85f + 36f * index, paint)
                }
                pdf.finishPage(page)
                source.outputStream().use { pdf.writeTo(it) }
            } finally { pdf.close() }
            val uri = FileProvider.getUriForFile(context,context.packageName+".fileprovider",source)
            val layout = input.positioned(uri) { _,_ -> }
            val solution = solver.solve(listOf(WorksheetPage(layout.body)), if (en) "de" else "en")
            assertEquals(language,solution.detectedLanguage)
            assertEquals(listOf("1","2","3"),solution.exercises.map { it.exerciseId })
            assertEquals(listOf("x = 3, y = 2",if (en) "1.5" else "1,5",if (en) "3.5" else "3,5"),
                solution.exercises.map { it.finalResult })
            val preview = preparePaper(solution.sheet(81427L), profile)
            if (!replay) assertTrue(preview.missing.isEmpty())
            else {
                val letters=preview.pages.flatMap { it.letters }
                val ids=profile.glyphs.values.flatten().map { it.variantId }.toSet()
                val personal=letters.count { it.glyph?.variantId?.substringBefore('@') in ids }
                check(personal>0)
                File(directory,"$name.txt").writeText("placements=${letters.size} knownVariant=$personal missing=${preview.missing.size}\n")
            }
            val result = PaperPainter(preview,context).export(directory) { _,_ -> }
            ParcelFileDescriptor.open(result,ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                PdfRenderer(fd).use { assertEquals(1,it.pageCount) }
            }
            result.copyTo(File(directory, "$name-answers.pdf"), overwrite=true)
            result.delete()
        }
    }
}
