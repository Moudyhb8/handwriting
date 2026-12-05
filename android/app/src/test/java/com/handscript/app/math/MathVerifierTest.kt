package com.handscript.app.math

import com.handscript.app.math.verify.MathVerifier
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MathVerifierTest {
    private val verifier = MathVerifier()

    @Test
    fun verifyLinear_acceptsCorrectSolution() {
        val result = verifier.verifyLinearSolution("Solve 2x+4=10", "x=3")
        assertThat(result.verified).isTrue()
        assertThat(result.method).isEqualTo("substitution")
    }

    @Test
    fun verifyLinear_rejectsWrongSolution() {
        val result = verifier.verifyLinearSolution("2x+4=10", "x=4")
        assertThat(result.verified).isFalse()
    }

    @Test
    fun arithmetic_evaluatesBasicOps() {
        assertThat(verifier.evaluateSimpleArithmetic("3+4")).isEqualTo(7.0)
        assertThat(verifier.evaluateSimpleArithmetic("8/2")).isEqualTo(4.0)
        assertThat(verifier.evaluateSimpleArithmetic("5×3")).isEqualTo(15.0)
    }
}
