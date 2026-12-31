package com.handscript.app.ai.local

import com.handscript.app.ai.model.ExerciseSolution

/** Detect explicit instructions outside direct quotations. Mixed tasks can request several actions. */
internal enum class RequestedAction(val pattern: Regex) {
    NAME(Regex("""(?i)\b(?:nenne|name|list)\b""")),
    CALCULATE(Regex("""(?i)\b(?:berechne|calculate|compute)\b""")),
    DETERMINE(Regex("""(?i)\b(?:bestimme|determine|find)\b""")),
    EXPLAIN(Regex("""(?i)\b(?:erkläre|explain)\b""")),
    JUSTIFY(Regex("""(?i)\b(?:begründe|justify)\b""")),
    DESCRIBE(Regex("""(?i)\b(?:beschreibe|describe)\b""")),
    COMPARE(Regex("""(?i)\b(?:vergleiche|compare)\b""")),
    DISCUSS(Regex("""(?i)\b(?:diskutiere|discuss)\b""")),
    ANALYSE(Regex("""(?i)\b(?:analysiere|analyse|analyze)\b""")),
    PROVE(Regex("""(?i)\b(?:beweise|prove)\b""")),
    SKETCH(Regex("""(?i)\b(?:skizziere|sketch)\b""")),
    SUMMARISE(Regex("""(?i)\b(?:fasse\b.{0,80}\bzusammen|summarise|summarize)\b"""));

    companion object {
        private val quoted = Regex("""„[^“]*“|“[^”]*”|"[^"]*"|\x60[^\x60]*\x60""")
        fun inQuestion(question: String): Set<RequestedAction> {
            val text = question.replace(quoted, " ")
            return entries.filterTo(linkedSetOf()) { it.pattern.containsMatchIn(text) }
        }
    }
}

/** Only explicit, unambiguous grade labels influence prose review. Never infer a user's age. */
internal fun statedGrade(question: String): Int? {
    val grades = Regex("""(?i)\b(?:(?:klasse|jahrgangsstufe|grade|year group) +(1[0-3]|[1-9])|(1[0-3]|[1-9])(?:\. *klasse|(?:st|nd|rd|th) +grade))\b""")
    return grades.findAll(question).map { (it.groupValues[1] + it.groupValues[2]).toInt() }.distinct().singleOrNull()
}

/** Review hints for a human. Never rewrite a number, a proof or a source quotation. */
internal fun reviewAnswer(item:ExerciseSolution, en:Boolean):List<String> {
    if(item.finalResult.isBlank()) return emptyList()
    val question=item.recognizedQuestion
    val explanations=item.steps.map { it.explanation }
    val distinctWork=item.steps.any { it.mathLatex!=null || it.explanation.trim()!=item.finalResult.trim() }
    val actions = RequestedAction.inQuestion(question)
    val proof = actions.any { it in setOf(RequestedAction.PROVE, RequestedAction.JUSTIFY,
        RequestedAction.EXPLAIN, RequestedAction.COMPARE, RequestedAction.DISCUSS, RequestedAction.ANALYSE) }
    val working=Regex("""(?i)(rechenweg|zwischenschritte|show your work|show your working)""")
    val prose=(explanations + item.finalResult).map { it.trim() }.filterNot { '\n' in it || Regex("""[{}=<>]|(?i:\bselect\b|\breturn\b)""").containsMatchIn(it) }
    val boilerplate=Regex("""(?i)^(?:(hier ist die lösung|im folgenden|zunächst einmal|gerne helfe ich|here is the solution|first and foremost)\b|certainly[,!])""")
    val sentenceLimit = when (statedGrade(question) ?: 0) {
        in 1..4 -> 18
        in 5..7 -> 25
        else -> 34
    }
    val flags=mutableListOf<String>()
    if(!distinctWork && (proof || working.containsMatchIn(question)))
        flags+=if(en) "Check the requested reasoning." else "Geforderten Lösungsweg prüfen."
    val excessive = Regex("""(?i)^(?:#{1,4} |\*\*|[★✨✅🎉]|abschließend lässt sich sagen\b|in conclusion\b|last but not least\b)|[;—]| -- |(?:\([^()]+\)[^()]*){3}""")
    val summary = Regex("""(?i)^(?:zusammenfassend|zusammengefasst|in summary|to sum up)\b""")
    if (prose.any { text ->
            boilerplate.containsMatchIn(text) || excessive.containsMatchIn(text) ||
                (RequestedAction.SUMMARISE !in actions && summary.containsMatchIn(text)) ||
                (text == question.trim() && actions.isNotEmpty()) ||
                text.split(Regex("""[.!?]\s+""")).any { sentence -> sentence.split(Regex("""\s+""")).size > sentenceLimit }
        })
        flags+=if(en) "Review the wording." else "Formulierung prüfen."
    if(Regex("""(?i)(antwortsatz|vollständigen satz|complete sentence)""").containsMatchIn(question) &&
        item.finalResult.split(Regex("""\s+""")).size<3)
        flags+=if(en) "Check the concluding sentence." else "Antwortsatz prüfen."
    return flags.map { (if(en) "Page " else "Seite ")+item.sourcePage+" · "+item.exerciseId+" · "+it }
}
