package com.handscript.app.presentation.screens.handwriting

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.handscript.app.handwriting.capture.StrokeRecorder
import com.handscript.app.handwriting.model.OnboardingCharset
import com.handscript.app.presentation.components.HandwritingPreviewCanvas
import com.handscript.app.presentation.components.StrokeCaptureCanvas
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HandwritingHubScreen(
    onCreateProfile: () -> Unit,
    onCapture: (Char) -> Unit,
    onPreview: () -> Unit,
    viewModel: HandwritingViewModel = hiltViewModel(),
) {
    val profiles by viewModel.profiles.collectAsState()
    val active by viewModel.activeProfile.collectAsState()
    val quickMissing = remember(active) {
        active?.missingCharacters(OnboardingCharset.QUICK_START).orEmpty()
    }
    val coreMissing = remember(active) {
        active?.missingCharacters(OnboardingCharset.CORE).orEmpty()
    }
    val quickProgress = remember(active) {
        val total = OnboardingCharset.QUICK_START.size.toFloat()
        val done = total - quickMissing.size
        if (total <= 0f) 0f else (done / total).coerceIn(0f, 1f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Handwriting profiles", style = MaterialTheme.typography.headlineMedium)
        if (profiles.isEmpty()) {
            Text("No profiles yet. Capture a quick-start set to unlock personalized rendering.")
            Button(onClick = onCreateProfile) { Text("Create profile") }
        } else {
            profiles.forEach { profile ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setActive(profile.id) }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(profile.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${profile.coveredCharacterCount()} characters · ${if (profile.id == active?.id) "active" else "tap to activate"}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (profile.id == active?.id) {
                        TextButtonDelete { viewModel.deleteActive() }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPreview) { Text("Preview") }
                OutlinedButton(onClick = onCreateProfile) { Text("New profile") }
            }
        }

        if (active != null) {
            Text("Quick-start progress", style = MaterialTheme.typography.titleLarge)
            LinearProgressIndicator(
                progress = { quickProgress },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "${(quickProgress * 100).toInt()}% of quick-start characters · ${quickMissing.size} remaining",
                style = MaterialTheme.typography.bodyLarge,
            )
            if (quickMissing.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickMissing.take(24).forEach { ch ->
                        AssistChip(
                            onClick = { onCapture(ch) },
                            label = { Text(ch.toString()) },
                        )
                    }
                }
                Button(
                    onClick = { onCapture(quickMissing.first()) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Continue quick start (${quickMissing.first()})") }
            } else {
                Text("Quick start complete. Expand the full set when you want denser coverage.")
            }

            if (coreMissing.isNotEmpty()) {
                Text("Missing core characters", style = MaterialTheme.typography.titleLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    coreMissing.take(40).forEach { ch ->
                        AssistChip(
                            onClick = { onCapture(ch) },
                            label = { Text(ch.toString()) },
                        )
                    }
                }
            }

            Text("Capture groups", style = MaterialTheme.typography.titleLarge)
            OnboardingCharset.GROUPS.forEach { group ->
                val groupMissing = group.characters.count { !active!!.hasCharacter(it) }
                Text(
                    "${group.title} · ${group.characters.size - groupMissing}/${group.characters.size}",
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    group.characters.forEach { ch ->
                        val has = active!!.hasCharacter(ch)
                        val variants = active!!.variantsFor(ch).size
                        FilterChip(
                            selected = has,
                            onClick = { onCapture(ch) },
                            label = {
                                Text(if (variants > 1) "$ch×$variants" else ch.toString())
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TextButtonDelete(onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) { Text("Delete") }
}

@Composable
fun ProfileCreateScreen(
    onDone: () -> Unit,
    onCapture: (Char) -> Unit,
    viewModel: HandwritingViewModel = hiltViewModel(),
) {
    var name by remember { mutableStateOf("My handwriting") }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("New handwriting profile", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Profile name") },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "Start with a short quick-start set (letters, digits, basic operators). You can expand later. Finger and stylus both work; pressure is recorded when available.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Button(
            onClick = {
                scope.launch {
                    viewModel.createProfile(name.ifBlank { "My handwriting" })
                    onCapture(OnboardingCharset.QUICK_START.first())
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Create and start quick capture")
        }
        OutlinedButton(
            onClick = {
                scope.launch {
                    viewModel.createProfile(name.ifBlank { "My handwriting" })
                    onDone()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Create empty profile")
        }
        OutlinedButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
            Text("Skip for now")
        }
    }
}

@Composable
fun CharacterCaptureScreen(
    character: Char,
    onDone: () -> Unit,
    onContinueNext: (Char) -> Unit = {},
    viewModel: HandwritingViewModel = hiltViewModel(),
) {
    val recorder = remember { StrokeRecorder() }
    val strokes by recorder.strokes.collectAsState()
    val active by viewModel.activeProfile.collectAsState()
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("Draw the character naturally on the pad") }
    val existingVariants = active?.variantsFor(character)?.size ?: 0
    val livePreview by viewModel.liveCapturePreview.collectAsState()

    LaunchedEffect(strokes) {
        if (strokes.isNotEmpty()) {
            viewModel.updateLiveCapturePreview(character, strokes)
        }
    }

    val nextMissing = remember(active, character) {
        val missing = active?.missingCharacters(OnboardingCharset.QUICK_START).orEmpty()
        missing.firstOrNull { it != character } ?: missing.firstOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Capture “$character”", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Reference: write a clear “$character”. Existing variants: $existingVariants/5. Save multiple variants for natural variation.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        StrokeCaptureCanvas(
            recorder = recorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
            guideCharacter = character,
        )
        if (livePreview.isNotEmpty()) {
            Text("Normalized preview", style = MaterialTheme.typography.labelLarge)
            HandwritingPreviewCanvas(
                strokes = livePreview,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp),
            )
        }
        Text(status, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { recorder.undoLastStroke() }) { Text("Undo stroke") }
            OutlinedButton(onClick = { recorder.clear(); viewModel.clearLiveCapturePreview() }) {
                Text("Clear")
            }
            Button(
                onClick = {
                    if (strokes.isEmpty()) {
                        status = "Draw at least one stroke first"
                        return@Button
                    }
                    scope.launch {
                        val ok = viewModel.saveGlyph(character, recorder.snapshot())
                        status = if (ok) "Saved variant for $character" else "No active profile"
                        if (ok) {
                            recorder.clear()
                            viewModel.clearLiveCapturePreview()
                            val next = nextMissing
                            if (next != null) onContinueNext(next) else onDone()
                        }
                    }
                },
            ) { Text("Save") }
        }
        if (nextMissing != null) {
            OutlinedButton(
                onClick = { onContinueNext(nextMissing) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Skip to next missing (${nextMissing})") }
        }
        OutlinedButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
            Text("Done for now")
        }
    }
}

@Composable
fun HandwritingPreviewScreen(
    onExport: () -> Unit,
    onBack: () -> Unit,
    viewModel: HandwritingViewModel = hiltViewModel(),
) {
    val previewStrokes by viewModel.previewStrokes.collectAsState()
    var text by remember {
        mutableStateOf(
            "Hello from HandScript.\n" +
                "Solve: 2x + 4 = 10\n" +
                "Numbers 0123456789"
        )
    }
    var size by remember { mutableFloatStateOf(40f) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Handwriting preview", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Sample text") },
            minLines = 3,
        )
        Text("Character size: ${size.toInt()}px")
        Slider(value = size, onValueChange = { size = it }, valueRange = 24f..72f)
        Button(
            onClick = { scope.launch { viewModel.renderPreview(text, size) } },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Render") }
        HandwritingPreviewCanvas(
            strokes = previewStrokes,
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .weight(1f, fill = false),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onExport) { Text("Export PDF") }
            OutlinedButton(onClick = onBack) { Text("Back") }
        }
    }
}
