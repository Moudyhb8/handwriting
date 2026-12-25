package com.handscript.app

import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.PaperPainter
import com.handscript.app.document.pdf.preparePaper
import com.handscript.app.handwriting.model.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class EstimateExportTest {
    @Test fun missingDigitsStayHandwritten() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        fun sample(ch: Char, points: List<Pair<Float, Float>>): Glyph {
            val stroke = Stroke(points.mapIndexed { i, p -> StrokePoint(p.first, p.second, i.toLong()) })
            val box = BoundingBox.fromStrokes(listOf(stroke))
            return Glyph(
                Glyph.idFor(ch), ch.code, listOf(stroke), box, 74f, box.width, box.height,
                box.width + 10f, strokeThickness = 6.2f, variantId = "n-$ch", source = "notes",
            )
        }
        val oval = (0..16).map { i ->
            val a = Math.PI * 2.0 * i / 16.0
            (26f + 16f * kotlin.math.cos(a).toFloat()) to (40f + 28f * kotlin.math.sin(a).toFloat())
        }
        val profile = HandwritingProfile.create("Teilprobe")
            .withGlyph(sample('o', oval))
            .withGlyph(sample('l', listOf(18f to 6f, 17f to 74f)))
            .withGlyph(sample('s', listOf(38f to 32f, 24f to 22f, 10f to 32f, 14f to 46f, 36f to 54f, 40f to 66f, 24f to 74f, 10f to 66f)))
            .withGlyph(sample('-', listOf(6f to 52f, 46f to 52f)))
        val paper = preparePaper(DocumentContent(body = "√(9) + 2² = 7\nxyz 508", renderVersion = 4, sizePt = 22f), profile)
        assertTrue(paper.missing.toString(), paper.missing.isEmpty())
        val letters = paper.pages.single().letters.filter { it.value.isNotBlank() }
        assertTrue(letters.all { it.glyph != null && !it.glyph!!.isFallback })
        assertTrue(letters.filter { it.value.any { ch -> ch.isDigit() || ch in "xyz√+²=" } }
            .all { it.glyph.origin == Origin.ESTIMATE })
        File(dir, "Schaetzung.txt").writeText(
            "size ${paper.size}\n" + letters.joinToString("\n") {
                "${it.value} h=${it.glyph!!.height} w=${it.glyph!!.width} adv=${it.advance} x=${it.x} base=${it.baseline} src=${it.glyph!!.source}"
            }
        )
        val file = PaperPainter(paper, context).export(dir) { _, _ -> }
        file.copyTo(File(dir, "Schaetzung.pdf"), true)
        file.delete()
        assertTrue(File(dir, "Schaetzung.pdf").length() > 400)
    }
}
