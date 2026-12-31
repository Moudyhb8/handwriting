package com.handscript.app

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import androidx.compose.ui.test.*
import androidx.activity.compose.setContent
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.model.learn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.auth.*
import com.handscript.app.i18n.AppLanguage
import com.handscript.app.presentation.studio.*
import java.io.File
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Rule
import org.junit.Test

class PreviewJourneyTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model by lazy {
        check(ui.activity.packageName == "com.handscript.app.authpreview" && BuildConfig.SUPABASE_URL == PREVIEW_ORIGIN)
        ui.runOnIdle { ViewModelProvider(ui.activity)[AccountModel::class.java] }
    }
    private val studio by lazy { ui.runOnIdle { previewStudio(ui.activity) } }
    private val auth get() = model.auth
    private fun waitFor(condition: () -> Boolean) = ui.waitUntil(25000,condition)
    private fun visible(text: String) = ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    private fun shown(text: String) = waitFor { visible(text) }
    private fun click(de: String, en: String) {
        val label = tr(de,en)
        val match = hasText(label) and hasClickAction()
        waitFor { ui.onAllNodes(match).fetchSemanticsNodes().isNotEmpty() }
        ui.onNode(match).performScrollTo().performClick()
        ui.waitForIdle()
    }
    private fun field(id: String, value: String) {
        ui.onNodeWithTag(id).performScrollTo().performTextReplacement(value)
    }
    private fun tick(id: String) = ui.onNodeWithTag(id).performScrollTo().performClick()
    private fun shot(label: String) {
        ui.waitForIdle()
        // The launch window can still cover Compose after the first idle callback.
        SystemClock.sleep(if (label=="welcome") 1450 else 350)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val file = File(instrumentation.targetContext.cacheDir,"auth02-$label-${AppLanguage.current}.png")
        file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it)) }
        bitmap.recycle()
    }
    private fun follow(link: Uri, ready: () -> Boolean) {
        val account = model
        ui.runOnUiThread {
            ui.activity.startActivity(Intent(Intent.ACTION_VIEW,link).setPackage(ui.activity.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))
        }
        waitFor { !account.busy && ready() }
        ui.waitForIdle()
    }
    private fun openAccount() {
        val account = model
        waitFor { !account.busy }
        if (!visible(tr("Online-Konto","Online account"))) {
            val label = tr("Mein Profil","My profile")
            waitFor { ui.onAllNodesWithContentDescription(label).fetchSemanticsNodes().isNotEmpty() || visible(tr("Online-Konto","Online account")) }
            if (!visible(tr("Online-Konto","Online account"))) ui.onNodeWithContentDescription(label).performClick()
        }
        click("Online-Konto","Online account")
    }
    private fun create(email: String, value: String, capture: Boolean) {
        click("Konto erstellen","Create account")
        if (capture) { field("email",""); shot("register") }
        field("email","  $email  ")
        field("password",value)
        field("repeat",value)
        tick("agree")
        click("Konto erstellen","Create account")
        waitFor { !model.busy }
        check(!model.error && auth.currentSession()==null)
        shown(tr("E-Mail bestätigen","Confirm your email"))
        if (capture) shot("confirm")
    }
    private fun login(email: String, password: String) {
        field("email",email)
        field("current",password)
        click("Anmelden","Sign in")
        waitFor { !model.busy }
        check(auth.currentSession()?.email == email)
    }
    private fun logout() {
        click("Abmelden","Sign out")
        waitFor { !model.busy && auth.session.value == null }
    }

    @Test fun suggestedLetterNeedsConfirmation() = runBlocking {
        val password = UUID.randomUUID().toString()
        val email = synthetic()
        check(auth.register(email,password,"") is AuthResult.Notice)
        check(auth.complete(mailLink(email,"signup")) is AuthResult.Success)
        val vm=studio
        val tile=NoteLine(1,32,40,ByteArray(32*40) { i ->
            val x=i%32
            val y=i/32
            if (x<4 || x>27 || y<4 || y>35) -1 else 0
        })
        val profile=HandwritingProfile.create("Review").learn("o",tile.sample("o"))
        val activity=ui.activity
        ui.runOnUiThread {
            activity.setContent {
                androidx.compose.material3.MaterialTheme {
                    NoteReview(vm,listOf(tile),profile,null,{ error("Unexpected advance") },{ error("Unexpected save") })
                }
            }
        }
        val pick=tr("Ähnliche Form · o","Similar shape · o")
        val save=tr("Auswahl ins Profil übernehmen","Add selection to profile")
        val confirm=tr("Text und Aufteilung stimmen","Text and spacing match")
        shown(pick)
        ui.onNodeWithText(save).assertIsNotEnabled()
        ui.onNodeWithText(pick).performScrollTo().performClick()
        ui.onNodeWithText(save).assertIsNotEnabled()
        ui.onNodeWithText(confirm).performScrollTo().performClick()
        ui.onNodeWithText(save).assertIsEnabled()
        ui.onNodeWithText(confirm).performClick()
        ui.onNodeWithText(save).assertIsNotEnabled()
        check(auth.change(AuthRepository.Change.DELETE,password) is AuthResult.Notice)
    }

    @Test fun registration() = runBlocking {
        shown(tr("Online-Konto","Online account"))
        ui.onNodeWithText(tr("Ohne Anmeldung starten","Start without signing in")).assertDoesNotExist()
        shot("welcome")
        openAccount()
        shot("login")
        field("email","invalid")
        shot("validation")
        val email = synthetic()
        create(email, UUID.randomUUID().toString(), true)
        val link = mailLink(email,"signup")
        follow(link) { auth.currentSession()?.email == email }
        shown(tr("Mein Konto","My account"))
        shot("profile")
        follow(link) { model.error }
        check(auth.currentSession()?.email == email)
        shot("used-link")
    }

    @Test fun settings() = runBlocking {
        openAccount()
        val email = requireNotNull(auth.currentSession()).email
        click("Kontoeinstellungen","Account settings")
        shot("settings")
        click("Profil bearbeiten","Edit profile")
        field("name","Mira")
        val language = if (AppLanguage.german) "English" else "Deutsch"
        click(language,language)
        click("Profil speichern","Save profile")
        waitFor { !model.busy }
        check(auth.currentSession()?.displayName == "Mira" && auth.currentSession()?.email == email)
        shot("saved")
    }

    @Test fun resetAndDelete() = runBlocking {
        openAccount()
        val session = requireNotNull(auth.currentSession())
        check(session.displayName=="Mira" && session.language == tr("en","de"))
        val email = session.email
        check(email.startsWith("auth02-") && email.endsWith("@example.com"))
        logout()
        shot("logout")
        click("Passwort vergessen?", "Forgot password?")
        shot("forgot")
        field("email",email)
        click("Link anfordern","Send link")
        waitFor { !model.busy }
        check(!model.error)
        follow(mailLink(email,"recovery")) { auth.session.value?.recovery == true }
        shot("reset")
        val password = UUID.randomUUID().toString()
        field("password", password)
        field("repeat", password)
        click("Passwort speichern","Save password")
        waitFor { !model.busy }
        check(auth.session.value == null && auth.currentAccess() == null)
        ui.onNodeWithContentDescription(tr("Meine Dokumente","My documents")).assertDoesNotExist()
        login(email,password)
        click("Kontoeinstellungen","Account settings")
        click("Passwort ändern","Change password")
        shot("password")
        val changed = UUID.randomUUID().toString()
        field("current",password)
        field("password",changed)
        field("repeat",changed)
        click("Passwort ändern","Change password")
        waitFor { !model.busy }
        check(!model.error)
        logout()
        check(auth.signIn(email,password) is AuthResult.Error)
        login(email,changed)
        click("Kontoeinstellungen","Account settings")
        click("E-Mail ändern","Change email")
        shot("email")
        val next = synthetic()
        field("email",next)
        field("current",changed)
        click("E-Mail ändern","Change email")
        waitFor { !model.busy }
        check(!model.error)
        val first = mailLink(email,"email_change")
        check(first.getQueryParameter("code")==null)
        check(auth.currentSession()?.email==email)
        follow(mailLink(next,"email_change")) { auth.currentSession()?.email == next }
        logout()
        check(auth.signIn(email,changed) is AuthResult.Error)
        login(next,changed)
        click("Kontoeinstellungen","Account settings")
        click("Konto löschen","Delete account")
        shot("delete")
        field("current",changed)
        tick("confirmDelete")
        click("Endgültig löschen","Delete permanently")
        waitFor { !model.busy }
        check(!model.error && auth.session.value==null)
        check(auth.signIn(next,changed) is AuthResult.Error)
        shot("deleted")
    }

    @Test fun offline() {
        openAccount()
        field("email",synthetic())
        field("current",UUID.randomUUID().toString())
        click("Anmelden","Sign in")
        waitFor { !model.busy }
        check(model.error && auth.session.value==null)
        shot("offline")
    }

    @Test fun revoke() = runBlocking {
        val account = model
        waitFor { !account.busy }
        val s = requireNotNull(auth.currentSession())
        check(s.email.matches(Regex("auth02-[a-z0-9-]+@example.com")))
        val request = okhttp3.Request.Builder().url("$PREVIEW_ORIGIN/auth/v1/logout?scope=local")
            .header("Authorization","Bearer " + s.accessToken)
            .post("{}".toRequestBody()).build()
        okhttp3.OkHttpClient().newCall(request).execute().use { check(it.isSuccessful) }
        // Expire only this dedicated vault to make the next start request a real refresh.
        val expired = AuthSession(s.accessToken,s.refreshToken,s.userId,s.email,1L)
        SessionVault(ui.activity,PREVIEW_ORIGIN,"handwriting.auth.v2").write(StoredAuth(expired))
    }

    @Test fun expired() {
        openAccount()
        check(model.expired && auth.session.value == null)
        shot("expired")
    }

    @Test fun guest() {
        shown(tr("Online-Konto","Online account"))
        check(auth.currentAccess() == null)
        ui.onNodeWithText(tr("Ohne Anmeldung starten","Start without signing in")).assertDoesNotExist()
        ui.onNodeWithText(tr("PDF wählen","Choose PDF")).assertDoesNotExist()
        ui.onNodeWithText(tr("Beispiel ansehen","View example")).assertDoesNotExist()
    }

    private suspend fun confirmedStudio(): StudioModel {
        check(auth.currentAccess() == null)
        val email = synthetic()
        openAccount()
        create(email, UUID.randomUUID().toString(), false)
        check(auth.currentAccess() == null)
        follow(mailLink(email,"signup")) { auth.currentSession()?.email == email }
        click("Zurück zur App","Back to app")
        val vm = studio
        localProfile(vm)
        return vm
    }

    @Test fun missingConfirmationAndSessionSettings() = runBlocking {
        openAccount()
        val address = synthetic()
        val password = UUID.randomUUID().toString()
        create(address,password,false)
        click("Anfrage auf diesem Gerät verwerfen","Discard request on this device")
        waitFor { !model.busy && auth.waiting.value == null }
        click("Bestätigungslink fehlt?","Missing confirmation link?")
        shot("resend")
        field("email",address)
        delay(2600)
        click("Link anfordern","Send link")
        waitFor { !model.busy && auth.waiting.value != null }
        follow(mailLink(address,"signup")) { auth.currentSession()?.email == address }
        click("Kontoeinstellungen","Account settings")
        click("Andere Geräte abmelden","Sign out other devices")
        shot("sessions")
        click("Andere Geräte abmelden","Sign out other devices")
        waitFor { !model.busy && visible(tr("Mein Konto","My account")) }
        check(!model.error && auth.currentSession()?.email == address)
        click("Kontoeinstellungen","Account settings")
        click("Passwort ändern","Change password")
        field("current",password)
        field("password",password)
        field("repeat",password)
        shown(tr("Wähle ein anderes Passwort als bisher.","Choose a different password."))
        ui.onNode(hasText(tr("Passwort ändern","Change password")) and hasClickAction()).assertIsNotEnabled()
        check(auth.change(AuthRepository.Change.DELETE,password) is AuthResult.Notice)
    }

    @Test fun stalledHandshakeAndRetry() = runBlocking {
        val args=InstrumentationRegistry.getArguments()
        check(args.getString("labNetwork")=="stall")
        val dir=InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val vm=confirmedStudio()
        val pdf=fixture("quality.pdf")
        fun read() = ui.runOnIdle { vm.read(pdf,PdfMode.HOMEWORK,true) {} }
        read()
        waitFor { vm.luna.disclosure.value!=null }
        check(File(dir,"stall-ready").createNewFile())
        waitFor { File(dir,"stall-active").exists() }
        ui.onNode(hasText(tr("Jetzt senden","Send now")) and hasClickAction()).assertIsDisplayed().performClick()
        waitFor { File(dir,"stall-connected").exists() }
        SystemClock.sleep(1600)
        check(vm.busy.value!=null && vm.luna.disclosure.value==null)
        val label=tr("Abbrechen","Cancel")
        shown(label)
        val start=SystemClock.elapsedRealtime()
        ui.onNodeWithText(label).performClick()
        waitFor { vm.busy.value==null }
        check(SystemClock.elapsedRealtime()-start<5000)
        check(vm.luna.failure.value==null && vm.pendingSheet.value==null)
        check(File(dir,"stall-cancelled").createNewFile())
        waitFor { File(dir,"stall-restored").exists() }
        read()
        waitFor { vm.luna.disclosure.value!=null }
        check(!requireNotNull(vm.luna.disclosure.value).accepted.isCompleted)
        ui.onNode(hasText(tr("Jetzt senden","Send now")) and hasClickAction()).assertIsDisplayed().performClick()
        waitFor { vm.busy.value==null && vm.luna.disclosure.value==null }
        check(vm.luna.failure.value==null && vm.pendingSheet.value==null)
        shown(tr("KI-Lösung melden","Report AI solution"))
        Unit
    }

    @Test fun reportFromSolution() = runBlocking {
        val vm = confirmedStudio()
        val pdf = fixture("quality.pdf")
        ui.runOnIdle { vm.read(pdf, PdfMode.HOMEWORK, true) {} }
        waitFor { vm.luna.disclosure.value != null }
        val plan = requireNotNull(vm.luna.disclosure.value)
        check(!plan.accepted.isCompleted)
        val send = tr("Jetzt senden","Send now")
        fun twice(label:String) {
            val node = ui.onNode(hasText(label) and hasClickAction())
            waitFor { visible(label) }
            node.assertIsDisplayed().assertIsEnabled()
            val action = requireNotNull(node.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action)
            ui.runOnIdle { check(action()); check(action()) }
        }
        twice(send)
        waitFor { vm.busy.value == null && vm.luna.disclosure.value == null }
        check(vm.luna.failure.value == null && vm.pendingSheet.value == null)
        click("KI-Lösung melden","Report AI solution")
        val submit = tr("Meldung senden","Send report")
        ui.onNode(hasText(submit) and hasClickAction()).assertIsNotEnabled()
        click("Irreführend","Misleading")
        shot("report")
        twice(submit)
        shown(tr("Meldung erhalten","Report received"))
        check(vm.luna.reported.value)
        shot("received")
        ui.onNodeWithText(tr("Schließen","Close")).performClick()
        Unit
    }

    @Test fun removeReportFixture() = runBlocking {
        val account = model
        waitFor { !account.busy }
        val session = requireNotNull(auth.currentSession())
        check(session.email.matches(Regex("auth02-[a-z0-9-]+@example.com")))
        val original = studio
        original.store.loadAll()
        check(original.store.activeProfile()?.name == "Auth Preview")
        check(auth.signOut() is AuthResult.Notice)
        check(auth.requestPasswordReset(session.email) is AuthResult.Notice)
        check(auth.complete(mailLink(session.email,"recovery")) is AuthResult.Success)
        val password = UUID.randomUUID().toString()
        check(auth.changePassword(password) is AuthResult.Notice)
        check(auth.session.value == null && auth.currentAccess() == null)
        check(auth.signIn(session.email,password) is AuthResult.Success)
        check(auth.change(AuthRepository.Change.DELETE,password) is AuthResult.Notice)
        check(!original.authorized() && original.store.activeProfile()?.name == "Auth Preview")
    }
}
