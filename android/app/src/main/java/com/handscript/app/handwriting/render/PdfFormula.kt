package com.handscript.app.handwriting.render

import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.math.layout.MathBox
import com.handscript.app.math.layout.MathLayoutEngine
import com.handscript.app.math.parser.LatexMathParser

// Only explicit display math in reflowed PDF text. Never reconstruct expressions
// from baseline offsets or interpret ordinary letters as mathematical notation.
// Android ICU also requires an escaped closing brace outside a quantifier.
private const val atom = """(?:[A-Za-z0-9]+(?:[_^]\{[A-Za-z0-9]+\})?|\\frac\{[A-Za-z0-9]+\}\{[A-Za-z0-9]+\}|\\sqrt\{[A-Za-z0-9]+\})"""
private val simpleFormula=Regex("""$atom(?:[+\-=]$atom)*""")

private val matrixAtom = Regex("""[+-]?(?:[A-Za-z]|\d+(?:[.,]\d+)?)""")
private fun matrixCharacters(expression: String): String? {
    val env = listOf("matrix","pmatrix","bmatrix").find { expression.startsWith("\\begin{$it}") } ?: return null
    if (!expression.endsWith("\\end{$env}")) return null
    val rows = expression.removePrefix("\\begin{$env}").removeSuffix("\\end{$env}")
        .split("\\\\").map { it.split('&') }
    if (rows.size !in 1..6 || rows.first().size !in 1..6 ||
        rows.any { it.size!=rows.first().size || it.any { cell -> !matrixAtom.matches(cell) } }) return null
    return rows.flatten().joinToString("")
}

internal fun HandwritingEngine.displayFormula(line:String,p:HandwritingProfile,size:Float,seed:Long):MathBox? {
    val raw=line.trim()
    if(raw.length !in 5..120 || !raw.startsWith("\\[") || !raw.endsWith("\\]")) return null
    val expression=raw.substring(2,raw.length-2).replace(" ","")
    val expected=matrixCharacters(expression) ?: (if(simpleFormula.matches(expression)) expression.replace("\\frac","").replace("\\sqrt","").filter { it !in "{}^_" } else return null)
    if(!expected.all { p.hasCharacter(it) || it.toString() in p.approximations }) return null
    val config=RenderConfig(characterSizePx=size,seed=seed,enableBaselineJitter=false,enablePositionJitter=false)
    val result=runCatching { MathLayoutEngine(this).layout(LatexMathParser().parse(expression),p,config) }.getOrNull()
        ?: return null
    if(result.glyphs.any { it.isFallback } || result.glyphs.joinToString("") { it.character }!=expected) return null
    return result
}
