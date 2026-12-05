package com.handscript.app.ai

import com.handscript.app.ai.model.SolutionDocument

interface AiSolver {
    suspend fun analyzeAndSolve(
        documentText: String,
        subjectHint: String? = null,
        languageHint: String? = null,
    ): SolutionDocument
}
