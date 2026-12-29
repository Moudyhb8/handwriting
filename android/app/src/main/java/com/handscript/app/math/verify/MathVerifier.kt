package com.handscript.app.math.verify

import com.handscript.app.ai.model.VerificationInfo
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Lightweight independent checks for simple arithmetic identities.
 * Does not claim symbolic completeness — unverified reasoning stays marked as such.
 */
@Singleton
class MathVerifier @Inject constructor() {

    fun verifyLinearSolution(question: String, claimedResult: String): VerificationInfo {
        val eq = LINEAR.find(question.replace(" ", ""))
        val result = RESULT.find(claimedResult.replace(" ", ""))
        if (eq == null || result == null) {
            return VerificationInfo(
                verified = false,
                method = "none",
                details = "No simple linear pattern detected; treat as unverified reasoning.",
            )
        }
        val a = eq.groupValues[1].toDoubleOrNull() ?: 1.0
        val b = eq.groupValues[2].toDoubleOrNull() ?: 0.0
        val c = eq.groupValues[3].toDoubleOrNull() ?: return unverified("Could not parse constant")
        val x = result.groupValues[1].toDoubleOrNull()
            ?: return unverified("Could not parse claimed x")
        val lhs = a * x + b
        val ok = abs(lhs - c) < 1e-6
        return VerificationInfo(
            verified = ok,
            method = "substitution",
            details = "Check: ${a}*${x}+${b} = $lhs ; expected $c",
        )
    }

    fun evaluateSimpleArithmetic(expression: String): Double? {
        val cleaned = expression.replace(" ", "")
        val m = ARITH.matchEntire(cleaned) ?: return null
        val left = m.groupValues[1].toDoubleOrNull() ?: return null
        val op = m.groupValues[2]
        val right = m.groupValues[3].toDoubleOrNull() ?: return null
        return when (op) {
            "+" -> left + right
            "-" -> left - right
            "*" , "×" -> left * right
            "/" , "÷" -> if (right == 0.0) null else left / right
            else -> null
        }
    }

    private fun unverified(details: String) = VerificationInfo(
        verified = false,
        method = "none",
        details = details,
    )

    companion object {
        private val LINEAR = Regex("""(-?\d*\.?\d*)x([+-]\d+\.?\d*)=([+-]?\d+\.?\d*)""")
        private val RESULT = Regex("""x=([+-]?\d+\.?\d*)""")
        private val ARITH = Regex("""(-?\d+\.?\d*)([+\-*/×÷])(-?\d+\.?\d*)""")
    }
}
