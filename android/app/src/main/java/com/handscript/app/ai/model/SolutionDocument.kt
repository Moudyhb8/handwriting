package com.handscript.app.ai.model

import kotlinx.serialization.Serializable

@Serializable
data class SolutionDocument(
    val schemaVersion: Int = 1,
    val documentId: String,
    val detectedLanguage: String = "en",
    val subject: String = "mathematics",
    val exercises: List<ExerciseSolution> = emptyList(),
    val warnings: List<String> = emptyList(),
    val cloudRunId: String = "",
    // The local request owns this option. Older solutions use the normal working mode.
    val answerMode: String = "working",
)

@Serializable
data class ExerciseSolution(
    val exerciseId: String,
    val recognizedQuestion: String,
    val assumptions: List<String> = emptyList(),
    val steps: List<SolutionStep> = emptyList(),
    val finalResult: String = "",
    val finalMathLatex: String? = null,
    val verification: VerificationInfo? = null,
    val uncertainty: String? = null,
    val warnings: List<String> = emptyList(),
    val sourcePage: Int = 1,
    val table: List<List<String>> = emptyList(),
)

@Serializable
data class SolutionStep(
    val stepNumber: Int,
    val explanation: String,
    val mathLatex: String? = null,
)

@Serializable
data class VerificationInfo(
    val verified: Boolean,
    val method: String,
    val details: String = "",
)
