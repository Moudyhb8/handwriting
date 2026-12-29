package com.handscript.app.math.parser

import com.handscript.app.math.ast.MathExpression

/**
 * Parser for a practical subset of LaTeX mathematics.
 * Supported: fractions, powers, subscripts, roots, sums, integrals,
 * parentheses, matrices (basic), sequences, equations.
 */
class LatexMathParser {

    fun parse(input: String): MathExpression {
        val cleaned = input.trim()
        if (cleaned.isEmpty()) return MathExpression.Text("")
        return Parser(cleaned).parseExpression()
    }

    private class Parser(private val src: String) {
        private var i = 0

        fun parseExpression(stopChars: String = "}"): MathExpression {
            val items = mutableListOf<MathExpression>()
            while (!eof()) {
                skipSpaces()
                if (eof()) break
                val c = peek()
                if (c in stopChars) break
                if (c == '&') break
                if (c == '\\' && peekAhead() == '\\') break
                if (c == '\\' && (isCommandAhead("right") || isCommandAhead("end"))) break
                items += parseTerm(stopChars)
            }
            return when (items.size) {
                0 -> MathExpression.Text("")
                1 -> items.first()
                else -> MathExpression.Sequence(items)
            }
        }

        private fun parseTerm(stopChars: String): MathExpression {
            var base = parseAtom(stopChars)
            while (!eof()) {
                skipSpaces()
                if (eof()) break
                when (peek()) {
                    '^' -> {
                        consume()
                        val exp = parseGroupedOrAtom(stopChars)
                        base = MathExpression.Power(base, exp)
                    }
                    '_' -> {
                        consume()
                        val idx = parseGroupedOrAtom(stopChars)
                        base = MathExpression.Subscript(base, idx)
                    }
                    else -> break
                }
            }
            return base
        }

        private fun parseAtom(stopChars: String = "}"): MathExpression {
            skipSpaces()
            if (eof()) return MathExpression.Text("")

            if (peek() == '\\') {
                return parseCommand()
            }

            return when (val c = peek()) {
                '{' -> {
                    consume()
                    val inner = parseExpression("}")
                    expect('}')
                    inner
                }
                '(' -> {
                    consume()
                    val inner = parseExpression(")")
                    expect(')')
                    MathExpression.Group(inner, "(", ")")
                }
                '[' -> {
                    consume()
                    val inner = parseExpression("]")
                    expect(']')
                    MathExpression.Group(inner, "[", "]")
                }
                '|' -> {
                    consume()
                    val inner = parseExpression("|")
                    expect('|')
                    MathExpression.Absolute(inner)
                }
                in '0'..'9', '.' -> parseNumber()
                in 'a'..'z', in 'A'..'Z' -> {
                    consume()
                    MathExpression.Variable(c.toString())
                }
                '+', '-', '=', '<', '>', '*', '/', '×', '÷', '±' -> {
                    consume()
                    MathExpression.Operator(c.toString())
                }
                else -> {
                    if (c in stopChars) return MathExpression.Text("")
                    consume()
                    MathExpression.Text(c.toString())
                }
            }
        }

        private fun parseCommand(): MathExpression {
            consume() // \
            val name = readCommandName()
            return when (name) {
                "frac" -> {
                    val num = parseGroupedOrAtom()
                    val den = parseGroupedOrAtom()
                    MathExpression.Fraction(num, den)
                }
                "sqrt" -> {
                    skipSpaces()
                    val index = if (!eof() && peek() == '[') {
                        consume()
                        val idx = parseExpression("]")
                        expect(']')
                        idx
                    } else null
                    val rad = parseGroupedOrAtom()
                    MathExpression.Root(rad, index)
                }
                "sum" -> parseBigOp { body, lower, upper ->
                    MathExpression.Summation(body, lower, upper)
                }
                "prod" -> parseBigOp { body, lower, upper ->
                    MathExpression.Product(body, lower, upper)
                }
                "int" -> {
                    var lower: MathExpression? = null
                    var upper: MathExpression? = null
                    skipSpaces()
                    if (!eof() && peek() == '_') {
                        consume()
                        lower = parseGroupedOrAtom()
                    }
                    skipSpaces()
                    if (!eof() && peek() == '^') {
                        consume()
                        upper = parseGroupedOrAtom()
                    }
                    val body = parseExpression()
                    MathExpression.Integral(body, lower, upper)
                }
                "lim" -> {
                    var variable: MathExpression = MathExpression.Variable("x")
                    var approaching: MathExpression = MathExpression.Text("")
                    skipSpaces()
                    if (!eof() && peek() == '_') {
                        consume()
                        expect('{')
                        val limExpr = parseExpression("}")
                        expect('}')
                        when (limExpr) {
                            is MathExpression.Sequence -> {
                                variable = limExpr.items.firstOrNull() ?: variable
                                approaching = limExpr.items.lastOrNull() ?: approaching
                            }
                            else -> approaching = limExpr
                        }
                    }
                    val body = parseExpression()
                    MathExpression.Limit(body, variable, approaching)
                }
                "begin" -> {
                    val env = readGroupedText()
                    if (env == "matrix" || env == "pmatrix" || env == "bmatrix") {
                        parseMatrix(env)
                    } else {
                        MathExpression.Text("\\begin{$env}")
                    }
                }
                "left" -> {
                    skipSpaces()
                    val left = if (eof()) "(" else consume().toString()
                    val inner = parseExpression(")")
                    if (matchCommand("right")) {
                        if (!eof()) consume()
                    } else {
                        expect(')')
                    }
                    MathExpression.Group(inner, left, matchingRight(left))
                }
                "right" -> MathExpression.Text(")")
                "alpha", "beta", "gamma", "delta", "epsilon", "theta", "lambda",
                "mu", "pi", "rho", "sigma", "tau", "phi", "omega",
                "Gamma", "Delta", "Theta", "Lambda", "Pi", "Sigma", "Phi", "Psi", "Omega",
                "infty", "pm", "times", "div", "leq", "geq", "neq", "approx",
                "to", "rightarrow", "partial", "cdot", "in", "cup", "cap",
                "forall", "exists" -> {
                    MathExpression.Text(commandToSymbol(name))
                }
                else -> MathExpression.Text("\\$name")
            }
        }

