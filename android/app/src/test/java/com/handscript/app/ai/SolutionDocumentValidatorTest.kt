package com.handscript.app.ai

import com.handscript.app.ai.model.ExerciseSolution
import com.handscript.app.ai.model.SolutionDocument
import com.handscript.app.ai.model.SolutionStep
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SolutionDocumentValidatorTest {

    @Test
    fun validate_acceptsWellFormedDocument() {
        val result = SolutionDocumentValidator.validate(
            SolutionDocument(
                documentId = "doc-1",
                exercises = listOf(
                    ExerciseSolution(
                        exerciseId = "ex-1",
                        recognizedQuestion = "Solve 2x+4=10",
                        steps = listOf(SolutionStep(1, "Subtract 4", "2x=6")),
                        finalResult = "x=3",
                    )
                )
            )
        )
        assertThat(result.isValid).isTrue()
        assertThat(result.document!!.exercises).hasSize(1)
    }

    @Test
    fun validate_rejectsEmptyExercises() {
        val result = SolutionDocumentValidator.validate(
            SolutionDocument(documentId = "doc-1", exercises = emptyList())
        )
        assertThat(result.isValid).isFalse()
        assertThat(result.errors.joinToString()).contains("exercises")
    }

    @Test
    fun validate_rejectsBlankStepExplanation() {
        val result = SolutionDocumentValidator.validate(
            SolutionDocument(
                documentId = "doc-1",
                exercises = listOf(
                    ExerciseSolution(
                        exerciseId = "ex-1",
                        recognizedQuestion = "Q",
                        steps = listOf(SolutionStep(1, "  ", null)),
                    )
                )
            )
        )
        assertThat(result.isValid).isFalse()
    }
}
