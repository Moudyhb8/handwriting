package com.handscript.app.data

import com.handscript.app.ai.model.ExerciseSolution
import com.handscript.app.ai.model.SolutionDocument
import com.handscript.app.ai.model.SolutionStep
import com.handscript.app.data.model.DocumentContent
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DocumentContentTest {

    @Test
    fun roundTripJson() {
        val original = DocumentContent(
            title = "Demo",
            body = "step",
            mathLatex = "x=1",
            pageBackground = "SQUARED",
            pageSize = "LETTER",
        )
        val restored = DocumentContent.fromJson(original.toJson())
        assertThat(restored.title).isEqualTo("Demo")
        assertThat(restored.pageSize).isEqualTo("LETTER")
        assertThat(restored.mathLatex).isEqualTo("x=1")
    }

    @Test
    fun fromLegacyMapJson() {
        val legacy = """{"title":"Old","body":"notes","mathLatex":"1+1"}"""
        val content = DocumentContent.fromJson(legacy)
        assertThat(content.title).isEqualTo("Old")
        assertThat(content.body).isEqualTo("notes")
    }

    @Test
    fun fromSolutionBuildsEditableBody() {
        val solution = SolutionDocument(
            documentId = "d1",
            exercises = listOf(
                ExerciseSolution(
                    exerciseId = "e1",
                    recognizedQuestion = "2x+4=10",
                    steps = listOf(
                        SolutionStep(1, "Subtract 4", "2x=6"),
                        SolutionStep(2, "Divide", "x=3"),
                    ),
                    finalResult = "x=3",
                    finalMathLatex = "x=3",
                )
            )
        )
        val content = DocumentContent.fromSolution(solution)
        assertThat(content.body).contains("Subtract 4")
        assertThat(content.mathLatex).isEqualTo("x=3")
        assertThat(content.solution).isNotNull()
    }
}
