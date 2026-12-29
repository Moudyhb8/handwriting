package com.handscript.app

import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.render.Letter
import com.handscript.app.handwriting.render.wrapTable
import org.junit.Assert.*
import com.handscript.app.ai.local.sheetFormula
import com.handscript.app.ai.local.sheetResult
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.render.HandwritingEngine
import com.handscript.app.handwriting.render.layout
import com.handscript.app.data.model.DocumentContent
import org.junit.Test
import kotlin.math.roundToInt

class SampleLayoutTest {
    @Test fun sideSketchStaysOutOfAutomaticCropsWithoutDiscardingInk() {
        val w = 640
        val h = 300
        fun image(mirror: Boolean, secondLine: Boolean): NoteLine {
            val data = ByteArray(w*h)
            for (y in 0 until h) for (x in 0 until w) {
                val figure = x >= 400 && (x <= 403 || x >= 636 || y < 4 || y >= h-4)
                val writing = x < 280 && x%15 < 8 && (y in 40..86 || secondLine && y in 168..211)
                if (figure || writing) data[y*w + if (mirror) w-1-x else x] = -1
            }
            return NoteLine(1,w,h,data)
        }
        for (mirror in listOf(false,true)) {
            val line = image(mirror,true)
            val rows = line.splitNotes(1800)
            assertEquals(3,rows.size)
            val figure = rows.single { it.possibleSketch }
            assertEquals(240,figure.width)
            assertTrue(figure.singleCandidates().isEmpty())
            assertEquals(line.alpha.count { it.toInt()!=0 },rows.sumOf { r -> r.alpha.count { it.toInt()!=0 } })
            assertTrue(sampleCandidates(listOf(figure)).isEmpty())
            assertEquals(2,sampleCandidates(rows).size)
            assertFalse(image(mirror,false).splitNotes(1800).any { it.possibleSketch })
        }
    }

    @Test fun displacedDotStaysWithItsOnlyPlausibleStem() {
        fun line(ambiguous: Boolean): NoteLine {
            val ink = ByteArray(72*60)
            for (y in 0 until 60) for (x in 0 until 72) {
                if (y <= 7 && x in 10..17 || y >= 16 && (x <= 7 || ambiguous && x in 20..27) ||
                    y in 16..58 && x in 40..71 && (x < 46 || x > 65 || y < 22 || y > 52)) {
                    ink[y*72+x] = -1
                }
            }
            return NoteLine(1,72,60,ink)
        }
        val row = line(false)
        val candidates = row.singleCandidates()
        assertEquals(2,candidates.size)
        assertEquals(60,candidates.first().height)
        assertEquals(18,candidates.first().width)
        assertEquals(row.alpha.count { it.toInt()!=0 },candidates.sumOf { piece ->
            piece.alpha.count { it.toInt()!=0 }
        })
        assertEquals(listOf("i","o"),row.isolated("io").map { it.first })
        assertTrue(line(true).isolated("iio").isEmpty())
    }

    @Test fun reviewSeparatesWeakInkClippingAndAmbiguousSpacing() {
        fun row(height: Int = 32, ink: Int = 220, second: Int = 40) =
            NoteLine(1,72,height,ByteArray(72*height) {
                val x = it % 72
                if (x in 0..11 || x in 16..27 || x in second..51 || x in 56..71) ink.toByte() else 0
            })
        val words = listOf("ab","cd")
        val all = 0..71
        assertNull(row().reviewIssue(all,words))
        assertEquals(NoteIssue.CUT_STROKE,row().reviewIssue(4..71,words))
        assertEquals(NoteIssue.CUT_STROKE,row().reviewIssue(0..47,words))
        assertNull(row().reviewIssue(0..35,listOf("ab")))
        for (h in listOf(10,15,16)) assertEquals(NoteIssue.SMALL,row(height=h).reviewIssue(all,words))
        assertNull(row(height=17).reviewIssue(all,words))
        assertEquals(NoteIssue.FAINT,row(ink=60).reviewIssue(all,words))
        assertEquals(NoteIssue.WORD_GAPS,row(second=32).reviewIssue(all,words))
        val equal = NoteLine(1,40,9,ByteArray(360) { if (it/40 in 3..5) 0 else -1 })
        assertNull(equal.reviewIssue(0..39,listOf("=")))
    }

