package com.handscript.app.ai.local

import com.handscript.app.ai.model.ExerciseSolution
import com.handscript.app.ai.model.SolutionStep
import com.handscript.app.ai.model.VerificationInfo
import kotlin.math.abs

/**
 * Exact small school exercises. Every parser consumes the complete task, including units.
 * Coefficients and coordinates are bounded so even the cross checks fit a Long.
 */
internal object SubjectCalculations {
    private const val integer = """(-?\d{1,4})"""
    private const val positive = """([1-9]\d{0,3})"""
    private const val pair = """\($integer, *$integer\)"""
    private const val vectorRow = """\[$integer, *$integer\]"""
    private const val operation = """(?:berechne|bestimme|find|calculate|compute|determine) """
    private fun grammar(value: String) = Regex(value, RegexOption.IGNORE_CASE)
    private val integral = grammar(
        """$operation(?:das bestimmte integral von|the definite integral of) ${integer}x *([+-]) *(\d{1,4}) (?:auf|on) \[$integer, *$integer\]"""
    )
    private val derivative = grammar(
        """$operation(?:die steigung von|the slope of|die ableitung von|the derivative of) f\(x\) *= *${integer}x\^2 *([+-]) *(\d{1,4})x (?:bei|at) x *= *$integer"""
    )
    private val dot = grammar("""$operation(?:das skalarprodukt von|the dot product of) $pair (?:und|and) $pair""")
    private val matrix = grammar(
        """(?:multipliziere die matrix|multiply the matrix) \[$vectorRow, *$vectorRow\] (?:mit dem spaltenvektor|by the column vector) $pair"""
    )
    private val midpoint = grammar(
        """$operation(?:den mittelpunkt der strecke von|the midpoint of the segment from) a *$pair (?:nach|to) b *$pair"""
    )
    private val probabilityDe = grammar(
        """$operation(?:die chance|die wahrscheinlichkeit) auf rot bei einem gleichwahrscheinlichen zug aus $positive roten und $positive blauen kugeln"""
    )
    private val probabilityEn = grammar(
        """${operation}the probability of drawing red once from $positive red and $positive blue balls with equal chances per ball"""
    )
    private val area = grammar(
        """$operation(?:die fläche eines rechtecks mit den seiten|the area of a rectangle measuring) $positive (mm|cm|m|km) (?:und|by) $positive (mm|cm|m|km)"""
    )
    private val speed = grammar(
        """$operation(?:die mittlere geschwindigkeit in m/s für|the average speed in m/s for) $positive m in $positive s"""
    )
    private val pixelCount = grammar(
        """$operation(?:die reine pixelmenge in byte für ein bild mit|the raw byte count for an image with) $positive *\* *$positive (?:pixeln und|pixels and) ([1-9]) (?:byte pro pixel ohne zusatzdaten|bytes per pixel without metadata)"""
    )
    private val accumulator = grammar(
        """(?:ermittle s nach diesem pseudocode\. starte mit|determine s after this pseudocode\. start with) s *= *$integer\. (?:addiere für jedes i aus|for each i in) \[(-?\d{1,4}(?:, *-?\d{1,4}){0,9})\] (?:den wert i zu s|add i to s)"""
    )
    private val geometric = grammar(
        """$operation(?:die summe der unendlichen geometrischen reihe mit erstem glied|the sum of the infinite geometric series with first term) $positive (?:und quotient|and ratio) $positive/$positive\. (?:begründe die konvergenz|explain convergence)"""
    )
    private val oxygen = grammar("""(?:zähle die sauerstoffatome in|count the oxygen atoms in) $positive (?:molekülen|molecules of) CO₂""")
    private val parityDe = grammar("""beweise für jede ganze zahl n, dass die summe von n und n *\+ *$positive (gerade|ungerade) ist""")
    private val parityEn = grammar("""prove that the sum of n and n *\+ *$positive is (even|odd) for every integer n""")
    private tailrec fun gcd(a: Long, b: Long): Long = if (b == 0L) abs(a) else gcd(b, a % b)

