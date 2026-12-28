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

class SampleLayoutTest {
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
