package com.handscript.app

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.handscript.app.document.sample.Workbook
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.auth.AuthRepository
import okhttp3.OkHttpClient
import com.handscript.app.presentation.studio.*
import com.handscript.app.presentation.theme.HandScriptTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CustomerUiTest {
    @get:Rule val ui = createComposeRule()

    @Test fun welcomeOffersAuthenticationAndPoliciesOnly() {
        var opened = false
        ui.setContent { HandScriptTheme { Welcome({ opened=true }) } }
        ui.onNodeWithText(tr("Anzeigenamen festlegen","Set a display name")).assertDoesNotExist()
        ui.onNodeWithText(tr("Beispiel ansehen","View example")).assertDoesNotExist()
        ui.onNodeWithText(tr("Ohne Anmeldung starten","Start without signing in")).assertDoesNotExist()
        ui.onNodeWithText(tr("Datenschutz","Privacy policy")).assertExists()
        ui.onNodeWithText(tr("Konto erstellen","Create account")).assertExists()
        ui.onNodeWithText(tr("Ich habe schon ein Konto – Anmelden","I already have an account – Sign in"))
            .performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        ui.runOnIdle { assertTrue(opened) }
    }

    @Test fun missingConfigurationLeavesTheAppLocked() {
        ui.setContent { HandScriptTheme { Welcome(null) } }
        ui.onNodeWithText(tr("Ohne Anmeldung starten","Start without signing in")).assertDoesNotExist()
        ui.onNodeWithText(tr("Online-Konto","Online account")).assertDoesNotExist()
        ui.onNodeWithText(tr("Der Kontodienst ist","Account services aren't configured"),substring=true).assertExists()
        ui.onNodeWithText(tr("Datenschutz","Privacy policy")).assertExists()
    }

    @Test fun templateChoiceAndCompletedStepHaveDifferentActions() {
        var saved by mutableStateOf(false)
        var selected: Workbook? = null
        var opened = false
        ui.setContent {
            HandScriptTheme {
                Sheets(null,saved,{saved=false},{ book,_ -> selected=book; saved=true },{opened=true})
            }
        }
        val general = tr("Allgemein","General")
        val save = tr("Vorlage speichern","Save template")
        val load = tr("Ausgefüllte Vorlage importieren","Import completed template")
        ui.onNodeWithText(general).assertIsSelected()
        ui.onNodeWithText(tr("Mathematik","Mathematics")).performScrollTo()
            .assertHeightIsAtLeast(48.dp).performClick().assertIsSelected()
        ui.onNodeWithText(save).performScrollTo().performClick()
        ui.runOnIdle { assertEquals(Workbook.MATH,selected) }
        ui.onNodeWithText(save).assertDoesNotExist()
        ui.onNodeWithText(load).performScrollTo().performClick()
        ui.runOnIdle { assertTrue(opened) }
        ui.onNodeWithText(tr("Andere Vorlage wählen","Choose another template")).performScrollTo().performClick()
        ui.onNodeWithText(load).performScrollTo().assertIsEnabled()
    }

    @Test fun profileShowsSettingsBeforeNameEditing() {
        ui.setContent { HandScriptTheme { Personal("", {}, {}, null) } }
        ui.onNode(hasSetTextAction()).assertDoesNotExist()
        ui.onNodeWithText(tr("App-Sprache","App language")).assertExists()
        ui.onNodeWithText(tr("Datenschutz","Privacy policy")).assertExists()
        ui.onNodeWithText(tr("Anzeigenamen festlegen","Set a display name")).performScrollTo().performClick()
        val save=tr("Namen speichern","Save name")
        ui.onNodeWithText(save).assertIsNotEnabled()
        ui.onNode(hasSetTextAction()).performTextInput("Mia")
        ui.onNodeWithText(save).assertIsEnabled()
        ui.onNodeWithText(tr("Namen entfernen","Remove name")).assertDoesNotExist()
    }

    @Test fun registrationConsentIsOneAccessibleOptIn() {
        val ctx=InstrumentationRegistry.getInstrumentation().targetContext
        val client=OkHttpClient.Builder().addInterceptor { error("No network in this UI check") }.build()
        val account=AccountModel(AuthRepository(ctx,client,"https://example.invalid","synthetic","ui11-controls") { 0L })
        ui.setContent { HandScriptTheme { Account(account) {} } }
        val create=tr("Konto erstellen","Create account")
        ui.onNodeWithText(create).performScrollTo().performClick()
        ui.onNodeWithTag("agree").performScrollTo().assertHeightIsAtLeast(48.dp)
            .assertIsOff().performClick().assertIsOn()
        ui.onNodeWithText(tr("Datenschutz","Privacy policy")).assertExists()
        ui.onNode(hasText(create) and hasClickAction()).assertIsNotEnabled()
    }
}
