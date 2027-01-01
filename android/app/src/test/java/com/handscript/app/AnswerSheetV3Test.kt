package com.handscript.app

import com.handscript.app.ai.local.*
import com.handscript.app.ai.model.*
import org.junit.Assert.*
import org.junit.Test

class AnswerSheetV3Test {
    private fun exercise(q:String, explanation:String, result:String, formula:String?=null)=
        ExerciseSolution("a",q,steps=listOf(SolutionStep(1,explanation,formula)),finalResult=result)
    private fun sheet(vararg ex:ExerciseSolution)=SolutionDocument(documentId="fixture",detectedLanguage="de",
        cloudRunId="fixture",exercises=ex.toList()).sheet(123).body

    @Test fun exactResultsAppearOnceAndFactsStartAtTheirLabel() {
        assertEquals("a)  1914\nKI-Lernhilfe", sheet(exercise("Nenne das Jahr.","1914","1914")))
        assertEquals("a)  8 ÷ 2 = 4\nKI-Lernhilfe",sheet(exercise("Calculate", "8 ÷ 2 = 4","4","8\\div2=4")))
    }

    @Test fun generalRulePrecedesASubstitutionSuppliedAsProse() {
        val speed=exercise("Speed","v = 12 km / 0,4 h = 30 km/h","30 km/h").copy(finalMathLatex="v = s / t")
        val text=sheet(speed)
        assertTrue(text.indexOf("v = s / t") in 0 until text.indexOf("v = 12 km"))
        assertEquals(1,text.split("v = s / t").size-1)
    }

    @Test fun generalRulePrecedesItsNumericSubstitutionOnlyOnce() {
        val speed=exercise("Speed", "Average speed", "30 km/h", "v=12 km / 0.4 h=30 km/h")
            .copy(finalMathLatex="v=s/t")
        val lines=sheet(speed).lines().map { it.trim() }
        assertEquals(1,lines.count { it=="v = s/t" })
        assertTrue(lines.indexOf("v = s/t") < lines.indexOf("v = 12 km / 0.4 h = 30 km/h"))
        assertFalse("30 km/h" in lines)
        val other=sheet(speed.copy(finalMathLatex="a=v/t"))
        assertTrue(other.indexOf("a = v/t")>other.indexOf("v = 12 km"))
    }
    @Test fun meaningfulRepeatsAndPunctuationSurvive() {
        val code="SELECT a;\n\tSELECT 'x--y';"
        val proof="Da n gerade ist, gilt n = 2k."
        val sentence="Der Zug kommt um 08:35 Uhr an."
        val out=sheet(exercise("SQL",code,"2 rows"),exercise("Beweise",proof,"2k"),
            exercise("Wann?", "08:30 + 5 min = 08:35",sentence))
        listOf(code,proof,sentence).forEach { assertTrue(out.contains(it)) }
        assertEquals("−3 − 2 = -5",sheetFormula("−3−2=-5"))
        assertEquals("0,25 = 25%",sheetFormula("0,25=25%"))
        assertEquals("\\[\\frac{1}{4}\\]",sheetFormula("\\frac{1}{4}"))
    }
    @Test fun checkWeakReasoningWithoutRewritingTheAnswer() {
        assertTrue(reviewAnswer(exercise("Begründe deine Antwort.","Ja.","Ja."),false).isNotEmpty())
        assertTrue(reviewAnswer(exercise("Name one city.","London","London"),true).isEmpty())
    }

    @Test fun flagOpeningPhrasesInStepsAndFinalProseOnly() {
        for (start in listOf("Certainly, ", "Certainly! ", " Here is the solution. ")) {
            assertTrue(reviewAnswer(exercise("Name one city.",start+"Paris","Paris"),true)
                .any { it.endsWith("Review the wording.") })
            assertTrue(reviewAnswer(exercise("Name one city.","Paris",start+"Paris"),true)
                .any { it.endsWith("Review the wording.") })
        }
        assertTrue(reviewAnswer(exercise("Find a phrase.","Certainly enough","Certainly enough"),true).isEmpty())
        assertTrue(reviewAnswer(exercise("Give SQL.","SELECT * FROM x;","SELECT * FROM x;"),true).isEmpty())
    }
}
