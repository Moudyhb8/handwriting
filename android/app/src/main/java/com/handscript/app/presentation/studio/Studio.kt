@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.handscript.app.presentation.studio

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.navigation.compose.*
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*
import kotlinx.coroutines.flow.MutableStateFlow

import com.handscript.app.presentation.navigation.Routes

@Composable
fun Studio(vm: StudioModel,received: MutableStateFlow<Intent?>, account: AccountModel) {
    if (!vm.authorized()) return
    val nav=rememberNavController()
    val context=LocalContext.current
    val current by nav.currentBackStackEntryAsState()
    val route=current?.destination?.route
    val work by vm.busy.collectAsState()
    val notice by vm.notice.collectAsState()
    val msg = notice?.text.orEmpty()
    val pdf by vm.incoming.collectAsState()
    val intent by received.collectAsState()
    val all by vm.store.profiles.collectAsState()
    val active by vm.store.activeProfileId.collectAsState()
    val profile=all.find { it.id==active } ?: all.firstOrNull()
    val snackbar=remember { SnackbarHostState() }
    var creating by rememberSaveable { mutableStateOf(false) }
    var solveAfterSetup by rememberSaveable { mutableStateOf(false) }
    var sharedPdf by rememberSaveable { mutableStateOf<Uri?>(null) }
    var chosenPdf by rememberSaveable { mutableStateOf<Uri?>(null) }
    var fromPreview by rememberSaveable { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val needsText by vm.needsText.collectAsState()
    fun go(page: String) { nav.navigate(page) { launchSingleTop=true } }
    fun back() {
        if (route=="studio-editor") vm.flush()
        if (route=="notes") { vm.luna.discard(); vm.notes.value=emptyList() }
        if (route==Routes.Handwriting) {
            creating=false
            solveAfterSetup=false
            chosenPdf=null
            fromPreview=false
            vm.queuePdf(null)
        }
        if (route=="review") vm.review.value=emptyList()
        nav.popBackStack()
    }
    fun setup(openOptions:Boolean=false) {
        expanded=openOptions
        nav.navigate(Routes.Handwriting) {
            popUpTo(if(fromPreview) "studio-editor" else Routes.Home)
            launchSingleTop=true
        }
    }
    fun read(uri: Uri, mode: PdfMode, cloud:Boolean=false) {
        if (!vm.authorized()) return
        if(mode==PdfMode.POSITIONED || mode==PdfMode.HOMEWORK) {
            fromPreview=false
            if(vm.incoming.value!=uri) vm.queuePdf(uri)
        }
        vm.read(uri,mode,cloud) {
            when(mode) {
                PdfMode.NOTES -> go("notes")
                PdfMode.SAMPLE -> go("review")
                PdfMode.HOMEWORK, PdfMode.POSITIONED -> if(vm.incoming.value!=null) {
                    creating=true
                    setup()
                } else {
                    creating=false
                    nav.navigate("studio-editor") { popUpTo(Routes.Home); launchSingleTop=true }
                }
            }
        }
    }
    val template=rememberLauncherForActivityResult(CreateDocument("application/pdf")) { uri ->
        val sheetState=nav.currentBackStackEntry?.takeIf { it.destination.route=="sheets" }?.savedStateHandle
        vm.finishSave(uri) { sheetState?.set("templateReady",true) }
    }
    fun selected(uri: Uri?, mode: PdfMode, cloud: Boolean=false) {
        if (uri == null || !vm.authorized()) return
        if (context.isExternalDocument(uri)) read(uri,mode,cloud)
        else vm.notice.value=UiMessage("Wähle die PDF über die Dateiauswahl.","Choose the PDF in the file picker.")
    }
    val collect=rememberLauncherForActivityResult(OpenDocument()) { selected(it,PdfMode.SAMPLE) }
    val notebook=rememberLauncherForActivityResult(OpenDocument()) { selected(it,PdfMode.NOTES) }
    val typed=rememberLauncherForActivityResult(OpenDocument()) { selected(it,PdfMode.POSITIONED) }
    fun reviewSheet(uri: Uri) {
        if (vm.authorized()) read(uri, PdfMode.HOMEWORK, true)
    }
    val lunaPicker=rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null && context.isExternalDocument(uri)) reviewSheet(uri)
    }
    val homework=rememberLauncherForActivityResult(OpenDocument()) { selected(it,PdfMode.HOMEWORK) }
    val retry by vm.retryHomework.collectAsState()
    retry?.let { source ->
        if(work==null) AlertDialog(onDismissRequest={vm.retryHomework.value=null; vm.discardWorksheet(source)},
            title={Text(tr("Aufgabenblatt erneut versuchen?","Retry worksheet?"))},
            text={Text(msg.ifBlank { tr("Die Verarbeitung wurde unterbrochen.","Processing was interrupted.") })},
            confirmButton={TextButton({vm.retryHomework.value=null; read(source,PdfMode.HOMEWORK)}) {
                Text(tr("Wiederholen","Retry"))
            }},dismissButton={TextButton({vm.retryHomework.value=null; vm.discardWorksheet(source)}) { Text(tr("Schließen","Close")) }})
    }
    fun create() {
        when {
            vm.readyProfile()==null -> {
                creating=true
                setup(profile!=null)
            }
            vm.incoming.value!=null -> read(requireNotNull(vm.incoming.value),vm.waitingMode)
            else -> typed.launch(arrayOf("application/pdf"))
        }
    }
    fun completed() {
        vm.luna.discard()
        vm.notes.value=emptyList()
        val updated=vm.store.activeProfile()
        if(fromPreview && updated!=null && updated.coverage().fits(vm.draft.value?.needsLetters==true)) {
            vm.draft.value?.let { vm.change(it.doc,updated) }
            nav.popBackStack("studio-editor",false)
            fromPreview=false
        } else setup()
    }
    // Wait until the profile write has finished before starting another import.
    LaunchedEffect(route,work,creating,active,all,needsText,pdf) {
        if(route==Routes.Handwriting && creating && work==null && vm.readyProfile()!=null) {
            creating=false
            val chosen=chosenPdf
            chosenPdf=null
            if (solveAfterSetup) {
                solveAfterSetup=false
                nav.popBackStack(Routes.Home,false)
                if (chosen!=null) reviewSheet(chosen) else lunaPicker.launch(arrayOf("application/pdf"))
            } else if (chosen!=null) read(chosen,PdfMode.POSITIONED)
            else if(pdf!=null) read(pdf!!,vm.waitingMode)
            else {
                nav.popBackStack(Routes.Home,false)
                typed.launch(arrayOf("application/pdf"))
            }
        }
    }
    val rejection by vm.rejected.collectAsState()
    rejection?.let { reason ->
        AlertDialog(onDismissRequest={vm.rejected.value=null},title={Text(tr("Getippte PDF benötigt","Typed PDF required"))},
            text={Text(reason.text)},confirmButton={TextButton({vm.rejected.value=null;creating=false;nav.popBackStack(Routes.Home,false);typed.launch(arrayOf("application/pdf"))}) {
                Text(tr("Andere PDF wählen","Choose another PDF"))
            }},dismissButton={TextButton({vm.rejected.value=null}) { Text(tr("Schließen","Close")) }})
    }
    LaunchedEffect(Unit) {
        val resume=vm.resumeSetup
        vm.resumeSetup=false
        if(resume && intent?.action!=Intent.ACTION_SEND) {
            creating=true
            setup()
        } else vm.restore()
    }
    LaunchedEffect(msg) {
        if (msg.isNotBlank()) {
            snackbar.showSnackbar(msg)
            vm.notice.value=null
        }
    }
    val prefs=remember { context.getSharedPreferences("entry-"+vm.owner,0) }
    var name by remember { mutableStateOf(prefs.getString("name","").orEmpty()) }
    var screen by rememberSaveable { mutableStateOf("app") }
    var worksheetCloud by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var sharedImages by rememberSaveable { mutableStateOf<List<Uri>>(arrayListOf()) }
    worksheetCloud?.let { cloud ->
        WorksheetPicker(vm,cloud,sharedImages,{
            worksheetCloud=null
            sharedImages=arrayListOf()
        },{
            if (cloud) lunaPicker.launch(arrayOf("application/pdf"))
            else homework.launch(arrayOf("application/pdf"))
        }) { if (cloud) reviewSheet(it) else read(it,PdfMode.HOMEWORK) }
    }
    LaunchedEffect(intent,work,screen,worksheetCloud) {
        val i=intent ?: return@LaunchedEffect
        if (!vm.authorized()) return@LaunchedEffect
        if (work!=null || worksheetCloud!=null) return@LaunchedEffect
        val sharing=i.action==Intent.ACTION_SEND || i.action==Intent.ACTION_SEND_MULTIPLE
        if (sharing && screen!="app") {
            screen="app"
            return@LaunchedEffect
        }
        received.value=null
        if (sharing && i.type?.startsWith("image/")==true) {
            val sources=context.sharedDocuments(i,WorksheetImages.MAX_PAGES)
            if (sources.isEmpty()) {
                vm.notice.value=UiMessage("Teile ein bis sechs Bilder.","Share one to six images.")
            } else {
                sharedImages=ArrayList(sources)
                worksheetCloud=true
            }
        } else if (i.action==Intent.ACTION_SEND) {
            when(i.type) {
                "application/pdf" -> {
                    val uri=context.sharedDocuments(i,1).singleOrNull()
                    if (uri!=null) sharedPdf=uri
                    else vm.notice.value=UiMessage("Teile eine lesbare PDF.","Share a readable PDF.")
                }
                else -> vm.notice.value=UiMessage("Bitte eine getippte PDF teilen.","Share a typed PDF.")
            }
        }
    }
    val disclosure by vm.luna.disclosure.collectAsState()
    LunaDialogs(vm,disclosure,{ account.open=true }) { source -> read(source,PdfMode.HOMEWORK,true) }
    if(disclosure==null) work?.let { w ->
        val copying=w.label==writingFile
        AlertDialog(onDismissRequest={if(!copying) vm.cancel()},title={Text(w.label.text)},text={
            Column {
                if (w.total>0) {
                    LinearProgressIndicator(progress={ w.done.toFloat()/w.total })
                    Text("${w.done} / ${w.total}")
                } else LinearProgressIndicator()
            }
        },confirmButton={if(!copying) TextButton(vm::cancel) { Text(tr("Abbrechen","Cancel")) }})
    }

    val collision by vm.conflict.collectAsState()
    if (work==null && disclosure==null) collision?.let { item ->
        ConflictDialog(vm,item) {
            if (vm.deferConflict(item) && route=="studio-editor") nav.popBackStack()
        }
    }

    fun enter(value: String) {
        name=value
        prefs.edit().putString("name",value).apply()
        screen="app"
    }
    fun chooseLunaWorksheet() {
        when {
            !vm.lunaAvailable -> vm.luna.failure.value="not_configured"
            else -> worksheetCloud=true
        }
    }
    fun start(solve:Boolean, source:Uri?=null) {
        account.manifest?.takeIf { it.intro==0 }?.let { account.finishIntro() }
        sharedPdf=null
        if(vm.readyProfile()==null) {
            creating=true
            solveAfterSetup=solve
            chosenPdf=source
            setup(profile!=null)
        } else if(solve && source!=null) reviewSheet(source)
        else if(solve) chooseLunaWorksheet()
        else if(source!=null) read(source,PdfMode.POSITIONED)
        else create()
    }
    sharedPdf?.let { source ->
        AlertDialog(onDismissRequest={sharedPdf=null},
            title={Text(tr("Was möchtest du mit der PDF machen?","What would you like to do with this PDF?"))},
            confirmButton={ TextButton({start(true,source)}) {Text(tr("Aufgaben lösen","Solve homework"))} },
            dismissButton={ TextButton({start(false,source)}) {Text(tr("PDF umwandeln","Convert a PDF"))} })
    }
    fun collectSheet() { collect.launch(arrayOf("application/pdf")) }
    LaunchedEffect(route) {
        if (route!=null && route!=Routes.Home) screen="app"
    }
    when(screen) {
        "first","personal" -> {
            fun leave() {screen="app"}
            BackHandler { leave() }
            Personal(name,::leave,::enter) { account.open=true }
            return
        }
    }
    val nextStep=when {
        fromPreview -> tr("Mit einer passenden Schrift kommst du zurück zur Vorschau.",
            "Once your handwriting is ready, you’ll return to the preview.")
        pdf!=null -> tr("Deine PDF wartet. Sobald die Schrift passt, öffnet sich die Vorschau automatisch.",
            "Your PDF is waiting. The preview opens automatically when your handwriting is ready.")
        creating && solveAfterSetup -> tr("Nach deiner Schriftprobe geht es mit dem Aufgabenblatt weiter.",
            "After your writing sample, continue with the worksheet.")
        creating && route=="review" -> tr("Nach dem Speichern wählst du die getippte PDF mit deinem Text.",
            "After saving, choose the typed PDF with your text.")
        creating && route==Routes.Handwriting -> tr("Wähle eine Schriftprobe. Danach öffnest du die getippte PDF.",
            "Choose a handwriting sample. Then open the typed PDF.")
        else -> null
    }
    Scaffold(snackbarHost={ SnackbarHost(snackbar) },topBar={
        if (route!=Routes.Home && route!=null) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal=14.dp,vertical=5.dp),
                horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                RoundButton(Icons.Outlined.ChevronLeft,tr("Zurück","Back")) { back() }
                Text(when(route) {
                    Routes.Handwriting -> tr("Handschrift","Handwriting")
                    "notes" -> tr("Mitschrift prüfen","Review notes")
                    "review" -> tr("Schrift prüfen","Review samples")
                    "library" -> tr("Meine Dokumente","My documents")
                    "studio-editor" -> tr("Vorschau","Preview")
                    "sheets" -> tr("Vorlagen","Templates")
                    else -> "Handwriting"
                },Modifier.weight(1f).semantics { heading() },fontSize=17.sp,lineHeight=22.sp,
                    textAlign=androidx.compose.ui.text.style.TextAlign.Center,fontWeight=FontWeight.SemiBold)
                Spacer(Modifier.size(48.dp))
            }
        }
    }) { padding ->
        NavHost(nav,Routes.Home,Modifier.padding(padding).imePadding()) {
            composable(Routes.Home) {
                val ready=vm.readyProfile()
                if (account.manifest?.intro == 0) Introduction({start(it)},account::finishIntro)
                else Home(vm,ready ?: profile,ready!=null,name,{screen="personal"},{setup(profile?.usable()==false)},
                    {go("studio-editor")},{go("library")},{start(false)},{start(true)})
            }
            composable("library") {
                BackHandler { back() }
                LibraryScreen(vm) { go("studio-editor") }
            }
            composable("sheets") {
                val saved=it.savedStateHandle
                val ready by saved.getStateFlow("templateReady",false).collectAsState()
                Sheets(profile,ready,{ saved["templateReady"]=false },{book,included -> vm.publish(null,choose={template.launch(book.exportName(com.handscript.app.i18n.AppLanguage.german)+".pdf")},book=book,included=included)},::collectSheet)
            }
            composable(Routes.Handwriting) {
                BackHandler { back() }
                Profiles(vm,profile,all,nextStep,expanded,{go("sheets")},
                    { notebook.launch(arrayOf("application/pdf")) },::create)
            }
            composable("notes") {
                BackHandler { back() }
                val lines by vm.notes.collectAsState()
                if(lines.isEmpty()) Detail(tr("PDF erneut öffnen.","Reopen the PDF."))
                else NoteReview(vm,lines,profile,nextStep,{ if(creating || fromPreview) completed() },::completed)
            }
            composable("review") {
                BackHandler { back() }
                Review(vm,nextStep,::completed)
            }
            composable("studio-editor") {
                BackHandler { back() }
                Editor(vm,all) {
                    fromPreview=true
                    setup(true)
                }
            }
        }
    }
}

