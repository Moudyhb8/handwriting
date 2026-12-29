package com.handscript.app.ai.local

import com.handscript.app.ai.model.ExerciseSolution
import com.handscript.app.ai.model.SolutionStep
import com.handscript.app.ai.model.VerificationInfo
import java.math.BigDecimal
import kotlin.math.abs

/** Limited to two complete linear equations or a single, explicitly named statistic. */
internal object StructuredCalculations {
    private val systemTitle = Regex(
        """^(?:(?:löse|solve)\s+)?(?:das\s+|the\s+)?(?:gleichungssystem|lgs|system(?: of equations)?|linear system|simultaneous equations)(?:\s*:\s*| +)""",
        RegexOption.IGNORE_CASE
    )
    private val systemSeparator = Regex("""\s*;\s*| +(?:und|and) +""", RegexOption.IGNORE_CASE)
    private val solveVerb = Regex("""^(?:solve|löse)(?:\s*:\s*| +)""", RegexOption.IGNORE_CASE)
    private val foldedRow = Regex("""(?<=\d) +(?=[xy])""")
    private val equation = Regex("""([+-]?)(?:([1-9]\d{0,2})\*?)?([xy])([+-])(?:([1-9]\d{0,2})\*?)?([xy])=(-?\d{1,4})""")
    private val statistic = Regex(
        """(?:(?:berechne|ermittle|bestimme|find|calculate|compute|determine|what is|was ist) +)?""" +
            """(?:(?:den|der|das|the) +)?""" +
            """(median|durchschnitt|(?:arithmetischen? +)?mittelwert|arithmetische[s]? +mittel|(?:arithmetic +)?mean|average)""" +
            """(?: +(?:der (?:zahlen|werte)|von|of(?: (?:the )?(?:numbers|values))?))?""" +
            """(?:\s*:\s*| +)(.+)""",
        RegexOption.IGNORE_CASE
    )
    private val number = Regex("""-?\d{1,6}(?:[.,]\d{1,2})?""")

    fun solve(item: ExerciseSolution, question: String, en: Boolean): ExerciseSolution? {
        if (question.count { it == '=' } == 2) return system(item, question, en)
        val match = statistic.matchEntire(question.removeSuffix("?").trimEnd()) ?: return null
        val (operation, values) = match.destructured
        return series(item, operation.equals("median", true), values, en)
    }

    private data class Row(val x: Long, val y: Long, val rhs: Long) {
        // With coefficients at most 999 and |rhs| at most 9999, every product fits Long.
        fun matches(nx: Long, ny: Long, denominator: Long) = x*nx + y*ny == rhs*denominator
    }

    private fun row(s: String): Row? {
        if (Regex("""\d +\d""").containsMatchIn(s)) return null
        val m = equation.matchEntire(s.replace(" ", "")) ?: return null
        val (firstSign, firstNumber, first, secondSign, secondNumber, second, rhs) = m.destructured
        if (first == second) return null
        fun coefficient(sign: String, digits: String) =
            (if (sign == "-") -1L else 1L) * (digits.toLongOrNull() ?: 1L)
        val a = coefficient(firstSign, firstNumber)
        val b = coefficient(secondSign, secondNumber)
        return if (first == "x") Row(a, b, rhs.toLong()) else Row(b, a, rhs.toLong())
    }

    private tailrec fun gcd(a: Long, b: Long): Long = if (b == 0L) abs(a) else gcd(b, a % b)

    private fun ratio(n: Long, d: Long): String {
        val divisor = gcd(n, d) * if (d < 0L) -1 else 1
        val top = n/divisor
        val bottom = d/divisor
        return if (bottom == 1L) top.toString() else "$top/$bottom"
    }

