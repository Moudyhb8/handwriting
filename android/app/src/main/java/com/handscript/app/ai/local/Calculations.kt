package com.handscript.app.ai.local

import com.handscript.app.ai.model.*
import com.handscript.app.math.verify.MathVerifier
import java.math.BigDecimal
import kotlin.math.abs
import kotlin.math.sqrt

internal object Calculations {
    private val verifier = MathVerifier()
    // One product and one sum/difference. Reject third operators and unclear punctuation.
    private val priority = Regex("""(-?\d{1,6})([+-])(\d{1,6})\*(-?\d{1,6})""")
    private val productFirst = Regex("""(-?\d{1,6})\*(-?\d{1,6})([+-])(\d{1,6})""")
    private const val quantity = """-?\d{1,6}(?:[.,]\d{1,2})?"""
    private val decimalPair = Regex("""($quantity)([+*/:-])($quantity)""")
    private val percentage = Regex("""($quantity)%\s*(?:von|of)\s*($quantity)""", RegexOption.IGNORE_CASE)

    fun solve(item: ExerciseSolution, en: Boolean): ExerciseSolution? {
        fun say(de: String, english: String) = if (en) english else de
        val question = normalized(item.recognizedQuestion)
        // A missing value at the end of a system or list must not be trimmed like a blank answer.
        StructuredCalculations.solve(item, question, en)?.let { return it }
        SubjectCalculations.solve(item, question, en)?.let { return it }
        val raw = question.replaceFirst(intro, "").removeSuffix("?").trimEnd().removeSuffix("=").trimEnd()
        // Never join adjacent numbers across a broken fraction, a cell or a missing operator.
        if (Regex("""\d \d""").containsMatchIn(raw)) return null
        val s = raw.replace(" ", "")
        fun result(answer: String, steps: List<SolutionStep>, check: VerificationInfo, latex: String? = null) =
            item.copy(finalResult = answer, steps = steps, verification = check, finalMathLatex = latex)
        val leftProduct = productFirst.matchEntire(s)
        val rightProduct = priority.matchEntire(s)
        if (leftProduct != null || rightProduct != null) {
            val groups = (leftProduct ?: requireNotNull(rightProduct)).groupValues
            val left = groups[if (leftProduct!=null) 1 else 3].toLong()
            val right = groups[if (leftProduct!=null) 2 else 4].toLong()
            val plus = groups[if (leftProduct!=null) 3 else 2]=="+"
            val other = groups[if (leftProduct!=null) 4 else 1].toLong()
            val product = left*right
            val a = if (leftProduct!=null) product else other
            val b = if (leftProduct!=null) other else product
            val op = if(plus) "+" else "-"
            val value = if(plus) a+b else a-b
            val ok = verifier.evaluateSimpleArithmetic("$left*$right")==product.toDouble() &&
                verifier.evaluateSimpleArithmetic("$a$op$b")==value.toDouble()
            fun operand(n: Long) = if (n<0) "($n)" else n.toString()
            return result("$value",listOf(
                SolutionStep(1,"$left · " + operand(right) + " = $product"),
                SolutionStep(2,"$a $op " + operand(b))
            ),VerificationInfo(ok,"precedence"))
        }
        fun parse(q:String)=BigDecimal(q.replace(',','.'))
        fun display(n:BigDecimal):String {
            val exact=n.stripTrailingZeros().toPlainString()
            return if(en) exact else exact.replace('.',',')
        }
        // No guessed thousands separators, units, rounding or mixed separators.
        if (',' !in raw || '.' !in raw) {
            percentage.matchEntire(raw.replace(" %","%"))?.let {
                val rate=parse(it.groupValues[1])
                val base=parse(it.groupValues[2])
                val factor=rate.movePointLeft(2)
                val value=base.multiply(factor)
                val verified=value.movePointRight(2).compareTo(base.multiply(rate))==0
                return result(display(value),listOf(SolutionStep(1,display(rate)+" % = "+display(factor)),
                    SolutionStep(2,display(base)+" · "+display(factor))),VerificationInfo(verified,"percent"))
            }
            if ('.' in s || ',' in s) decimalPair.matchEntire(s)?.let {
                val (first,op,last)=it.destructured
                val a=parse(first)
                val b=parse(last)
                val value=when(op) {
                    "+" -> a.add(b)
                    "-" -> a.subtract(b)
                    "*" -> a.multiply(b)
                    else -> try { a.divide(b) } catch (_:ArithmeticException) { return null }
                }
                if (value.stripTrailingZeros().scale()>6) return null
                val verified=when(op) {
                    "+" -> value.subtract(b).compareTo(a)==0
                    "-" -> value.add(b).compareTo(a)==0
                    "*" -> a.signum()==0 && value.signum()==0 || (a.signum()!=0 && value.divide(a).compareTo(b)==0)
                    else -> value.multiply(b).compareTo(a)==0
                }
                return result(display(value),listOf(SolutionStep(1,raw.replace('*','·'))),VerificationInfo(verified,"decimal"))
            }
        }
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
            val original = frac(a,b) + op + frac(c,d)
            val converted = when {
                b != d -> "=" + frac(l,common) + op + frac(r,common)
                divisor > 1 && top >= 0 -> "=" + frac(top,common)
                else -> ""
            }
            val steps = mutableListOf(SolutionStep(1, say("Gemeinsamer Nenner $common", "Common denominator $common"),
                original + converted))
            if (b != d || top < 0) steps += SolutionStep(2, "$l $op $r = $top")
            if (divisor > 1) steps += SolutionStep(steps.size + 1,
                say("Kürzen durch $divisor", "Reduce by $divisor"),
                when {
                    top < 0 -> "$top/$common"
                    b == d -> null // The unsimplified fraction already ends the first equation.
                    else -> frac(top,common)
                })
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
