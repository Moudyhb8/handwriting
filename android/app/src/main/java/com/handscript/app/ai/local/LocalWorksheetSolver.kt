package com.handscript.app.ai.local

import com.handscript.app.ai.AiSolver
import com.handscript.app.ai.model.*
import java.util.UUID
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

data class WorksheetPage(val text: String, val imageText: String? = null, val imageProblem: Boolean = false)

internal fun normalized(s: String) = s.replace('−','-').replace('–','-').replace('×','*')
    .replace('·','*').replace('÷','/').replace("²","^2").replace("³","^3")
    .replace(Regex("""\s+""")," ").trim()

internal val intro = Regex("""(?i)^(?:berechne|rechne|löse|calculate|solve|evaluate)\s*:?\s*""")

/** No tools, URL handling, providers or network client. Only complete supported expressions execute. */
class LocalWorksheetSolver : AiSolver {
    private val label = Regex("""^(?:(?:Aufgabe|Exercise|Task)\s+(\d{1,4})([a-z]?)[.:)]?|\(?(\d{1,4})([a-z]?)(?:[:)]|\.(?!\d))|\(?([a-z])\))\s*(.*)$""", RegexOption.IGNORE_CASE)

    override suspend fun analyzeAndSolve(documentText: String, subjectHint: String?, languageHint: String?) =
        solve(documentText.split('\u000c').map { WorksheetPage(it) }, languageHint)

    private fun split(text: String, page: Int): List<ExerciseSolution> {
        val result = mutableListOf<ExerciseSolution>()
        var parent = ""
        var id = ""
        val lines = mutableListOf<String>()
        fun commit() {
            if (id.isNotBlank()) result += ExerciseSolution(id, lines.joinToString(" ").trim(), sourcePage = page)
            lines.clear()
        }
        val rows = text.replace(Regex("""\s+(?=[a-z]\)\s)"""), "\n").lines().map { it.trim() }.filter { it.isNotBlank() }
        val numbered = rows.any { label.matches(it) }
        for (row in rows) {
            val m = label.matchEntire(row)
            if (m == null) {
                if (id.isNotEmpty()) lines += row
                else if (!numbered) result += ExerciseSolution("?", row, sourcePage = page)
                continue
            }
            val (named, suffix, num, part, sub, content) = m.destructured
            if (sub.isNotEmpty() && id == parent && (lines.isEmpty() || intro.replaceFirst(lines.joinToString(" "), "").isBlank()))
                lines.clear()
            else commit()
            if (sub.isEmpty()) parent = named + num
            id = parent + suffix + part + sub
            if (content.isNotBlank()) lines += content
        }
        commit()
        return result.ifEmpty { listOf(ExerciseSolution("?", "", sourcePage = page)) }
    }

    // Include numbered image-only tasks on otherwise selectable pages, without replacing text runs.
    private fun merge(text: List<ExerciseSolution>, image: List<ExerciseSolution>): List<ExerciseSolution> {
        if (image.isEmpty()) return text
        val ids = text.map { it.exerciseId }.toSet()
        val extras = image.filter { it.exerciseId != "?" && it.exerciseId !in ids }
        if (extras.isEmpty()) return text
        val merged = text.toMutableList()
        for (extra in extras) {
            val following = image.dropWhile { it !== extra }.firstOrNull { it.exerciseId in ids }
            val i = merged.indexOfFirst { it.exerciseId == following?.exerciseId }
            merged.add(if (i < 0) merged.size else i, extra)
        }
        return merged
    }

    private fun evidence(q: String) = normalized(q).lowercase().replace(" ","")
        .replace("euro","€").removeSuffix("?").removeSuffix("=")

    suspend fun solve(pages: List<WorksheetPage>, languageHint: String? = null,
                      progress: (Int, Int) -> Unit = { _, _ -> }): SolutionDocument {
        require(pages.size in 1..50 && pages.sumOf { it.text.length + (it.imageText?.length ?: 0) } <= 100000)
        val en = WorksheetLanguage.detect(pages, languageHint) == "en"
        val exercises = mutableListOf<ExerciseSolution>()
        val notes = mutableListOf<String>()
        pages.forEachIndexed { index, p ->
            currentCoroutineContext().ensureActive()
            val n = index + 1
            val scan = p.text.isBlank()
            val items = split(if (scan) p.imageText.orEmpty() else p.text, n)
            val image = if (scan || p.imageText.isNullOrBlank()) emptyList() else split(p.imageText, n)
            require(items.size<=180 && image.size<=180)
            val ordered = merge(items, image)
            val hasScannedItems = scan || ordered.size != items.size
            if (hasScannedItems) notes += if (p.imageText.isNullOrBlank()) WorksheetMessage.NO_TEXT.onPage(n, en) else WorksheetMessage.SCAN.onPage(n, en)
            if (p.imageProblem) notes += WorksheetMessage.COMPARISON.onPage(n, en)
            val grouped = image.groupBy { it.exerciseId }
            val seen = mutableMapOf<String, Int>()
            for (item in ordered) {
                currentCoroutineContext().ensureActive()
                val scanned = scan || item !in items
                val id = item.exerciseId
                val count = seen[id] ?: 0
                seen[id] = count + 1
                val other = grouped[id]?.getOrNull(count)
                val question = item.recognizedQuestion
                val conflict = !scanned && other != null && evidence(question) != evidence(other.recognizedQuestion)
                val reason = when {
                    question.isBlank() -> WorksheetMessage.MISSING.text(en)
                    "x | ?" in question || other?.recognizedQuestion?.contains("x | ?")==true ->
                        WorksheetMessage.TABLE.text(en)
                    conflict -> WorksheetMessage.CONFLICT.text(en)
                    Regex("""(?i)\b(?:je|jeweils|each)\s*(?:Euro|€|euros?)""").containsMatchIn(question) ->
                        WorksheetMessage.PRICE.text(en)
                    Regex("""(?i)diagramm?|abbildung|skizze|figure|graph""").containsMatchIn(question) ->
                        WorksheetMessage.DIAGRAM.text(en)
                    else -> null
                }
                val solved = if (reason != null || question.length > 500) null
                    else Calculations.solve(item, en) ?: WordProblems.solve(item, en)
                val result = if (solved?.verification?.verified == true) {
                    if (scanned) solved.copy(uncertainty = WorksheetMessage.CHECK_SCAN.text(en)) else solved
                } else item.copy(uncertainty = reason ?: if(scanned)
                    WorksheetMessage.SCAN_UNKNOWN.text(en)
                    else WorksheetMessage.UNKNOWN.text(en))
                exercises += result
                require(exercises.size <= 180)
            }
            progress(n, pages.size)
        }
        return SolutionDocument(documentId = UUID.randomUUID().toString(), detectedLanguage = if (en) "en" else "de",
            exercises = exercises, warnings = notes)
    }
}
