package com.handscript.app.ai

import com.handscript.app.ai.model.ExerciseSolution
import com.handscript.app.ai.model.SolutionDocument
import com.handscript.app.ai.model.SolutionStep
import java.util.UUID

/**
 * Strict structural validation for AI solver output.
 * Rejects empty documents and normalizes soft-missing fields where safe.
 */
object SolutionDocumentValidator {

    data class ValidationResult(
        val document: SolutionDocument?,
        val errors: List<String>,
    ) {
        val isValid: Boolean get() = document != null && errors.isEmpty()
    }

    fun validate(raw: SolutionDocument): ValidationResult {
        val errors = mutableListOf<String>()
        if (raw.schemaVersion < 1) errors += "schemaVersion must be >= 1"
        if (raw.exercises.isEmpty()) errors += "exercises must not be empty"

        val normalizedExercises = raw.exercises.mapIndexed { index, ex ->
            normalizeExercise(ex, index, errors)
        }

        if (errors.isNotEmpty()) {
            return ValidationResult(null, errors)
        }

        return ValidationResult(
            document = raw.copy(
                documentId = raw.documentId.ifBlank { UUID.randomUUID().toString() },
                detectedLanguage = raw.detectedLanguage.ifBlank { "en" },
                subject = raw.subject.ifBlank { "mathematics" },
                exercises = normalizedExercises,
            ),
            errors = emptyList(),
        )
    }

    private fun normalizeExercise(
        ex: ExerciseSolution,
        index: Int,
        errors: MutableList<String>,
    ): ExerciseSolution {
        if (ex.recognizedQuestion.isBlank()) {
            errors += "exercise[$index].recognizedQuestion is blank"
        }
        if (ex.steps.isEmpty()) {
            errors += "exercise[$index].steps is empty"
        }
        val steps = ex.steps.mapIndexed { stepIndex, step ->
            if (step.explanation.isBlank()) {
                errors += "exercise[$index].steps[$stepIndex].explanation is blank"
            }
            SolutionStep(
                stepNumber = if (step.stepNumber > 0) step.stepNumber else stepIndex + 1,
                explanation = step.explanation.trimEnd(),
                mathLatex = step.mathLatex?.trim()?.ifBlank { null },
            )
        }
        return ex.copy(
            exerciseId = ex.exerciseId.ifBlank { "ex-${index + 1}" },
            recognizedQuestion = ex.recognizedQuestion.trim(),
            steps = steps,
            finalResult = ex.finalResult.trim(),
            finalMathLatex = ex.finalMathLatex?.trim()?.ifBlank { null },
        )
    }
}
