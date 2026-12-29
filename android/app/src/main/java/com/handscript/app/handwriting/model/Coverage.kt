package com.handscript.app.handwriting.model

enum class Origin { SAMPLE, ESTIMATE, FALLBACK }
val Glyph?.origin:Origin get()=when {
    this==null || isFallback -> Origin.FALLBACK
    source in setOf("caveat-estimate","personal-umlaut","trace-estimate","style-estimate") -> Origin.ESTIMATE
    else -> Origin.SAMPLE
}

val Glyph.usableSample:Boolean get()=origin==Origin.SAMPLE && quality=="OK" &&
    width>0 && height>0 && (maskPng!=null || strokes.any { it.points.size>=2 })

const val MATH_SYMBOLS="()[]+-=×÷/√²³π±·{}<>≤≥≠≈∞∑∫∆^∂θ°αβγ%"

private const val COMMON_LETTERS = "enisratdhulcgmobfkwzpvjyxqäöüß"
private const val COMMON_OPERATORS = "+-=×÷()√/"

data class Coverage(val real:Set<Char>) {
    val lower="abcdefghijklmnopqrstuvwxyzäöüß".filter { it in real }
    val upper="ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÜ".filter { it in real }
    val numbers="0123456789".filter { it in real }
    val operators=MATH_SYMBOLS.filter { it in real }
    val letters=lower.length+upper.length
    val missingLetterCount = (8 - letters).coerceAtLeast(0)
    val missingOperatorCount = (2 - operators.length).coerceAtLeast(0)
    val missingMathCount = maxOf(missingOperatorCount, 8 - numbers.length - operators.length)
    val math = missingMathCount == 0
    val text = missingLetterCount == 0

    fun suggestedLetters() = COMMON_LETTERS.filterNot { it in real }

    // Meet both requirements even when eight digits alone have been supplied.
    fun suggestedMath(): String {
        val missingOperators = (COMMON_OPERATORS + MATH_SYMBOLS).filterNot { it in real }
            .toList().distinct().joinToString("")
        val digits = "0123456789".filterNot { it in real }
        return missingOperators.take(missingOperatorCount) + digits + missingOperators.drop(missingOperatorCount)
    }
    val ready=text || math
    fun fits(requiresLetters:Boolean)=text || (math && !requiresLetters)
    val strong=letters>=14 && lower.length>=8 && lower.count { it in "aeiouäöü" }>=2
}
fun HandwritingProfile.coverage()=Coverage(glyphs.values.mapNotNull { group ->
    group.firstOrNull { it.usableSample }?.char
}.toSet())
fun HandwritingProfile.usable()=coverage().ready

// A math-only profile can handle standalone expressions with variables.
// A word or a line without mathematical evidence requires a text profile.
private val word = Regex("""\p{L}{2,}""")
private val formulaCommands = Regex("""\\(?:frac|sqrt)\b""")
// A function name is mathematical only in argument position. "log" in a sentence stays a word.
private val functions = Regex("""(?<!\p{L})\\?(?:arcsin|arccos|arctan|sin|cos|tan|cot|sinh|cosh|tanh|log|ln|exp|lim|max|min|sqrt|abs)(?!\p{L})(?=\s*(?:[(\[{_^]|\d|\p{L}(?!\p{L})))""")
fun requiresLetters(body:String):Boolean = body.lineSequence().any { raw ->
    val line=raw.replace(formulaCommands,"√").replace(functions,"√")
    word.containsMatchIn(line) || (line.any { it.isLetter() } &&
        line.none { it.isDigit() || it in "+-=×÷/√²³±·<>≤≥≠≈∞∑∫^%" })
}
