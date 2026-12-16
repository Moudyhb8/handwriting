package com.handscript.app.presentation.studio

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.handscript.app.document.sample.ScanPage

@Composable
fun ScanReview(pages: List<ScanPage>, done: (String) -> Unit) {
    var index by remember(pages) { mutableIntStateOf(0) }
    val texts = remember(pages) { pages.map { page ->
        page.lines.joinToString("\n") { it.text }
    }.toMutableStateList() }
    val current = pages[index]
    val color = MaterialTheme.colorScheme.primary
    val body = texts.joinToString("\n\n")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Detail(tr("Prüfe jede Seite. Nur der korrigierte Text geht in eine neue Kopie. Das Bild bleibt unverändert.",
            "Review each page. Only the corrected text goes into a new copy. The scan stays unchanged."))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            TextButton({ index-- }, enabled = index > 0) { Text(tr("Zurück", "Previous")) }
            Text("${index+1} / ${pages.size}")
            TextButton({ index++ }, enabled = index < pages.lastIndex) { Text(tr("Weiter", "Next")) }
        }
        Image(current.preview.asImageBitmap(), tr("Erkannte Zeilen", "Detected lines"),
            Modifier.fillMaxWidth().aspectRatio(current.width.toFloat()/current.height).drawWithContent {
                drawContent()
                for (line in current.lines) {
                    val b = line.bounds
                    val sx = size.width/current.width
                    val sy = size.height/current.height
                    drawRect(color, Offset(b.left*sx,b.top*sy), Size(b.width()*sx,b.height()*sy), style=Stroke(1.dp.toPx()))
                }
            })
        if (current.lines.isEmpty()) Detail(tr("Keine Zeilen erkannt. Text manuell ergänzen.",
            "No lines detected. Enter text manually."))
        key(index) {
            OutlinedTextField(texts[index], { if (it.length <= 50000) texts[index] = it },
                Modifier.fillMaxWidth(), label = { Text(tr("Text korrigieren", "Correct text")) }, minLines = 3)
        }
        if (body.length > 50000) Text(tr("Text auf 50.000 Zeichen kürzen.", "Shorten to 50,000 characters."))
        Action(tr("Textkopie erstellen", "Create text copy"), true, body.isNotBlank() && body.length <= 50000) { done(body) }
    }
}
