package com.handscript.app.ai.local

import com.handscript.app.ai.model.ExerciseSolution
import com.handscript.app.ai.model.SolutionStep
import com.handscript.app.ai.model.VerificationInfo

/** Bounded reading exercises. All patterns consume the entire question. The
 * worksheet supplies the grouping rule and dates. Word classes require both
 * the sentence structure and a match in the small local vocabulary. */
internal object ReadingExercises {
    private const val name = """(\p{L}{2,25})"""
    private const val group = """(0|[1-9]\d{0,4}) $name"""
    private val surveys = listOf(
        Regex("""Bestimme die Anzahl der $name\. Erfasst wurden $group, $group und $group\. Nur $name und $name zählen hier als $name"""),
        Regex("""Find the number of $name in a survey of $group, $group and $group\. Only $name and $name count as $name here""")
    )
    private const val record = """[\p{L} -]{2,60} ([1-9]\d{3})"""
    private val years = listOf(
        Regex("""Vergleiche die erfundenen Chronikeinträge „$record“ und „$record“\. Wie groß ist die Differenz der Jahreszahlen\?"""),
        Regex("""Compare these fictional records, “$record” and “$record”\. What is the difference between the year numbers\?""")
    )
    private val verb = listOf(
        Regex("""Bestimme das finite Verb im Satz „([\p{L} ]{4,80})\.“"""),
        Regex("""Identify the finite German verb in “([\p{L} ]{4,80})\.”""")
    )
    private val adjective = listOf(
        Regex("""Bestimme das englische Adjektiv im Satz „([A-Za-z ]{4,80})\.“"""),
        Regex("""Identify the adjective in “([A-Za-z ]{4,80})\.”""")
    )
    private val singular = mapOf("Der" to setOf("Zug","Vogel","Hund","Bus","Junge","Fisch"),
        "Die" to setOf("Katze","Ente","Frau","Maus"), "Das" to setOf("Kind","Auto","Pferd","Schiff"))
    private val plural = setOf("Züge","Vögel","Hunde","Busse","Katzen","Kinder","Enten","Fische","Pferde")
    private val conjugations = mapOf("singt" to "singen","fährt" to "fahren","schläft" to "schlafen",
        "läuft" to "laufen","spielt" to "spielen","schwimmt" to "schwimmen","fliegt" to "fliegen",
        "bellt" to "bellen","liest" to "lesen","wartet" to "warten","lacht" to "lachen")
    private val modifiers = setOf("klein","groß","jung","alt","neu","rot","blau","grün","schnell")
    private val adverbs = setOf("laut","leise","schnell","langsam","heute","draußen","gerne","hier","dort")
    private val descriptors = setOf("green","small","red","blue","yellow","large","big","young","old","new","tiny","happy")
    private val nouns = setOf("kite","boat","bird","cat","dog","bus","train","car","boy","girl","child","fish","duck")
    private val verbs = setOf("flies","floats","runs","swims","sings","smiles","sleeps","moves","jumps","waits","plays")

    private fun List<Regex>.parse(q:String) = firstNotNullOfOrNull { it.matchEntire(q)?.groupValues }

    fun solve(item:ExerciseSolution, q:String, en:Boolean):ExerciseSolution? {
        fun result(method:String, answer:String, step:String?=null) = item.copy(
            steps=listOfNotNull(step?.let { SolutionStep(1,it) }),
            finalResult=answer, verification=VerificationInfo(true,method))
        surveys.parse(q)?.let { fields ->
            val totalName=fields[1]
            if (totalName != fields[10]) return null
            val counts=listOf(2,4,6).associate { fields[it+1] to fields[it].toInt() }
            val chosen=setOf(fields[8],fields[9])
            if (counts.size!=3 || chosen.size!=2 || !counts.keys.containsAll(chosen) ||
                counts.keys.map { it.lowercase() }.distinct().size!=3) return null
            val (a,b)=chosen.map { counts.getValue(it) }
            val excluded=counts.filterKeys { it !in chosen }.values.single()
            val n=a+b
            if (counts.values.sum()-excluded != n) return null
            return result("survey-subset","$n $totalName","$a + $b")
        }
        years.parse(q)?.let { fields ->
            val (earlier,later)=fields.drop(1).map { it.toInt() }.sorted()
            val n=later-earlier
            val unit=if(en) { if(n==1) "year" else "years" } else if(n==1) "Jahr" else "Jahre"
            return result("record-years","$n $unit","$later - $earlier")
        }
        verb.parse(q)?.let { fields ->
            val words=fields[1].split(' ').let { if(it.last() in adverbs) it.dropLast(1) else it }
            if (words.size !in 3..4) return null
            val article=words.first()
            val subject=words[words.lastIndex-1]
            val many=article=="Die" && subject in plural
            if (!many && singular[article]?.contains(subject)!=true) return null
            if (words.size==4) {
                val ending=if(many) "en" else "e"
                if (!words[1].endsWith(ending) || words[1].removeSuffix(ending) !in modifiers) return null
            }
            val finite=words.last()
            if (if(many) finite !in conjugations.values else finite !in conjugations.keys) return null
            return result("finite-agreement",finite)
        }
        adjective.parse(q)?.let { fields ->
            val words=fields[1].split(' ')
            if (words.size!=4 || words[0]!="The" || words[1] !in descriptors ||
                words[2] !in nouns || words[3] !in verbs) return null
            return result("attributive-adjective",words[1])
        }
        return null
    }
}