@Composable
private fun ConflictDialog(vm:StudioModel,item:DocumentConflict, close:()->Unit) {
    val result by vm.comparison.collectAsState()
    val comparison=result?.takeIf { it.first==item.copyId }
    val headline=tr("Auf dem anderen Gerät wurde eine neuere Fassung gespeichert.",
        "A newer version was saved on the other device.")
    AlertDialog(onDismissRequest=close,
        title={Text(if(comparison==null) tr("Zwei Fassungen","Two versions") else tr("Vergleichen","Compare"))},
        text={
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                if(comparison==null) {
                    Text(item.local.title,fontWeight=FontWeight.Bold)
                    Text(headline)
                    Text(tr("Deine Änderungen sind auf diesem Gerät gesichert. Eine Kopie lässt die andere Fassung unverändert.",
                        "Your changes are safe on this device. A copy leaves the other version untouched."))
                    OutlinedButton({vm.compareConflict(item)},Modifier.fillMaxWidth()) { Text(tr("Vergleichen","Compare")) }
                } else {
                    val remote=comparison.second
                    if(remote==null) Text(tr("Auf dem anderen Gerät gelöscht.","Deleted on the other device."))
                    val sides=listOfNotNull(tr("Dieses Gerät","This device") to item.local,
                        remote?.let { tr("Anderes Gerät","Other device") to it })
                    for((label,doc) in sides) {
                        Text(label,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
                        Text(doc.title,fontWeight=FontWeight.Medium)
                        Text(doc.pageSize+" · "+doc.sizePt.toString()+" pt · "+tr("Rand ","Margin ")+doc.marginMm+" mm",
                            style=MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Box(Modifier.size(16.dp).background(Color(doc.inkArgb)))
                            Spacer(Modifier.width(8.dp))
                            Text(tr("Zeichenabstand ","Letter spacing ")+doc.writing.tracking)
                        }
                        if(remote!=null && remote.body!=item.local.body) Text(doc.body)
                        HorizontalDivider()
                    }
                    if(remote!=null && remote.body==item.local.body) Text(tr("Gleicher Text","Identical text"))
                }
            }
        },
        confirmButton={Button({vm.saveConflict(item)}) { Text(tr("Als Kopie behalten","Keep as a copy")) }},
        dismissButton={TextButton(close) { Text(tr("Später","Later")) }})
}

@Composable
fun Confirm(label: String,cancel: ()->Unit,yes: ()->Unit) {
    AlertDialog(onDismissRequest=cancel,title={Text(label)},confirmButton={TextButton(yes) { Text(tr("Löschen","Delete")) }},
        dismissButton={TextButton(cancel) { Text(tr("Abbrechen","Cancel")) }})
}
