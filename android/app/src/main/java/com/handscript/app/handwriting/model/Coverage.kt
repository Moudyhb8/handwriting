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

data class Coverage(val real:Set<Char>) {
    val lower="abcdefghijklmnopqrstuvwxyzäöüß".filter { it in real }
    val upper="ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÜ".filter { it in real }
    val numbers="0123456789".filter { it in real }
    val operators=MATH_SYMBOLS.filter { it in real }
    val letters=lower.length+upper.length
    val math=operators.length>=2 && numbers.length+operators.length>=8
    val text=letters>=8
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
