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
}
