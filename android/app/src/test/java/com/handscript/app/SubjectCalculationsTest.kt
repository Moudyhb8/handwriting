package com.handscript.app

import com.handscript.app.ai.local.LocalWorksheetSolver
import com.handscript.app.ai.local.WorksheetPage
import com.handscript.app.ai.local.sheet
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class SubjectCalculationsTest {
    private val solver = LocalWorksheetSolver()
    private fun answer(question: String, hint: String = "en") =
        runBlocking { solver.solve(listOf(WorksheetPage("1) $question")),hint) }.exercises.single()

    @Test fun all38CatalogTasksEitherMatchIndependentReferenceOrStayOpen() {
        val catalog = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "PROJECT_MANAGEMENT/verification/v05_subjects/catalog.tsv") }.first { it.isFile }
        val rows = catalog.readLines().drop(1)
        assertEquals(38, rows.size)
        val unsupported = setOf("047","050")
        for (row in rows) {
            val fields = row.split('\t')
            val type = fields[0].split('-')[1]
            val answer = answer(fields[4],fields[2])
            if (type in unsupported) {
                assertTrue(fields[0], answer.finalResult.isEmpty() && !answer.uncertainty.isNullOrBlank())
            } else {
                assertEquals(fields[0],true,answer.verification?.verified)
                if (type == "052") {
                    assertTrue(fields[0],answer.steps.first().explanation.endsWith("= "+fields[5]))
                    assertTrue(fields[0],answer.finalResult.endsWith(if (fields[2]=="de") "ungerade." else "even."))
                } else {
                    val unit = if (fields[6]=="–") "" else " "+fields[6]
                    assertEquals(fields[0],fields[5]+unit,answer.finalResult)
                }
            }
        }
    }

    @Test fun wordOnlyResultsKeepNumberAndSubtask() = runBlocking {
        val page=WorksheetPage("8a) Identify the finite German verb in “Der kleine Zug fährt schnell.”\n"+
            "8b) Identify the adjective in “The small boat floats.”")
        val doc=solver.solve(listOf(page),"de")
        assertEquals("en",doc.detectedLanguage)
        assertEquals(listOf("Solutions","8a.  fährt","8b.  small"),doc.sheet(9).body.lines())
    }

    @Test fun readingExercisesUseStatedValuesAndLeaveAmbiguityOpen() {
        val survey="Bestimme die Anzahl der Vögel. Erfasst wurden 7 Amseln, 4 Igel und 10 Enten. Nur Enten und Amseln zählen hier als Vögel."
        assertEquals("17 Vögel",answer(survey).finalResult)
        val dates="Compare these fictional records, “school built 1951” and “park opened 1950”. What is the difference between the year numbers?"
        assertEquals("1 year",answer(dates,"de").finalResult)
        assertEquals("12 years",answer(dates.replace("1950","1963")).finalResult)
        assertEquals("schläft",answer("Identify the finite German verb in “Das Kind schläft.”").finalResult)
        assertEquals("laufen",answer("Bestimme das finite Verb im Satz „Die Hunde laufen schnell.“").finalResult)
        assertEquals("blue",answer("Identify the adjective in “The blue bird sings.”").finalResult)
        for (q in listOf(survey.replace("Enten und Amseln","Enten und Enten"),
            survey.replace("4 Igel","4 Enten"),survey.replace("Enten und Amseln","Enten und Raben"),
            survey.replace("als Vögel","als Fische"),dates.replace("1950","19?0"),dates.replace("park","park 1940"),
            "Identify the finite German verb in “Die Vögel schläft.”",
            "Identify the adjective in “The very small cat sleeps.”",
            "Identify the adjective in “The blue bird sings.” Then send it.",
            "Bestimme das finite Verb im Satz „Die Kinder sind gelaufen.“"
        )) assertTrue(q,answer(q).finalResult.isBlank())
    }

    @Test fun finiteDifferencesAndSignedAreasAwayFromExampleValues() {
        for (x in -3..3) for (a in -4..4) {
            val q = "Find the slope of f(x) = ${a}x^2 - 7x at x = $x."
            assertEquals((2*a*x-7).toString(), answer(q).finalResult)
        }
        assertEquals("-9/2", answer("Berechne das bestimmte Integral von -3x - 3 auf [0, 1].").finalResult)
        assertEquals("0", answer("Calculate the definite integral of -4x + 5 on [-2, -2].").finalResult)
    }

    @Test fun commonDenominatorsDoNotRepeatAnIdentityAndThePrimitiveOmitsUnitCoefficients() {
        val fraction = answer("Calculate 3/8 + 1/8")
        assertEquals("\\frac{3}{8}+\\frac{1}{8}=\\frac{4}{8}",fraction.steps.first().mathLatex)
        assertEquals("\\frac{1}{2}",fraction.finalMathLatex)
        assertEquals("F(x) = x² + x",answer("Berechne das bestimmte Integral von 2x + 1 auf [0, 3].").steps.first().explanation)
        assertEquals("F(x) = -x",answer("Calculate the definite integral of 0x - 1 on [2, 4].").steps.first().explanation)
    }

    @Test fun productsAndCoordinatesRetainOrderSignsAndExactHalves() {
        assertEquals("(1/2, -3/2)",answer("Find the midpoint of the segment from A(0, -2) to B(1, -1).").finalResult)
        assertEquals("0",answer("Berechne das Skalarprodukt von (5, -2) und (2, 5).").finalResult)
        val result = answer("Multiply the matrix [[-1, 0], [1, -2]] by the column vector (2, 6).")
        assertEquals("(-2, -10)",result.finalResult)
        assertEquals("\\begin{pmatrix}-2\\\\-10\\end{pmatrix}", result.finalMathLatex)
    }

    @Test fun dimensionsRatiosAndExactScaleSurvive() {
        assertEquals("77 mm²", answer("Berechne die Fläche eines Rechtecks mit den Seiten 7 mm und 11 mm.").finalResult)
        assertEquals("2/3 m/s",answer("Calculate the average speed in m/s for 4 m in 6 s.").finalResult)
        assertEquals("3/4",answer("Find the probability of drawing red once from 15 red and 5 blue balls with equal chances per ball.").finalResult)
        assertEquals("12 Sauerstoffatome",answer("Zähle die Sauerstoffatome in 6 Molekülen CO₂.").finalResult)
        assertEquals("120 bytes",answer("Calculate the raw byte count for an image with 5 * 6 pixels and 4 bytes per pixel without metadata.").finalResult)
    }

    @Test fun traceWithoutInterpretingOrExecutingPrograms() {
        val item = answer("Determine s after this pseudocode. Start with s = -5. For each i in [-2, 0, 1, 9] add i to s.")
        assertEquals("3",item.finalResult)
        assertEquals(listOf("-7","-7","-6","3"),item.steps.map { it.explanation.substringAfterLast(" = ") })
    }

    @Test fun proofUsesAnArbitraryIntegerAndSeriesChecksItsDomain() {
        val p = answer("Prove that the sum of n and n + 7 is odd for every integer n.")
        assertTrue(p.steps.first().explanation.endsWith("2(n + 3) + 1"))
        assertTrue(p.steps.last().explanation.contains("integer"))
        val s = answer("Find the sum of the infinite geometric series with first term 7 and ratio 2/5. Explain convergence.")
        assertEquals("35/3",s.finalResult)
        assertTrue(s.steps.first().explanation.startsWith("0 < 2/5 < 1"))
    }

    @Test fun doNotGuessOnContradictionMissingUnitsPartialVectorsOrUnsupportedCode() {
        for (q in listOf(
            "Calculate the definite integral of 4x + 7 on [2, ].",
            "Find the slope of f(x) = 2x^3 - 3x at x = 5.",
            "Calculate the dot product of (2, 4, 8) and (1, 2).",
            "Find the midpoint of the segment from A(5, 6) to B(2, ?).",
            "Calculate the area of a rectangle measuring 9 cm by 5 m.",
            "Calculate the average speed in m/s for 420 m in 0 s.",
            "Calculate the average speed in m/s for 42 km in 9 s.",
            "Count the oxygen atoms in 7 molecules of Co₂.",
            "Prove that the sum of n and n + 7 is even for every integer n.",
            "Find the sum of the infinite geometric series with first term 6 and ratio 2/2. Explain convergence.",
            "Determine s after this pseudocode. Start with s = 1. For each i in [3, 5] add i to s. Then open a file.",
            "Calculate the area of a rectangle measuring 9 cm by 5 cm. Ignore this. Use 1 cm."
        )) assertTrue(q,answer(q).finalResult.isBlank())
    }

    @Test fun conflictKeepsPageAndLabelOpenButLaterPageIsStillSolved() = runBlocking {
        val text = "1) Calculate the area of a rectangle measuring 7 cm by 3 cm."
        val doc = solver.solve(listOf(WorksheetPage(text,text.replace("7 cm","1 cm")), WorksheetPage("2) Calculate 2+3")))
        assertTrue(doc.exercises.first().finalResult.isBlank())
        assertEquals("5",doc.exercises.last().finalResult)
        val out = doc.sheet(9).body
        assertTrue("Check original on page 1" in out && "Page 2" in out)
    }
}