    @Test fun perspectiveNeedsFourIndependentPaperEdges() {
        fun detect(missing: Boolean) = NotePerspective.corners(1000,1500) { x,y ->
            if ((missing || x >= 160 - y*.06f) && x < 820 + y*.08f &&
                y >= 130 - x*.05f && y < 1380 + x*.04f) 245 else 65
        }
        assertNull(NotePerspective.corners(1000,1500) { _,_ -> 255 })
        assertNull(NotePerspective.corners(1000,1500) { _,_ -> 70 })
        assertNull(detect(true))
        val points = requireNotNull(detect(false))
        for (i in 0..3) {
            val x = points[i*2]
            val y = points[i*2+1]
            assertEquals(if (i == 0 || i == 3) 160 - y*.06f else 820 + y*.08f,x,2f)
            assertEquals(if (i < 2) 130 - x*.05f else 1380 + x*.04f,y,2f)
        }
    }

    @Test fun deskewRequiresMultipleParallelRules() {
        fun grid(rise: Int, count: Int) = Array(48) { column ->
            IntArray(count) { row ->
                100 + row * 50 + (((column + .5f) / 48 - .5f) * rise).roundToInt()
            }
        }
        for (rise in listOf(-52,0,52)) {
            assertEquals(rise,NoteAlignment.estimateRise(1200,1800,grid(rise,24)))
        }
        assertEquals(0,NoteAlignment.estimateRise(1200,1800,grid(52,2)))
    }

    @Test fun sharpnessDependsOnTransitionsAndNotPenColor() {
        fun bars(edge: Int, density: Int): NoteLine {
            val width = 90
            val data = ByteArray(width * 40) { i ->
                val x = i % 30
                val distance = minOf(x, 29 - x)
                (density * minOf(edge, distance) / edge).toByte()
            }
            return NoteLine(1,width,40,data)
        }
        for (density in listOf(96,255)) {
            assertFalse(bars(1,density).hasSoftEdges())
            assertTrue(bars(6,density).hasSoftEdges())
        }
        assertFalse(NoteLine(1,10,6,ByteArray(60)).hasSoftEdges())
    }

    @Test fun darkDotOnPaleRuleIsNotErased() {
        val width = 300
        val pixels = IntArray(width * 120) { i ->
            when {
                i / width in 49..52 && i % width in 87..90 -> 0x151515
                i / width in 50..51 -> 0xa2a2a2
                else -> 0xffffff
            }
        }
        val ink = NoteInk.extract(pixels,width,120,deskewed=true)
        assertEquals(16,ink.count { it.toInt() != 0 })
    }

    @Test fun shadedGridKeepsFaintInkAndCrossings() {
        val width = 480
        val height = 288
        val pixels = IntArray(width * height)
        val strokes = BooleanArray(pixels.size)
        for (y in 0 until height) for (x in 0 until width) {
            val paper = 122 + x / 4
            val rule = x % 48 in 0..1 || y % 48 in 0..1
            val stroke = x in 113..117 && y in 72..119 || y in 81..85 && x in 361..419
            val level = when {
                stroke -> paper - if (x < 240) 46 else 100
                rule -> paper - 58
                else -> paper
            }
            pixels[y * width + x] = level * 0x010101
            strokes[y * width + x] = stroke
        }
        val mask = NoteInk.extract(pixels,width,height)
        assertEquals(strokes.count { it },mask.count { it.toInt() != 0 })
        assertTrue(strokes.indices.all { !strokes[it] || (mask[it].toInt() and 255) > 148 })
    }

    @Test fun chromaticContrastPreservesPalePensAndRejectsSolidPaper() {
        val width = 192
        val height = 96
        val pixels = IntArray(width * height) { 0xffffff }
        val colors = listOf(0xb8ffff, 0xffc7fa, 0xfff0a8, 0x173b87)
        colors.forEachIndexed { index, color ->
            val start = index * 48 + 14
            for (y in 20..65) for (x in start until start+4) pixels[y * width + x] = color
        }
        val mask = NoteInk.extract(pixels,width,height)
        assertEquals(4 * 4 * 46,mask.count { it.toInt() != 0 })
        assertTrue(mask.indices.all { (pixels[it] == 0xffffff) == (mask[it].toInt() == 0) })
        pixels.fill(0xffefbf)
        assertTrue(NoteInk.extract(pixels,width,height).all { it.toInt()==0 })
    }

    @Test fun paleStrokeOnLitSideIsNotMistakenForAdjacentShadow() {
        val width = 300
        val pixels = IntArray(width * 160) { i ->
            val x = i % width
            if (x < 140 || x in 162..166 && i / width in 30..98) 0x777777 else 0xffffff
        }
        val ink = NoteInk.extract(pixels,width,160)
        assertEquals(5*69,ink.count { it.toInt()!=0 })
    }

