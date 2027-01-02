package com.handscript.app

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.*
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.i18n.AppLanguage
import com.handscript.app.document.sample.PdfInput
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.model.usable
import com.handscript.app.presentation.studio.*
import com.handscript.app.presentation.theme.HandScriptTheme
import kotlinx.coroutines.runBlocking
import java.io.File
import org.junit.*
import org.junit.Assert.*

/** Presentation tests with inert callbacks. Only the isolated lab includes this class. */
class Design18Test {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val mode = mutableStateOf("home")
    private val night = mutableStateOf(false)
    private val zoom = mutableStateOf(1f)
    private var selected = ""
    private val setup get() = tr("Handschrift hinterlegen","Set up handwriting")
    private val solve get() = tr("Aufgaben lösen","Solve homework")
    private val convert get() = tr("PDF umwandeln","Convert a PDF")
    private var sample = HandwritingProfile.create("Mia")

    @Before fun render() {
        check(BuildConfig.DEBUG && context.packageName == "com.handscript.app.authpreview")
        AppLanguage.forActivity(context)
        ui.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density,zoom.value)) {
                HandScriptTheme(darkTheme = night.value) {
                    Surface(Modifier.fillMaxSize(),color=scheme.background) {
                        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                            when (mode.value) {
                                "welcome" -> Welcome({selected="login"},{selected="create"})
                                "intro" -> Introduction({selected=if(it) "solve" else "convert"},{selected="continue"})
                                "choices" -> PageColumn {
                                    Heading(tr("Wähle deine Schriftprobe","Choose your sample"),30)
                                    SampleChoices({selected="sheet"},{selected="notes"})
                                }
                                "sheet" -> Sheets(null,false,{}, {_,_->selected="save"}, {selected="import"})
                                else -> HomeContent(if(mode.value=="home") null else sample,mode.value=="ready","",
                                    {selected="account"},{selected="profile"},{selected="documents"},
                                    {selected="convert"},{selected="solve"})
                            }
                        }
                    }
                }
            }
        }
    }

    private fun show(screen: String, dark: Boolean=false, scale:Float=1f) {
        ui.runOnIdle { mode.value=screen; night.value=dark; zoom.value=scale }
        ui.waitForIdle()
    }

    private fun capture(id:String) {
        ui.waitForIdle()
        val screen=ui.runOnIdle {
            val root=ui.activity.window.decorView
            Bitmap.createBitmap(root.width,root.height,Bitmap.Config.ARGB_8888).also {
                root.draw(android.graphics.Canvas(it))
            }
        }
        try {
            val file=File(context.cacheDir,"design18-${AppLanguage.current}-${screen.width}-$id.png")
            file.outputStream().use { check(screen.compress(Bitmap.CompressFormat.PNG,100,it)) }
        } finally { screen.recycle() }
    }

    private val clipped = mutableListOf<String>()
    @After fun noClipping() {
        assertTrue("Clipped layout: "+clipped.joinToString(" | "),clipped.isEmpty())
    }

    private fun checkText() {
        val textNodes = ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
            useUnmergedTree=true).fetchSemanticsNodes()
        assertTrue(textNodes.isNotEmpty())
        ui.runOnIdle {
            textNodes.forEach { node ->
                val layouts = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                layouts.forEach { result ->
                    // Compose reports centered line positions relative to the paragraph's
                    // constraints, whereas size.width can be just the text width.
                    val hidden = (0 until result.lineCount).any {
                        val left=result.getLineLeft(it)
                        val right=result.getLineRight(it)
                        result.isLineEllipsized(it) || right-left > result.size.width+1f ||
                            left < -1f || right > result.layoutInput.constraints.maxWidth+1f ||
                            result.getLineBottom(it) > result.size.height+1f
                    }
                    if (hidden || result.multiParagraph.didExceedMaxLines) {
                        clipped.add("${mode.value} ${zoom.value} ${result.layoutInput.text.text.take(26)} ${result.size}, " +
                            (0 until result.lineCount).joinToString { "${result.getLineLeft(it)}..${result.getLineRight(it)}/${result.getLineBottom(it)}" })
                    }
                }
            }
        }
    }

    private fun tap(text:String, expected:String) {
        ui.onNode(hasText(text) and hasClickAction()).performScrollTo()
            .assertHeightIsAtLeast(48.dp).assertIsEnabled().performClick()
        ui.runOnIdle { assertEquals(expected,selected); selected="" }
    }

    @Test fun startHasOnePrimarySetupAndTwoPaths() {
        val hero=ui.onNodeWithText(setup)
        hero.assertIsDisplayed().assertHeightIsAtLeast(176.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role,Role.Button))
        val height=hero.getUnclippedBoundsInRoot().height
        for (route in listOf(solve,convert)) {
            val node=ui.onNodeWithText(route)
            node.assertIsDisplayed()
            assertTrue(height > node.getUnclippedBoundsInRoot().height)
        }
        checkText()
        capture("home")
        tap(setup,"profile")
        tap(solve,"solve")
        tap(convert,"convert")
        tap(tr("Meine Dokumente","My documents"),"documents")
        show("unfinished")
        ui.onNodeWithText(setup).assertDoesNotExist()
        tap(tr("Handschrift fertigstellen","Finish handwriting setup"),"profile")
        val template=File(File(context.cacheDir,"exports").apply { mkdirs() },"design18-demo.pdf")
        writeDemoSheet(context,template)
        val source=androidx.core.content.FileProvider.getUriForFile(context,context.packageName+".fileprovider",template)
        val fields=runBlocking { PdfInput(context).samples(source) { _, _ -> } }
        sample=sample.addSamples(fields.mapNotNull { it.glyph })
        assertTrue(sample.usable())
        show("ready")
        ui.onNodeWithText(setup).assertDoesNotExist()
        ui.onNodeWithText("Mia").assertIsDisplayed()
        ui.waitUntil(10000) { ui.onAllNodesWithTag("profile-sample",useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty() }
        capture("ready")
        tap(tr("Meine Handschrift","My handwriting"),"profile")
        tap(convert,"convert")
    }

    @Test fun setupAndIntroduction() {
        show("choices")
        checkText()
        capture("choices")
        tap(tr("Vorlage ausfüllen","Fill in a template"),"sheet")
        tap(tr("Eigene Mitschrift hochladen","Upload my notes"),"notes")
        show("sheet")
        capture("template")
        tap(tr("Vorlage speichern","Save template"),"save")
        show("intro")
        capture("intro")
        tap(solve,"solve")
        tap(convert,"convert")
        tap(tr("Weiter","Continue"),"continue")
        tap(tr("Überspringen","Skip"),"continue")
        show("welcome")
        checkText()
        capture("welcome")
        tap(tr("Konto erstellen","Create account"),"create")
        tap(tr("Ich habe schon ein Konto – Anmelden","I already have an account – Sign in"),"login")
    }

    @Test fun nightAndLargeText() {
        show("home",dark=true)
        checkText()
        capture("dark")
        show("choices",dark=true)
        checkText()
        capture("choices-dark")
        show("home",scale=2f)
        checkText()
        capture("large")
        tap(setup,"profile")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(convert))
        tap(convert,"convert")
        show("choices",scale=2f)
        checkText()
        tap(tr("Eigene Mitschrift hochladen","Upload my notes"),"notes")
        show("welcome",scale=2f)
        checkText()
        tap(tr("Konto erstellen","Create account"),"create")
    }
}
