package com.handscript.app

import com.handscript.app.ai.local.HybridWorksheetSolver
import com.handscript.app.ai.model.ExerciseSolution
import com.handscript.app.ai.model.SolutionDocument
import com.handscript.app.ai.model.SolutionStep
import com.handscript.app.ai.model.VerificationInfo
import org.junit.Assert.*
import org.junit.Test

class HybridWorksheetTest {
    @Test fun keepsVerifiedMathAndFillsOpenHistory() {
        val local = SolutionDocument(
            documentId = "local",
            detectedLanguage = "de",
            exercises = listOf(
                ExerciseSolution("1", "2+3", steps = listOf(SolutionStep(1, "2+3")), finalResult = "5",
                    verification = VerificationInfo(true, "arithmetic"), sourcePage = 1),
                ExerciseSolution("2", "Wann begann der Erste Weltkrieg?", sourcePage = 1,
                    uncertainty = "Aufgabentyp nicht unterstützt."),
            ),
        )
        val remote = SolutionDocument(
            documentId = "remote",
            subject = "history",
            exercises = listOf(
                ExerciseSolution("2", "Wann begann der Erste Weltkrieg?",
                    steps = listOf(SolutionStep(1, "Der Krieg begann 1914.")),
                    finalResult = "1914", sourcePage = 9),
            ),
        )
        val merged = HybridWorksheetSolver.merge(local, remote)
        assertEquals(listOf("5", "1914"), merged.exercises.map { it.finalResult })
        assertEquals(1, merged.exercises[1].sourcePage)
        assertEquals("history", merged.subject)
        assertTrue(merged.warnings.any { it.contains("prüfen") })
    }
}
