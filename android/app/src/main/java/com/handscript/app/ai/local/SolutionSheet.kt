package com.handscript.app.ai.local

import com.handscript.app.ai.model.SolutionDocument
import com.handscript.app.data.model.DocumentContent

// Linear math shares the body pen. Structural expressions use the formula renderer.
internal fun sheetFormula(latex: String): String {
    val linear = latex.replace(Regex("""\\(?:text|mathrm)\{([^{}\\]*)\}""")) { it.groupValues[1] }
        .replace("{,}", ",").replace("{:}", ":")
        .replace(Regex("""\\div(?![A-Za-z])"""), "÷")
        .replace(Regex("""\\cdot(?![A-Za-z])"""), "·")
    if (linear.any { it in "\\{}_^" }) return "\\[$latex\\]"
    return linear.replace(Regex("""\s*([=÷·])\s*"""), " $1 ")
        .replace(Regex("""(?<=[\d)])\s*([+−-])\s*(?=[\d(])"""), " $1 ").trim()
}

internal fun sheetResult(raw: String): String {
    val suffix = Regex("""\s+([\p{L}/]+(?:\s*;\s*[\p{L}/]+)+)$""").find(raw) ?: return raw
    val sentence = raw.substring(0, suffix.range.first)
    val units = suffix.groupValues[1].split(';').map(String::trim)
    if (units.all { Regex("(?<!\\p{L})" + Regex.escape(it) + "(?!\\p{L})").containsMatchIn(sentence) ||
            (it == "min" && "Minuten" in sentence) }) return sentence
    val parts = sentence.split(';')
    if (parts.size != units.size || parts.any { it.lastOrNull()?.isDigit() != true }) return raw
    return parts.zip(units).joinToString(", ") { (value, unit) -> value.trim() + " " + unit }
}

