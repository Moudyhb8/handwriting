package com.handscript.app.presentation.screens.export

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.auth.AuthRepository
import com.handscript.app.data.repository.DocumentRepository
import com.handscript.app.document.pdf.PdfExporter
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.render.HandwritingEngine
import com.handscript.app.handwriting.render.PageBackground
import com.handscript.app.handwriting.render.PageConfig
import com.handscript.app.handwriting.render.RenderConfig
import com.handscript.app.handwriting.storage.HandwritingProfileStore
import com.handscript.app.math.layout.MathLayoutEngine
import com.handscript.app.math.parser.LatexMathParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data object Working : ExportUiState
    data class Success(val file: File, val pageCount: Int, val missing: List<String>) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

@HiltViewModel
class ExportViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val documents: DocumentRepository,
    private val profileStore: HandwritingProfileStore,
    private val engine: HandwritingEngine,
    private val mathLayout: MathLayoutEngine,
    private val latexParser: LatexMathParser,
    private val pdfExporter: PdfExporter,
    private val auth: AuthRepository,
) : ViewModel() {

    private val documentId: String? =
        savedStateHandle.get<String>("documentId")?.takeIf { it.isNotBlank() }

    private val _state = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val state: StateFlow<ExportUiState> = _state.asStateFlow()

    fun export() {
        val grant = auth.currentAccess() ?: return
        viewModelScope.launch {
            _state.value = ExportUiState.Working
            runCatching {
                withContext(Dispatchers.Default) {
                    val profile = profileStore.activeProfile()
                        ?: HandwritingProfile.create("Demo profile")
                    val content = if (documentId != null) {
                        documents.get(documentId)?.let { DocumentContent.fromJson(it.contentJson) }
                    } else null

                    val pageConfig = pageConfig(content)
                    val renderConfig = RenderConfig(
                        characterSizePx = 36f,
                        seed = 20260305L,
                        strokeWidthPx = profile.strokeThickness,
                        penColorArgb = profile.stylePreferences.penColorArgb,
                    )

                    val prose = if (content != null) {
                        buildString {
                            appendLine(content.title)
                            appendLine()
                            appendLine(content.body)
                            if (content.mathLatex.isNotBlank()) {
                                appendLine()
                                appendLine("Math: ${content.mathLatex}")
                            }
                        }
                    } else {
                        demoProse()
                    }

                    val textResult = engine.renderText(prose, profile, pageConfig, renderConfig)

                    val mathSource = content?.mathLatex?.takeIf { it.isNotBlank() }
                        ?: "\\frac{a+b}{c} + \\sqrt{x^2+1} = y_1"
                    val mathExpr = runCatching { latexParser.parse(mathSource) }.getOrNull()
                    val mathPages = if (mathExpr != null) {
                        mathLayout.renderToPages(
                            expressions = listOf(mathExpr),
                            profile = profile,
                            pageConfig = pageConfig,
                            renderConfig = renderConfig,
                        )
                    } else emptyList()

                    val combined = textResult.copy(
                        pages = textResult.pages + mathPages.mapIndexed { idx, page ->
                            page.copy(pageIndex = textResult.pages.size + idx)
                        }
                    )

                    check(auth.currentAccess() === grant)
                    val file = pdfExporter.export(combined, pageConfig, renderConfig)
                    if (auth.currentAccess() !== grant) {
                        file.delete()
                        error("Session ended")
                    }
                    ExportUiState.Success(
                        file = file,
                        pageCount = combined.pageCount,
                        missing = combined.missingCharacters,
                    )
                }
            }.onSuccess {
                _state.value = if (auth.currentAccess() === grant) it else ExportUiState.Idle
            }.onFailure {
                _state.value = ExportUiState.Error(it.message ?: "Export failed")
            }
        }
    }

    /** Back-compat for older call sites. */
    fun exportDemoPage() = export()

    private fun pageConfig(content: DocumentContent?): PageConfig {
        val base = if (content?.pageSize == "LETTER") PageConfig.letter() else PageConfig.a4()
        val bg = runCatching {
            PageBackground.valueOf(content?.pageBackground ?: "LINED")
        }.getOrDefault(PageBackground.LINED)
        return base.copy(background = bg)
    }

    private fun demoProse(): String = buildString {
        appendLine("HandScript demo page")
        appendLine()
        appendLine("This page was rendered with the personalized handwriting engine.")
        appendLine("No AI image model was used for the ink strokes.")
        appendLine()
        appendLine("Basic equation: 2x + 4 = 10")
        appendLine("Solution steps:")
        appendLine("1) 2x = 6")
        appendLine("2) x = 3")
        appendLine()
        appendLine("Numbers: 0123456789")
        appendLine("Operators: + - = < >")
        appendLine()
        appendLine("Fractions, integrals and matrices are composed by the math layout engine.")
    }
}
