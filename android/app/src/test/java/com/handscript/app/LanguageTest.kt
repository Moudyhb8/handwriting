package com.handscript.app

import com.handscript.app.ai.local.*
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.sample.Workbook
import com.handscript.app.i18n.uiLanguage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class LanguageTest {
    private val solver = LocalWorksheetSolver()
    private fun solve(input: String, app: String) = runBlocking {
        solver.analyzeAndSolve(input, languageHint = app)
    }

    @Test fun androidPreferenceBeforeDeviceAndEnglishFallback() {
        assertEquals("de", uiLanguage("de-AT","en-US"))
        assertEquals("en", uiLanguage("en-GB","de-DE"))
        assertEquals("de", uiLanguage("", "de_CH"))
        assertEquals("en", uiLanguage(null, "ar-EG"))
        assertEquals("en", uiLanguage("fr","de"))
    }

    @Test fun worksheetBeatsAppLanguageIncludingHeaders() {
        val de = solve("Arbeitsblatt\n1) 3/8 + 1/4", "en")
        assertEquals("de",de.detectedLanguage)
        assertTrue(de.sheet(2).body.contains("Gemeinsamer Nenner"))
        val en = solve("Practice sheet\n1) 3/8 + 1/4", "de")
        assertEquals("en",en.detectedLanguage)
        assertTrue(en.sheet(2).body.contains("Common denominator"))
        assertEquals("en",solve("Task 1: Evaluate 7 + 4","de").detectedLanguage)
        assertEquals("de",solve("Aufgabe 1: Löse 5x - 3 = 27","en").detectedLanguage)
    }

    @Test fun numbersAndAmbiguousLanguageUseApp() {
        for (text in listOf("1) sqrt(144)\n2) 12/4", "Arbeitsblatt / Worksheet\n1) 6 + 4", "1) 6 km/h")) {
            assertEquals("en", solve(text, "en-US").detectedLanguage)
            assertEquals("de", solve(text, "de-DE").detectedLanguage)
        }
        assertEquals("Solutions", solve("1) 7 + 9", "fr").sheet(3).title)
    }

    @Test fun ocrAndTextAreNotCountedTwice() = runBlocking {
        val scan = WorksheetPage("", "Worksheet\n1) 7 + 4")
        assertEquals("en", solver.solve(listOf(scan),"de").detectedLanguage)
        val mixed = listOf(WorksheetPage("Arbeitsblatt","Arbeitsblatt"),scan)
        assertEquals("en", solver.solve(mixed,"en").detectedLanguage)
        assertEquals("de", solver.solve(mixed,"de").detectedLanguage)
    }

    @Test fun oldAndNewMessagesCanChangeWithoutModifyingWorksheet() {
        for (item in WorksheetMessage.entries) {
            assertEquals(item.text(true), WorksheetMessage.display(item.text(false),true))
            assertEquals(item.onPage(13,false), WorksheetMessage.display(item.onPage(13,true),false))
        }
        val doc = solve("Arbeitsblatt\n1) Siehe Diagramm\n2) 2 + 5", "en").sheet(17)
        val restored = DocumentContent.fromJson(doc.toJson())
        val reason = restored.solution!!.exercises.first().uncertainty!!
        assertEquals("Check the diagram.",WorksheetMessage.display(reason,true))
        assertTrue(restored.body.contains("1.  Abbildung auf Seite 1 prüfen."))
        assertEquals(doc.body, restored.body)
        assertEquals("Siehe Diagramm",restored.solution!!.exercises.first().recognizedQuestion)
    }

    @Test fun exportNamesKeepTemplateIds() {
        assertEquals("Handwriting-Komplett",Workbook.FULL.exportName(true))
        assertEquals("Handwriting-Complete",Workbook.FULL.exportName(false))
        assertEquals("Handwriting-Math",Workbook.MATH.exportName(false))
        assertEquals(listOf(0,1),Workbook.FULL.pages)
    }

    @Test fun unambiguousStatisticsTermsOverrideAppLanguage() {
        for (word in listOf("Mittelwert", "Durchschnitt", "Gleichungssystem")) {
            assertEquals("de", WorksheetLanguage.detect(listOf(WorksheetPage(word)), "en"))
        }
        for (word in listOf("Mean", "Average", "Simultaneous equations")) {
            assertEquals("en", WorksheetLanguage.detect(listOf(WorksheetPage(word)), "de"))
        }
        for (language in listOf("de", "en")) {
            assertEquals(language, WorksheetLanguage.detect(listOf(WorksheetPage("Median: 1 4 5")), language))
        }
    }
}
