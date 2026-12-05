package com.handscript.app.presentation.screens.export

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun ExportPreviewScreen(
    documentId: String? = null,
    onBack: () -> Unit,
    viewModel: ExportViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("PDF export", style = MaterialTheme.typography.headlineMedium)
        Text(
            if (documentId.isNullOrBlank()) {
                "Renders a demo A4 page with personalized handwriting and exports a PDF."
            } else {
                "Exports the selected document using the active handwriting profile."
            },
            style = MaterialTheme.typography.bodyLarge,
        )

        when (val s = state) {
            ExportUiState.Idle -> {
                Button(
                    onClick = { viewModel.export() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (documentId.isNullOrBlank()) "Generate A4 PDF" else "Export document PDF") }
            }
            ExportUiState.Working -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                Text("Composing page…")
            }
            is ExportUiState.Success -> {
                Text("Exported ${s.pageCount} page(s) to:\n${s.file.absolutePath}")
                if (s.missing.isNotEmpty()) {
                    Text(
                        "Fallback glyphs used for: ${s.missing.joinToString()}",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Button(
                    onClick = {
                        val uri = FileProvider.getUriForFile(
                            context,
                            context.packageName + ".fileprovider",
                            s.file,
                        )
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(share, "Share handwritten PDF"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Share PDF") }
                OutlinedButton(
                    onClick = { viewModel.export() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Export again") }
            }
            is ExportUiState.Error -> {
                Text(s.message, color = MaterialTheme.colorScheme.error)
                Button(onClick = { viewModel.export() }) { Text("Retry") }
            }
        }

        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }
    }
}