    private fun system(item: ExerciseSolution, question: String, en: Boolean): ExerciseSolution? {
        val explicit = systemTitle.find(question)
        val raw = if (explicit == null) question.replaceFirst(solveVerb, "") else question.drop(explicit.value.length)
        val separated = systemSeparator.split(raw)
        // The worksheet reader flattens lines. Only accept a bare second variable after an explicit title.
        // A numeric coefficient at a putative line break could be part of a damaged right-hand side.
        val rows = if (explicit != null && separated.size == 1) foldedRow.split(raw) else separated
        if (rows.size != 2) return null
        val a = row(rows.first()) ?: return null
        val b = row(rows.last()) ?: return null
        val det = a.x*b.y - b.x*a.y
        if (det == 0L) return null
        val nx = a.rhs*b.y - b.rhs*a.y
        val ny = a.x*b.rhs - b.x*a.rhs
        if (!a.matches(nx, ny, det) || !b.matches(nx, ny, det)) return null

        // Cancel one variable at a time. Divide both multipliers by their common factor.
        fun combine(u: Long, v: Long, variable: String, numerator: Long): String {
            val divisor = gcd(u, v) * if (det < 0L) -1 else 1
            fun term(factor: Long, id: String) = when (abs(factor)) {
                1L -> id
                else -> abs(factor).toString() + " · " + id
            }
            val left = u/divisor
            val right = v/divisor
            val operation = (if (left < 0) "-" else "") + term(left, "I") +
                (if (right < 0) " - " else " + ") + term(right, "II")
            val coefficient = (det/divisor).takeUnless { it == 1L }?.toString().orEmpty()
            return "$operation    $coefficient$variable = " + numerator/divisor
        }
        val steps = listOf(
            SolutionStep(1, "I    " + rows[0].replace('*', '·')),
            SolutionStep(2, "II   " + rows[1].replace('*', '·')),
            SolutionStep(3, combine(b.y, -a.y, "x", nx)),
            SolutionStep(4, combine(-b.x, a.x, "y", ny)),
            SolutionStep(5, if (en) "Both equations check out." else "Die Probe stimmt für beide Gleichungen.")
        )
        return item.copy(steps = steps, finalResult = "x = " + ratio(nx, det) + ", y = " + ratio(ny, det),
            verification = VerificationInfo(true, "system-substitution"))
    }

    private fun series(item: ExerciseSolution, median: Boolean, raw: String, en: Boolean): ExerciseSolution? {
        // Decimal commas require semicolons. A comma followed by whitespace separates list items.
        val parts = if (';' in raw) {
            if (',' in raw && '.' in raw) return null
            raw.split(';').map(String::trim)
        } else {
            val terms = raw.split(Regex(""", +"""))
            if (terms.any { ',' in it }) return null
            terms
        }
        if (parts.size !in 2..12 || parts.any { !number.matches(it) }) return null
        val values = parts.map { BigDecimal(it.replace(',', '.')) }
        val n = values.size
        fun display(x: BigDecimal): String {
            val plain = x.stripTrailingZeros().toPlainString()
            return if (en) plain else plain.replace('.', ',')
        }
        val result: BigDecimal
        val working: List<String>
        if (median) {
            val sorted = values.sorted()
            val lower = sorted[(n-1)/2]
            val upper = sorted[n/2]
            val total = lower.add(upper)
            result = total.divide(BigDecimal.valueOf(2L))
            // Independently remove the two extremes until only the central value(s) remain.
            val center = values.toMutableList()
            while (center.size > 2) {
                center.remove(center.minOrNull()!!)
                center.remove(center.maxOrNull()!!)
            }
            if (center.fold(BigDecimal.ZERO, BigDecimal::add).compareTo(result * center.size.toBigDecimal()) != 0) return null
            val middle = if (n % 2 == 1) {
                (if (en) "Middle position " else "Mittlere Position ") + (n/2 + 1)
            } else {
                val last = if (upper.signum() < 0) "(" + display(upper) + ")" else display(upper)
                "(" + display(lower) + " + " + last + ") : 2"
            }
            working = listOf((if (en) "Sorted  " else "Sortiert  ") + sorted.joinToString("  ", transform = ::display), middle)
        } else {
            val sum = values.fold(BigDecimal.ZERO, BigDecimal::add)
            result = try { sum.divide(n.toBigDecimal()) } catch (_: ArithmeticException) { return null }
            if (result.stripTrailingZeros().scale() > 6) return null
            if (values.fold(BigDecimal.ZERO) { acc, x -> acc + (x - result) }.signum() != 0) return null
            working = listOf((if (en) "Sum of $n values  " else "Summe der $n Werte  ") + display(sum),
                display(sum) + " : $n")
        }
        return item.copy(steps = working.mapIndexed { i, text -> SolutionStep(i + 1, text) },
            finalResult = display(result), verification = VerificationInfo(true, if (median) "median" else "mean"))
    }
}
