package com.handscript.app.presentation.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.handscript.app.BuildConfig

@Composable
fun SettingsScreen(
    onLogin: () -> Unit = {},
    onSubscription: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val session by viewModel.session.collectAsState()
    val usage by viewModel.usage.collectAsState()
    val status by viewModel.status.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        Text("Mock AI: ${BuildConfig.USE_MOCK_AI}")
        Text(
            "Supabase configured: ${BuildConfig.SUPABASE_URL.isNotBlank()}",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            "Pages remaining: ${usage.pagesRemaining}/${usage.monthlyAllowance} (${usage.entitlement})",
            style = MaterialTheme.typography.bodyLarge,
        )
        if (session != null) {
            Text("Signed in as ${session!!.email}", style = MaterialTheme.typography.titleMedium)
        }

        OutlinedButton(onClick = onLogin, modifier = Modifier.fillMaxWidth()) {
            Text(if (session == null) "Account / sign in" else "Account")
        }
        OutlinedButton(onClick = onSubscription, modifier = Modifier.fillMaxWidth()) {
            Text("Subscription")
        }
        if (session != null) {
            OutlinedButton(
                onClick = { viewModel.signOut() },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Sign out") }
        }
        OutlinedButton(
            onClick = { viewModel.deleteLocalData() },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Clear local account session") }

        if (status != null) {
            Text(status!!, color = MaterialTheme.colorScheme.primary)
        }

        Text("Educational transparency", style = MaterialTheme.typography.titleLarge)
        Text(
            "AI-generated solutions can contain errors. Generated handwriting is digitally synthesized from your captured strokes. Use this app for learning support and revision; follow your institution's academic integrity rules.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text("Privacy", style = MaterialTheme.typography.titleLarge)
        Text(
            "Handwriting profiles and documents stay on-device by default. Cloud sync and AI processing require Supabase/OpenAI configuration and will be disclosed before upload.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text("Data deletion", style = MaterialTheme.typography.titleLarge)
        Text(
            "Delete handwriting profiles in the Handwriting hub. Clear local session here. Cloud account + data deletion uses the delete_user_data SQL helper once Supabase auth is configured.",
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
