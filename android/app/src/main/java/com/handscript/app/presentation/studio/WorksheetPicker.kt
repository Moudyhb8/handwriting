@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.handscript.app.presentation.studio

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.handscript.app.document.sample.*
import kotlinx.coroutines.*
import java.io.File

/** Keep actions reachable in landscape and at large font sizes, even when the heading wraps. */
@Composable
internal fun WorksheetDialog(
    title:String, cancel:()->Unit,
    confirm:@Composable ()->Unit = {},
    content:@Composable ColumnScope.()->Unit
) {
    Dialog(onDismissRequest=cancel,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(Modifier.padding(12.dp).widthIn(max=540.dp).fillMaxWidth(),shape=panel,
            color=scheme.surfaceContainerLow) {
            BoxWithConstraints(Modifier.padding(horizontal=18.dp,vertical=14.dp)) {
                // Keep the decisions in place. Only scroll them with the form if an
                // IME or a very short split window leaves too little room for both.
                val scrollAll = maxHeight < (165 + 65 * LocalDensity.current.fontScale).dp
                val scroll = rememberScrollState()
                Column(if(scrollAll) Modifier.verticalScroll(scroll) else Modifier,
                    verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Column(if(scrollAll) Modifier else Modifier.weight(1f,fill=false).verticalScroll(scroll),
                        verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text(title,Modifier.semantics { heading() },style=MaterialTheme.typography.titleLarge)
                        content()
                    }
                    FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End,
                        verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        TextButton(cancel) { Text(tr("Abbrechen","Cancel")) }
                        confirm()
                    }
                }
            }
        }
    }
}

