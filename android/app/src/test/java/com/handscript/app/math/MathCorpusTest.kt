package com.handscript.app.math

import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.render.RenderConfig
import com.handscript.app.math.layout.MathLayoutEngine
import com.handscript.app.math.parser.LatexMathParser
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Representative math corpus — expand toward 100+ cases over development.
 */
@RunWith(Parameterized::class)
class MathCorpusTest(private val latex: String) {

    private val parser = LatexMathParser()
    private val layout = MathLayoutEngine()

    @Test
    fun parsesAndLayoutsWithoutCrash() {
        val expr = parser.parse(latex)
        val box = layout.layout(
            expr,
            HandwritingProfile.create("corpus"),
            RenderConfig(characterSizePx = 28f, seed = latex.hashCode().toLong()),
        )
        assertThat(box.width).isAtLeast(0f)
        assertThat(box.height).isAtLeast(0f)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun data(): List<String> = listOf(
            "x", "1", "x+1", "x-1", "2x", "x^2", "x_1", "x_1^2",
            "\\frac{a}{b}", "\\frac{a+b}{c}", "\\frac{\\frac{a}{b}}{c}",
            "\\sqrt{x}", "\\sqrt{x^2+1}", "\\sqrt[3]{8}",
            "(a+b)", "[a+b]", "|x|", "a=b", "a\\neq b",
            "\\alpha+\\beta", "\\pi r^2", "\\infty",
            "\\sum_{i=1}^{n} i", "\\prod_{k=1}^{n} k",
            "\\int_{0}^{1} x dx", "\\lim_{x \\to 0} x",
            "2x+4=10", "a_{ij}", "\\frac{1}{2}+\\frac{1}{3}",
            "\\left(x+1\\right)", "x^{2n}", "e^{i\\pi}",
            "\\Gamma(\\alpha)", "\\Delta x", "\\theta^2",
            "A\\times B", "a\\leq b", "a\\geq b", "a\\approx b",
            "\\partial f", "v_1",
            "\\frac{x^{2}+1}{\\sqrt{y}}",
            "\\sum_{n=0}^{\\infty} \\frac{x^n}{n}",
            "(a+b)(a-b)", "\\frac{d}{dx}x^2",
            "\\begin{matrix} a & b \\\\ c & d \\end{matrix}",
            "\\begin{pmatrix} 1 & 0 \\\\ 0 & 1 \\end{pmatrix}",
            "x_1+x_2+x_3", "f(x)=x^2",
            "\\int x^2 dx", "\\sqrt{\\frac{a}{b}}",
            "1+\\frac{1}{1+\\frac{1}{x}}",
            "\\alpha\\beta\\gamma", "100+200=300",
            "\\leq", "\\geq", "\\times", "\\div",
            "a/(b+c)", "((a))", "[[x]]",
            "x^{y^{z}}", "a_{b_{c}}",
            "\\frac{1+\\sqrt{5}}{2}",
            "\\sum i", "\\prod i", "\\int f",
            "0.5+0.25", "3.14\\times r^2",
            "\\Omega", "\\lambda", "\\mu", "\\sigma",
            "P(A\\cup B)", "A\\cap B",
            "n!", // bang falls through as text
            "\\pm 1", "x\\to y",
            "\\frac{a}{b}+\\frac{c}{d}",
            "\\sqrt{a+\\sqrt{b}}",
            "M_{3\\times 3}",
            "u(x,y)", "z=x+iy",
            "\\lim_{n \\to \\infty} \\frac{1}{n}",
            "\\int_{a}^{b} f(x) dx",
            "\\sum_{k=1}^{m} k^2",
            "\\begin{bmatrix} a \\\\ b \\end{bmatrix}",
            "x\\in R", "\\forall x", "\\exists y",
            "1/2", "3/4+1/4",
            "a^2+b^2=c^2",
            "\\frac{\\partial f}{\\partial x}",
            "(x+y)^n",
            "\\sqrt[n]{x}",
            "f'(x)", "f''(x)",
            "\\cos",
            "A^{-1}", "det(A)",
            "v_2",
            "x=\\frac{-b\\pm\\sqrt{b^2-4ac}}{2a}",
        )
    }
}
