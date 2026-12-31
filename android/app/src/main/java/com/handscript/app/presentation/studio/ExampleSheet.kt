package com.handscript.app.presentation.studio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.handwriting.render.*
import com.handscript.app.document.pdf.PaperPainter
import com.handscript.app.document.pdf.preparePaper
import kotlinx.coroutines.*
import java.io.File

internal fun exampleSheet(text:String): Paper {
    val forms=text.filterNot { it.isWhitespace() }.toSet().associate { it.toString() to standard.estimate(it).copy(strokeThickness=5.8f) }
    val doc=DocumentContent(body=text,newPaper=true,seed=510,renderVersion=4,pageNumbers=false,
        sizePt=34f,marginMm=7f,naturalness=.6f)
    return preparePaper(doc,standard.copy(approximations=forms))
}

@Composable
internal fun ExampleSheet() {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick={open=true},modifier=Modifier.heightIn(min=52.dp)) { Text(tr("Beispiel ansehen","View example")) }
    if (!open) return
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val text=tr("Am See ist es still.\nDer Mond geht auf.","The lake is still.\nThe moon is rising.")
    val page by produceState<Paper?>(null,text) {
        value=withContext(Dispatchers.Default) { exampleSheet(text) }
    }
    var writing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<UiMessage?>(null) }
    val save=rememberLauncherForActivityResult(CreateDocument("application/pdf")) { uri ->
        val paper=page
        if(uri!=null && paper!=null) {
            writing=true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val dir=File(context.cacheDir,"exports").apply { mkdirs() }
                        val file=PaperPainter(paper,context).export(dir) { _,_ -> }
                        try { writeExport(file) { context.contentResolver.openOutputStream(uri,"wt") } }
                        finally { file.delete() }
                    }
                    status=UiMessage("PDF gespeichert","PDF saved")
                } catch (e:CancellationException) { throw e }
                catch (_:Exception) {
                    status=UiMessage("Anderen Speicherort wählen und erneut versuchen.","Choose another location and try again.")
                } finally { writing=false }
            }
        }
    }
    AlertDialog(onDismissRequest={if(!writing) open=false},
        title={Text(tr("Vorher und nachher","Before and after"))},text={
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Detail(tr("Getippter Text","Typed text"))
                Text(text,style=MaterialTheme.typography.titleMedium)
                HorizontalDivider()
                Detail(tr("Beispielschrift","Sample handwriting"))
                page?.let { PageView(it,0,true) }
                Text(tr("Für deine eigene Schrift verwendest du eine ausgefüllte Vorlage oder Notizen.",
                    "Import a completed template or your own notes to use your letter shapes in a PDF."))
                if(writing || page==null) LinearProgressIndicator()
                status?.let { Text(it.text) }
            }
        },confirmButton={
            Button({ save.launch("Handwriting.pdf") },enabled=!writing && page!=null) {
                Text(tr("PDF speichern","Save PDF"))
            }
        },dismissButton={ TextButton({open=false},enabled=!writing) { Text(tr("Schließen","Close")) } })
}