        private fun parseBigOp(
            factory: (MathExpression, MathExpression?, MathExpression?) -> MathExpression,
        ): MathExpression {
            var lower: MathExpression? = null
            var upper: MathExpression? = null
            skipSpaces()
            if (!eof() && peek() == '_') {
                consume()
                lower = parseGroupedOrAtom()
            }
            skipSpaces()
            if (!eof() && peek() == '^') {
                consume()
                upper = parseGroupedOrAtom()
            }
            val body = parseExpression()
            return factory(body, lower, upper)
        }

        private fun parseMatrix(env: String): MathExpression {
            val rows = mutableListOf<List<MathExpression>>()
            var current = mutableListOf<MathExpression>()
            while (true) {
                skipSpaces()
                val start = i
                val cell = parseExpression()
                require(i > start && current.size < 16 && rows.size < 32)
                current += cell
                skipSpaces()
                require(!eof())
                if (peek() == '&') {
                    consume()
                    continue
                }
                require(rows.isEmpty() || current.size == rows.first().size)
                rows += current
                if (matchCommand("end")) {
                    require(readGroupedText()==env)
                    break
                }
                require(peek() == '\\' && peekAhead() == '\\')
                consume()
                consume()
                current = mutableListOf()
            }
            val matrix = MathExpression.Matrix(rows)
            return when (env) {
                "pmatrix" -> MathExpression.Group(matrix, "(", ")")
                "bmatrix" -> MathExpression.Group(matrix, "[", "]")
                else -> matrix
            }
        }

        private fun parseGroupedOrAtom(stopChars: String = "}"): MathExpression {
            skipSpaces()
            return if (!eof() && peek() == '{') {
                consume()
                val inner = parseExpression("}")
                expect('}')
                inner
            } else {
                parseAtom(stopChars)
            }
        }

        private fun parseNumber(): MathExpression {
            val start = i
            while (!eof() && (peek().isDigit() || peek() == '.')) consume()
            return MathExpression.NumberLiteral(src.substring(start, i))
        }

        private fun readCommandName(): String {
            val start = i
            while (!eof() && peek().isLetter()) consume()
            if (i == start && !eof()) {
                return consume().toString()
            }
            return src.substring(start, i)
        }

        private fun readGroupedText(): String {
            skipSpaces()
            expect('{')
            val start = i
            while (!eof() && peek() != '}') consume()
            val text = src.substring(start, i)
            expect('}')
            return text
        }

        private fun matchCommand(name: String): Boolean {
            skipSpaces()
            if (eof() || peek() != '\\') return false
            val mark = i
            consume()
            val cmd = readCommandName()
            if (cmd == name) return true
            i = mark
            return false
        }

        private fun isCommandAhead(name: String): Boolean {
            if (peek() != '\\') return false
            var j = i + 1
            while (j < src.length && src[j].isLetter()) j++
            return src.substring(i + 1, j) == name
        }

        private fun commandToSymbol(name: String): String = when (name) {
            "alpha" -> "α"; "beta" -> "β"; "gamma" -> "γ"; "delta" -> "δ"
            "epsilon" -> "ε"; "theta" -> "θ"; "lambda" -> "λ"; "mu" -> "μ"
            "pi" -> "π"; "rho" -> "ρ"; "sigma" -> "σ"; "tau" -> "τ"
            "phi" -> "φ"; "omega" -> "ω"
            "Gamma" -> "Γ"; "Delta" -> "Δ"; "Theta" -> "Θ"; "Lambda" -> "Λ"
            "Pi" -> "Π"; "Sigma" -> "Σ"; "Phi" -> "Φ"; "Psi" -> "Ψ"; "Omega" -> "Ω"
            "infty" -> "∞"; "pm" -> "±"; "times" -> "×"; "div" -> "÷"
            "leq" -> "≤"; "geq" -> "≥"; "neq" -> "≠"; "approx" -> "≈"
            "to", "rightarrow" -> "→"; "partial" -> "∂"; "cdot" -> "·"
            "in" -> "∈"; "cup" -> "∪"; "cap" -> "∩"
            "forall" -> "∀"; "exists" -> "∃"
            else -> name
        }

        private fun matchingRight(left: String): String = when (left) {
            "(" -> ")"; "[" -> "]"; "{" -> "}"; "|" -> "|"; else -> ")"
        }

        private fun skipSpaces() {
            while (!eof() && peek().isWhitespace()) consume()
        }

        private fun expect(c: Char) {
            skipSpaces()
            if (!eof() && peek() == c) consume()
        }

        private fun peek(): Char = src[i]
        private fun peekAhead(): Char = if (i + 1 < src.length) src[i + 1] else '\u0000'
        private fun consume(): Char = src[i++]
        private fun eof(): Boolean = i >= src.length
    }
}
