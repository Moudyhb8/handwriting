package com.handscript.app.math.ast

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Abstract syntax tree for two-dimensional mathematical expressions.
 */
@Serializable
sealed class MathExpression {
    @Serializable
    @SerialName("text")
    data class Text(val value: String) : MathExpression()

    @Serializable
    @SerialName("number")
    data class NumberLiteral(val value: String) : MathExpression()

    @Serializable
    @SerialName("variable")
    data class Variable(val name: String) : MathExpression()

    @Serializable
    @SerialName("operator")
    data class Operator(val symbol: String) : MathExpression()

    @Serializable
    @SerialName("fraction")
    data class Fraction(
        val numerator: MathExpression,
        val denominator: MathExpression,
    ) : MathExpression()

    @Serializable
    @SerialName("power")
    data class Power(
        val base: MathExpression,
        val exponent: MathExpression,
    ) : MathExpression()

    @Serializable
    @SerialName("subscript")
    data class Subscript(
        val base: MathExpression,
        val index: MathExpression,
    ) : MathExpression()

    @Serializable
    @SerialName("root")
    data class Root(
        val radicand: MathExpression,
        val index: MathExpression? = null,
    ) : MathExpression()

    @Serializable
    @SerialName("integral")
    data class Integral(
        val integrand: MathExpression,
        val lower: MathExpression? = null,
        val upper: MathExpression? = null,
        val differential: MathExpression? = null,
    ) : MathExpression()

    @Serializable
    @SerialName("summation")
    data class Summation(
        val body: MathExpression,
        val lower: MathExpression? = null,
        val upper: MathExpression? = null,
    ) : MathExpression()

    @Serializable
    @SerialName("product")
    data class Product(
        val body: MathExpression,
        val lower: MathExpression? = null,
        val upper: MathExpression? = null,
    ) : MathExpression()

    @Serializable
    @SerialName("limit")
    data class Limit(
        val body: MathExpression,
        val variable: MathExpression,
        val approaching: MathExpression,
    ) : MathExpression()

    @Serializable
    @SerialName("matrix")
    data class Matrix(
        val rows: List<List<MathExpression>>,
    ) : MathExpression()

    @Serializable
    @SerialName("vector")
    data class Vector(
        val components: List<MathExpression>,
        val column: Boolean = true,
    ) : MathExpression()

    @Serializable
    @SerialName("equation")
    data class Equation(
        val left: MathExpression,
        val right: MathExpression,
        val relation: String = "=",
    ) : MathExpression()

    @Serializable
    @SerialName("group")
    data class Group(
        val expression: MathExpression,
        val leftDelimiter: String = "(",
        val rightDelimiter: String = ")",
    ) : MathExpression()

    @Serializable
    @SerialName("sequence")
    data class Sequence(
        val items: List<MathExpression>,
    ) : MathExpression()

    @Serializable
    @SerialName("absolute")
    data class Absolute(val expression: MathExpression) : MathExpression()

    @Serializable
    @SerialName("piecewise")
    data class Piecewise(
        val cases: List<Piece>,
    ) : MathExpression() {
        @Serializable
        data class Piece(
            val expression: MathExpression,
            val condition: MathExpression,
        )
    }
}
