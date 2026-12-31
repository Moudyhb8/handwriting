package com.handscript.app

import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.estimate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.Base64

/** The same synthetic eight-letter profile as the two-page German worksheet. */
class WritingPageTest {
    @Test fun mixedHandwriting() = runBlocking {
        val test = InstrumentationRegistry.getInstrumentation()
        val context = test.targetContext
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val input = PdfInput(context)
        fun source(name: String): android.net.Uri {
            val file = File(dir, name)
            test.context.assets.open(name).use { stream ->
                file.outputStream().use { stream.copyTo(it) }
            }
            return FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        }
        var pen = HandwritingProfile.create("Sample")
        for (file in listOf("B-Start.pdf", "C-Ergaenzen.pdf")) {
            val fields = input.samples(source(file)) { _, _ -> }
            pen = LetterDrafts.complete(context, pen.addSamples(fields.mapNotNull { it.glyph }))
        }
        val layout = input.positioned(source("positions.pdf")) { _, _ -> }
        val doc = DocumentContent(body = layout.body, renderVersion = 4, seed = 42, naturalness = .8f,
            originalLayout = Base64.getEncoder().encodeToString(layout.pack()), pageCount = layout.pages.size)
        val paper = preparePaper(doc, pen)
        // A saved draft from the old renderer must also benefit, without being rewritten.
        val old = pen.copy(approximations = pen.approximations + ("ä" to
            HandwritingProfile.create("Old").estimate('ä')
                .copy(variantId = "est-" + Glyph.idFor('ä'))))
        val reopened = preparePaper(doc, old)
        val oldLetter = reopened.pages.first().letters.first { it.value == "ä" }
        assertEquals("personal-umlaut", oldLetter.glyph!!.source)
        assertEquals("style-estimate", old.approximations.getValue("ä").source)
        val letters = paper.pages.flatMap { it.letters }
        val output = PaperPainter(paper, context).export(dir) { _, _ -> }
        output.copyTo(File(dir, "water.pdf"), overwrite = true)
        File(dir, "water.tsv").printWriter().use { log ->
            log.println("page\toffset\tchar\torigin\tx\tbase\tinkTop\tinkBottom\tem\twidth\tfit\tpen")
            paper.pages.forEachIndexed { index, page ->
                for (letter in page.letters) {
                    val g = requireNotNull(letter.glyph)
                    val b = BoundingBox.fromStrokes(g.strokes)
                    val em = requireNotNull(letter.fitted)
                    fun y(v: Float) = letter.baseline + (v - g.baseline) * em * letter.pose.height
                    log.println(listOf(index, letter.anchor!!.offset, letter.value, g.source, letter.x, letter.baseline,
                        y(b.minY), y(b.maxY), em, g.width, letter.widthFit, finePenWidth(g.strokeThickness)).joinToString("\t"))
                }
            }
        }
        val flow = preparePaper(DocumentContent(
            body = "Im März erwärmt die Sonne das Wasser.\nÜber den Flüssen hängen Wolken.\n" +
                "Müde Vögel ziehen südwärts.\nÄpfel, Öl und frisches Gemüse.\n" +
                "Jürgen trägt zwölf Bücher ins Büro.\nDie Gärten blühen im Frühling.",
            renderVersion = 4, newPaper = true, naturalness = .8f, pageNumbers = false,
            pageBackground = "BLANK", sizePt = 16f, seed = 49
        ), pen)
        val free = PaperPainter(flow, context).export(dir) { _, _ -> }
        free.copyTo(File(dir, "text.pdf"), overwrite = true)
        assertTrue(flow.missing.isEmpty())
        assertEquals(8, pen.glyphs.size)
        assertEquals(653, letters.size)
        assertEquals(358, letters.count { pen.hasCharacter(it.value.single()) })
        assertEquals(2, paper.pages.size)
        assertTrue(paper.missing.isEmpty())
        assertTrue(paper.pages.flatMap { it.fitNotes }.none { it.overflow })
        // Verify both modes, including the body of the composite umlaut and the
        // geometry of an estimated letter without a hand-drawn counterpart.
        for (page in paper.pages + flow.pages) {
            for (letter in page.letters.filter { it.value.single() in "äöüÄÖÜmwflkh" }) {
                val g = requireNotNull(letter.glyph)
                val box = BoundingBox.fromStrokes(g.strokes)
                val error = box.maxY + finePenWidth(g.strokeThickness) / 2 - g.baseline
                assertTrue("Baseline of ${letter.value}: $error", kotlin.math.abs(error) <= 6f)
            }
        }
    }
}
