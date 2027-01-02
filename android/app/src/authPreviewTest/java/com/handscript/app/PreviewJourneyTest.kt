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
import kotlinx.serialization.json.*
import com.handscript.app.handwriting.model.AccountInk
import com.handscript.app.handwriting.model.coverage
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

    // Only the isolated synthetic fixtures. The application's FLAG_SECURE stays on.
    private fun captureFlow(name: String) {
        check(name in setOf("intro","home","setup","paused","compare","blank","filled"))
        ui.waitForIdle()
        if(name=="compare") {
            check(studio.conflict.value?.local?.title=="Test 03 Swift")
            check(studio.comparison.value?.second?.title=="Test 03 Remote")
            SystemClock.sleep(450)
        }
        val bitmap=ui.runOnIdle {
            val main=ui.activity.window.decorView
            val root=if (name=="compare" && android.os.Build.VERSION.SDK_INT>=29)
                android.view.inspector.WindowInspector.getGlobalWindowViews().single {
                    it!==main && it.hasWindowFocus() && it.context.packageName==ui.activity.packageName
                } else main
            Bitmap.createBitmap(root.width,root.height,Bitmap.Config.ARGB_8888).also {
                root.draw(android.graphics.Canvas(it))
            }
        }
        try {
            val file=File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,"flow-$name.png")
            file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it)) }
        } finally { bitmap.recycle() }
    }

    private fun freshStudio():StudioModel {
        val email = synthetic()
        check(BuildConfig.DEBUG && BuildConfig.SUPABASE_URL == PREVIEW_ORIGIN)
        val request=okhttp3.Request.Builder().url("$PREVIEW_ORIGIN/fixture/new")
            .post("".toRequestBody()).build()
        val password=okhttp3.OkHttpClient().newCall(request).execute().use {
            check(it.isSuccessful)
            requireNotNull(it.body).string().also { pw -> check(pw.length==36) }
        }
        shown(tr("Deine PDFs in deiner Handschrift","Your PDFs in your handwriting"))
        create(email,password,false)
        follow(runBlocking { mailLink(email,"signup") }) { auth.currentSession()!=null }
        shown(tr("So geht’s","How it works"))
        captureFlow("intro")
        click("Überspringen","Skip")
        shown(tr("Handschrift hinterlegen","Set up handwriting"))
        check(visible(tr("Aufgaben lösen","Solve homework")) && visible(tr("PDF umwandeln","Convert a PDF")))
        captureFlow("home")
        click("Aufgaben lösen","Solve homework")
        shown(tr("Vorlage ausfüllen","Fill in a template"))
        check(visible(tr("Eigene Mitschrift hochladen","Upload my notes")))
        captureFlow("setup")
        check(!visible(tr("Schriftprofil importieren","Import writing profile")))
        val vm=studio
        val current=model
        ui.runOnIdle { current.networkChanged(false) }
        shown(tr("Du brauchst eine Internetverbindung, um HANDWRITING zu nutzen.",
            "You need an internet connection to use HANDWRITING."))
        captureFlow("paused")
        check(!vm.authorized() && auth.session.value!=null)
        check(!visible(tr("Aufgaben lösen","Solve homework")))
        click("Erneut versuchen","Try again")
        shown(tr("Vorlage ausfüllen","Fill in a template"))
        check(vm.authorized() && model.manifest?.intro==1)
        return vm
    }

    @Test fun templateEncoding() = runBlocking {
        val ctx=InstrumentationRegistry.getInstrumentation().targetContext
        check(ctx.packageName.endsWith(".authpreview"))
        val file=File(File(ctx.cacheDir,"exports").apply { mkdirs() },"test-form.pdf")
        try {
            writeDemoSheet(ctx,file)
            val uri=androidx.core.content.FileProvider.getUriForFile(ctx,ctx.packageName+".fileprovider",file)
            val fields=PdfInput(ctx).samples(uri) { _,_ -> }
            val profile=HandwritingProfile.create("Test")
                .addSamples(fields.mapNotNull { it.glyph })
            val ink=AccountInk.from(LetterDrafts.complete(ctx,profile))
            check(ink.forms.containsKey(";"))
            check(AccountInk.decode(ink.encode())==ink)
        } finally { file.delete() }
    }

    @Test fun fullTemplate() {
        val vm=freshStudio()
        val activity=ui.activity
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val directory=File(context.cacheDir,"exports").apply { mkdirs() }
        val template=File(directory,"template-synthetic.pdf")
        fun collect(filled:Boolean) {
            if(filled) writeDemoSheet(context,template)
            else template.outputStream().use { CompactSheet.write(it,Workbook.QUICK) }
            val uri=androidx.core.content.FileProvider.getUriForFile(context,context.packageName+".fileprovider",template)
            val finished=java.util.concurrent.atomic.AtomicBoolean()
            ui.runOnIdle { vm.read(uri,PdfMode.SAMPLE) { finished.set(true) } }
            ui.waitUntil(75000) { vm.busy.value==null }
            check(finished.get() && vm.review.value.isNotEmpty())
        }
        try {
            collect(false)
            check(vm.imported().coverage().real.isEmpty())
            ui.runOnUiThread {
                activity.setContent {
                    androidx.compose.material3.MaterialTheme {
                        androidx.compose.material3.Surface {
                            Review(vm,null) {}
                        }
                    }
                }
            }
            val save=tr("Profil speichern","Save profile")
            shown(save)
            ui.onNodeWithText(save).performScrollTo().assertIsNotEnabled()
            captureFlow("blank")
            check(vm.store.activeProfile()==null)
            collect(true)
            ui.waitForIdle()
            check(vm.imported().coverage().letters>=24)
            ui.onNodeWithText(save).performScrollTo().assertIsEnabled()
            captureFlow("filled")
            ui.onNodeWithText(save).performClick()
            ui.waitUntil(75000) { vm.busy.value==null }
            val profile=requireNotNull(vm.readyProfile(true))
            check(profile.coverage().letters>=24 && vm.revision(profile.id)==1)
            check(vm.review.value.isEmpty())
        } finally { template.delete() }
    }

    @Test fun templateExport() {
        val current=model
        waitFor { current.manifest?.active!=null && auth.currentAccess()!=null }
        val vm=studio
        val login=requireNotNull(auth.currentAccess())
        val state=runBlocking { AccountIndex.decode(auth.flowRequest(login,"state"),vm.owner) }
        val row=state.items.single { it.kind=="document" && !it.deleted }
        click("Meine Dokumente","My documents")
        click(row.title,row.title)
        waitFor { vm.draft.value?.id==row.id && vm.busy.value==null }
        val draft=requireNotNull(vm.draft.value)
        check(draft.profile.id==state.active && draft.profile.coverage().letters>=24)
        val paper=com.handscript.app.document.pdf.preparePaper(draft.doc,draft.profile)
        check(paper.missing.isEmpty())
        val cache=InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        runBlocking {
            val file=com.handscript.app.document.pdf.PaperPainter(paper,vm.app).export(cache) { _,_ -> }
            try {
                check(row.revision==3)
                vm.attachExport(draft,file,row.revision)
                check(vm.hasSavedPdf(draft.id) && vm.revision(draft.id)==4)
                val target=File(cache,"template-export.pdf")
                vm.downloadExport(draft,target)
                check(file.length()>1024 && target.readBytes().contentEquals(file.readBytes()))
            } finally { file.delete() }
        }
    }

    @Test fun templateConversion() {
        val current=model
        waitFor { current.manifest?.active!=null && auth.currentAccess()!=null }
        val vm=studio
        shown(tr("Meine Dokumente","My documents"))
        waitFor { vm.readyProfile(true)?.id==current.manifest?.active && vm.readyProfile(true)!=null }
        val before=requireNotNull(vm.readyProfile(true))
        val pdf=fixture("flow17.pdf")
        val complete=java.util.concurrent.atomic.AtomicBoolean()
        ui.runOnIdle { vm.read(pdf,PdfMode.POSITIONED) { complete.set(true) } }
        ui.waitUntil(75000) { vm.busy.value==null }
        check(complete.get() && vm.luna.disclosure.value==null)
        val d=requireNotNull(vm.draft.value)
        check(d.doc.solution==null && d.doc.originalLayout!=null && d.doc.layerId==d.id)
        check(d.doc.body.contains("07:38") && !d.doc.body.contains("30 km/h"))
        check(d.profile.id==before.id && d.profile.revision==before.revision)
        check(vm.store.activeProfile()==before)
        val paper=com.handscript.app.document.pdf.preparePaper(d.doc,d.profile)
        check(paper.missing.isEmpty())
        val cache=InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        runBlocking {
            val file=com.handscript.app.document.pdf.PaperPainter(paper,vm.app).export(cache) { _,_ -> }
            try { file.copyTo(File(cache,"template-convert.pdf"),overwrite=true) }
            finally { file.delete() }
        }
        check(vm.store.activeProfile()==before)
    }

    @Test fun productFlow() {
        val vm=freshStudio()
        val current=model
        // Simulate a second writer using the same real account, then refresh via the app.
        val profileId=UUID.randomUUID().toString()
        val forms="abcdefgö".associate { letter ->
            letter.toString() to listOf(AccountInk.Form(20f,70f,70f,6f,false,
                listOf(listOf(AccountInk.Point(0f,0f,1f),AccountInk.Point(20f,70f,1f)))))
        }
        val payload=AccountInk(1,.1f,10f,52f,forms).encode()
        val login=requireNotNull(auth.currentAccess())
        runBlocking {
            auth.flowRequest(login,"put",buildJsonObject {
                put("id",profileId);put("kind","profile");put("title","Probe")
                put("baseRevision",0);put("operation",UUID.randomUUID().toString())
                put("content",buildJsonObject { put("ink",payload) })
            })
        }
        ui.runOnIdle { current.refreshIfNeeded() }
        waitFor { vm.store.activeProfile()?.id==profileId }
        check(vm.readyProfile(true)?.coverage()?.letters==8)
    }

    @Test fun adjustment() {
        val current = model
        waitFor { current.manifest?.active!=null && auth.currentAccess()!=null }
        shown(tr("Meine Dokumente","My documents"))
        val vm=studio
        val pdf=fixture("flow17.pdf")
        ui.runOnIdle { vm.read(pdf,PdfMode.HOMEWORK,true) {} }
        waitFor { vm.luna.disclosure.value!=null || vm.busy.value==null }
        val plan=requireNotNull(vm.luna.disclosure.value)
        check(!plan.accepted.isCompleted && plan.worksheet?.pages?.size==1)
        val label=tr("Jetzt senden","Send now")
        shown(label)
        val send=ui.onNode(hasText(label) and hasClickAction()).assertIsEnabled()
        val tap=requireNotNull(send.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action)
        ui.runOnIdle { check(tap()); check(tap()) }
        waitFor { vm.busy.value==null && vm.luna.disclosure.value==null }
        check(vm.luna.failure.value==null)
        val imported=requireNotNull(vm.draft.value)
        val id=imported.id
        val solution=requireNotNull(imported.doc.solution)
        check(vm.revision(id)==1)
        check(solution.exercises.size>1)
        check(solution.exercises.size==3)
        check(solution.exercises.map { it.exerciseId }==listOf("a","b","c"))
        check(solution.exercises[0].finalResult=="08:28")
        check(solution.exercises[1].finalResult=="30 km/h")
        check(solution.exercises[2].finalResult=="08:37")
        click("Meine Dokumente","My documents")
        click(imported.doc.title,imported.doc.title)
        click("Lösung anpassen","Adjust solution")
        click("b)","b)")
        field("review.question",tr("Warum 0,4?","Why 0.4?"))
        tick("review.consent")
        click("Frage senden","Send question")
        shown(tr("24 geteilt durch 60 sind 0,4 Stunden.","24 divided by 60 equals 0.4 hours."))
        check(vm.revision(id)==1)
        click("Weiter anpassen","Adjust again")
        click("Lösung ändern","Revise answer")
        field("review.question",tr("Mit Dreisatz","Use unit rate"))
        tick("review.consent")
        click("Vorschlag anfordern","Request proposal")
        shown(tr("Dreisatz","Unit rate"))
        click("Übernehmen","Apply")
        waitFor { vm.revision(id)==2 && vm.busy.value==null }
        check(vm.draft.value?.doc?.solution?.exercises?.get(1)?.steps?.size==3)
        click("Rückgängig","Undo")
        waitFor { vm.revision(id)==3 && vm.busy.value==null }
        check(vm.draft.value?.doc?.solution?.exercises==solution.exercises)
    }

    @Test fun reopenSwiftRevision() {
        val current = model
        waitFor { current.manifest?.active!=null && auth.currentAccess()!=null }
        click("Meine Dokumente","My documents")
        click("Test 03 Swift","Test 03 Swift")
        val vm=studio
        waitFor { vm.draft.value?.doc?.title=="Test 03 Swift" && vm.busy.value==null }
        val row=requireNotNull(vm.draft.value)
        check(vm.revision(row.id)==4 && row.doc.marginMm==22f)
        check(row.doc.inkArgb==0xff204198.toInt() && row.doc.pageSize=="LETTER" &&
            row.doc.pageBackground=="SQUARED" && row.doc.writing.tracking==3)
        check(current.manifest?.active==row.profile.id)
        if (File(vm.app.cacheDir,"flow-filled.png").exists()) check(row.profile.coverage().letters>=24)
        else check(row.profile.coverage().letters==8)
        check(row.doc.solution?.exercises?.map { it.finalResult }==listOf("08:28","30 km/h","08:37"))
    }

    private fun openAccountSolution(): Draft {
        val current = model
        waitFor { current.manifest?.active!=null && auth.currentAccess()!=null }
        click("Meine Dokumente","My documents")
        click("Test 03 Swift","Test 03 Swift")
        val vm=studio
        waitFor { vm.draft.value?.doc?.title=="Test 03 Swift" && vm.busy.value==null }
        return requireNotNull(vm.draft.value)
    }

    @Test fun accountFile() {
        val d=openAccountSolution()
        val vm=studio
        check(vm.revision(d.id)==4)
        val cache=InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val realTemplate=File(cache,"flow-filled.png").exists()
        if(realTemplate) check(d.profile.coverage().letters>=24)
        val paper=com.handscript.app.document.pdf.preparePaper(d.doc,if(realTemplate) d.profile else standard)
        check(paper.missing.isEmpty())
        runBlocking {
            val file=com.handscript.app.document.pdf.PaperPainter(paper,vm.app).export(cache) { _,_ -> }
            try {
                file.copyTo(File(cache,"compare-pdf.bin"),overwrite=true)
                vm.attachExport(d,file,4)
                check(vm.hasSavedPdf(d.id) && vm.revision(d.id)==5)
                vm.attachExport(d,file,5)
                check(vm.revision(d.id)==5)
            } finally { file.delete() }
        }
    }

    @Test fun reopenFile() {
        val d=openAccountSolution()
        val vm=studio
        check(vm.hasSavedPdf(d.id) && vm.revision(d.id)==5)
        val cache=InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val source=File(cache,"compare-pdf.bin")
        val result=File(cache,"received-pdf.bin")
        try {
            runBlocking { vm.downloadExport(d,result) }
            check(result.length()>1024 && result.readBytes().contentEquals(source.readBytes()))
            if(File(cache,"flow-filled.png").exists()) result.copyTo(File(cache,"template-export.pdf"),overwrite=true)
        } finally { source.delete(); result.delete() }
    }

    @Test fun conflictWhileEditing() {
        val d=openAccountSolution()
        val vm=studio
        check(vm.revision(d.id)==5 && d.doc.marginMm==22f)
        check(BuildConfig.DEBUG && BuildConfig.SUPABASE_URL==PREVIEW_ORIGIN)
        val request=okhttp3.Request.Builder().url("$PREVIEW_ORIGIN/fixture/race")
            .post("".toRequestBody()).build()
        okhttp3.OkHttpClient().newCall(request).execute().use { check(it.isSuccessful) }
        ui.runOnIdle { vm.change(d.doc.copy(marginMm=19f)) }
        shown(tr("Als Kopie behalten","Keep as a copy"))
        check(vm.conflict.value?.local?.marginMm==19f && vm.revision(d.id)==5)
        click("Vergleichen","Compare")
        shown(tr("Anderes Gerät","Other device"))
        check(vm.comparison.value?.second?.marginMm==24f)
        captureFlow("compare")
        ui.onNodeWithText(tr("Später","Later")).assertIsDisplayed().performClick()
        ui.waitForIdle()
        check(vm.conflict.value==null)
    }

    @Test fun recoverConflict() {
        val current=model
        waitFor { current.manifest?.active!=null && auth.currentAccess()!=null }
        shown(tr("Als Kopie behalten","Keep as a copy"))
        val vm=studio
        val conflict=requireNotNull(vm.conflict.value)
        check(conflict.local.marginMm==19f)
        ui.onNodeWithText(tr("Als Kopie behalten","Keep as a copy")).assertIsDisplayed().performClick()
        waitFor { vm.busy.value==null && vm.conflict.value==null }
        check(vm.revision(conflict.id)==6 && vm.revision(conflict.copyId)==1)
    }

    @Test fun reopenConflictCopy() {
        val current=model
        waitFor { current.manifest?.active!=null && auth.currentAccess()!=null }
        click("Meine Dokumente","My documents")
        val vm=studio
        check(vm.conflict.value==null)
        val copyName=tr("Kopie von Test 03 Swift","Copy of Test 03 Swift")
        shown("Test 03 Remote")
        click(copyName,copyName)
        waitFor { vm.draft.value?.doc?.title==copyName && vm.busy.value==null }
        val copy=requireNotNull(vm.draft.value)
        check(copy.doc.marginMm==19f && vm.revision(copy.id)==1)
        check(copy.doc.solution?.documentId==copy.id && copy.doc.solution?.exercises?.size==3)
        check(copy.profile.id==current.manifest?.active)
        check(!vm.hasSavedPdf(copy.id))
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
