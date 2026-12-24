package com.handscript.app.ai.local

import com.handscript.app.ai.model.*
import kotlin.math.ln

/**
 * Tiny offline multinomial Naive Bayes classifier. Only the question supplies
 * features. Operands and units must separately match a supported fact pattern.
 */
internal object WordProblems {
    private enum class Intent { TOTAL, UNIT, SPEED, DISTANCE, OTHER }

    private val samples = mapOf(
        Intent.TOTAL to "Wie viel kosten alle zusammen|Wie teuer ist der Einkauf insgesamt|Berechne den Gesamtpreis|Was kosten sie insgesamt|How much do they cost in total|Find the total price|How much altogether",
        Intent.UNIT to "Was kostet ein Stück|Wie viel kostet eines davon|Berechne den Einzelpreis|Wie teuer ist eine Flasche|How much is one|Find the unit price|How much does each cost",
        Intent.SPEED to "Wie schnell fährt er|Berechne die Geschwindigkeit|Bestimme das Tempo|What is the speed|How fast does she travel|Find the average speed",
        Intent.DISTANCE to "Welche Strecke fährt er|Wie weit kommt sie|Berechne die Entfernung|Wie viele Kilometer legt sie zurück|How far does he travel|Find the distance|How many kilometers",
        Intent.OTHER to "Wie viel bleibt übrig|Wie viel spart sie|Wie viel Wechselgeld|Wie lange dauert es|Wie viele fehlen|Berechne den Rabatt|How much change|How much is left|How long does it take|What is the discount"
    )
    private fun words(text: String) = Regex("""\p{L}+""").findAll(text.lowercase()).map { it.value }.toList()
    private val counts = samples.mapValues { words(it.value).groupingBy { w -> w }.eachCount() }
    private val vocabulary = counts.values.flatMap { it.keys }.toSet()

    private fun classify(question: String): Intent? {
        val features = words(question).filter { it in vocabulary }
        if (features.size < 2) return null
        val ranks = counts.map { (intent, model) ->
            val total = model.values.sum() + vocabulary.size * .25
            intent to features.sumOf { ln(((model[it] ?: 0) + .25) / total) }
        }.sortedByDescending { it.second }
        return ranks.first().first.takeIf { ranks[0].second - ranks[1].second > ln(3.0) }
    }

    private val price = Regex("""(\d{1,5}) \p{L}+ (?:kosten|cost) (?:(je|jeweils|insgesamt|zusammen) )?(\d{1,5}) (Euro|euros?|€)(?: (each|in total))?""", RegexOption.IGNORE_CASE)
    private val trip = Regex("""(?:\p{L}+ ){1,4}(?:fährt|läuft|travels|drives|runs) (\d{1,5}) (km/h|km) (?:in|für|for) (\d{1,4}) (?:Stunden?|hours?|h)""", RegexOption.IGNORE_CASE)

    fun solve(item: ExerciseSolution, english: Boolean): ExerciseSolution? {
        val parts = item.recognizedQuestion.split(Regex("""[.!]\s+"""), limit = 2)
        if (parts.size != 2 || !Regex("""[\p{L} ]{4,85}[.?]?""").matches(parts[1])) return null
        if (Regex("""(?i)\b(?:rabatt|ersparnis|wechselgeld|weniger|mehr|steuer|abzüglich|discount|change|tax|more|less|extra)\b""")
                .containsMatchIn(parts[1])) return null
        val intent = classify(parts[1]) ?: return null
        val cost = price.matchEntire(parts[0])
        val travel = trip.matchEntire(parts[0])
        fun say(de: String, en: String) = if (english) en else de
        val left: Long
        val right: Long
        val product: Boolean
        val unit: String
        val why: String
        when {
            cost != null -> {
                val (count, prefix, amount, _, suffix) = cost.destructured
                if (prefix.isNotBlank() && suffix.isNotBlank()) return null
                val each = (prefix + suffix).lowercase() in listOf("je","jeweils","each")
                product = when {
                    intent == Intent.TOTAL && each -> true
                    intent == Intent.UNIT && !each -> false
                    else -> return null
                }
                left = amount.toLong()
                right = count.toLong()
                unit = say("Euro", "euros")
                why = if (product) say("Einzelpreis mal Anzahl", "Unit price times quantity")
                    else say("Gesamtpreis durch Anzahl", "Total price divided by quantity")
            }
            travel != null -> {
                val (value, units, hours) = travel.destructured
                product = when {
                    intent == Intent.DISTANCE && units == "km/h" -> true
                    intent == Intent.SPEED && units == "km" -> false
                    else -> return null
                }
                left = value.toLong()
                right = hours.toLong()
                unit = if (product) "km" else "km/h"
                why = if (product) say("Tempo mal Zeit", "Speed times time")
                    else say("Strecke durch Zeit", "Distance divided by time")
            }
            else -> return null
        }
        if (right == 0L || !product && left % right != 0L) return null
        val answer = if (product) left * right else left / right
        val op = if (product) "·" else ":"
        val check = if (product) answer / right == left else answer * right == left
        return item.copy(steps = listOf(SolutionStep(1, why), SolutionStep(2, "$left $op $right = $answer")),
            finalResult = if (unit == "euros" && answer == 1L) "1 euro" else "$answer $unit", verification = VerificationInfo(check, "inverse"))
    }
}
