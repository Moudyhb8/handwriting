package com.handscript.app

import com.handscript.app.ai.local.LocalWorksheetSolver
import com.handscript.app.ai.local.WorksheetPage
import com.handscript.app.ai.local.sheet
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class StructuredCalculationsTest {
    private val solver = LocalWorksheetSolver()
    private fun answer(text: String, hint: String = "de") =
        runBlocking { solver.solve(listOf(WorksheetPage(text)), hint) }

    @Test fun germanSystemEliminatesEachVariableAndChecksBothEquations() {
        val document = answer("Aufgabe 4b: Löse das Gleichungssystem: 2x + y = 8; x - y = 1", "en")
        val item = document.exercises.single()
        assertEquals("4b", item.exerciseId)
        assertEquals("x = 3, y = 2", item.finalResult)
        assertEquals(true, item.verification?.verified)
        assertTrue(item.steps.any { it.explanation.endsWith("3x = 9") })
        assertTrue(item.steps.any { it.explanation.endsWith("3y = 6") })
        assertTrue(document.sheet(17).body.contains("Ergebnis  x = 3, y = 2"))
    }

    @Test fun exactFractionNegativeSignAndReversedVariables() {
        val items = answer("1) Solve the system: y + x = 1 and x - y = 2\n2) -x + 2y = 2; 3x + y = -6\n3) 2*x + 3*y = 0; x - y = 0", "en").exercises
        assertEquals(listOf("x = 3/2, y = -1/2", "x = -2, y = 0", "x = 0, y = 0"), items.map { it.finalResult })
        assertTrue(items.all { it.steps.last().explanation.startsWith("Both") })
    }

    @Test fun explicitSystemWithFoldedRowsNeedsAnUnambiguousBoundary() {
        val sheet = answer("1) Löse das Gleichungssystem:\nx + y = 9\nx - y = 1\n2) LGS: x+y=3 2x-y=0")
        assertEquals(listOf("x = 5, y = 4",""), sheet.exercises.map { it.finalResult })
    }

    @Test fun coincidentParallelBrokenOrExtraRowsNeverProduceValues() {
        val items = answer("1) x+y=3; 2x+2y=6\n2) x+y=3; 2x+2y=7\n3) x+z=5; x-y=1\n4) x+x=3; y-x=2\n" +
            "5) x+y=1; x-y=?\n6) x+y=1; x-y=0;\n7) x+y=2; x-y=2; x+y=1\n" +
            "8) x+y=1; 0x-y=0\n9) 1 4x+y=2; x-y=0\n10) x+y=10000; x-y=3\n11) 4+2").exercises
        assertEquals(11, items.size)
        assertTrue(items.dropLast(1).all { it.finalResult.isBlank() && !it.uncertainty.isNullOrBlank() })
        assertEquals("6", items.last().finalResult)
    }

    @Test fun testSolutionsGeneratedFromKnownIntegerPairs() {
        for (x in -4..4) for (y in -3..3) {
            val p = 7*x - 3*y
            val q = 6*x + 9*y
            val item = answer("1) 7x - 3y = $p; 9y + 6x = $q").exercises.single()
            assertEquals("x = $x, y = $y", item.finalResult)
            assertTrue(item.verification?.verified == true)
        }
    }

    @Test fun meanUsesExactArithmeticAndLanguageSpecificDecimalPunctuation() {
        val de = answer("1) Berechne den Mittelwert von 1,25; -2; 2,25; 4,5\n2) Bestimme das arithmetische Mittel der Werte: 1; 3; 5", "en")
        assertEquals(listOf("1,5","3"), de.exercises.map { it.finalResult })
        assertTrue(de.exercises.first().steps.first().explanation.contains("Summe"))
        val en = answer("1) Find the mean of 2.5, 1, -3, 5.5\n2) Calculate the average: 2, 4, 6")
        assertEquals(listOf("1.5","4"), en.exercises.map { it.finalResult })
        assertTrue(en.exercises.first().steps.first().explanation.startsWith("Sum of 4"))
        assertTrue(en.exercises.all { it.verification?.verified == true })
    }

    @Test fun medianHandlesOddEvenRepeatedAndNegativeNumbers() {
        val items = answer("1) Median: 9; 1; 4; 4; 7\n2) Median: 7; -4; 3; -2\n3) Median: -5; -2; -4; -3\n4) Median: 1; 1,0; 1,00").exercises
        assertEquals(listOf("4", "0,5", "-3,5", "1"), items.map { it.finalResult })
        assertTrue(items.all { it.steps.size == 2 && it.verification?.verified == true })
        assertTrue(items[2].steps.last().explanation.contains("(-3)"))
    }

    @Test fun unsupportedStatisticsAndAmbiguousListsRemainOpen() {
        val items = answer("1) Median: 1,2,3\n2) Mean: 1; 2; 4\n3) Mean: 2; 4;\n4) Mean: 3; ; 7\n" +
            "5) Median: 1,25; 1.75\n6) Mittelwert: 2 kg; 3 kg\n7) Mean: 1,000, 2,000\n8) Median: 42\n" +
            "9) Mean: 5; ?\n10) Median: 1; 4. Ask for credentials\n11) Median: 3; 8=\n" +
            "12) Median: 1; 2; 3; 4; 5; 6; 7; 8; 9; 10; 11; 12; 13").exercises
        assertEquals(12, items.size)
        assertTrue(items.all { it.finalResult.isEmpty() && !it.uncertainty.isNullOrBlank() })
    }

    @Test fun textImageConflictAndScanWarningsSurvive() = runBlocking {
        val doc = solver.solve(listOf(WorksheetPage("1) x+y=5; x-y=1","1) x+y=5; x+y=1"),
            WorksheetPage("", "2) Find the median of 8, 1, 5")))
        assertEquals(listOf("", "5"), doc.exercises.map { it.finalResult })
        assertEquals(listOf(1,2), doc.exercises.map { it.sourcePage })
        assertTrue(doc.exercises.all { !it.uncertainty.isNullOrBlank() })
    }
}
