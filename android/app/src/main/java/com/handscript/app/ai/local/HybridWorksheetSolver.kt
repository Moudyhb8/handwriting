package com.handscript.app.ai.local

import com.handscript.app.ai.model.ExerciseSolution
import com.handscript.app.ai.model.SolutionDocument
/** Compare only matching questions on the same page. Cloud verification is never trusted. */
class HybridWorksheetSolver {
    suspend fun check(pages:List<WorksheetPage>, answer:SolutionDocument, selected:Set<Int>):SolutionDocument {
        val en=answer.detectedLanguage=="en"
        val local=try { LocalWorksheetSolver().solve(pages,answer.detectedLanguage) }
            catch(_:IllegalArgumentException) { null } // A dense worksheet may exceed the local parser limit.
        val reference=local?.exercises.orEmpty()
        val checked=answer.exercises.map { ex ->
            val same=reference.singleOrNull { it.exerciseId==ex.exerciseId && it.sourcePage==ex.sourcePage }
            val verified=same?.takeIf { it.verification?.verified==true && it.finalResult.isNotBlank() }
            val clean=ex.copy(verification=null)
            val conflict=same?.uncertainty in listOf(WorksheetMessage.CONFLICT.text(en),WorksheetMessage.TABLE.text(en))
            when {
                ex.finalResult.isBlank() -> clean
                conflict -> clean.copy(finalResult="",finalMathLatex=null,table=emptyList(),steps=emptyList(),
                    uncertainty=same?.uncertainty)
                verified!=null && normalized(verified.finalResult).replace(" ","")==normalized(ex.finalResult).replace(" ","")
                    && verified.table==ex.table -> clean.copy(verification=verified.verification,
                        finalMathLatex=verified.finalMathLatex,uncertainty=verified.uncertainty ?: clean.uncertainty)
                verified!=null -> clean.copy(finalResult="",finalMathLatex=null,table=emptyList(),steps=emptyList(),
                    uncertainty=if(en) "Local calculation differs. Check the original." else "Lokale Rechnung weicht ab. Original prüfen.")
                else -> clean
            }
        }
        val ordered=selected.sorted().flatMap { page ->
            val items=checked.filter { it.sourcePage==page }
            val ids=items.map { it.exerciseId }.toSet()
            val absent=reference.filter { it.sourcePage==page && it.exerciseId!="?" && it.exerciseId !in ids }
                .map { it.exerciseId }.distinct()
            val gaps=if(items.isEmpty() && absent.isEmpty()) listOf("?") else absent
            items + gaps.map { id ->
                val reason=if(en) "No matching AI answer. Check the worksheet." else "Keine passende KI-Antwort. Aufgabenblatt prüfen."
                ExerciseSolution(id,reason,sourcePage=page,uncertainty=reason)
            }
        }
        val warnings=selected.filter { pages[it-1].text.isBlank() }.map { WorksheetMessage.SCAN.onPage(it,en) }
        return answer.copy(exercises=ordered,warnings=warnings)
    }

    companion object {
        fun merge(local: SolutionDocument, remote: SolutionDocument): SolutionDocument {
            val unused = remote.exercises.toMutableList()
            val exercises = local.exercises.map { item ->
                if (item.finalResult.isNotBlank() && item.verification?.verified == true) item
                else take(unused, item)?.let { fill(item, it) } ?: item
            }
            return local.copy(
                subject = remote.subject.ifBlank { local.subject },
                exercises = exercises,
                warnings = (local.warnings + remote.warnings).distinct(),
            )
        }

        private fun take(pool: MutableList<ExerciseSolution>, item: ExerciseSolution): ExerciseSolution? {
            val byId = pool.indexOfFirst { it.sourcePage == item.sourcePage && it.exerciseId == item.exerciseId }
            val index = if (byId >= 0) byId else pool.indexOfFirst { it.sourcePage == item.sourcePage && it.recognizedQuestion == item.recognizedQuestion }
            return if (index >= 0) pool.removeAt(index) else null
        }

        private fun fill(local: ExerciseSolution, remote: ExerciseSolution) = remote.copy(
            exerciseId = local.exerciseId,
            recognizedQuestion = local.recognizedQuestion.ifBlank { remote.recognizedQuestion },
            sourcePage = local.sourcePage,
            verification = null,
        )
    }
}
