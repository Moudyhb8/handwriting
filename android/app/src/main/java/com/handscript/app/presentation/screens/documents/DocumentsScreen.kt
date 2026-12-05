package com.handscript.app.presentation.screens.documents

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun DocumentsScreen(
    onExportDocument: (String?) -> Unit,
    onOpenEditor: (String?) -> Unit,
    onScan: () -> Unit,
    viewModel: DocumentsViewModel = hiltViewModel(),
) {
    val docs by viewModel.documents.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Documents", style = MaterialTheme.typography.headlineMedium)
        Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) { Text("Scan / import") }
        OutlinedButton(onClick = { onOpenEditor(null) }, modifier = Modifier.fillMaxWidth()) {
            Text("New document")
        }
        OutlinedButton(onClick = { onExportDocument(null) }, modifier = Modifier.fillMaxWidth()) {
            Text("Generate demo handwritten PDF")
        }

        if (docs.isEmpty()) {
            Text(
                "No saved documents yet. Import an exercise or create one in the editor.",
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(docs, key = { it.id }) { doc ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenEditor(doc.id) }
                            .padding(vertical = 8.dp),
                    ) {
                        Text(doc.title, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${doc.sourceType} · ${doc.status}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row {
                            TextButton(onClick = { onOpenEditor(doc.id) }) { Text("Open") }
                            TextButton(onClick = { onExportDocument(doc.id) }) { Text("Export") }
                            TextButton(onClick = { viewModel.delete(doc.id) }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }
}
