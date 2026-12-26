package com.handscript.app.ai.local

import com.handscript.app.ai.model.SolutionDocument
import com.handscript.app.data.model.DocumentContent

/** The transcript never becomes a rendering command. Format only solver output. */
fun SolutionDocument.sheet(seed: Long): DocumentContent {
    val en = detectedLanguage == "en"
    val heading = if (en) "Solutions" else "Lösungen"
    val lines = mutableListOf(heading)
    val cloud = cloudRunId.isNotBlank()
    if (cloud) lines += if (en) "AI study aid · Check results" else "KI-Lernhilfe · Ergebnisse prüfen"
    var page = 0
    for (item in exercises) {
        if (page != item.sourcePage && (cloud || exercises.last().sourcePage > 1))
            lines += (if (en) "Page " else "Seite ") + item.sourcePage
        page = item.sourcePage
        val label = item.exerciseId + ".  "
        if (item.finalResult.isBlank()) {
            lines += label + (if (en) "Check original on page " else "Original prüfen auf Seite ") + page
            if (cloud) item.uncertainty?.let { lines += it }
            continue
        }
        item.steps.forEachIndexed { index, step ->
            lines += (if (index == 0) label else "     ") + step.explanation
            step.mathLatex?.let { lines += "\\[$it\\]" }
        }
        if (cloud && !item.uncertainty.isNullOrBlank()) lines += item.uncertainty
        when {
            item.table.isNotEmpty() -> {
                val rows=item.table
                if(rows.first().size>=2 && rows.all { row -> row.all { value -> value.length in 1..8 && value.none(Char::isWhitespace) } }) {
                    rows.forEach { lines += it.joinToString("\t") }
                } else {
                    // Retain every header/value association when a cell is too long for a grid.
                    lines += rows.first().joinToString(" | ")
                    rows.drop(1).forEach { row ->
                        lines += rows.first().zip(row).joinToString(" | ") { (key,value) -> "$key = $value" }
                    }
                }
                if(cloud) lines += (if (en) "     Result  " else "     Ergebnis  ") + item.finalResult
            }
            item.finalMathLatex != null -> lines += "\\[" + item.finalMathLatex + "\\]"
            else -> lines += (if (en) "     Result  " else "     Ergebnis  ") + item.finalResult
        }
    }
    return DocumentContent(title = heading, solution = this, body = lines.joinToString("\n"), seed = seed,
        newPaper = true, renderVersion = 4, sizePt = 18f, marginMm = 16f, naturalness = .8f)
}
