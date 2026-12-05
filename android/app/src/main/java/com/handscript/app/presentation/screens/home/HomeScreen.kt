package com.handscript.app.presentation.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
fun HomeScreen(
    onCreateHandwriting: () -> Unit,
    onOpenHandwriting: () -> Unit,
    onPreview: () -> Unit,
    onExport: () -> Unit,
    onDocuments: () -> Unit,
    onScan: () -> Unit,
    onEditor: () -> Unit,
    onLogin: () -> Unit,
    onSubscription: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val profile by viewModel.activeProfile.collectAsState()
    val covered by viewModel.coveredCount.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("HandScript", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Educational support with personalized handwriting rendering.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    text = profile?.name ?: "No handwriting profile",
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (profile == null) {
                        "Create a profile to render pages in your writing style."
                    } else {
                        "$covered characters captured · offline rendering ready"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (profile == null) {
                        Button(onClick = onCreateHandwriting) { Text("Create profile") }
                    } else {
                        Button(onClick = onOpenHandwriting) { Text("Manage") }
                        OutlinedButton(onClick = onPreview) { Text("Preview") }
                    }
                }
            }
        }

        Text("Quick actions", style = MaterialTheme.typography.titleLarge)
        Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) {
            Text("Scan / import exercise")
        }
        OutlinedButton(onClick = onEditor, modifier = Modifier.fillMaxWidth()) {
            Text("Open document editor")
        }
        OutlinedButton(onClick = onExport, modifier = Modifier.fillMaxWidth()) {
            Text("Render demo page & export PDF")
        }
        OutlinedButton(onClick = onDocuments, modifier = Modifier.fillMaxWidth()) {
            Text("Document library")
        }
        TextButton(onClick = onSubscription) { Text("Subscription & page allowance") }
        TextButton(onClick = onLogin) { Text("Account (optional)") }

        Text(
            text = "AI solving, cloud sync, and live subscriptions require backend configuration. Local handwriting capture, rendering, editing, and PDF export work offline.",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
