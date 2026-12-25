package com.handscript.app.handwriting.model

/** Visible ink bounds in cap-height units. Dots and descenders extend past the x-height. */
internal data class InkMetrics(val height:Float,val baseline:Float=height)

internal fun inkMetrics(ch:Char):InkMetrics = when(ch) {
    in "acemnorsuvwxz" -> InkMetrics(74f)
    in "gjpqy" -> InkMetrics(102f,74f)
    'j' -> InkMetrics(128f,100f)
    't' -> InkMetrics(89f)
    in "äöü" -> InkMetrics(103f)
    in "ÄÖÜ" -> InkMetrics(124f)
    '.' -> InkMetrics(16f)
    ',' -> InkMetrics(25f,13f)
    ':' -> InkMetrics(64f,68f)
    ';' -> InkMetrics(80f,68f)
    '„' -> InkMetrics(25f,16f)
    in "'’“”\"" -> InkMetrics(25f,99f)
    else -> InkMetrics(100f)
}

// Width and height have independent bounds. An unusually wide m must not lose its x-height.
internal fun opticalWidth(ch:Char, width:Float):Float = when(ch) {
    in "ilI" -> width.coerceIn(11f,31f)
    in "jtfr" -> width.coerceIn(22f,51f)
    'm' -> width.coerceIn(66f,98f)
    'w' -> width.coerceIn(60f,91f)
    in "MW" -> width.coerceIn(74f,112f)
    in ".,:;" -> width.coerceIn(10f,23f)
    in "„“”\"" -> width.coerceIn(22f,42f)
    '1' -> width.coerceIn(22f,46f)
    in '0'..'9' -> width.coerceIn(43f,69f)
    in 'A'..'Z', in "ÄÖÜ" -> width.coerceIn(44f,81f)
    in 'a'..'z', in "äöüß" -> width.coerceIn(36f,67f)
    in "+-=×÷±" -> width.coerceIn(36f,62f)
    '√' -> width.coerceIn(48f,78f)
    in "()[]{}" -> width.coerceIn(18f,38f)
    '/' -> width.coerceIn(28f,52f)
    else -> width
}