/** The transcript never becomes a rendering command. Format only solver output. */
fun SolutionDocument.sheet(seed: Long): DocumentContent {
    val en = detectedLanguage == "en"
    val heading = if (en) "Solutions" else "Lösungen"
    val cloud = cloudRunId.isNotBlank()
    val lines = if (cloud) mutableListOf<String>() else mutableListOf(heading)
    var page = 0
    for (item in exercises) {
        if (page != item.sourcePage && exercises.last().sourcePage > 1)
            lines += (if (en) "Page " else "Seite ") + item.sourcePage
        page = item.sourcePage
        val id = item.exerciseId.trimEnd('.', ')')
        val label = if (cloud) "$id)  " else "$id.  "
        val result = when {
            cloud -> "     " + sheetResult(item.finalResult)
            en -> "     Result  " + item.finalResult
            else -> "     Ergebnis  " + item.finalResult
        }
        if (item.finalResult.isBlank()) {
            val diagram = !cloud && item.uncertainty == WorksheetMessage.DIAGRAM.text(en)
            lines += label + when {
                diagram && en -> "Check the diagram on page $page."
                diagram -> "Abbildung auf Seite $page prüfen."
                en -> "Check original on page $page"
                else -> "Original prüfen auf Seite $page"
            }
            if (cloud) item.uncertainty?.let { lines += it }
            continue
        }
        val start = lines.size
        val eligible = cloud && CompactWorking.eligible(item)
        val compact = eligible && answerMode == "working"
        val answer = when {
            !cloud -> item.finalResult
            compact -> CompactWorking.withoutRepeatedDuration(sheetResult(item.finalResult),
                item.steps.mapNotNull { it.mathLatex?.let(::sheetFormula) })
            else -> sheetResult(item.finalResult)
        }
        if (eligible && answerMode == "result" && CompactWorking.resultOnly(item)) {
            lines += label + answer
            continue
        }
        val emitted = mutableListOf<String>()
        var lastEquation: String? = null
        fun emit(value:String) {
            if(value.isBlank() || (cloud && emitted.lastOrNull()==value)) return
            // A standalone expression must begin its own line for displayFormula.
            if (lines.size==start && value.trimStart().startsWith("\\[")) lines += label.trimEnd()
            emitted += value
            lines += (if (lines.size==start) label else "     ") + value
        }
        val finalFormula = if (cloud && item.table.isEmpty()) item.finalMathLatex?.let(::sheetFormula) else null
        // A general rule belongs before the step substituting the numbers.
        // Leave conclusions and equations for unrelated variables in place.
        val rule = finalFormula?.let {
            Regex("""(\p{L}) = \p{L}\s*([/·×+−-])\s*\p{L}""").matchEntire(it)
        }
        var formulaShown=false
        for (step in item.steps) {
            val prose=step.explanation
            val equation=step.mathLatex?.let { if(cloud) sheetFormula(it) else "\\[$it\\]" }
            // Some structured replies put the substitution in explanation instead of mathLatex.
            // Use the same rule for either field and keep preliminary unit conversions first.
            fun beforeSubstitution(value: String) {
                if (!formulaShown && rule!=null && value.startsWith(rule.groupValues[1]+" = ") &&
                    value.any { it.isDigit() } && value.contains(rule.groupValues[2])) {
                    emit(rule.value)
                    formulaShown=true
                }
            }
            val redundant = compact && CompactWorking.duplicateIntro(prose, equation, rule?.value)
            if (!cloud || (!redundant && prose!=answer && prose!=item.finalResult &&
                    prose!=step.mathLatex && prose!=equation)) {
                beforeSubstitution(prose.trim())
                emit(prose)
                if (prose.trim()==finalFormula) formulaShown=true
            }
            if (equation!=null) {
                beforeSubstitution(equation)
                emit(equation)
                if (equation==finalFormula) formulaShown=true
            }
            lastEquation=equation
        }
        // Short word answers and standalone formulas also need their exercise id.
        if (lines.size==start && !cloud && item.table.isEmpty()) {
            emit(item.finalMathLatex?.let { "\\[$it\\]" } ?: answer)
            continue
        }
        if (lines.size==start && (item.table.isNotEmpty() || cloud && !item.uncertainty.isNullOrBlank()))
            lines+=label.trimEnd()
        if (cloud && !item.uncertainty.isNullOrBlank()) lines += item.uncertainty
        when {
            item.table.isNotEmpty() -> {
                val rows=item.table
                if (rows.first().size >= 2 && rows.all { it.size == rows.first().size }) {
                    rows.forEach { lines += it.joinToString("\t") }
                } else {
                    // Retain every header/value association when a cell is too long for a grid.
                    lines += rows.first().joinToString(" | ")
                    rows.drop(1).forEach { row ->
                        lines += rows.first().zip(row).joinToString(" | ") { (key,value) -> "$key = $value" }
                    }
                }
                if (cloud && emitted.lastOrNull()!=answer) emit(answer)
                val sameRow = rows.last().firstOrNull() == "y" &&
                    item.finalResult == "y = " + rows.last().drop(1).joinToString(", ")
                if (!cloud && !sameRow) lines += result
            }
            cloud -> {
                if (!formulaShown && finalFormula!=null) {
                    lastEquation=finalFormula
                    if(lastEquation!=answer) emit(finalFormula)
                }
                val alreadyShown = emitted.lastOrNull()==lastEquation && lastEquation?.substringAfterLast('=')?.trim()==answer
                if (!alreadyShown && !CompactWorking.samePlainResult(emitted.lastOrNull(), answer)) emit(answer)
            }
            item.finalMathLatex != null -> lines += "\\[" + item.finalMathLatex + "\\]"
            !cloud && item.verification?.method == "reverse-trace" &&
                emitted.lastOrNull()?.substringAfterLast(" = ") == answer -> Unit
            else -> lines += result
        }
    }
    if (cloud) lines += if (en) "AI study aid" else "KI-Lernhilfe"
    return DocumentContent(title = heading, solution = this, body = lines.joinToString("\n"), seed = seed,
        newPaper = true, renderVersion = 4, sizePt = if (cloud) 15f else 18f, marginMm = 16f, naturalness = .8f)
}
