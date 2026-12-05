package com.handscript.app.presentation.screens.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.handscript.app.presentation.components.HandwritingPreviewCanvas

@Composable
fun DocumentEditorScreen(
    onExport: (documentId: String?) -> Unit,
    onBack: () -> Unit,
    viewModel: DocumentEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Document editor", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Structured content stays editable and separate from rendered handwriting. Changes autosave locally.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = state.title,
            onValueChange = viewModel::updateTitle,
            label = { Text("Title") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.body,
            onValueChange = viewModel::updateBody,
            label = { Text("Solution / notes") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 6,
        )
        OutlinedTextField(
            value = state.mathLatex,
            onValueChange = viewModel::updateMath,
            label = { Text("Math (LaTeX subset)") },
            modifier = Modifier.fillMaxWidth(),
        )

        Text("Page layout", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("A4", "LETTER").forEach { size ->
                FilterChip(
                    selected = state.pageSize == size,
                    onClick = { viewModel.updatePageSize(size) },
                    label = { Text(size) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("BLANK", "LINED", "SQUARED", "DOTTED").forEach { bg ->
                FilterChip(
                    selected = state.pageBackground == bg,
                    onClick = { viewModel.updatePageBackground(bg) },
                    label = { Text(bg.lowercase().replaceFirstChar { it.titlecase() }) },
                )
            }
        }
        if (state.profileName != null) {
            Text("Handwriting profile: ${state.profileName}", style = MaterialTheme.typography.labelLarge)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { viewModel.save(manual = true) }, enabled = !state.isBusy) {
                Text("Save")
            }
            OutlinedButton(onClick = { viewModel.undo() }, enabled = state.canUndo) { Text("Undo") }
            OutlinedButton(onClick = { viewModel.redo() }, enabled = state.canRedo) { Text("Redo") }
        }
        Button(
            onClick = { viewModel.solveFromExtractedOrBody() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isBusy,
        ) { Text("Solve / refresh AI solution") }
        Button(
            onClick = { viewModel.renderPreview() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isBusy,
        ) {
            Text("Render handwriting preview")
        }

        HandwritingPreviewCanvas(
            strokes = state.previewStrokes,
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp),
        )

        if (state.statusMessage != null) {
            Text(state.statusMessage!!)
        }

        Button(
            onClick = { onExport(state.documentId) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Export PDF") }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back") }
    }
}
