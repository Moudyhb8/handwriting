package com.handscript.app.presentation.screens.camera

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.handscript.app.ai.SolutionPipeline
import com.handscript.app.ai.SolveOutcome
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.data.repository.DocumentRepository
import com.handscript.app.document.importer.DocumentImporter
import com.handscript.app.handwriting.storage.HandwritingProfileStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CameraScanState(
    val status: String = "Capture or pick an exercise image/PDF.",
    val documentId: String? = null,
    val extractedText: String = "",
    val confirmedText: String = "",
    val isBusy: Boolean = false,
    val readyForSolve: Boolean = false,
)

@HiltViewModel
class CameraScanViewModel @Inject constructor(
    private val importer: DocumentImporter,
    private val documents: DocumentRepository,
    private val solutionPipeline: SolutionPipeline,
    private val profiles: HandwritingProfileStore,
) : ViewModel() {

    private val _state = MutableStateFlow(CameraScanState())
    val state: StateFlow<CameraScanState> = _state.asStateFlow()

    suspend fun importUri(uri: Uri, mimeType: String?): String {
        return runCatching {
            val imported = importer.import(uri, mimeType)
            val placeholderText = imported.extractedText
                ?.takeIf { it.isNotBlank() }
                ?: "Review and type the exercise text from the imported document, then tap Solve."
            val content = DocumentContent(
                title = "Imported exercise",
                body = "",
                extractedText = imported.extractedText,
                sourceUri = uri.toString(),
                sourceMimeType = imported.mimeType,
                pageCount = imported.pageCount,
                selectedProfileId = profiles.activeProfile()?.id,
            )
            val entity = documents.create(
                title = content.title,
                sourceType = when {
                    imported.mimeType == "application/pdf" -> "pdf"
                    else -> "image"
                },
                contentJson = content.toJson(),
                handwritingProfileId = profiles.activeProfile()?.id,
            )
            _state.update {
                it.copy(
                    documentId = entity.id,
                    extractedText = imported.extractedText.orEmpty(),
                    confirmedText = placeholderText,
                    readyForSolve = true,
                    status = "Imported ${imported.pageCount} page(s). Confirm the question text before solving.",
                )
            }
            _state.value.status
        }.getOrElse { err ->
            val message = "Import failed: ${err.message}"
            _state.update { it.copy(status = message, readyForSolve = false) }
            message
        }
    }

    fun updateConfirmedText(value: String) {
        _state.update { it.copy(confirmedText = value) }
    }

    fun solveConfirmed(onOpened: (documentId: String) -> Unit) {
        viewModelScope.launch {
            val text = _state.value.confirmedText.trim()
            val docId = _state.value.documentId
            if (docId == null) {
                _state.update { it.copy(status = "Import a document first") }
                return@launch
            }
            _state.update { it.copy(isBusy = true, status = "Solving…") }
            when (
                val outcome = solutionPipeline.solve(
                    documentText = text,
                    pageEstimate = 1,
                    requestKey = "import-$docId-${text.hashCode()}",
                )
            ) {
                is SolveOutcome.Success -> {
                    val content = DocumentContent.fromSolution(outcome.document, "Imported exercise")
                        .copy(
                            sourceUri = DocumentContent.fromJson(
                                documents.get(docId)?.contentJson.orEmpty()
                            ).sourceUri,
                            sourceMimeType = DocumentContent.fromJson(
                                documents.get(docId)?.contentJson.orEmpty()
                            ).sourceMimeType,
                            extractedText = text,
                            selectedProfileId = profiles.activeProfile()?.id,
                        )
                    documents.saveContent(docId, content.toJson(), status = "solved")
                    documents.updateTitle(docId, content.title)
                    _state.update {
                        it.copy(
                            isBusy = false,
                            status = "Solution ready",
                        )
                    }
                    onOpened(docId)
                }
                is SolveOutcome.Failure -> {
                    // Still open editor with confirmed text for manual work.
                    val existing = documents.get(docId)?.contentJson.orEmpty()
                    val base = DocumentContent.fromJson(existing).copy(
                        extractedText = text,
                        body = text,
                        title = "Imported exercise",
                    )
                    documents.saveContent(docId, base.toJson(), status = "draft")
                    _state.update {
                        it.copy(
                            isBusy = false,
                            status = "${outcome.code}: ${outcome.message}",
                        )
                    }
                    onOpened(docId)
                }
            }
        }
    }

    fun openWithoutSolve(onOpened: (documentId: String) -> Unit) {
        val docId = _state.value.documentId ?: return
        viewModelScope.launch {
            val text = _state.value.confirmedText.trim()
            if (text.isNotBlank()) {
                val existing = documents.get(docId)?.contentJson.orEmpty()
                val base = DocumentContent.fromJson(existing).copy(
                    extractedText = text,
                    body = text,
                )
                documents.saveContent(docId, base.toJson())
            }
            onOpened(docId)
        }
    }
}
