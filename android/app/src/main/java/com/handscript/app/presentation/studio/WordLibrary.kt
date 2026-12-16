package com.handscript.app.presentation.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.handscript.app.handwriting.capture.StrokeRecorder
import com.handscript.app.handwriting.model.*
import com.handscript.app.presentation.components.StrokeCaptureCanvas
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.preparePaper

fun HandwritingProfile.example()=(words.keys+joins.keys).take(4).joinToString(" ").ifBlank {
    glyphs.values.mapNotNull { it.firstOrNull()?.char }.take(12).joinToString(" ")
}

@Composable
private fun Suggestions(labels:List<String>,selected:String,choose:(String)->Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        labels.forEach { item -> FilterChip(item==selected,{choose(item)},{Text(item)}) }
    }
}

@Composable
fun WordLibrary(vm:StudioModel,profile:HandwritingProfile?,draft:Draft?,done:()->Unit) {
    val common=remember(draft?.doc?.body) {
        Regex("\\p{L}+").findAll(draft?.doc?.body.orEmpty()).map { it.value }
            .filter { it.length>=2 && validLabel(it) }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(14).map { it.key }
    }
    val p=profile ?: remember { HandwritingProfile.create(tr("Meine Schrift","My writing")) }
    var part by rememberSaveable { mutableStateOf(draft==null && p.words.isEmpty()) }
    var text by rememberSaveable { mutableStateOf(common.firstOrNull().orEmpty()) }
    var replace by rememberSaveable(text,part) { mutableStateOf(draft!=null) }
    var remove by remember { mutableStateOf(false) }
    val library=if(part) p.joins else p.words
    val existing=library[text].orEmpty()
    val recorder=remember(text,part) { StrokeRecorder() }
    val strokes by recorder.strokes.collectAsState()
    fun update(next:HandwritingProfile) = vm.updateWriting(next,draft!=null,done)
    if(remove) Confirm(tr("Alle Formen von „$text“ löschen?","Remove every form of “$text”?"),{remove=false}) {
        remove=false
        update(if(part) p.copy(joins=p.joins-text) else p.copy(words=p.words-text))
    }
    PageColumn {
        Heading(if(draft==null) p.name else tr("Wort korrigieren","Correct a word"),26)
        Detail(if(draft!=null) tr("Ändert die Schreibweise in diesem Dokument und im aktuellen Profil „${p.name}“. Andere gespeicherte Dokumente behalten ihre Version.",
            "Uses the current profile “${p.name}” for this document and updates it. Other saved documents retain their version.")
            else tr("Schreibe die ganze Form in einem Feld. Groß- und Kleinschreibung zählen.",
                "Write the complete form in one box. Case matters."))
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            FilterChip(!part,{if(part) { part=false;text=common.firstOrNull().orEmpty() }},{Text(tr("Ganzes Wort","Whole word"))})
            FilterChip(part,{if(!part) { part=true;text="" }},{Text(tr("Verbindung","Connection"))})
        }
        val choices=((if(part) listOf("sch","ch","ei","st") else common)+library.keys).distinct()
        if(choices.isNotEmpty()) Suggestions(choices,text) { text=it }
        OutlinedTextField(text,{text=it.take(MAX_FORM_LENGTH)},Modifier.fillMaxWidth(),singleLine=true,
            label={Text(if(part) tr("Buchstabenfolge","Letter sequence") else tr("Wort","Word"))},
            supportingText={Text(tr("2–24 lateinische Buchstaben · ${existing.size} / 5 Varianten",
                "2–24 Latin letters · ${existing.size} / 5 variants"))})
        if(existing.isNotEmpty()) {
            val paper=remember(text,part,p) {
                val sample=if(part) p.copy(words=emptyMap()) else p
                preparePaper(DocumentContent(body=text,renderVersion=2,pageNumbers=false,sizePt=28f,marginMm=9f),sample)
            }
            PageView(paper,0,true)
            Row(verticalAlignment=Alignment.CenterVertically) {
                Checkbox(replace,{replace=it})
                Text(tr("Bisherige Varianten ersetzen","Replace previous variants"))
            }
        }
        val pad=tr("Wort schreiben","Write word")
        StrokeCaptureCanvas(recorder,Modifier.fillMaxWidth().height(170.dp).semantics { contentDescription=pad })
        Row {
            TextButton({recorder.undoLastStroke()}) { Text(tr("Rückgängig","Undo")) }
            TextButton({recorder.clear()}) { Text(tr("Leeren","Clear")) }
            if(existing.isNotEmpty()) TextButton({remove=true}) { Text(tr("Löschen","Delete"),color=scheme.error) }
        }
        val full=existing.isEmpty() && p.words.size+p.joins.size>=MAX_FORMS
        if(full) Detail(tr("Profil voll. Entferne zuerst eine Form.","Profile full. Remove one form first."))
        Action(tr("Form speichern","Save form"),true,!full && text.length>1 && validLabel(text) &&
            strokes.isNotEmpty() && (replace || existing.size<5)) {
            val sample=runCatching { writtenForm(text,recorder.snapshot()) }.getOrNull()
            if(sample==null) vm.notice.value=tr("Bitte die ganze Form schreiben.","Write the complete form.")
            else update(p.learn(text,sample,part,replace))
        }
    }
}
