package com.handscript.app.handwriting.model

enum class Origin { SAMPLE, ESTIMATE, FALLBACK }
val Glyph?.origin:Origin get()=when {
    this==null || isFallback -> Origin.FALLBACK
    source in setOf("caveat-estimate","personal-umlaut") -> Origin.ESTIMATE
    else -> Origin.SAMPLE
}

val Glyph.usableSample:Boolean get()=origin==Origin.SAMPLE && quality=="OK" &&
    width>0 && height>0 && (maskPng!=null || strokes.any { it.points.size>=2 })

data class Coverage(val real:Set<Char>) {
    val lower="abcdefghijklmnopqrstuvwxyzäöüß".filter { it in real }
    val upper="ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÜ".filter { it in real }
    val numbers="0123456789".filter { it in real }
    val operators="()[]+-=×÷/√²³π±·{}<>≤≥≠≈∞∑∫∆^∂θ°αβγ%".filter { it in real }
    val letters=lower.length+upper.length
    val math=operators.length>=2 && numbers.length+operators.length>=8
    val ready=letters>=8 || math
    val strong=letters>=14 && lower.length>=8 && lower.count { it in "aeiouäöü" }>=2
}
fun HandwritingProfile.coverage()=Coverage(glyphs.values.mapNotNull { group ->
    group.firstOrNull { it.usableSample }?.char
}.toSet())
fun HandwritingProfile.usable()=coverage().ready
