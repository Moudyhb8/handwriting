package com.handscript.app

import com.handscript.app.ai.local.WorksheetMessage
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*
import com.handscript.app.math.ast.MathExpression
import com.handscript.app.math.parser.LatexMathParser
import org.junit.Assert.*
import org.junit.Test

class WorksheetLayoutTest {
    @Test fun scanAlertsKeepPagesAndDoNotIncludeUnsolvedTasks() {
        val alerts=listOf(WorksheetMessage.SCAN.onPage(3,true),WorksheetMessage.SCAN.onPage(1,false),
            WorksheetMessage.SCAN_UNKNOWN.onPage(2,false),WorksheetMessage.SCAN.onPage(3,false))
        assertEquals(listOf(1,3),WorksheetMessage.scanPages(alerts).toList())
        assertTrue(WorksheetMessage.scanLabel(setOf(1,2),false).startsWith("Seiten 1, 2 ·"))
        assertTrue(WorksheetMessage.scanLabel(setOf(1),true).startsWith("Page 1 ·"))
    }

    @Test fun signedCellsAreNotSplitAtOperators() {
        val parser=LatexMathParser()
        val expression=parser.parse("""\begin{matrix}-12 & x+1 \\ 3 & 4\end{matrix}""") as MathExpression.Matrix
        assertEquals(listOf(2,2),expression.rows.map { it.size })
        assertTrue(expression.rows.first().first() is MathExpression.Sequence)
        for (invalid in listOf("""1 & \\2 & 3""","""1 & 2 \\ 3""","""}""")) {
            assertTrue(runCatching { parser.parse("\\begin{matrix}"+invalid+"\\end{matrix}") }.isFailure)
        }
    }

    @Test fun matrixAndColumnVectorKeepAllSignsAndDelimiters() {
        val pen=Stroke(points=listOf(StrokePoint(0f,0f,0),StrokePoint(32f,45f,5)))
        val profile="-1234".fold(HandwritingProfile.create("sample")) { p,c ->
            p.withGlyph(Glyph(Glyph.idFor(c),c.code,listOf(pen),BoundingBox(0f,0f,32f,45f),45f,32f,45f,40f,2f,2f,variantId="one"))
        }
        val engine=HandwritingEngine()
        fun render(latex:String)=engine.displayFormula("\\["+latex+"\\]",profile,20f,8L)
        val box=requireNotNull(render("""\begin{pmatrix}-12 & 1 \\ 3 & 4\end{pmatrix}"""))
        assertEquals("-12134",box.glyphs.joinToString("") { it.character })
        assertEquals(2,box.structuralStrokes.size)
        assertTrue(box.glyphs.take(4).maxOf { it.bounds.maxY } < box.glyphs.takeLast(2).minOf { it.bounds.minY })
        assertTrue(box.glyphs.all { it.bounds.minY >= -box.baseline && it.bounds.maxY <= box.height-box.baseline })
        assertEquals(3,render("""\begin{bmatrix}1\\2\\3\end{bmatrix}""")!!.glyphs.size)
        assertNull(render("""\begin{matrix}1&2\\3\end{matrix}"""))
        assertNull(render("""\begin{bmatrix}1&5\end{bmatrix}"""))
    }
}
