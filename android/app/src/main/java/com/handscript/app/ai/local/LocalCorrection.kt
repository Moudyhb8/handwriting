package com.handscript.app.ai.local

import com.handscript.app.data.model.DocumentContent
import java.util.UUID

/** Rerun a single explicitly reviewed local task. Never attribute a revision to a cloud run. */
internal fun DocumentContent.allowsLocalCorrection(): Boolean =
    newPaper && layerId == null && originalLayout == null && solution?.cloudRunId == ""

/** Index identifies a particular occurrence. Different pages can use the same exercise ID. */
internal suspend fun DocumentContent.recalculateLocal(
    index: Int, raw: String, copyTitle: String
): DocumentContent? {
    if (!allowsLocalCorrection()) return null
    val previous = solution ?: return null
    val current = previous.exercises.getOrNull(index) ?: return null
    if (raw.length !in 1..500 || raw.any { it.isISOControl() || it == '\u2028' || it == '\u2029' }) return null
    val question = raw.trim()
    if (question.isEmpty()) return null
    val response = LocalWorksheetSolver().solve(
        listOf(WorksheetPage("1) $question")), previous.detectedLanguage
    )
    val checked = response.exercises.singleOrNull() ?: return null
    if (checked.recognizedQuestion != question || checked.exerciseId != "1" ||
        checked.verification?.verified != true || checked.finalResult.isBlank() ||
        !checked.uncertainty.isNullOrBlank() || response.detectedLanguage != previous.detectedLanguage
    ) return null

    val revised = previous.copy(
        documentId = UUID.randomUUID().toString(),
        exercises = previous.exercises.toMutableList().apply {
            this[index] = checked.copy(exerciseId = current.exerciseId, sourcePage = current.sourcePage)
        }
    )
    val layout = revised.sheet(seed)
    if (layout.body.length > 50_000) return null
    return copy(title = copyTitle.take(100), solution = revised, body = layout.body, fallbackAllowed = false)
}