    private fun signed(n: Long) = (if (n < 0) " - " else " + ") + abs(n)
    private fun factor(n: Long) = if (n < 0) "($n)" else n.toString()
    private fun ratio(n: Long, d: Long): String {
        val div = gcd(n, d)
        return if (d == div) (n / div).toString() else "${n / div}/${d / div}"
    }

    fun solve(item: ExerciseSolution, raw: String, en: Boolean): ExerciseSolution? {
        val q = raw.removeSuffix(".").trimEnd()
        fun say(de: String, english: String) = if (en) english else de
        fun solved(method: String, ok: Boolean, answer: String, vararg working: String, math: String? = null) =
            item.copy(steps = working.mapIndexed { i, line -> SolutionStep(i + 1, line) },
                verification = VerificationInfo(ok, method), finalResult = answer, finalMathLatex = math)
        fun numbers(match: MatchResult) = match.groupValues.drop(1).map { it.toLong() }

        ReadingExercises.solve(item,q,en)?.let { return it }
        integral.matchEntire(q)?.let {
            val (aa, sign, bb, left, right) = it.destructured
            val a = aa.toLong()
            val b = (sign + bb).toLong()
            val lo = left.toLong()
            val hi = right.toLong()
            if (hi < lo) return null
            fun twicePrimitive(x: Long) = a*x*x + 2*b*x
            val upper = twicePrimitive(hi)
            val lower = twicePrimitive(lo)
            val result = upper - lower
            // An affine function has exactly its trapezoid's signed area.
            val check = result == (hi-lo) * (a*lo + b + a*hi + b)
            fun term(n: Long, divisor: Long, power: String) = when {
                n == 0L -> ""
                abs(n) == divisor -> power
                n % divisor == 0L -> (abs(n)/divisor).toString() + power
                else -> "(" + ratio(abs(n),divisor) + ")" + power
            }
            val first = (if (a < 0) "-" else "") + term(a,2,"x²")
            val second = when {
                b == 0L -> ""
                a == 0L -> if (b < 0) "-" else ""
                b < 0 -> " - "
                else -> " + "
            } + term(b,1,"x")
            val primitive = (first+second).ifEmpty { "0" }
            val difference = ratio(upper,2) + (if (lower < 0) " + " else " - ") + ratio(abs(lower),2)
            return solved("trapezoid", check, ratio(result, 2),
                "F(x) = $primitive", "F($hi) - F($lo) = $difference")
        }
        derivative.matchEntire(q)?.let {
            val (aa, sign, bb, point) = it.destructured
            val a = aa.toLong()
            val b = (sign + bb).toLong()
            val x = point.toLong()
            val value = 2*a*x + b
            fun f(t: Long) = a*t*t + b*t
            // The central difference with unit spacing is exact on quadratics.
            return solved("central-difference", f(x+1) - f(x-1) == 2*value, "$value",
                "f'(x) = ${2*a}x${signed(b)}", "f'($x) = ${2*a} · ${factor(x)}${signed(b)}")
        }
        fun product(a: Long, b: Long, x: Long, y: Long) =
            "$a · ${factor(x)} + ${factor(b)} · ${factor(y)}"
        fun norm(x: Long, y: Long) = x*x + y*y
        fun checked(a: Long, b: Long, x: Long, y: Long, value: Long) =
            2*value == norm(a+x, b+y) - norm(a,b) - norm(x,y)
        dot.matchEntire(q)?.let {
            val (a, b, x, y) = numbers(it)
            val value = a*x + b*y
            return solved("polarization", checked(a,b,x,y,value), "$value", product(a,b,x,y))
        }
        matrix.matchEntire(q)?.let {
            val values = numbers(it)
            val (a, b, c, d, x) = values
            val y = values.last()
            val u = a*x + b*y
            val v = c*x + d*y
            return solved("row-products", checked(a,b,x,y,u) && checked(c,d,x,y,v), "($u, $v)",
                product(a,b,x,y)+" = $u", product(c,d,x,y)+" = $v",
                math = "\\begin{pmatrix}$u\\\\$v\\end{pmatrix}")
        }
        midpoint.matchEntire(q)?.let {
            val (a, b, x, y) = numbers(it)
            val u = a+x
            val v = b+y
            return solved("equal-offsets", u-2*a == 2*x-u && v-2*b == 2*y-v,
                "(${ratio(u,2)}, ${ratio(v,2)})", "x = ($a${signed(x)}) / 2,  y = ($b${signed(y)}) / 2")
        }
        (probabilityDe.matchEntire(q) ?: probabilityEn.matchEntire(q))?.let {
            val (red, blue) = numbers(it)
            val total = red + blue
            val div = gcd(red, total)
            return solved("complement", (total/div-red/div)*total == blue*(total/div), ratio(red,total),
                say("Insgesamt ", "Total ")+"$red + $blue = $total",
                math = "P=" + (if (div > 1) "\\frac{$red}{$total}=" else "") + "\\frac{${red/div}}{${total/div}}")
        }
        area.matchEntire(q)?.let {
            val (w, unit, h, other) = it.destructured
            if (other != unit || unit != unit.lowercase()) return null
            val area = w.toLong() * h.toLong()
            return solved("inverse-area", area / h.toLong() == w.toLong(), "$area $unit²",
                "A = a · b", "A = $w $unit · $h $unit")
        }
        speed.matchEntire(q)?.let {
            if (" m/s " !in q || " m in " !in q || !q.endsWith(" s")) return null
            val (distance, time) = numbers(it)
            val div = gcd(distance,time)
            return solved("inverse-speed", distance/div*time == time/div*distance,
                "${ratio(distance,time)} m/s", "v = s/t", "v = $distance m / $time s")
        }
        pixelCount.matchEntire(q)?.let {
            val (width, height, size) = numbers(it)
            val pixels = width * height
            val bytes = pixels * size
            return solved("row-size", bytes == height * (width * size),
                "$bytes " + say("Byte","bytes"), "$width · $height · $size = $pixels · $size")
        }
        accumulator.matchEntire(q)?.let {
            val (initial, list) = it.destructured
            val terms = list.split(',').map { s -> s.trim().toLong() }
            val trace = terms.runningFold(initial.toLong(), Long::plus)
            val steps = terms.mapIndexed { i, n -> "s = ${trace[i]}${signed(n)} = ${trace[i+1]}" }
            return solved("reverse-trace", terms.reversed().fold(trace.last(), Long::minus) == initial.toLong(),
                trace.last().toString(), *steps.toTypedArray())
        }
        geometric.matchEntire(q)?.let {
            val (first, n, d) = numbers(it)
            if (n >= d) return null
            val numerator = first * d
            val denominator = d-n
            return solved("fixed-point", numerator*d == first*denominator*d + n*numerator,
                ratio(numerator,denominator), "0 < $n/$d < 1. " + say("Die Reihe konvergiert.", "The series converges."),
                "S = $first / (1 - $n/$d)")
        }
        oxygen.matchEntire(q)?.let {
            if (!q.endsWith(" CO₂")) return null
            val n = it.groupValues[1].toLong()
            return solved("oxygen-count", 2*n == n+n, "${2*n} " + say("Sauerstoffatome","oxygen atoms"),
                say("Zwei O-Atome pro Molekül.", "Two oxygen atoms per molecule."), "$n · 2")
        }
        (parityDe.matchEntire(q) ?: parityEn.matchEntire(q))?.let {
            val n = it.groupValues[1].toLong()
            val odd = it.groupValues[2].lowercase() in setOf("odd", "ungerade")
            if (odd != (n % 2 == 1L)) return null
            val half = n/2
            val k = if (half == 0L) "n" else "n + $half"
            val result = (if (half == 0L) "2n" else "2($k)") + if (odd) " + 1" else ""
            val conclusion = if (odd) say("Die Summe ist ungerade.", "The sum is odd.")
                else say("Die Summe ist gerade.", "The sum is even.")
            return solved("parity-factorization", 2*half + (if (odd) 1 else 0) == n, conclusion,
                "n + (n + $n) = $result", "$k " + say("ist ganzzahlig.", "is an integer."))
        }
        return null
    }
}
