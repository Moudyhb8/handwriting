package com.handscript.app

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import com.handscript.app.presentation.studio.*
import com.handscript.app.ai.remote.AnswerMode
import com.handscript.app.ai.remote.CloudPage
import com.handscript.app.document.sample.WorksheetUpload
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

// The workspace is scoped to the current account, not to the activity's default ViewModelStore.
internal fun verifiedStudio(activity: MainActivity): StudioModel {
    val account = ViewModelProvider(activity)[AccountModel::class.java]
    val access = checkNotNull(account.auth.currentAccess()) { "Sign in on the isolated test device first" }
    return checkNotNull(account.studio(activity, access))
}

class SmokeNavigationTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun noSessionKeepsStudioClosed() {
        val account = ui.runOnIdle { ViewModelProvider(ui.activity)[AccountModel::class.java] }
        ui.waitUntil(25000) { !account.busy }
        org.junit.Assume.assumeTrue("Needs a signed-out device", account.auth.currentAccess() == null)
        ui.onNodeWithText(tr("Ohne Anmeldung starten","Start without signing in")).assertDoesNotExist()
        ui.onNodeWithText(tr("Beispiel ansehen","View example")).assertDoesNotExist()
        ui.onNodeWithText(tr("Handschrift einrichten","Set up handwriting")).assertDoesNotExist()
        ui.onNodeWithContentDescription(tr("Meine Dokumente","My documents")).assertDoesNotExist()
        ui.onNodeWithText(tr("Getippte PDF wählen","Choose typed PDF")).assertDoesNotExist()
        ui.onNodeWithText(tr("PDF speichern","Save PDF")).assertDoesNotExist()
        if (!account.auth.isConfigured()) {
            ui.onNodeWithText(tr("Der Kontodienst ist","Account services aren't configured"), substring = true).assertExists()
        }
    }
}

// PreviewNavigationTest supplies real local registration and confirmation in the test target.
abstract class AuthenticatedNavigationTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun ready(label:String) {
        ui.waitUntil(15000) { ui.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun home() {
        val label=tr("Handschrift einrichten","Set up handwriting")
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
        ui.onNodeWithText(tr("Zuletzt bearbeitet","Recently edited")).assertDoesNotExist()
        ui.onNodeWithContentDescription(tr("Meine Dokumente","My documents")).performClick()
        ready(tr("Noch keine Dokumente","No documents yet"))
        ui.onNodeWithText(tr("Dokument suchen","Search documents")).assertDoesNotExist()
        ui.onNodeWithContentDescription(tr("Zurück","Back")).performClick()
        ready(tr("Handschrift einrichten","Set up handwriting"))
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
            assertNull(verifiedStudio(ui.activity).incoming.value)
        }
    }
    @Test fun sharedTextCannotStartAnEditor() {
        home()
        send("text/plain")
        ready(tr("Bitte eine getippte PDF teilen.","Share a typed PDF."))
        ui.onNodeWithText("Office · fi · ä").assertDoesNotExist()
        ui.onNodeWithContentDescription(tr("Text schreiben oder einfügen","Type or paste text")).assertDoesNotExist()
    }

    @Test fun pageChoiceRequiresExplicitConsentAndNeverTriggersNetwork() {
        home()
        // Only a deferred selection is attached. There is no solver waiting for a request.
        val image=android.graphics.Bitmap.createBitmap(10,10,android.graphics.Bitmap.Config.ARGB_8888)
        val bytes=java.io.ByteArrayOutputStream()
        image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,bytes)
        image.recycle()
        val data=android.util.Base64.encodeToString(bytes.toByteArray(),android.util.Base64.NO_WRAP)
        val plan=Disclosure(WorksheetUpload(listOf(CloudPage(1,"2 + 3",data)),emptyList(),emptySet()))
        ui.runOnIdle { verifiedStudio(ui.activity).luna.disclosure.value=plan }
        val send=tr("Jetzt senden","Send now")
        ready(send)
        ui.onNodeWithText(tr("An OpenAI senden?","Send to OpenAI?")).assertExists()
        ui.onNodeWithText(tr("Nur Ergebnis","Result only")).assertDoesNotExist()
        ui.onNodeWithText(tr("Seite 1","Page 1")).performScrollTo().performClick()
        ui.onNodeWithText(send).assertIsNotEnabled()
        ui.onNodeWithText(tr("Seite 1","Page 1")).performScrollTo().performClick()
        ui.onNodeWithText(tr("Seitenbild mitsenden","Include page image")).assertIsOff()
        ui.onNodeWithText(tr("Antwort · Mit Lösungsweg","Answer · Show working")).performScrollTo().performClick()
        ui.onNodeWithText(tr("Nur Ergebnis","Result only")).performScrollTo().performClick()
        assertFalse(plan.accepted.isCompleted)
        ui.onNodeWithText(send).performClick()
        assertTrue(plan.accepted.isCompleted)
        val choice=kotlinx.coroutines.runBlocking { plan.accepted.await() }
        assertEquals(Selection(emptySet(),setOf(1),AnswerMode.RESULT),choice)
    }
}