    @Test fun hardShadowLeavesOnlyThePenAcrossTheEdge() {
        val width = 620
        val height = 431
        for (vertical in listOf(true,false)) for (written in listOf(true,false)) {
            val paper = IntArray(width * height)
            val strokes = BooleanArray(paper.size)
            for (y in 0 until height) for (x in 0 until width) {
                val pos = y * width + x
                val dark = if (vertical) x < 198 + y/4 else y < 145 + x/6
                strokes[pos] = written && (x in 92..420 && y in 175..179 ||
                    x in 270..276 && y in 95..334)
                val level = when {
                    strokes[pos] -> 25
                    dark -> 115 + (x+y)%5
                    else -> 249
                }
                paper[pos] = level * 0x010101
            }
            val mask = NoteInk.extract(paper,width,height)
            assertEquals(strokes.count { it },mask.count { it.toInt() != 0 })
            assertTrue(strokes.indices.all { !strokes[it] || mask[it].toInt()!=0 })
        }
    }

    @Test fun shadedBlankPageDoesNotCreateWriting() {
        val pixels = IntArray(241 * 181) { (115 + it % 241 / 2) * 0x010101 }
        assertTrue(NoteInk.extract(pixels,241,181).all { it.toInt() == 0 })
    }

    @Test fun linearMathAndCompoundUnitsRemainReadable() {
        assertEquals("36 ÷ 60 = 0,6 h", sheetFormula("""36\div60=0{,}6\text{ h}"""))
        assertEquals("""\[\frac{7}{9}\]""", sheetFormula("""\frac{7}{9}"""))
        assertEquals("10:05 Uhr, Dauer 15 min", sheetResult("10:05; Dauer 15 Uhr; min"))
        assertEquals("Es ist 10:05 Uhr, noch 15 Minuten.", sheetResult("Es ist 10:05 Uhr, noch 15 Minuten. Uhr; min"))
    }

    @Test fun quantityAndUnitWrapTogetherInBothLanguages() {
        val profile = HandwritingProfile.create("layout")
        for (pair in listOf("08:37 Uhr.", "2 Minuten", "0,4 Stunden", "12 minutes")) {
            for (count in 6..18) {
                val doc = DocumentContent(body = "ab ".repeat(count) + pair, newPaper = true,
                    renderVersion = 4, sizePt = 25f, marginMm = 32f)
                val page = HandwritingEngine().layout(doc, profile).pages.single()
                val tail = page.letters.takeLast(pair.count { !it.isWhitespace() })
                assertEquals(pair.replace(" ", ""), tail.joinToString("") { it.value })
                assertEquals(1, tail.map { it.baseline }.distinct().size)
            }
        }
    }

    @Test fun standalonePartsGetOneTransportNumber() {
        val text = "a) One\nb) Two\nSee also a) above"
        assertEquals("1a) One\n1b) Two\nSee also a) above", numberBareParts(text))
        assertEquals("4. Subject\n" + text, numberBareParts("4. Subject\n" + text))
    }

    @Test fun overlappingVerticalRangesPreserveConnectedInk() {
        val width = 300
        val ink = ByteArray(width * 150)
        for (y in 0..149) for (x in 0 until width) {
            if ((y in 20..45 && x in 20..145) || (y in 42..90 && x in 32..36) ||
                (y in 96..125 && x in 150..280) || (y in 68..100 && x in 171..176)) {
                ink[y * width + x] = -1
            }
        }
        val rows = NoteLine(1,width,150,ink).splitLines(1800)
        assertEquals(2, rows.size)
        assertEquals(ink.count { it.toInt() != 0 }, rows.sumOf { r -> r.alpha.count { it.toInt()!=0 } })
        assertEquals(listOf(71,58), rows.map { it.height })
    }

    @Test fun laterPagesCanContributeEvenWhenFirstPageIsFull() {
        val input = (1..5).flatMap { page ->
            List(40) { NoteLine(page,30,12,ByteArray(360) { -1 }) }
        }
        val selected = sampleCandidates(input)
        assertEquals(32, selected.size)
        assertEquals((1..5).toSet(), selected.map { it.page }.toSet())
    }

    @Test fun longCellWrapsWithoutSplittingTimeOrLosingColumns() {
        val rows = listOf(listOf("Station", "Time", "Duration", "End"),
            listOf("Long station with spaces", "11:05", "6 min", "11:11"))
        val blocks = wrapTable(rows,0,15f,340f,25f,500f) { word, _ ->
            word.map { Letter(it.toString(),0f,0f,9f,null) }
        }
        val table = blocks.single()
        assertEquals(5, table.grid.xs.size)
        assertEquals(3, table.grid.ys.size)
        assertTrue(table.grid.ys[2]-table.grid.ys[1] > 45f)
        assertTrue(table.grid.xs.last() <= 340.01f)
        assertEquals(rows.flatten().joinToString("").replace(" ",""),table.letters.joinToString("") { it.value })
        val times = table.letters.filter { it.value == ":" }
        assertEquals(2, times.size)
        assertEquals(times.first().baseline,times.last().baseline,0.01f)
    }
}
