package com.handscript.app

import android.content.ContentValues
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.auth.*
import com.handscript.app.presentation.studio.*
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

/** Only the disposable API 37 preview device. Uses system DocumentsUI and a newly inserted synthetic PDF. */
class PreviewPickerTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private fun action(label: String) = ui.onNode(hasText(label) and hasClickAction())
    private fun ready(label: String) = ui.waitUntil(30000) { ui.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }

    private fun chooseDownload(name: String) {
        val automation = instrumentation.uiAutomation
        repeat(50) {
            val root = automation.rootInActiveWindow
            if (root?.packageName?.toString()?.endsWith(".documentsui")==true) {
                var node = root.findAccessibilityNodeInfosByText(name).firstOrNull()
                while (node != null && !node.isClickable) node=node.parent
                if (node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) return
            }
            SystemClock.sleep(300)
        }
        error("Synthetic document unavailable in DocumentsUI")
    }

    @Test fun selectBeforeSigningIn() = runBlocking {
        check(Build.VERSION.SDK_INT>=29 && ui.activity.packageName=="com.handscript.app.authpreview" &&
            BuildConfig.SUPABASE_URL==PREVIEW_ORIGIN)
        val model=ui.runOnIdle { ViewModelProvider(ui.activity)[AccountModel::class.java] }
        val studio=ui.runOnIdle { ViewModelProvider(ui.activity)[StudioModel::class.java] }
        val resolver=instrumentation.targetContext.contentResolver
        val name="Auth02-"+UUID.randomUUID().toString().take(6)+".pdf"
        val file=checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME,name)
            put(MediaStore.MediaColumns.MIME_TYPE,"application/pdf")
            put(MediaStore.MediaColumns.IS_PENDING,1)
        }))
        try {
            resolver.openOutputStream(file)!!.use { out -> instrumentation.context.assets.open("quality.pdf").use { it.copyTo(out) } }
            resolver.update(file,ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING,0) },null,null)
            val guest=tr("Ohne Anmeldung starten","Start without signing in")
            ready(guest)
            action(guest).performScrollTo().performClick()
            localProfile(studio)
            check(model.auth.currentSession()==null)
            val solve=tr("Hausaufgaben mit Luna lösen","Solve with Luna")
            ready(solve)
            action(solve).performScrollTo().performClick()
            val choose=tr("PDF wählen","Choose PDF")
            ready(choose)
            action(choose).performClick()
            chooseDownload(name)
            val create=tr("Konto erstellen","Create account")
            ready(create)
            val source=checkNotNull(studio.pendingSheet.value)
            check(source.scheme=="content" && source.authority?.endsWith(".fileprovider")==false)
            action(create).performScrollTo().performClick()
            fun field(id: String, text: String) = ui.onNodeWithTag(id).performScrollTo().performTextReplacement(text)
            val email=synthetic()
            val password=UUID.randomUUID().toString()
            action(create).assertIsNotEnabled()
            field("email",email)
            field("password","short")
            field("repeat","short")
            ui.onNodeWithTag("agree").performScrollTo().performClick()
            action(create).assertIsNotEnabled()
            field("password",password)
            action(create).assertIsNotEnabled()
            field("repeat",password)
            action(create).assertIsEnabled().performScrollTo().performClick()
            ready(tr("E-Mail bestätigen","Confirm your email"))
            val link=mailLink(email,"signup")
            ui.runOnUiThread {
                ui.activity.startActivity(Intent(Intent.ACTION_VIEW,link).setPackage(ui.activity.packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))
            }
            ui.waitUntil(30000) { studio.luna.disclosure.value!=null }
            val plan=checkNotNull(studio.luna.disclosure.value)
            check(studio.pendingSheet.value==source && studio.store.activeProfile()?.name=="Auth Preview")
            check(plan.worksheet?.pages?.single()?.text?.contains("So sieht es aus")==true)
            check(!plan.accepted.isCompleted)
            ui.onNodeWithText(tr("Abbrechen","Cancel")).performClick()
            ui.waitUntil(10000) { studio.pendingSheet.value==null }
            check(resolver.persistedUriPermissions.none { it.uri==source })
            check(model.auth.change(AuthRepository.Change.DELETE,password) is AuthResult.Notice)
            check(studio.store.activeProfile()?.name=="Auth Preview")
        } finally {
            resolver.delete(file,null,null)
        }
        Unit
    }
}
