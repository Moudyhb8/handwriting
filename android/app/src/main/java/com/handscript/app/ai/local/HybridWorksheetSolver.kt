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
        // The API can prefix standalone lettered parts with a synthetic question number.
        // Match only when the page itself contains one unambiguous set of bare labels.
        val bareByPage = reference.groupBy { it.sourcePage }.mapValues { (_, rows) ->
            rows.map { it.exerciseId }.filter { it != "?" }.takeIf { ids ->
                ids.isNotEmpty() && ids.all { it.length == 1 && it.first().isLetter() }
            }.orEmpty()
        }
        val checked=answer.exercises.map { raw ->
            val id = raw.exerciseId.trimEnd('.', ')')
            val part = id.takeLast(1)
            val standalone = part in bareByPage[raw.sourcePage].orEmpty() &&
                answer.exercises.count { it.sourcePage == raw.sourcePage &&
                    it.exerciseId.trimEnd('.', ')').endsWith(part) } == 1
            val ex = if (standalone) raw.copy(exerciseId = part) else raw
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
        val language = WorksheetLanguage.detect(selected.map { pages[it-1] },answer.detectedLanguage)
        val languageNotes = if(language!=answer.detectedLanguage)
            listOf(if(language=="de") "Antwortsprache am Aufgabenblatt prüfen." else "Check the answer language against the worksheet.")
            else emptyList()
        return answer.copy(exercises=ordered,warnings=(warnings + languageNotes + ordered.flatMap { reviewAnswer(it,en) }).distinct())
    }

    companion object {
        fun merge(local: SolutionDocument, remote: SolutionDocument): SolutionDocument {
            val unused = remote.exercises.toMutableList()
            val exercises = local.exercises.map { item ->
                if (item.finalResult.isNotBlank() && item.verification?.verified == true) item
                else take(unused, item)?.let { fill(item, it) } ?: item
            }
            val review = if (unused.size == remote.exercises.size) emptyList() else listOf(
                if (local.detectedLanguage == "de") "KI-Ergänzungen prüfen." else "Review AI additions."
            )
            return local.copy(
                subject = remote.subject.ifBlank { local.subject },
                exercises = exercises,
                warnings = (local.warnings + remote.warnings + review).distinct(),
            )
        }

        private fun take(pool: MutableList<ExerciseSolution>, item: ExerciseSolution): ExerciseSolution? {
            val byId = pool.indexOfFirst { it.sourcePage == item.sourcePage && it.exerciseId == item.exerciseId }
            val index = if (byId >= 0) byId else pool.indexOfFirst { it.sourcePage == item.sourcePage && it.recognizedQuestion == item.recognizedQuestion }
            if (index >= 0) return pool.removeAt(index)
            // A partial upload may be renumbered. Only reconcile a unique, exact question.
            if (item.recognizedQuestion.isBlank()) return null
            val exact = pool.indices.singleOrNull { i ->
                pool[i].exerciseId == item.exerciseId && pool[i].recognizedQuestion == item.recognizedQuestion
            }
            return exact?.let { pool.removeAt(it) }
        }

        private fun fill(local: ExerciseSolution, remote: ExerciseSolution) = remote.copy(
            exerciseId = local.exerciseId,
            recognizedQuestion = local.recognizedQuestion.ifBlank { remote.recognizedQuestion },
            sourcePage = local.sourcePage,
            verification = null,
        )
    }
}
