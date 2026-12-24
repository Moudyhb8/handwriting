package com.handscript.app.ai.local

import com.handscript.app.ai.model.*
import com.handscript.app.math.verify.MathVerifier
import kotlin.math.abs
import kotlin.math.sqrt

internal object Calculations {
    private val verifier = MathVerifier()
    fun solve(item: ExerciseSolution, en: Boolean): ExerciseSolution? {
        fun say(de: String, english: String) = if (en) english else de
        val raw = normalized(item.recognizedQuestion).replaceFirst(intro, "").removeSuffix("?").trimEnd().removeSuffix("=").trimEnd()
        // Never join adjacent numbers across a broken fraction, a cell or a missing operator.
        if (Regex("""\d \d""").containsMatchIn(raw)) return null
        val s = raw.replace(" ", "")
        fun result(answer: String, steps: List<SolutionStep>, check: VerificationInfo, latex: String? = null) =
            item.copy(finalResult = answer, steps = steps, verification = check, finalMathLatex = latex)
        Regex("""(-?\d{1,5})x([+-]\d{1,5})=(-?\d{1,5})""").matchEntire(s)?.let {
            val (a, b, c) = it.groupValues.drop(1).map(String::toLong)
            if (a == 0L || (c - b) % a != 0L) return null
            val x = (c - b) / a
            val undo = if (b < 0) "+ " + abs(b) else "- $b"
            return result("x = $x", listOf(
                SolutionStep(1, raw),
                SolutionStep(2, "$a" + "x = $c $undo = " + (c - b)),
                SolutionStep(3, "x = " + (c - b) + " : $a")),
                verifier.verifyLinearSolution(s, "x=$x"), if (x >= 0) "x=$x" else null)
        }
        Regex("""(\d{1,4})/(\d{1,4})([+-])(\d{1,4})/(\d{1,4})""").matchEntire(s)?.let {
            val (u,v,op,w,z) = it.destructured
            val a = u.toLong()
            val b = v.toLong()
            val c = w.toLong()
            val d = z.toLong()
            if (b == 0L || d == 0L) return null
            fun gcd(x: Long, y: Long): Long = if (y == 0L) abs(x) else gcd(y, x % y)
            val common = b * d / gcd(b, d)
            val l = a * (common / b)
            val r = c * (common / d)
            val top = if (op == "+") l + r else l - r
            val divisor = gcd(top, common)
            val num = top / divisor
            val den = common / divisor
            fun frac(x: Long, y: Long) = "\\frac{$x}{$y}"
            val answer = if (den == 1L) "$num" else "$num/$den"
            val checked = num * b * d == den * (a * d + (if (op == "+") c else -c) * b)
            val steps = mutableListOf(SolutionStep(1, say("Gemeinsamer Nenner $common", "Common denominator $common"),
                frac(a,b) + op + frac(c,d) + "=" + frac(l,common) + op + frac(r,common)))
            steps += SolutionStep(2, "$l $op $r = $top")
            if (divisor > 1) steps += SolutionStep(3, say("Kürzen durch $divisor", "Reduce by $divisor"), if (top >= 0) frac(top,common) else "$top/$common")
            return result(answer, steps, VerificationInfo(checked,"cross-multiplication"),
                if (num >= 0 && den > 1L) frac(num,den) else null)
        }
        Regex("""(?:sqrt\((\d{1,8})\)|√(\d{1,8}))(?:([+-])(\d{1,3})\^([23]))?""").matchEntire(s)?.let {
            val (one,two,op,base,exp) = it.destructured
            val value = (one + two).toLong()
            val root = sqrt(value.toDouble()).toLong()
            if (root * root != value) return null
            val b = base.toLongOrNull() ?: 0L
            val power = if (exp == "3") b*b*b else b*b
            val total = if (op == "-") root - power else root + power
            val steps = mutableListOf(SolutionStep(1, "$root · $root = $value", "\\sqrt{$value}=$root"))
            if (op.isNotEmpty()) {
                steps += SolutionStep(2, List(exp.toInt()) { base }.joinToString(" · ") + " = $power", "$base^{$exp}=$power")
                steps += SolutionStep(3, "$root $op $power = $total")
            }
            return result("$total", steps, VerificationInfo(root * root == value &&
                (op.isBlank() || verifier.evaluateSimpleArithmetic("$root$op$power") == total.toDouble()), "square"))
        }
        Regex("""y=(-?\d{1,3})x([+-]\d{1,3})[;,]?x[:=|](-?\d{1,3}(?:[,;|]-?\d{1,3}){1,9})""").matchEntire(s)?.let {
            val (a,b,inputs) = it.destructured
            val xs = inputs.split(',',';','|')
            val ys = xs.map { (a.toInt() * it.toInt() + b.toInt()).toString() }
            val checked = xs.indices.all { i -> verifier.verifyLinearSolution("$a"+"x$b=" + ys[i], "x=" + xs[i]).verified }
            return item.copy(steps = listOf(SolutionStep(1, say("Wertetabelle für y = ","Value table for y = ") + a + "x " + b.first() + " " + b.drop(1))),
                finalResult = "y = " + ys.joinToString(", "), table = listOf(listOf("x")+xs,listOf("y")+ys),
                verification = VerificationInfo(checked,"substitution"))
        }
        Regex("""(-?\d{1,7})([+*/:-])(-?\d{1,7})""").matchEntire(s)?.let {
            val (l, op, r) = it.destructured
            val a = l.toLong()
            val b = r.toLong()
            val value = when (op) {
                "+" -> a+b
                "-" -> a-b
                "*" -> a*b
                else -> if (b != 0L && a % b == 0L) a/b else return null
            }
            val display = when (op) { "*" -> "·"; "/" -> ":"; else -> op }
            val check = verifier.evaluateSimpleArithmetic(s.replace(':','/')) == value.toDouble()
            return result("$value", listOf(SolutionStep(1,"$a $display $b")),VerificationInfo(check,"arithmetic"))
        }
        return null
    }
}
