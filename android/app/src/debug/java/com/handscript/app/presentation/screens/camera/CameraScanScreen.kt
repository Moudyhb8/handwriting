package com.handscript.app.presentation.screens.camera

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun CameraScanScreen(
    onImported: (documentId: String) -> Unit,
    onBack: () -> Unit,
    viewModel: CameraScanViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.state.collectAsState()
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            photoUri?.let { uri ->
                scope.launch { viewModel.importUri(uri, "image/jpeg") }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val file = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            photoUri = uri
            takePicture.launch(uri)
        }
    }

    val pickMedia = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val type = context.contentResolver.getType(uri)
                viewModel.importUri(uri, type)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Scan / import", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Import an exercise, confirm the recognized text, then solve. Cloud AI uses the secure backend when configured; otherwise the local mock solver is used for development.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Button(
            onClick = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    val file = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
                    val uri = FileProvider.getUriForFile(
                        context,
                        context.packageName + ".fileprovider",
                        file,
                    )
                    photoUri = uri
                    takePicture.launch(uri)
                } else {
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isBusy,
        ) { Text("Open camera") }

        OutlinedButton(
            onClick = { pickMedia.launch(arrayOf("image/*", "application/pdf")) },
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isBusy,
        ) { Text("Pick image or PDF") }

        if (state.readyForSolve) {
            OutlinedTextField(
                value = state.confirmedText,
                onValueChange = viewModel::updateConfirmedText,
                label = { Text("Confirm exercise text") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
            )
            Button(
                onClick = { viewModel.solveConfirmed(onImported) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isBusy && state.confirmedText.isNotBlank(),
            ) { Text("Solve with AI") }
            OutlinedButton(
                onClick = { viewModel.openWithoutSolve(onImported) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isBusy,
            ) { Text("Open in editor without solving") }
        }

        if (state.isBusy) {
            CircularProgressIndicator()
        }
        Text(state.status)
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back") }
    }
}
