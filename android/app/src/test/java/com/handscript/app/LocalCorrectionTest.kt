package com.handscript.app

import com.handscript.app.ai.local.*
import com.handscript.app.data.model.DocumentContent
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class LocalCorrectionTest {
    private suspend fun original() = LocalWorksheetSolver().solve(
        listOf(WorksheetPage("1a) 25 + 12"), WorksheetPage("", "1a) 46 - ?")), "de"
    ).sheet(81427).copy(
        title = "Rechenblatt", selectedProfileId = "test", profileRevision = 3,
        pageBackground = "SQUARED", inkArgb = 0xff204198.toInt(), fallbackAllowed = true
    )

    @Test fun fixesOnlyOneOccurrenceAndKeepsTheOriginalAndStyle() = runBlocking {
        val doc = original()
        val snapshot = doc.toJson()
        val previous = requireNotNull(doc.solution)
        assertTrue(previous.exercises.last().finalResult.isBlank())
        val copy = requireNotNull(doc.recalculateLocal(1, "48 - 17", "Test"))
        val revised = requireNotNull(copy.solution)
        assertNotEquals(previous.documentId, revised.documentId)
        assertEquals(previous.exercises.first(), revised.exercises.first())
        assertEquals(listOf("37","31"), revised.exercises.map { it.finalResult })
        assertEquals(listOf("1a","1a"), revised.exercises.map { it.exerciseId })
        assertEquals(listOf(1,2), revised.exercises.map { it.sourcePage })
        assertEquals(previous.warnings,revised.warnings)
        assertEquals(snapshot,doc.toJson())
        assertEquals(doc.copy(solution=revised,body=revised.sheet(doc.seed).body,title="Test",
            fallbackAllowed=false), DocumentContent.fromJson(copy.toJson()))
    }

    @Test fun rejectsFragmentsMultipleTasksAndOtherDocumentTypes() = runBlocking {
        val doc = original()
        for (text in listOf("", " ", "Löse", "1 + ?", "3 + 4\n2) 8 - 1", "3 + 4 b) 8 - 1", "9".repeat(501))) {
            assertNull(doc.recalculateLocal(1,text,"Copy"))
        }
        assertNull(doc.recalculateLocal(2,"1 + 1","Copy"))
        assertNull(doc.copy(solution=doc.solution!!.copy(cloudRunId="external")).recalculateLocal(1,"1 + 1","Copy"))
        assertNull(doc.copy(layerId="background").recalculateLocal(1,"1 + 1","Copy"))
        assertNull(doc.copy(newPaper=false).recalculateLocal(1,"1 + 1","Copy"))
    }

    @Test fun languageAndUnitsSurviveLocalReview() = runBlocking {
        val original=LocalWorksheetSolver().solve(listOf(WorksheetPage("2) Calculate 5 + 2")), "en").sheet(17)
        val copy = requireNotNull(original.recalculateLocal(0,"A car travels 90 km in 3 hours. What is the speed?","Copy"))
        assertEquals("en",copy.solution?.detectedLanguage)
        assertTrue(copy.body.contains("30 km/h"))
        assertEquals("2",copy.solution?.exercises?.single()?.exerciseId)
    }
}
