package com.handscript.app.ai.local

import com.handscript.app.ai.model.SolutionDocument
import com.handscript.app.data.model.DocumentContent

/** The transcript never becomes a rendering command. Format only solver output. */
fun SolutionDocument.sheet(seed: Long): DocumentContent {
    val en = detectedLanguage == "en"
    val heading = if (en) "Solutions" else "Lösungen"
    val lines = mutableListOf(heading)
    var page = 0
    for (item in exercises) {
        if (page != item.sourcePage && exercises.last().sourcePage > 1)
            lines += (if (en) "Page " else "Seite ") + item.sourcePage
        page = item.sourcePage
        val label = item.exerciseId + ".  "
        if (item.finalResult.isBlank()) {
            lines += label + (if (en) "Check original on page " else "Original prüfen auf Seite ") + page
            continue
        }
        item.steps.forEachIndexed { index, step ->
            lines += (if (index == 0) label else "     ") + step.explanation
            step.mathLatex?.let { lines += "\\[$it\\]" }
        }
        when {
            item.table.isNotEmpty() -> item.table.forEach { lines += it.joinToString("\t") }
            item.finalMathLatex != null -> lines += "\\[" + item.finalMathLatex + "\\]"
            else -> lines += (if (en) "     Result  " else "     Ergebnis  ") + item.finalResult
        }
    }
    return DocumentContent(title = heading, solution = this, body = lines.joinToString("\n"), seed = seed,
        newPaper = true, renderVersion = 4, sizePt = 18f, marginMm = 16f, naturalness = .8f)
}
