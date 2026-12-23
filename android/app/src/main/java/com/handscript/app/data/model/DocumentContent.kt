package com.handscript.app.data.model

import com.handscript.app.ai.model.SolutionDocument
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class WritingOptions(
    val vary:Boolean=true, val movement:Boolean=true, val inkflow:Boolean=true,
    val tilt:Boolean=false, val tracking:Int=0
) {
    val rotating get()=vary && tracking==0 && !tilt
    val moving get()=movement && !tilt
    fun withTilt(on:Boolean)=copy(tilt=on,movement=movement && !on)
}

/**
 * Structured editable document kept separate from rendered handwriting strokes.
 */
@Serializable
data class DocumentContent(
    val schemaVersion: Int = 1,
    val title: String = "Untitled solution",
    val body: String = "",
    val mathLatex: String = "",
    val sourceUri: String? = null,
    val sourceMimeType: String? = null,
    val extractedText: String? = null,
    val pageCount: Int = 1,
    val solution: SolutionDocument? = null,
    val selectedProfileId: String? = null,
    val profileRevision: Long = 0,
    val seed: Long = 42,
    val sizePt: Float = 16f,
    val marginMm: Float = 18f,
    val naturalness: Float = 0f,
    val studyCards: Boolean = false,
    val pageNumbers: Boolean = true,
    val fallbackAllowed: Boolean = false,
    val pageBackground: String = "LINED",
    val pageSize: String = "A4",
    // Independent of the reflow paper. Existing PDFs keep their original background.
    val originalBackground: String = "BLANK",
    val followRuling: Boolean = true,
    val originalLayout: String? = null,
    val layerId: String? = null,
    val pageKinds: List<String> = emptyList(),
    val renderVersion: Int = 1,
    val originalScale: Float = 1f,
    val writing: WritingOptions = WritingOptions(),
    val notes: String = "",
    val newPaper: Boolean = false,
    val inkArgb: Int = 0xff1b2426.toInt(),
) {
    fun toJson(json: Json = defaultJson): String = json.encodeToString(this)

    companion object {
        val defaultJson = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun fromJson(raw: String, json: Json = defaultJson): DocumentContent =
            runCatching { json.decodeFromString<DocumentContent>(raw) }
                .getOrElse {
                    // Backward compatible with earlier map-shaped saves.
                    runCatching {
                        val map = json.decodeFromString<Map<String, String>>(raw)
                        DocumentContent(
                            title = map["title"].orEmpty().ifBlank { "Untitled solution" },
                            body = map["body"].orEmpty(),
                            mathLatex = map["mathLatex"].orEmpty(),
                            sourceUri = map["uri"],
                            sourceMimeType = map["mimeType"],
                            extractedText = map["extractedText"],
                            pageCount = map["pageCount"]?.toIntOrNull() ?: 1,
                        )
                    }.getOrElse { DocumentContent(body = raw) }
                }

        fun fromSolution(solution: SolutionDocument, title: String? = null): DocumentContent {
            val first = solution.exercises.firstOrNull()
            val body = buildString {
                solution.exercises.forEachIndexed { index, ex ->
                    if (solution.exercises.size > 1) {
                        appendLine("Exercise ${index + 1}")
                        appendLine(ex.recognizedQuestion)
                        appendLine()
                    }
                    ex.steps.forEach { step ->
                        append("${step.stepNumber}) ${step.explanation}")
                        if (!step.mathLatex.isNullOrBlank()) append("  [${step.mathLatex}]")
                        appendLine()
                    }
                    if (ex.finalResult.isNotBlank()) {
                        appendLine("Final: ${ex.finalResult}")
                    }
                    if (index < solution.exercises.lastIndex) appendLine()
                }
            }.trim()
            return DocumentContent(
                title = title ?: first?.recognizedQuestion?.take(60) ?: "AI solution",
                body = body,
                mathLatex = first?.finalMathLatex
                    ?: first?.steps?.mapNotNull { it.mathLatex }?.lastOrNull().orEmpty(),
                solution = solution,
                extractedText = first?.recognizedQuestion,
            )
        }
    }
}
