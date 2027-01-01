package com.handscript.app

import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.ai.model.*
import com.handscript.app.ai.local.sheet
import com.handscript.app.ai.remote.ExerciseReply
import com.handscript.app.document.pdf.*
import com.handscript.app.presentation.studio.standard
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Test

class FlowRevisionTest {
    @Test fun render() = runBlocking {
        val ctx=InstrumentationRegistry.getInstrumentation().targetContext
        check(ctx.packageName.endsWith(".authpreview"))
        val id="00000000-0000-4000-8000-000000000003"
        val table=listOf(listOf("Abschnitt","Beginn","Dauer","Ende"),
            listOf("Fußweg","07:38","12 min","07:50"),listOf("Warten","07:50","6 min","07:56"),
            listOf("Bus","07:56","24 min","08:20"),listOf("Fußweg","08:20","8 min","08:28"))
        val blocks=listOf(
            ExerciseSolution("a","Wann ist die Ankunft?",table=table,
                steps=listOf(SolutionStep(1,"12 + 6 + 24 + 8 = 50 min")),finalResult="Ankunft um 08:28 Uhr."),
            ExerciseSolution("b","12 km in 24 Minuten",finalResult="Der Bus fährt durchschnittlich 30 km/h.",
                steps=listOf(SolutionStep(1,"24 min = 0,4 h"),SolutionStep(2,"v = 12 km / 0,4 h = 30 km/h")),finalMathLatex="v = s / t"),
            ExerciseSolution("c","Neun Minuten Verspätung",finalResult="Ankunft um 08:37 Uhr, zwei Minuten zu spät.",
                steps=listOf(SolutionStep(1,"08:28 Uhr + 9 min = 08:37 Uhr"))))
        val before=SolutionDocument(documentId=id,cloudRunId=id,detectedLanguage="de",exercises=blocks).sheet(42)
        check(before.body.indexOf("v = s / t") in 0 until before.body.indexOf("v = 12 km"))
        val reply=ExerciseReply("proposal","1/b",id,1,"Dreisatz",id,
            listOf("24 min entsprechen 12 km","1 min entspricht 0,5 km","60 min entsprechen 30 km"),blocks[1].finalResult)
        val after=reply.preview(before,1)
        check(runCatching { reply.preview(before,2) }.isFailure)
        check(runCatching { reply.copy(taskId="1/z").preview(before,1) }.isFailure)
        check(after.solution!!.exercises[0]==blocks[0] && after.solution!!.exercises[2]==blocks[2])
        // The two versions have equal line counts, so the complete following
        // exercise, including hand-drawn strokes, must be identical.
        fun tail(doc:com.handscript.app.data.model.DocumentContent) =
            preparePaper(doc,standard).pages.single().letters.filter { it.baseline>340f }
        check(tail(before).isNotEmpty() && tail(before)==tail(after))
        for ((file,doc) in listOf("Vorher" to before,"Dreisatz" to after)) {
            val paper=preparePaper(doc,standard)
            check(paper.pages.isNotEmpty() && paper.pages.none { p->p.fitNotes.any { it.overflow } })
            val pdf=PaperPainter(paper,ctx).export(ctx.cacheDir) { _,_ -> }
            pdf.copyTo(File(ctx.cacheDir,"flow-$file.pdf"),overwrite=true)
            pdf.delete()
        }
        Unit
    }
}
