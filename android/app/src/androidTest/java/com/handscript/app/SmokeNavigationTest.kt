package com.handscript.app

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import com.handscript.app.presentation.studio.*
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class ToggleAccessibilityTest {
    @get:Rule val ui = androidx.compose.ui.test.junit4.createComposeRule()

    @Test fun oneLabeledCheckboxWithState() {
        val checked=androidx.compose.runtime.mutableStateOf(false)
        ui.setContent { Toggle("Keep pages",checked.value) { checked.value=it } }
        ui.onAllNodes(isToggleable(),useUnmergedTree=true).assertCountEquals(1)
        ui.onNodeWithText("Keep pages").assertIsOff().performClick().assertIsOn()
    }
}

class SmokeNavigationTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun ready(label:String) {
        ui.waitUntil(15000) { ui.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun home() {
        val label=tr("Handschrift einrichten","Set up handwriting")
        val skip=tr("Ohne Anmeldung starten","Start without signing in")
        ui.waitUntil(15000) { listOf(skip,label).any { ui.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() } }
        if(ui.onAllNodesWithText(skip).fetchSemanticsNodes().isNotEmpty()) ui.onNodeWithText(skip).performScrollTo().performClick()
        ready(label)
        ui.onNodeWithText(tr("Schreibvorlagen","Writing sheets")).assertDoesNotExist()
        ui.onNodeWithText(tr("Schrift erkennen","Recognize handwriting")).assertDoesNotExist()
        ui.onNodeWithText(tr("Neues Dokument","New document")).assertDoesNotExist()
    }
    private fun send(type:String,uri:Uri?=null) {
        ui.runOnUiThread {
            ui.activity.startActivity(Intent(ui.activity,MainActivity::class.java).apply {
                action=Intent.ACTION_SEND
                this.type=type
                if(uri==null) putExtra(Intent.EXTRA_TEXT,"Office · fi · ä")
                else putExtra(Intent.EXTRA_STREAM,uri)
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            })
        }
    }

    @Test fun noProfileAndTwoSheets() {
        home()
        ui.onNodeWithText(tr("Getippte PDF wählen","Choose typed PDF")).assertDoesNotExist()
        ui.onNodeWithText(tr("Handschrift einrichten","Set up handwriting")).performScrollTo().performClick()
        ready(tr("Meine Handschrift einrichten","Set up my handwriting"))
        ui.onNodeWithText(tr("getippte PDF","typed PDF"),substring=true).assertExists()
        ui.onNodeWithText(tr("Allgemein","General")).assertDoesNotExist()
        ui.onNodeWithText(tr("Mathematik","Mathematics")).assertDoesNotExist()
        ui.onNodeWithText(tr("Direkt schreiben","Write here")).assertDoesNotExist()
        ui.onNodeWithText(tr("Eigene Notizen importieren","Import my notes")).assertExists()
        ui.onNodeWithText(tr("Schriftprofil importieren","Import writing profile")).assertExists()
        ui.onNodeWithText(tr("Vorlage verwenden","Use a template")).performClick()
        ready(tr("Allgemein","General"))
        ui.onNodeWithText(tr("Mathematik","Mathematics")).performScrollTo().performClick()
        ui.onNodeWithText(tr("Schnellstart","Quick start")).assertDoesNotExist()
    }

    @Test fun lostGrantReturnsToPicker() {
        home()
        send("application/pdf",Uri.parse("content://example.invalid/typed.pdf"))
        ready(tr("Andere PDF wählen","Choose another PDF"))
        ui.onNodeWithText(tr("Schließen","Close")).performClick()
        ui.runOnIdle {
            assertNull(ViewModelProvider(ui.activity)[StudioModel::class.java].incoming.value)
        }
    }
    @Test fun sharedTextCannotStartAnEditor() {
        home()
        send("text/plain")
        ready(tr("Bitte eine getippte PDF teilen.","Share a typed PDF."))
        ui.onNodeWithText("Office · fi · ä").assertDoesNotExist()
        ui.onNodeWithContentDescription(tr("Text schreiben oder einfügen","Type or paste text")).assertDoesNotExist()
    }
}
