package com.handscript.app.ai

import com.handscript.app.ai.mock.MockAiSolver
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class MockAiSolverTest {

    private val solver = MockAiSolver()

    @Test
    fun analyzeAndSolve_linearEquation() = runTest {
        val doc = solver.analyzeAndSolve("Solve for x: 2x + 4 = 10")
        assertThat(doc.exercises).isNotEmpty()
        assertThat(doc.exercises.first().finalResult).contains("3")
        assertThat(doc.exercises.first().verification?.verified).isTrue()
    }

    @Test
    fun analyzeAndSolve_handlesMultipleBlocks() = runTest {
        val doc = solver.analyzeAndSolve("2x+4=10\n\n3+5")
        assertThat(doc.exercises.size).isAtLeast(2)
    }
}
