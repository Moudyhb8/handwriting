package com.handscript.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.handscript.app.ai.model.ExerciseSolution
import com.handscript.app.presentation.studio.LocalCorrectionDialog
import com.handscript.app.presentation.studio.tr
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class LocalCorrectionDialogTest {
    @get:Rule val ui = createComposeRule()
    private val item = ExerciseSolution("3a", "3.5 + 2", sourcePage = 2)
    private val confirmed = mutableListOf<String>()
    private var dismissed = false

    private fun open() {
        ui.setContent {
            MaterialTheme {
                LocalCorrectionDialog(item, { dismissed = true }, { confirmed.add(it) })
            }
        }
    }

    @Test fun onlyCorrectedQuestionIsSubmitted() {
        open()
        val field = ui.onNode(hasSetTextAction())
        field.assert(hasText("3.5 + 2"))
        field.performTextReplacement("  3.5 + 4  ")
        ui.onNodeWithText(tr("Neu berechnen", "Recalculate")).performClick()
        ui.runOnIdle {
            assertEquals(listOf("3.5 + 4"), confirmed)
            assertFalse(dismissed)
            assertEquals("3.5 + 2", item.recognizedQuestion)
        }
    }

    @Test fun invalidInputAndCancelDoNotSubmit() {
        open()
        val field = ui.onNode(hasSetTextAction())
        val confirm = ui.onNodeWithText(tr("Neu berechnen", "Recalculate"))
        field.performTextReplacement("  ")
        confirm.assertIsNotEnabled()
        field.performTextReplacement("2".repeat(501))
        confirm.assertIsNotEnabled()
        field.performTextReplacement("2 + 3")
        confirm.assertIsEnabled()
        field.performTextReplacement("2 + 3\n4 + 5")
        field.assert(hasText("2 + 3\n4 + 5"))
        confirm.assertIsNotEnabled()
        ui.onNodeWithText(tr("Abbrechen", "Cancel")).performClick()
        ui.runOnIdle {
            assertTrue(dismissed)
            assertTrue(confirmed.isEmpty())
        }
    }
}
