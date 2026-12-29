package com.handscript.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.document.pdf.*
import com.handscript.app.ai.local.LocalWorksheetSolver
import com.handscript.app.ai.local.sheet
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.document.sample.*
import com.handscript.app.presentation.studio.*
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import org.junit.*
import org.junit.Assert.*

/** Disposable AVD only. Fixtures and the personal profile stay outside both APKs. */
class HomeworkTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private val ctx=InstrumentationRegistry.getInstrumentation().targetContext
    private val dir=File(ctx.cacheDir,"exports")
    private fun file(name:String)=File(dir,name)
    private fun uri(name:String)=FileProvider.getUriForFile(ctx,ctx.packageName+".fileprovider",file(name))

    @Test fun androidIcuAcceptsDisplayMath() {
        val doc=runBlocking { LocalWorksheetSolver().analyzeAndSolve("1) 3/8 + 1/8\n2) sqrt(25) + 2^2").sheet(45) }
        val paper=preparePaper(doc,HandwritingProfile.create("Math"))
        assertTrue(paper.expressionWarnings.toString(),paper.expressionWarnings.isEmpty())
        assertTrue(paper.pages.first().formula!!.structuralStrokes.size>=5)
    }

    @Test fun worksheetAndDamagedScan() {
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("worksheet")=="yes")
        val vm=ui.runOnUiThread { ViewModelProvider(ui.activity)[StudioModel::class.java] }
        val skip=tr("Ohne Anmeldung starten","Start without signing in")
        val button=if(BuildConfig.HW_LUNA) tr("Lokal rechnen","Solve offline") else tr("Hausaufgaben lösen","Solve homework")
        ui.waitUntil(30000) { listOf(skip,button).any { ui.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() } }
        if(ui.onAllNodesWithText(skip).fetchSemanticsNodes().isNotEmpty()) ui.onNodeWithText(skip).performScrollTo().performClick()
        ui.onNodeWithText(button).performScrollTo().assertIsEnabled()
        val expected=Json.decodeFromString<Map<String,String>>(file("referenz.json").readText())
        val pdf=uri("aufgaben.pdf")
        fun read(source:android.net.Uri) {
            var done=false
            ui.runOnUiThread {
                if(vm.incoming.value!=source) vm.queuePdf(source)
                vm.read(source,PdfMode.HOMEWORK) { done=true }
            }
            ui.waitUntil(90000) { vm.busy.value==null }
            assertTrue(vm.notice.value?.text,done)
        }
        if(ScanReader.available) {
            runBlocking {
                listOf("aufgaben","scan").forEach { name ->
                    val pages=PdfInput(ctx).worksheet(uri("$name.pdf")) { _,_-> }
                    file("$name.txt").writeText(pages.joinToString("\n"))
                }
            }
        }
        if(vm.readyProfile(true)==null) {
            read(pdf)
            assertEquals(pdf,vm.incoming.value)
            assertEquals(PdfMode.HOMEWORK,vm.waitingMode)
            ui.runOnUiThread { vm.importProfile(uri("personal-profile.json")) {} }
            ui.waitUntil(30000) { vm.busy.value==null }
            assertNotNull(vm.readyProfile(true))
        }
        read(pdf)
        assertNull(vm.incoming.value)
        val d=requireNotNull(vm.draft.value)
        val solved=requireNotNull(d.doc.solution)
        file("solved.json").writeText(Json.encodeToString(solved))
        val paper=runBlocking { withTimeout(30000) { requireNotNull(vm.preview.filterNotNull().first { it.key==vm.layoutKey(d) }.paper) } }
        file("layout.txt").writeText(d.profile.name+" rev "+d.doc.profileRevision+" seed "+d.doc.seed+"\n"+
            d.doc.body+"\nMissing "+paper.missing+"\nExpressions "+paper.expressionWarnings)
        assertEquals(preparePaper(d.doc,d.profile).pages,paper.pages)
        assertTrue(paper.missing.toString(),paper.missing.isEmpty())
        var chosen=false
        ui.runOnUiThread { vm.publish(paper,choose={chosen=true}) }
        ui.waitUntil(30000) { vm.busy.value==null }
        assertTrue(vm.notice.value?.text,chosen)
        ui.runOnUiThread { vm.finishSave(uri("worksheet-out.pdf")) }
        ui.waitUntil(30000) { vm.busy.value==null }
        assertTrue(file("worksheet-out.pdf").length()>0)
        if(ScanReader.available) {
            read(uri("scan.pdf"))
            val scan=requireNotNull(vm.draft.value?.doc?.solution)
            file("scan.json").writeText(Json.encodeToString(scan))
            assertTrue(scan.exercises.any { it.exerciseId=="2" && it.finalResult.isEmpty() && it.sourcePage==1 && it.uncertainty!=null })
            assertEquals(expected-"2",scan.exercises.filter { it.finalResult.isNotEmpty() }
                .associate { it.exerciseId to it.finalResult })
        }
        assertEquals(expected.keys.toList(),solved.exercises.map { it.exerciseId })
        assertEquals(expected.values.toList(),solved.exercises.map { it.finalResult })
        assertTrue(solved.exercises.all { it.verification?.verified==true })
        assertTrue(paper.expressionWarnings.toString(),paper.expressionWarnings.isEmpty())
        assertTrue(paper.pages.any { it.tables.isNotEmpty() })
        assertTrue(paper.pages.any { it.formula!=null })
    }
}
