package com.handscript.app.math

import com.handscript.app.math.ast.MathExpression
import com.handscript.app.math.parser.LatexMathParser
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LatexMathParserTest {

    private val parser = LatexMathParser()

    @Test
    fun parse_simpleFraction() {
        val expr = parser.parse("\\frac{a}{b}")
        assertThat(expr).isInstanceOf(MathExpression.Fraction::class.java)
        val frac = expr as MathExpression.Fraction
        assertThat((frac.numerator as MathExpression.Variable).name).isEqualTo("a")
        assertThat((frac.denominator as MathExpression.Variable).name).isEqualTo("b")
    }

    @Test
    fun parse_powerAndSubscript() {
        val power = parser.parse("x^2") as MathExpression.Power
        assertThat((power.base as MathExpression.Variable).name).isEqualTo("x")
        val sub = parser.parse("x_1") as MathExpression.Subscript
        assertThat((sub.index as MathExpression.NumberLiteral).value).isEqualTo("1")
    }

    @Test
    fun parse_sqrt() {
        val root = parser.parse("\\sqrt{x+1}") as MathExpression.Root
        assertThat(root.index).isNull()
        assertThat(root.radicand).isInstanceOf(MathExpression.Sequence::class.java)
    }

    @Test
    fun parse_equationSequence() {
        val expr = parser.parse("2x+4=10")
        assertThat(expr).isInstanceOf(MathExpression.Sequence::class.java)
    }

    @Test
    fun parse_summation() {
        val sum = parser.parse("\\sum_{i=1}^{n} i") as MathExpression.Summation
        assertThat(sum.lower).isNotNull()
        assertThat(sum.upper).isNotNull()
    }

    @Test
    fun parse_nestedFraction() {
        val expr = parser.parse("\\frac{\\frac{a}{b}}{c}") as MathExpression.Fraction
        assertThat(expr.numerator).isInstanceOf(MathExpression.Fraction::class.java)
    }
}
