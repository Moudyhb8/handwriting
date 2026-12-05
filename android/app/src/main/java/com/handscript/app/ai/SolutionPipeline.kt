package com.handscript.app.ai

import com.handscript.app.ai.model.SolutionDocument
import com.handscript.app.ai.remote.AiRemoteException
import com.handscript.app.billing.UsageTracker
import com.handscript.app.math.verify.MathVerifier
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SolveOutcome {
    data class Success(val document: SolutionDocument, val pagesCharged: Int) : SolveOutcome
    data class Failure(val code: String, val message: String) : SolveOutcome
}

/**
 * End-to-end solve orchestration used by import/editor flows.
 * Mock or remote solver is selected by DI; this layer always validates + verifies.
 */
@Singleton
class SolutionPipeline @Inject constructor(
    private val aiSolver: AiSolver,
    private val mathVerifier: MathVerifier,
    private val usageTracker: UsageTracker,
) {
    suspend fun solve(
        documentText: String,
        subjectHint: String? = null,
        languageHint: String? = null,
        pageEstimate: Int = 1,
        requestKey: String? = null,
    ): SolveOutcome {
        val text = documentText.trim()
        if (text.isBlank()) {
            return SolveOutcome.Failure("empty", "No exercise text to solve.")
        }
        if (text.length < 3) {
            return SolveOutcome.Failure("incomplete", "Question looks incomplete.")
        }

        val pages = pageEstimate.coerceIn(1, 20)
        val key = requestKey ?: "solve-${text.hashCode()}-${pages}"
        if (!usageTracker.canConsume(pages)) {
            return SolveOutcome.Failure(
                "quota",
                "Not enough page allowance remaining (${usageTracker.pagesRemaining()} left).",
            )
        }

        // Duplicate protection: if the same key already succeeded, return cached result.
        usageTracker.cachedSuccess(key)?.let { cached ->
            return SolveOutcome.Success(cached, pagesCharged = 0)
        }

        val raw = try {
            aiSolver.analyzeAndSolve(text, subjectHint, languageHint)
        } catch (ex: AiRemoteException) {
            usageTracker.recordFailure(key, ex.code)
            return SolveOutcome.Failure(ex.code, ex.message)
        } catch (ex: Exception) {
            usageTracker.recordFailure(key, "unexpected")
            return SolveOutcome.Failure("unexpected", ex.message ?: "Solve failed")
        }

        val validated = SolutionDocumentValidator.validate(raw)
        if (!validated.isValid || validated.document == null) {
            usageTracker.recordFailure(key, "invalid_schema")
            return SolveOutcome.Failure(
                "invalid_schema",
                validated.errors.joinToString("; ").ifBlank { "Invalid AI response" },
            )
        }

        val enriched = enrichWithVerification(validated.document)
        if (!usageTracker.tryConsume(pages, key, enriched)) {
            return SolveOutcome.Failure("quota", "Usage deduction failed (duplicate or exhausted).")
        }
        return SolveOutcome.Success(enriched, pagesCharged = pages)
    }

    private fun enrichWithVerification(doc: SolutionDocument): SolutionDocument {
        val exercises = doc.exercises.map { ex ->
            val existing = ex.verification
            if (existing != null && existing.verified) return@map ex
            val checked = mathVerifier.verifyLinearSolution(
                question = ex.recognizedQuestion,
                claimedResult = ex.finalResult.ifBlank { ex.finalMathLatex.orEmpty() },
            )
            ex.copy(verification = checked)
        }
        return doc.copy(exercises = exercises)
    }
}
