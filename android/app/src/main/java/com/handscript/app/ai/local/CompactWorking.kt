package com.handscript.app.ai.local

import com.handscript.app.ai.model.ExerciseSolution

/** Presentation only. Never change the stored answer or infer missing facts. */
internal object CompactWorking {
    private val reasoning = Regex(
        """(?i)\b(?:beweis\w*|begründ\w*|erklär\w*|vergleiche|diskutiere|analysiere|beschreibe|skizziere|""" +
        """rechtfertige|zeige|leite|rechenweg|lösungsweg|zwischenschritte|herleitung|prove|proof|derive|justify|""" +
        """explain|explanation|justification|compare|discuss|analyse|analyze|describe|sketch|show|reasons?|reasoning|working|steps|why|warum)\b"""
    )
    private val direct = Regex("""(?i)^(?:berechne|rechne|bestimme|ermittle|calculate|compute|evaluate|find|determine)\b""")
    private val sum = Regex("""\d+ min(?: \+ \d+ min){1,9} = (\d+ min)""")
    private val sumIntro = Regex("""(?i)(?:die (?:\p{L}+ )?(?:zeitabschnitte|fahrzeiten|zeiten) ergeben zusammen|(?:the )?(?:times|durations) add up to):""")
    private val total = Regex("""(.+[.!?]) (?:Die gesamte Zeit beträgt|Die Gesamtzeit beträgt|The total time is) (\d+ min)\.""")
    private val conversion = Regex("""\d+ min = (?:\d+\s*/\s*60 h = )?\d+(?:[.,]\d+)? h""")
    private val conversionIntro = Regex("""(?i)(?:die (?:fahr)?zeit wird in stunden umgerechnet|convert (?:the )?(?:travel )?time to hours)\.""")
    private val comparison = Regex("""\d{1,2}:\d\d [-−] \d{1,2}:\d\d = \d+ min""")
    private val compareIntro = Regex("""(?i)(?:vergleiche die ankunftszeit mit dem (?:unterrichtsbeginn|startzeitpunkt)|compare the arrival time (?:with|to) the start time)\.""")

    fun eligible(item: ExerciseSolution): Boolean =
        item.uncertainty.isNullOrBlank() && item.assumptions.isEmpty() &&
            !reasoning.containsMatchIn(item.recognizedQuestion) &&
            (direct.containsMatchIn(item.recognizedQuestion.trimStart()) ||
                Regex("""(?i)\b(?:berechne|calculate)\b""").containsMatchIn(item.recognizedQuestion))

    // Limit result-only suppression to simple, single-purpose numeric questions.
    fun resultOnly(item: ExerciseSolution): Boolean =
        direct.containsMatchIn(item.recognizedQuestion.trimStart()) &&
        !Regex("""(?i)[.!?;]\s+\S|\b(?:und|and|mit|with|verfahren|method|using|durch|indem|describe|dokumentiere|include|derive)\b""")
            .containsMatchIn(item.recognizedQuestion) &&
        item.table.isEmpty() && item.finalMathLatex.isNullOrBlank() &&
        Regex("""[-−]?\d+(?:[.,/]\d+)?(?: (?:%|€|m|s|h|km|cm|m/s|km/h|min))?""").matches(item.finalResult)

    /** A single numeric calculation can arrive as plain prose with no separate math field. */
    fun samePlainResult(value: String?, answer: String): Boolean {
        if (value == null || '=' !in value || '\n' in value || '\t' in value) return false
        val left = value.substringBefore('=').trim()
        return left.any(Char::isDigit) && left.all { it.isDigit() || it in " ()+-,.−·÷×*/:" } &&
            value.substringAfter('=').trim() == answer &&
            Regex("""[-−]?\d+(?:[.,/]\d+)?(?: (?:%|€|m|s|h|km|cm|m/s|km/h|min))?""").matches(answer)
    }

    fun withoutRepeatedDuration(answer: String, equations: List<String>): String {
        val (first, duration) = total.matchEntire(answer)?.destructured ?: return answer
        return if (equations.any { sum.matchEntire(it)?.groupValues?.get(1) == duration }) first else answer
    }

    fun duplicateIntro(prose: String, equation: String?, rule: String?): Boolean {
        if (equation == null) return false
        return when {
            sum.matches(equation) -> sumIntro.matches(prose)
            conversion.matches(equation) -> conversionIntro.matches(prose)
            comparison.matches(equation) -> compareIntro.matches(prose)
            rule == "v = s/t" && equation.startsWith("v = ") && '/' in equation && equation.any(Char::isDigit) ->
                prose in setOf("Geschwindigkeit ist Strecke geteilt durch Zeit.", "Speed is distance divided by time.")
            else -> false
        }
    }
}
