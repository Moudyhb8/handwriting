package com.handscript.app.ai.local

import com.handscript.app.ai.model.ExerciseSolution

/** Review hints for a human. Never rewrite a number, a proof or a source quotation. */
internal fun reviewAnswer(item:ExerciseSolution, en:Boolean):List<String> {
    if(item.finalResult.isBlank()) return emptyList()
    val question=item.recognizedQuestion
    val explanations=item.steps.map { it.explanation }
    val distinctWork=item.steps.any { it.mathLatex!=null || it.explanation.trim()!=item.finalResult.trim() }
    val proof=Regex("""(?i)\b(beweise|begründe|erkläre|vergleiche|diskutiere|analysiere|prove|justify|explain|compare|discuss|analyse|analyze)\b""")
    val working=Regex("""(?i)(rechenweg|zwischenschritte|show your work|show your working)""")
    val prose=(explanations + item.finalResult).map { it.trim() }.filterNot { '\n' in it || Regex("""[{}=<>]|(?i:\bselect\b|\breturn\b)""").containsMatchIn(it) }
    val boilerplate=Regex("""(?i)^(?:(hier ist die lösung|im folgenden|zunächst einmal|gerne helfe ich|here is the solution|first and foremost)\b|certainly[,!])""")
    val flags=mutableListOf<String>()
    if(!distinctWork && (proof.containsMatchIn(question) || working.containsMatchIn(question)))
        flags+=if(en) "Check the requested reasoning." else "Geforderten Lösungsweg prüfen."
    if(prose.any { boilerplate.containsMatchIn(it) || ';' in it || " — " in it || " -- " in it })
        flags+=if(en) "Review the wording." else "Formulierung prüfen."
    if(Regex("""(?i)(antwortsatz|vollständigen satz|complete sentence)""").containsMatchIn(question) &&
        item.finalResult.split(Regex("""\s+""")).size<3)
        flags+=if(en) "Check the concluding sentence." else "Antwortsatz prüfen."
    return flags.map { (if(en) "Page " else "Seite ")+item.sourcePage+" · "+item.exerciseId+" · "+it }
}
