package com.handscript.app.presentation.studio

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.handscript.app.document.sample.*
import kotlinx.coroutines.*
import java.io.File

@Composable
internal fun WorksheetPicker(cloud:Boolean, shared:List<Uri>, close:()->Unit,
                            pickPdf:()->Unit, ready:(Uri)->Unit) {
    val context = LocalContext.current
    val images = remember(context) { WorksheetImages(context) }
    val scope = rememberCoroutineScope()
    var pages by rememberSaveable { mutableStateOf<List<WorksheetPhoto>>(arrayListOf()) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var camera by rememberSaveable { mutableStateOf<File?>(null) }
    var received by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var edit by rememberSaveable { mutableStateOf(false) }
    val storage = tr("Zu wenig Speicher. Gib Speicherplatz frei oder entferne eine Seite und versuche es erneut.",
        "Not enough storage. Free up space or remove a page and try again.")
    val invalid = tr("Bild nicht lesbar. Wähle ein scharfes Bild bis 16 MB oder einen größeren Ausschnitt.",
        "Cannot read this image. Choose a clear image up to 16 MB or a larger crop.")
    val limit = tr("Bitte höchstens sechs Bilder pro Aufgabenblatt wählen.","Select up to six images per worksheet.")
    fun exit() {
        pages.forEach { it.file.delete() }
        camera?.delete()
        close()
    }
    fun append(new: List<WorksheetPhoto>) {
        index = pages.size
        pages = ArrayList(pages+new)
        edit = false
        error = null
    }
    fun receive(uris: List<Uri>) {
        if (uris.isEmpty()) return
        if (uris.size+pages.size > WorksheetImages.MAX_PAGES) { error=limit; return }
        busy = true
        scope.launch {
            try { append(withContext(Dispatchers.IO) { images.copy(uris) }); received=true }
            catch (e: CancellationException) { throw e }
            catch (_: InsufficientSpace) { error=storage }
            catch (_: Exception) { error=invalid }
            finally { busy=false }
        }
    }
    LaunchedEffect(Unit) {
        if (!received) {
            if (shared.isNotEmpty()) receive(shared) else received=true
        }
    }
    val take = rememberLauncherForActivityResult(TakePicture()) { ok ->
        val file = camera
        camera = null
        if (ok && file!=null && file.length() in 1..WorksheetImages.MAX_BYTES) append(listOf(WorksheetPhoto(file)))
        else {
            file?.delete()
            if (ok) error=invalid
        }
    }
    val picker = rememberLauncherForActivityResult(PickMultipleVisualMedia(WorksheetImages.MAX_PAGES)) { receive(it) }
    val current = pages.getOrNull(index)
    val source = current?.reset()
    var preview by remember(source) { mutableStateOf<SheetPreview?>(null) }
    LaunchedEffect(source) {
        if (source!=null) {
            try { preview=withContext(Dispatchers.Default) { images.preview(source) } }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error=invalid }
        }
    }
    fun update(page: WorksheetPhoto) {
        pages=ArrayList(pages).apply { set(index,page) }
        error=null
    }
    fun move(to: Int) {
        pages=ArrayList(pages).apply { add(to,removeAt(index)) }
        index=to
    }
    AlertDialog(onDismissRequest=::exit,title={
        Text(if(cloud) tr("Aufgaben mit Luna","Worksheet for Luna") else tr("Lokal rechnen","Solve offline"))
    },text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            error?.let { Text(it,color=MaterialTheme.colorScheme.error) }
            if (!busy) {
                if (current==null) {
                    Text(tr("Wähle eine PDF oder bis zu sechs Fotos und Screenshots.",
                        "Choose a PDF or up to six photos and screenshots."))
                    Button({ close(); pickPdf() },Modifier.fillMaxWidth()) { Text(tr("PDF wählen","Choose PDF")) }
                } else {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
                        verticalAlignment=Alignment.CenterVertically) {
                        TextButton({index--;edit=false;error=null},enabled=index>0) { Text(tr("Zurück","Back")) }
                        Text("${index+1} / ${pages.size}")
                        TextButton({index++;edit=false;error=null},enabled=index<pages.lastIndex) { Text(tr("Weiter","Next")) }
                    }
                    val image=preview
                    if (image!=null) {
                        val b=image.bitmap
                        val box=current.crop(b.width,b.height)
                        val pixels=remember(b) { b.asImageBitmap() }
                        Canvas(Modifier.fillMaxWidth().height(205.dp),contentDescription=tr("Ausschnitt","Crop")) {
                            val scale=minOf(size.width/box.width(),size.height/box.height())
                            val w=(box.width()*scale).toInt().coerceAtLeast(1)
                            val h=(box.height()*scale).toInt().coerceAtLeast(1)
                            drawImage(pixels,androidx.compose.ui.unit.IntOffset(box.left,box.top),
                                androidx.compose.ui.unit.IntSize(box.width(),box.height()),
                                androidx.compose.ui.unit.IntOffset((size.width.toInt()-w)/2,(size.height.toInt()-h)/2),
                                androidx.compose.ui.unit.IntSize(w,h))
                        }
                        if (image.weak) Text(tr("Wenig scharfe Kanten. Prüfe Zahlen und Vorzeichen.",
                            "Few sharp edges. Check numbers and signs."))
                        if (image.corrected) Text(tr("Papier ausgerichtet","Paper straightened"))
                    } else if (error==null) LinearProgressIndicator()
                    Row {
                        TextButton({update(current.reset().copy(turns=(current.turns+1)%4))}) { Text(tr("Drehen","Rotate")) }
                        TextButton({edit=!edit}) { Text(if(edit) tr("Fertig","Done") else tr("Anpassen","Adjust")) }
                    }
                    if (edit) {
                        Text(tr("Links und rechts","Left and right"))
                        RangeSlider(current.left..current.right,{ if(it.endInclusive-it.start>=.1f)
                            update(current.copy(left=it.start,right=it.endInclusive)) })
                        Text(tr("Oben und unten","Top and bottom"))
                        RangeSlider(current.top..current.bottom,{ if(it.endInclusive-it.start>=.1f)
                            update(current.copy(top=it.start,bottom=it.endInclusive)) })
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Checkbox(current.align,{update(current.reset().copy(align=it))})
                            Text(tr("Papier ausrichten","Straighten paper"))
                        }
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Checkbox(current.brighten,{update(current.copy(brighten=it))})
                            Text(tr("Schatten aufhellen","Lift shadows"))
                        }
                        TextButton({update(WorksheetPhoto(current.file))}) { Text(tr("Zurücksetzen","Reset")) }
                    }
                    if (pages.size>1) Row {
                        TextButton({move(index-1)},enabled=index>0) { Text(tr("Nach vorn","Move earlier")) }
                        TextButton({move(index+1)},enabled=index<pages.lastIndex) { Text(tr("Nach hinten","Move later")) }
                    }
                    TextButton({
                        pages=ArrayList(pages).apply { removeAt(index) }
                        current.file.delete()
                        index=index.coerceAtMost(maxOf(0,pages.lastIndex))
                        error=null
                        edit=false
                    }) { Text(tr("Seite entfernen","Remove page")) }
                }
                if (pages.size < WorksheetImages.MAX_PAGES) {
                    OutlinedButton({
                        try { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
                        catch (_: Exception) { error=tr("Bildauswahl nicht verfügbar.","Photo picker unavailable.") }
                    },Modifier.fillMaxWidth()) { Text(tr("Bilder auswählen","Choose images")) }
                    OutlinedButton({
                        try {
                            val target=images.newFile()
                            camera=target
                            take.launch(images.uri(target))
                        } catch (_: InsufficientSpace) {
                            error=storage
                        } catch (_: Exception) {
                            camera?.delete()
                            camera=null
                            error=tr("Kamera nicht verfügbar. Wähle ein Foto.","Camera unavailable. Choose a photo.")
                        }
                    },Modifier.fillMaxWidth()) { Text(tr("Foto aufnehmen","Take photo")) }
                }
                if (cloud) Text(tr("Vor dem Senden an OpenAI prüfst du die Auswahl noch einmal.",
                    "You can review the selection again before sending to OpenAI."))
            }
        }
    },confirmButton={
        if (current!=null) Button({
            busy=true
            val snapshot=pages
            scope.launch {
                try {
                    val uri=withContext(Dispatchers.IO) { images.pdf(snapshot) }
                    exit()
                    ready(uri)
                } catch (e: CancellationException) { throw e }
                catch (_: InsufficientSpace) { error=storage }
                catch (_: Exception) { error=invalid }
                finally { busy=false }
            }
        },enabled=!busy && preview!=null) { Text(tr("Blatt einlesen","Read worksheet")) }
    },dismissButton={ TextButton(::exit) { Text(tr("Abbrechen","Cancel")) } })
}
