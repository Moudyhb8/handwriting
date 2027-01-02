package com.handscript.app

import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import com.handscript.app.auth.*
import com.handscript.app.presentation.studio.*
import kotlinx.coroutines.*
import org.junit.*
import org.junit.Assert.*
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/** Runs only on the dedicated disposable Auth02 device and the private test bridge. */
class PreviewAccessTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val account by lazy {
        check(ui.activity.packageName == "com.handscript.app.authpreview" && BuildConfig.SUPABASE_URL == PREVIEW_ORIGIN)
        ui.runOnIdle { ViewModelProvider(ui.activity)[AccountModel::class.java] }
    }
    private val auth get() = account.auth
    private fun locked() {
        assertNull(auth.currentAccess())
        ui.onNodeWithText(tr("Ohne Anmeldung starten","Start without signing in")).assertDoesNotExist()
        ui.onNodeWithText(tr("Beispiel ansehen","View example")).assertDoesNotExist()
        ui.onNodeWithText(tr("Vorlage speichern","Save template")).assertDoesNotExist()
        ui.onNodeWithContentDescription(tr("Meine Dokumente","My documents")).assertDoesNotExist()
        ui.onNodeWithText(tr("Handschrift hinterlegen","Set up handwriting")).assertDoesNotExist()
    }
    private fun ready() {
        val model = account
        ui.waitUntil(20000) { !model.busy }
    }

    @Test fun externalSharesAndBackCannotEnterStudio() {
        ready()
        locked()
        for (action in listOf(Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE)) {
            ui.runOnUiThread {
                val share = Intent(ui.activity, MainActivity::class.java).setAction(action)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                val uri = Uri.parse("content://example.invalid/fixture")
                if (action == Intent.ACTION_SEND) share.setType("application/pdf").putExtra(Intent.EXTRA_STREAM,uri)
                else share.setType("image/jpeg").putParcelableArrayListExtra(Intent.EXTRA_STREAM,arrayListOf(uri))
                ui.activity.startActivity(share)
            }
            ui.waitUntil(15000) { ui.onAllNodesWithTag("current").fetchSemanticsNodes().isNotEmpty() }
            locked()
            ui.onNodeWithContentDescription(tr("Zurück","Back")).performClick()
            ui.onNodeWithText(tr("Online-Konto","Online account")).assertExists()
            locked()
        }
    }

    @Test fun outputRequiresTheSameLiveLogin() = runBlocking {
        ready()
        locked()
        val address=synthetic()
        val password=UUID.randomUUID().toString()
        val resolver=ui.activity.contentResolver
        val destination=requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME,"Auth15-"+UUID.randomUUID()+".pdf")
            put(MediaStore.MediaColumns.MIME_TYPE,"application/pdf")
            put(MediaStore.MediaColumns.IS_PENDING,1)
        }))
        try {
            check(auth.register(address,password,"") is AuthResult.Notice)
            locked()
            check(auth.complete(mailLink(address,"signup")) is AuthResult.Success)
            val access=requireNotNull(auth.currentAccess())
            ui.runOnIdle { account.open=false }
            ui.waitUntil(25000) { ui.onAllNodesWithContentDescription(tr("Meine Dokumente","My documents")).fetchSemanticsNodes().isNotEmpty() }
            val vm=ui.runOnIdle { requireNotNull(account.studio(ui.activity,access)) }
            val example = exampleSheet("Sonne")
            val launched=AtomicBoolean(false)
            val saved=AtomicBoolean(false)
            ui.runOnIdle { vm.publishExample(example) { launched.set(true) } }
            ui.waitUntil(25000) { vm.busy.value == null }
            check(launched.get())
            ui.runOnIdle { vm.finishSave(destination) { saved.set(true) } }
            ui.waitUntil(20000) { vm.busy.value == null }
            check(saved.get())
            fun bytes()=requireNotNull(resolver.openInputStream(destination)).use { it.readBytes() }
            val original=bytes()
            check(original.take(5).toByteArray().decodeToString()=="%PDF-")
            launched.set(false)
            ui.runOnIdle { vm.publish(null,choose={ launched.set(true) }) }
            ui.waitUntil(25000) { vm.busy.value == null }
            check(launched.get())
            check(auth.signOut() is AuthResult.Notice)
            ui.waitForIdle()
            locked()
            launched.set(false)
            ui.runOnIdle {
                vm.publish(null,choose={ launched.set(true) })
                vm.publishExample(example) { launched.set(true) }
                vm.publish(example,share={ launched.set(true) })
            }
            check(!vm.authorized() && vm.busy.value==null && !launched.get())
            check(auth.signIn(address,password) is AuthResult.Success)
            check(requireNotNull(auth.currentAccess()) !== access)
            ui.runOnIdle { vm.finishSave(destination) { launched.set(true) } }
            check(!launched.get() && original.contentEquals(bytes()))
        } finally {
            resolver.delete(destination,null,null)
            if (auth.currentSession() == null) auth.signIn(address,password)
            if(auth.currentSession()?.email == address) {
                check(auth.change(AuthRepository.Change.DELETE,password) is AuthResult.Notice)
            }
        }
        ui.waitForIdle()
        locked()
    }
}
