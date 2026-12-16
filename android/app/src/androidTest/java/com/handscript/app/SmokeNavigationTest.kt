package com.handscript.app

import android.content.Intent
import android.content.pm.ActivityInfo
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.handscript.app.presentation.studio.tr
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SmokeNavigationTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun ready(label: String) {
        ui.waitUntil(15000) { ui.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun startDocument() {
        val label=tr("Neues Dokument","New document")
        val skip=tr("Ohne Anmeldung fortfahren","Continue without signing in")
        ui.waitUntil(15000) { listOf(skip,label).any { ui.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() } }
        if(ui.onAllNodesWithText(skip).fetchSemanticsNodes().isNotEmpty()) ui.onNodeWithText(skip).performScrollTo().performClick()
        ready(label)
        ui.onNodeWithText(label).performScrollTo().performClick()
        val field=tr("Text schreiben oder einfügen","Type or paste text")
        ui.waitUntil(15000) { ui.onAllNodesWithContentDescription(field).fetchSemanticsNodes().isNotEmpty() }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test fun insertMathAtSelection() {
        startDocument()
        val field=ui.onNodeWithContentDescription(tr("Text schreiben oder einfügen","Type or paste text"))
        field.performTextInput("x(9)")
        field.performTextInputSelection(androidx.compose.ui.text.TextRange(0,1))
        ui.onNodeWithText("√  "+tr("Mathe","Math")).performScrollTo().performClick()
        ui.onNodeWithText("√").performScrollTo().performClick()
        ready("√(9)")
        ui.onNodeWithContentDescription(tr("Rückgängig","Undo")).performScrollTo().performClick()
        ready("x(9)")
        ui.onNodeWithContentDescription(tr("Wiederholen","Redo")).performScrollTo().performClick()
        ready("√(9)")
    }

    @Test fun createAndRotate() {
        startDocument()
        val field=tr("Text schreiben oder einfügen","Type or paste text")
        ui.onNodeWithContentDescription(field).performTextInput("agimä?")
        ui.runOnUiThread { ui.activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        ready("agimä?")
        ui.onNodeWithText("agimä?").assertExists()
        ui.runOnUiThread { ui.activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
        val preview=tr("Vorschau","Preview")
        ready(preview)
        ui.onNodeWithText(preview).assertIsDisplayed().performClick()
        ready("A4   ·   1 / 1")
        ui.onNodeWithText(tr("PDF speichern","Save PDF")).assertExists()
    }

    @Test fun receiveText() {
        ready("Handwriting")
        ui.runOnUiThread {
            ui.activity.startActivity(Intent(ui.activity,MainActivity::class.java).apply {
                action=Intent.ACTION_SEND
                type="text/plain"
                putExtra(Intent.EXTRA_TEXT,"Office · fi · ä")
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            })
        }
        ready("Office · fi · ä")
        ui.onNodeWithText("Office · fi · ä").assertExists()
    }
}