@Composable
internal fun WorksheetPicker(vm:StudioModel, cloud:Boolean, shared:List<Uri>, close:()->Unit,
                            pickPdf:()->Unit, ready:(Uri)->Unit) {
    if (!vm.authorized()) return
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
    var examples by rememberSaveable { mutableStateOf(false) }
    var addPage by rememberSaveable { mutableStateOf(false) }
    val storage = tr("Zu wenig Speicher. Gib Speicherplatz frei oder entferne eine Seite und versuche es erneut.",
        "Not enough storage. Free up space or remove a page and try again.")
    val invalid = tr("Bild nicht lesbar. Wähle ein scharfes Bild bis 16 MB oder einen größeren Ausschnitt.",
        "Cannot read this image. Choose a clear image up to 16 MB or a larger crop.")
    val limit = tr("Bitte höchstens sechs Bilder pro Aufgabenblatt wählen.","Select up to six images per worksheet.")
    fun exit() {
        pages.forEach { it.file.delete() }
        camera?.let { runCatching { images.finishCamera(it) }; it.delete() }
        close()
    }
    fun append(new: List<WorksheetPhoto>) {
        index = pages.size
        pages = ArrayList(pages+new)
        edit = false
        addPage = false
        error = null
    }
    fun receive(uris: List<Uri>) {
        if (uris.isEmpty() || !vm.authorized()) return
        if (uris.size+pages.size > WorksheetImages.MAX_PAGES) { error=limit; return }
        busy = true
        scope.launch {
            try {
                deliverTemporary({ vm.requireAccess(); images.copy(uris) }, { batch -> batch.forEach { it.file.delete() } }) {
                    vm.requireAccess()
                    append(it)
                }
                received=true
            }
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
        if (file!=null && runCatching { images.finishCamera(file) }.isSuccess &&
            ok && file.length() in 1..WorksheetImages.MAX_BYTES) append(listOf(WorksheetPhoto(file)))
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
    fun submit() {
        if (busy || preview==null || !vm.authorized()) return
        busy=true
        val snapshot=pages
        scope.launch {
            try {
                deliverTemporary({ images.pdf(snapshot, vm::requireAccess) }, images::release) { uri ->
                    vm.requireAccess()
                    exit()
                    ready(uri)
                }
            } catch (e: CancellationException) { throw e }
            catch (_: InsufficientSpace) { error=storage }
            catch (_: Exception) { error=invalid }
            finally { busy=false }
        }
    }
    WorksheetDialog(if(cloud) tr("Aufgaben mit Luna","Worksheet for Luna") else tr("Lokal rechnen","Solve offline"),
        cancel=::exit,confirm={
            if(current!=null) Button(::submit,enabled=!busy && preview!=null) {
                Text(tr("Blatt einlesen","Read worksheet"))
            }
        }) {
        if (busy) {
            Detail(tr("Blatt wird vorbereitet …","Preparing worksheet…"))
            LinearProgressIndicator(Modifier.fillMaxWidth())
            return@WorksheetDialog
        }
        error?.let { Text(it,Modifier.semantics { liveRegion=LiveRegionMode.Polite },color=scheme.error) }
        if (cloud) Detail(tr("Vor dem Senden an OpenAI prüfst du deine Auswahl.",
            "You’ll review your selection before sending it to OpenAI."))
        if (current==null) {
            Detail(tr("Eine PDF oder bis zu sechs Bilder, auch Screenshots.",
                "One PDF or up to six images, including screenshots."))
            Action(tr("PDF wählen","Choose PDF"),primary=true,icon=Icons.Outlined.PictureAsPdf) { close(); pickPdf() }
        } else {
            if (pages.size>1) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    IconButton({ index--; edit=false; addPage=false; error=null },enabled=index>0) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack,tr("Vorherige Seite","Previous page"))
                    }
                    Text("${index+1} / ${pages.size}",Modifier.semantics { liveRegion=LiveRegionMode.Polite })
                    IconButton({ index++; edit=false; addPage=false; error=null },enabled=index<pages.lastIndex) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward,tr("Nächste Seite","Next page"))
                    }
                }
            }
            val image=preview
            if (image!=null) {
                WorksheetPreview(image,current)
                if (image.weak) Text(tr("Bild eventuell unscharf. Prüfe Zahlen und Vorzeichen.",
                    "This image may be blurry. Check numbers and signs."))
            } else if (error==null) LinearProgressIndicator(Modifier.fillMaxWidth())
            FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                TextButton({edit=!edit;addPage=false}) { Text(if(edit) tr("Fertig","Done") else tr("Anpassen","Adjust")) }
                IconButton({update(current.reset().copy(turns=(current.turns+1)%4))}) {
                    Icon(Icons.AutoMirrored.Outlined.RotateRight,tr("Drehen","Rotate"))
                }
                IconButton({
                    pages=ArrayList(pages).apply { removeAt(index) }
                    current.file.delete()
                    index=index.coerceAtMost(maxOf(0,pages.lastIndex))
                    error=null
                    edit=false
                    addPage=false
                }) { Icon(Icons.Outlined.DeleteOutline,tr("Seite entfernen","Remove page")) }
            }
            if (edit) {
                if (image?.corrected==true) Detail(tr("Papier ausgerichtet","Paper straightened"))
                Detail(tr("Links und rechts","Left and right"))
                RangeSlider(current.left..current.right,{ if(it.endInclusive-it.start>=.1f)
                    update(current.copy(left=it.start,right=it.endInclusive)) })
                Detail(tr("Oben und unten","Top and bottom"))
                RangeSlider(current.top..current.bottom,{ if(it.endInclusive-it.start>=.1f)
                    update(current.copy(top=it.start,bottom=it.endInclusive)) })
                Toggle(tr("Papier ausrichten","Straighten paper"),current.align) { update(current.reset().copy(align=it)) }
                Toggle(tr("Schatten aufhellen","Lift shadows"),current.brighten) { update(current.copy(brighten=it)) }
                if(pages.size>1) FlowRow {
                    TextButton({move(index-1)},enabled=index>0) { Text(tr("Nach vorn","Move earlier")) }
                    TextButton({move(index+1)},enabled=index<pages.lastIndex) { Text(tr("Nach hinten","Move later")) }
                }
                TextButton({update(WorksheetPhoto(current.file))}) { Text(tr("Zurücksetzen","Reset")) }
            }
            if (pages.size < WorksheetImages.MAX_PAGES && !edit) {
                TextButton({addPage=!addPage}) {
                    Text(if(addPage) tr("Auswahl schließen","Hide options") else tr("Seite hinzufügen","Add page"))
                }
            }
        }
        if (pages.size < WorksheetImages.MAX_PAGES && (current==null || addPage)) {
            Action(tr("Bilder auswählen","Choose images"),icon=Icons.Outlined.PhotoLibrary) {
                try { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
                catch (_: Exception) { error=tr("Bildauswahl nicht verfügbar.","Photo picker unavailable.") }
            }
            Action(tr("Foto aufnehmen","Take photo"),icon=Icons.Outlined.PhotoCamera) {
                try {
                    val target=images.newFile()
                    camera=target
                    take.launch(images.uri(target))
                } catch (_: InsufficientSpace) {
                    error=storage
                } catch (_: Exception) {
                    camera?.let { runCatching { images.finishCamera(it) }; it.delete() }
                    camera=null
                    error=tr("Kamera nicht verfügbar. Wähle ein Foto.","Camera unavailable. Choose a photo.")
                }
            }
        }
        if (!cloud && current==null) {
            TextButton({examples=!examples}) {
                Text(if(examples) tr("Beispiele ausblenden","Hide examples") else tr("Was kann ich berechnen?","What can I solve?"))
            }
            if (examples) Detail(tr("Zum Beispiel Brüche, Prozent, Wurzeln, einfache lineare Gleichungen und 2×2-Systeme, Mittelwert oder Median. Unklare Aufgaben bleiben offen.",
                "Examples include fractions, percentages, roots, simple linear equations and 2×2 systems, mean and median. Unclear exercises stay open."))
        }
    }
}

@Composable
private fun WorksheetPreview(image:SheetPreview,current:WorksheetPhoto) {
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
}
