package com.handscript.app

import com.handscript.app.ai.local.*
import com.handscript.app.ai.model.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class CompactAnswersTest {
    private val journey = ExerciseSolution("a","Berechne die gesamte Zeit.",
        steps = listOf(SolutionStep(1,"Die zwei Zeitabschnitte ergeben zusammen:", "3 min + 5 min = 8 min")),
        finalResult = "Der Zug kommt um 10:42 Uhr an. Die gesamte Zeit beträgt 8 min.")
    private val speed = ExerciseSolution("b","Berechne die Geschwindigkeit.", steps = listOf(
        SolutionStep(1,"Die Fahrzeit wird in Stunden umgerechnet.", "30 min = 30/60 h = 0,5 h"),
        SolutionStep(2,"Geschwindigkeit ist Strecke geteilt durch Zeit.", "v = 5 km / 0,5 h = 10 km/h")),
        finalResult = "Der Zug fährt mit 10 km/h.", finalMathLatex = "v=s/t")
    private val calc = ExerciseSolution("c","Calculate 4 + 8",steps=listOf(SolutionStep(1,"4 + 8 = 12")),finalResult="12")
    private fun document(item: ExerciseSolution, mode: String = "working") = SolutionDocument(
        documentId="fixture", cloudRunId="fixture", detectedLanguage="de", exercises=listOf(item), answerMode=mode)
    private fun text(item: ExerciseSolution, mode: String = "working") = document(item,mode).sheet(2).body

    @Test fun removeOnlyAnExactTotalAlreadyInTheCalculationAndKeepOriginal() {
        val doc = document(journey)
        val before = Json.encodeToString(doc)
        val rendered = doc.sheet(2)
        assertEquals("a)  3 min + 5 min = 8 min\n     Der Zug kommt um 10:42 Uhr an.\nKI-Lernhilfe", rendered.body)
        assertEquals(before, Json.encodeToString(requireNotNull(rendered.solution)))
        assertTrue("9 min." in text(journey.copy(finalResult=journey.finalResult.replace("8 min.","9 min."))))
        assertTrue("8 min." in text(journey.copy(steps=emptyList())))
    }

    @Test fun keepFormulaBeforeNumericSubstitutionAndNoSecondDefinition() {
        val body = text(speed)
        assertEquals(listOf("b)  30 min = 30/60 h = 0,5 h", "v = s/t", "v = 5 km / 0,5 h = 10 km/h",
            "Der Zug fährt mit 10 km/h.", "KI-Lernhilfe"), body.lines().map(String::trim))
        assertTrue("Geschwindigkeit ist" in text(speed.copy(finalMathLatex=null)))
        assertTrue("Geschwindigkeit ist" in text(speed.copy(finalMathLatex="a=v/t")))
    }

    @Test fun skipOnlyAnImperativeImmediatelyFollowedByClockSubtraction() {
        val step = SolutionStep(1,"Vergleiche die Ankunftszeit mit dem Unterrichtsbeginn.","09:04 - 09:00 = 4 min")
        val item = journey.copy(steps=listOf(step), finalResult="Vier Minuten zu spät.")
        assertFalse("Vergleiche" in text(item))
        assertTrue("Vergleiche" in text(item.copy(steps=listOf(step.copy(mathLatex=null)))))
        assertTrue("Vergleiche" in text(item.copy(recognizedQuestion="Vergleiche und berechne.")))
        assertTrue("Vergleiche" in text(item.copy(uncertainty="Quelle prüfen.")))
    }

    @Test fun modesArePersistedLocallyAndRemainCompatibleWithOlderDocuments() {
        assertEquals("working",Json.decodeFromString<SolutionDocument>("""{"documentId":"legacy"}""").answerMode)
        for (mode in listOf("result","working","detailed")) {
            val doc = document(speed,mode)
            assertEquals(doc, Json.decodeFromString<SolutionDocument>(Json.encodeToString(doc)))
        }
        assertTrue("Geschwindigkeit ist" in text(speed,"detailed"))
        assertEquals("c)  12\nKI-Lernhilfe", text(calc,"result"))
        for (mode in listOf("working","detailed")) {
            assertEquals("c)  4 + 8 = 12\nKI-Lernhilfe",text(calc,mode))
            assertTrue("12 cm" in text(calc.copy(finalResult="12 cm"),mode))
            val code = calc.copy(steps=listOf(SolutionStep(1,"score = 12")))
            assertEquals("c)  score = 12\n     12\nKI-Lernhilfe",text(code,mode))
        }
    }

    @Test fun requestedProofUnitsWarningsAndTablesAlwaysSurvive() {
        for (q in listOf("Show your working. Calculate 4 + 8","Berechne 4+8 und begründe.","Berechne mit Rechenweg.",
            "Calculate 4+8. Give reasons.","Berechne 4+8, Begründung erforderlich.","Calculate 4+8 including justification.")) {
            assertTrue("4 + 8" in text(calc.copy(recognizedQuestion=q),"result"))
        }
        assertTrue("12 km/h" in text(calc.copy(finalResult="12 km/h"),"result"))
        assertTrue("Check." in text(calc.copy(uncertainty="Check."),"result"))
        assertTrue("x\ty" in text(calc.copy(table=listOf(listOf("x","y"))),"result"))
    }

    @Test fun identifyBothLanguagesForAllTwelveOperatorsAndIgnoreQuotedExamples() {
        val de = listOf("Nenne","Berechne","Bestimme","Erkläre","Begründe","Beschreibe","Vergleiche",
            "Diskutiere","Analysiere","Beweise","Skizziere","Fasse den Text zusammen")
        val en = listOf("Name","Calculate","Determine","Explain","Justify","Describe","Compare",
            "Discuss","Analyse","Prove","Sketch","Summarise")
        for (language in listOf(de,en)) for ((index, action) in RequestedAction.entries.withIndex()) {
            assertEquals(setOf(action),RequestedAction.inQuestion(language[index]+" … „Vergleiche und erkläre.“"))
        }
        assertEquals(setOf(RequestedAction.CALCULATE, RequestedAction.JUSTIFY),
            RequestedAction.inQuestion("Berechne und begründe die Wahl deines Verfahrens."))
    }

    @Test fun markOnlyReviewCandidatesAndPreserveSourceCodeAndRequestedSummary() {
        fun flag(s: String, q: String = "Nenne einen Ort.") =
            reviewAnswer(calc.copy(recognizedQuestion=q, steps=listOf(SolutionStep(1,s))),false)
                .any { "Formulierung" in it }
        for (s in listOf("Nenne einen Ort.","Hier ist die Lösung.","In conclusion, Rome.","Kurz -- ja.",
            "Kurz — ja.","Nord; Süd","Zusammenfassend ist das so.","(a) (b) (c)","★ Hinweis","**Titel**",
            List(36) { "lang" }.joinToString(" "))) assertTrue(s,flag(s))
        assertFalse(flag("Zusammenfassend ist das so.","Fasse den Text zusammen."))
        assertFalse(flag("SELECT 'A -- B';"))
        assertFalse(flag("f(x) = (a) + (b) + (c)"))
        val longSentence = List(22) { "lang" }.joinToString(" ")
        assertTrue(flag(longSentence,"4. Klasse. Beschreibe den Ort."))
        assertFalse(flag(longSentence,"Klasse 8. Beschreibe den Ort."))
        assertEquals(3, statedGrade("Grade 3. Find the sum."))
        assertEquals(12, statedGrade("For 12th grade."))
        assertNull(statedGrade("Klasse 4 und Klasse 8"))
        assertNull(statedGrade("Seite 4. 3 + 2"))
    }
}
