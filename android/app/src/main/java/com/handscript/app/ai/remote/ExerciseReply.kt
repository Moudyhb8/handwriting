package com.handscript.app.ai.remote

import com.handscript.app.ai.local.sheet
import com.handscript.app.ai.model.ExerciseSolution
import com.handscript.app.ai.model.SolutionStep
import com.handscript.app.data.model.DocumentContent
import kotlinx.serialization.Serializable
import java.util.UUID

val ExerciseSolution.keyForReview get() = "$sourcePage/$exerciseId"

@Serializable
data class ExerciseReply(val kind:String, val taskId:String, val documentId:String,
                         val baseRevision:Int, val reason:String, val runId:String,
                         val steps:List<String>, val answer:String) {
    fun validate() {
        UUID.fromString(runId)
        require(baseRevision>0 && kind in setOf("proposal","explanation","clarify"))
        fun safe(s:String, limit:Int) = s.isNotBlank() && s.length<=limit &&
            s.none { it.isISOControl() && it!='\n' || it in '\u202a'..'\u202e' || it in '\u2066'..'\u2069' }
        require(safe(reason,800))
        if (kind=="proposal") require(steps.size in 1..12 && steps.all { safe(it,400) } && safe(answer,500))
        else require(steps.isEmpty() && answer.isEmpty())
    }

    fun preview(original:DocumentContent, revision:Int):DocumentContent {
        validate()
        val solution=requireNotNull(original.solution)
        require(solution.documentId==documentId && revision==baseRevision && kind!="clarify")
        val item=solution.exercises.single { it.keyForReview==taskId }
        val replacement=when(kind) {
            "proposal" -> {
                require(item.table.isEmpty())
                item.copy(steps=steps.mapIndexed { n, step -> SolutionStep(n+1,step) },
                    finalResult=answer, finalMathLatex=null, verification=null, uncertainty=null)
            }
            else -> {
                require(item.steps.size<12 && reason.length<=400)
                item.copy(steps=item.steps+SolutionStep(item.steps.size+1,reason))
            }
        }
        val next=solution.copy(exercises=solution.exercises.map { if(it===item) replacement else it })
        val text=next.sheet(original.seed).body
        require(text.length<=50000 && text!=original.body)
        return original.copy(body=text,solution=next)
    }
}
