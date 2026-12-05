package com.handscript.app.presentation.screens.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.handscript.app.ai.SolutionPipeline
import com.handscript.app.ai.SolveOutcome
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.data.repository.DocumentRepository
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.model.Stroke
import com.handscript.app.handwriting.render.HandwritingEngine
import com.handscript.app.handwriting.render.PageBackground
import com.handscript.app.handwriting.render.PageConfig
import com.handscript.app.handwriting.render.RenderConfig
import com.handscript.app.handwriting.storage.HandwritingProfileStore
import com.handscript.app.math.layout.MathLayoutEngine
import com.handscript.app.math.parser.LatexMathParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditorState(
    val documentId: String? = null,
    val title: String = "Untitled solution",
    val body: String = "",
    val mathLatex: String = "",
    val extractedText: String = "",
    val previewStrokes: List<Stroke> = emptyList(),
    val statusMessage: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isBusy: Boolean = false,
    val pageBackground: String = "LINED",
    val pageSize: String = "A4",
    val profileName: String? = null,
    val autosaveEnabled: Boolean = true,
)

@HiltViewModel
class DocumentEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val documents: DocumentRepository,
    private val profiles: HandwritingProfileStore,
    private val engine: HandwritingEngine,
    private val mathLayout: MathLayoutEngine,
    private val latexParser: LatexMathParser,
    private val solutionPipeline: SolutionPipeline,
) : ViewModel() {

    private val undoStack = ArrayDeque<Triple<String, String, String>>()
    private val redoStack = ArrayDeque<Triple<String, String, String>>()
    private var autosaveJob: Job? = null

    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    init {
        val documentId = savedStateHandle.get<String>("documentId")
            ?.takeIf { it.isNotBlank() && it != "new" }
        viewModelScope.launch {
            profiles.loadAll()
            if (documentId != null) {
                loadDocument(documentId)
            } else {
                _state.update {
                    it.copy(
                        body = "1) Subtract 4 from both sides.\n2) Divide by 2.\nFinal: x = 3",
                        mathLatex = "2x+4=10",
                        profileName = profiles.activeProfile()?.name,
                    )
                }
            }
        }
    }

    fun loadDocument(id: String) {
        viewModelScope.launch {
            val entity = documents.get(id)
            if (entity == null) {
                _state.update { it.copy(statusMessage = "Document not found") }
                return@launch
            }
            val content = DocumentContent.fromJson(entity.contentJson)
            undoStack.clear()
            redoStack.clear()
            _state.update {
                it.copy(
                    documentId = entity.id,
                    title = content.title.ifBlank { entity.title },
                    body = content.body,
                    mathLatex = content.mathLatex,
                    extractedText = content.extractedText.orEmpty(),
                    pageBackground = content.pageBackground,
                    pageSize = content.pageSize,
                    profileName = profiles.activeProfile()?.name,
                    canUndo = false,
                    canRedo = false,
                    statusMessage = "Loaded local document",
                )
            }
        }
    }

    fun updateTitle(value: String) {
        pushUndo()
        _state.update { it.copy(title = value) }
        scheduleAutosave()
    }

    fun updateBody(value: String) {
        pushUndo()
        _state.update { it.copy(body = value) }
        scheduleAutosave()
    }

    fun updateMath(value: String) {
        pushUndo()
        _state.update { it.copy(mathLatex = value) }
        scheduleAutosave()
    }

    fun updatePageBackground(value: String) {
        _state.update { it.copy(pageBackground = value) }
        scheduleAutosave()
    }

    fun updatePageSize(value: String) {
        _state.update { it.copy(pageSize = value) }
        scheduleAutosave()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = Triple(_state.value.title, _state.value.body, _state.value.mathLatex)
        redoStack.addLast(current)
        val prev = undoStack.removeLast()
        _state.update {
            it.copy(
                title = prev.first,
                body = prev.second,
                mathLatex = prev.third,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = Triple(_state.value.title, _state.value.body, _state.value.mathLatex)
        undoStack.addLast(current)
        val next = redoStack.removeLast()
        _state.update {
            it.copy(
                title = next.first,
                body = next.second,
                mathLatex = next.third,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    fun save(manual: Boolean = true) {
        viewModelScope.launch {
            persist(manual)
        }
    }

    fun solveFromExtractedOrBody() {
        viewModelScope.launch {
            val text = _state.value.extractedText
                .ifBlank { _state.value.mathLatex }
                .ifBlank { _state.value.body }
            _state.update { it.copy(isBusy = true, statusMessage = "Solving…") }
            when (
                val outcome = solutionPipeline.solve(
                    documentText = text,
                    pageEstimate = 1,
                    requestKey = "editor-${_state.value.documentId ?: "new"}-${text.hashCode()}",
                )
            ) {
                is SolveOutcome.Success -> {
                    val content = DocumentContent.fromSolution(outcome.document, _state.value.title)
                    pushUndo()
                    _state.update {
                        it.copy(
                            title = content.title,
                            body = content.body,
                            mathLatex = content.mathLatex,
                            extractedText = content.extractedText.orEmpty(),
                            isBusy = false,
                            statusMessage = if (outcome.pagesCharged > 0) {
                                "Solution ready (−${outcome.pagesCharged} page)"
                            } else {
                                "Solution ready (cached)"
                            },
                        )
                    }
                    persist(manual = false)
                }
                is SolveOutcome.Failure -> {
                    _state.update {
                        it.copy(isBusy = false, statusMessage = "${outcome.code}: ${outcome.message}")
                    }
                }
            }
        }
    }

    fun renderPreview() {
        viewModelScope.launch {
            val profile = profiles.activeProfile() ?: HandwritingProfile.create("preview")
            val page = pageConfigForState()
            val config = RenderConfig(
                characterSizePx = 34f,
                seed = 99L,
                strokeWidthPx = profile.strokeThickness,
                penColorArgb = profile.stylePreferences.penColorArgb,
            )
            val textResult = engine.renderText(
                "${_state.value.title}\n\n${_state.value.body}",
                profile,
                page,
                config,
            )
            val math = runCatching { latexParser.parse(_state.value.mathLatex) }.getOrNull()
            val mathStrokes = if (math != null) {
                val y = (textResult.pages.firstOrNull()?.glyphs?.maxOfOrNull { it.bounds.maxY } ?: 80f) + 40f
                mathLayout.layout(math, profile, config, 20f, y).let { box ->
                    box.glyphs.flatMap { it.strokes } + box.structuralStrokes
                }
            } else emptyList()
            val strokes = textResult.pages.firstOrNull()?.glyphs?.flatMap { it.strokes }.orEmpty() + mathStrokes
            _state.update {
                it.copy(
                    previewStrokes = strokes,
                    profileName = profile.name,
                    statusMessage = "Preview rendered · ${profile.name}",
                )
            }
        }
    }

    fun currentContent(): DocumentContent {
        val snap = _state.value
        return DocumentContent(
            title = snap.title,
            body = snap.body,
            mathLatex = snap.mathLatex,
            extractedText = snap.extractedText.ifBlank { null },
            selectedProfileId = profiles.activeProfile()?.id,
            pageBackground = snap.pageBackground,
            pageSize = snap.pageSize,
        )
    }

    private fun scheduleAutosave() {
        if (!_state.value.autosaveEnabled) return
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(700)
            persist(manual = false)
        }
    }

    private suspend fun persist(manual: Boolean) {
        val content = currentContent().toJson()
        val existingId = _state.value.documentId
        if (existingId == null) {
            val created = documents.create(
                title = _state.value.title,
                sourceType = "manual",
                contentJson = content,
                handwritingProfileId = profiles.activeProfile()?.id,
            )
            _state.update {
                it.copy(
                    documentId = created.id,
                    statusMessage = if (manual) "Saved locally" else "Autosaved",
                )
            }
        } else {
            documents.saveContent(existingId, content)
            documents.updateTitle(existingId, _state.value.title)
            _state.update {
                it.copy(statusMessage = if (manual) "Updated local document" else "Autosaved")
            }
        }
    }

    private fun pageConfigForState(): PageConfig {
        val base = if (_state.value.pageSize == "LETTER") PageConfig.letter() else PageConfig.a4()
        val bg = runCatching { PageBackground.valueOf(_state.value.pageBackground) }
            .getOrDefault(PageBackground.LINED)
        return base.copy(background = bg)
    }

    private fun pushUndo() {
        undoStack.addLast(Triple(_state.value.title, _state.value.body, _state.value.mathLatex))
        if (undoStack.size > 40) undoStack.removeFirst()
        redoStack.clear()
        _state.update { it.copy(canUndo = true, canRedo = false) }
    }
}
