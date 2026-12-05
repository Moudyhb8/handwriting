package com.handscript.app.math

import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.math.layout.MathLayoutEngine
import com.handscript.app.math.parser.LatexMathParser
import com.handscript.app.handwriting.render.RenderConfig
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MathLayoutEngineTest {

    private val parser = LatexMathParser()
    private val layout = MathLayoutEngine()

    @Test
    fun layout_fractionHasPositiveDimensions() {
        val profile = HandwritingProfile.create("math")
        val box = layout.layout(
            parser.parse("\\frac{a+b}{c}"),
            profile,
            RenderConfig(characterSizePx = 32f, seed = 7),
        )
        assertThat(box.width).isGreaterThan(0f)
        assertThat(box.height).isGreaterThan(0f)
        assertThat(box.structuralStrokes).isNotEmpty() // fraction bar
    }

    @Test
    fun layout_powerIsTallerThanBaseAlone() {
        val profile = HandwritingProfile.create("math")
        val base = layout.layout(parser.parse("x"), profile, RenderConfig(seed = 1))
        val powered = layout.layout(parser.parse("x^2"), profile, RenderConfig(seed = 1))
        assertThat(powered.height).isAtLeast(base.height)
        assertThat(powered.width).isGreaterThan(base.width)
    }

    @Test
    fun layout_rootProducesStructuralStrokes() {
        val profile = HandwritingProfile.create("math")
        val box = layout.layout(parser.parse("\\sqrt{x}"), profile, RenderConfig(seed = 2))
        assertThat(box.structuralStrokes).isNotEmpty()
    }
}
