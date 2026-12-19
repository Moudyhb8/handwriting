package com.handscript.app

import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import com.handscript.app.presentation.studio.*
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class SmokeNavigationTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun ready(label:String) {
        ui.waitUntil(15000) { ui.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun home() {
        val label=tr("PDF erstellen","Create PDF")
        val skip=tr("Ohne Anmeldung fortfahren","Continue without signing in")
        ui.waitUntil(15000) { listOf(skip,label).any { ui.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() } }
        if(ui.onAllNodesWithText(skip).fetchSemanticsNodes().isNotEmpty()) ui.onNodeWithText(skip).performScrollTo().performClick()
        ready(label)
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
        ui.onNodeWithText(tr("PDF erstellen","Create PDF")).performScrollTo().performClick()
        ready(tr("Richte zuerst deine Handschrift ein","Set up your handwriting first"))
        ui.onNodeWithText(tr("Direkt schreiben","Write here")).assertDoesNotExist()
        ui.onNodeWithText(tr("Eigene handgeschriebene Seiten","Your handwritten pages")).assertExists()
        ui.onNodeWithText(tr("HANDWRITING-Vorlage verwenden","Use a HANDWRITING sheet")).performClick()
        ready(tr("Allgemeine Handschrift","General handwriting"))
        ui.onNodeWithText(tr("Mathematik","Mathematics")).performScrollTo().performClick()
        ui.onNodeWithText(tr("Schnellstart","Quick start")).assertDoesNotExist()
    }

    @Test fun shareAndRotate() {
        home()
        val uri=Uri.parse("content://example.invalid/typed.pdf")
        send("application/pdf",uri)
        ready(tr("Richte zuerst deine Handschrift ein","Set up your handwriting first"))
        ui.runOnUiThread { ui.activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        ui.runOnIdle {
            assertEquals(uri,ViewModelProvider(ui.activity)[StudioModel::class.java].incoming.value)
            ui.activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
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
