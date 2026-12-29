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

import androidx.core.content.IntentCompat
import com.handscript.app.presentation.navigation.Routes

@Composable
fun Studio(vm: StudioModel,received: MutableStateFlow<Intent?>, account: AccountModel) {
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
    var fromPreview by rememberSaveable { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val needsText by vm.needsText.collectAsState()
    fun go(page: String) { nav.navigate(page) { launchSingleTop=true } }
    fun back() {
        if (route=="studio-editor") vm.flush()
        if (route=="notes") { vm.luna.discard(); vm.notes.value=emptyList() }
        if (route==Routes.Handwriting) {
            creating=false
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
        vm.finishSave(uri)
    }
    val collect=rememberLauncherForActivityResult(OpenDocument()) { it?.let { read(it,PdfMode.SAMPLE) } }
    val notebook=rememberLauncherForActivityResult(OpenDocument()) { it?.let { read(it,PdfMode.NOTES) } }
    val typed=rememberLauncherForActivityResult(OpenDocument()) { it?.let { read(it,PdfMode.POSITIONED) } }
    val lunaPicker=rememberLauncherForActivityResult(OpenDocument()) { it?.let { read(it,PdfMode.HOMEWORK,true) } }
    val homework=rememberLauncherForActivityResult(OpenDocument()) { it?.let { read(it,PdfMode.HOMEWORK) } }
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
    val profileFile=rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if(uri!=null) vm.importProfile(uri,::completed)
    }
    // Wait until the profile write has finished before starting another import.
    LaunchedEffect(route,work,creating,active,all,needsText,pdf) {
        if(route==Routes.Handwriting && creating && work==null && vm.readyProfile()!=null) {
            creating=false
            if(pdf!=null) read(pdf!!,vm.waitingMode)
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
    val prefs=remember { context.getSharedPreferences("entry",0) }
    var name by remember { mutableStateOf(prefs.getString("name","").orEmpty()) }
    var screen by rememberSaveable { mutableStateOf(
        if (vm.resumeSetup || prefs.getBoolean("entered",false) || profile!=null || intent?.action==Intent.ACTION_SEND) "app" else "welcome"
    ) }
    var showAccount by rememberSaveable { mutableStateOf(false) }
    if (showAccount) Account(account) { showAccount=false }
    var worksheetCloud by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var sharedImages by rememberSaveable { mutableStateOf<List<Uri>>(arrayListOf()) }
    LaunchedEffect(Unit) { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { WorksheetImages(context).expire() } }
    worksheetCloud?.let { cloud ->
        WorksheetPicker(cloud,sharedImages,{
            worksheetCloud=null
            sharedImages=arrayListOf()
        },{
            if (cloud) lunaPicker.launch(arrayOf("application/pdf"))
            else homework.launch(arrayOf("application/pdf"))
        }) { read(it,PdfMode.HOMEWORK,cloud) }
    }
    LaunchedEffect(intent,work,screen,worksheetCloud) {
        val i=intent ?: return@LaunchedEffect
        if (work!=null || worksheetCloud!=null) return@LaunchedEffect
        val sharing=i.action==Intent.ACTION_SEND || i.action==Intent.ACTION_SEND_MULTIPLE
        if (sharing && screen!="app") {
            screen="app"
            return@LaunchedEffect
        }
        received.value=null
        if (i.action==Intent.ACTION_VIEW) {
            i.data?.takeIf(account.auth::accepts)?.let {
                showAccount=true
                account.callback(it)
            }
        }
        if (sharing && i.type?.startsWith("image/")==true) {
            val sources=runCatching {
                val streams=if(i.action==Intent.ACTION_SEND_MULTIPLE)
                    IntentCompat.getParcelableArrayListExtra(i,Intent.EXTRA_STREAM,Uri::class.java).orEmpty()
                else listOfNotNull(IntentCompat.getParcelableExtra(i,Intent.EXTRA_STREAM,Uri::class.java))
                streams.ifEmpty {
                    i.clipData?.let { data -> List(minOf(7,data.itemCount)) { data.getItemAt(it).uri } }.orEmpty().filterNotNull()
                }
            }.getOrNull()
            if (sources.isNullOrEmpty() || sources.size>WorksheetImages.MAX_PAGES) {
                vm.notice.value=UiMessage("Teile ein bis sechs Bilder.","Share one to six images.")
            } else {
                sharedImages=ArrayList(sources)
                worksheetCloud=false
            }
        } else if (i.action==Intent.ACTION_SEND) {
            when(i.type) {
                "application/pdf" -> {
                    val uri=IntentCompat.getParcelableExtra(i,Intent.EXTRA_STREAM,Uri::class.java) ?: i.clipData?.getItemAt(0)?.uri
                    if (uri?.scheme=="content" && uri.authority!=context.packageName+".fileprovider") read(uri,PdfMode.POSITIONED)
                }
                else -> vm.notice.value=UiMessage("Bitte eine getippte PDF teilen.","Share a typed PDF.")
            }
        }
    }
    val disclosure by vm.luna.disclosure.collectAsState()
    LunaDialogs(vm,disclosure,{showAccount=true}) { source -> read(source,PdfMode.HOMEWORK,true) }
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

    fun enter(value: String) {
        name=value
        prefs.edit().putString("name",value).putBoolean("entered",true).apply()
        screen="app"
    }
    fun chooseLunaWorksheet() {
        when {
            !account.auth.isConfigured() -> vm.luna.failure.value="not_configured"
            account.auth.currentSession()==null -> showAccount=true
            else -> worksheetCloud=true
        }
    }
    fun collectSheet() { collect.launch(arrayOf("application/pdf")) }
    LaunchedEffect(route) {
        if (route!=null && route!=Routes.Home) screen="app"
    }
    when(screen) {
        "welcome" -> { Welcome({screen="first"},{enter("")}); return }
        "first","personal" -> {
            fun leave() {screen=if(screen=="first") "welcome" else "app"}
            BackHandler { leave() }
            Personal(name,screen=="first",::leave,::enter,if(account.auth.isConfigured()) ({showAccount=true}) else null)
            return
        }
    }
    val nextStep=when {
        fromPreview -> tr("Mit einer passenden Schrift kommst du zurück zur Vorschau.",
            "Once your handwriting is ready, you’ll return to the preview.")
        pdf!=null -> tr("Deine PDF wartet. Sobald die Schrift passt, öffnet sich die Vorschau automatisch.",
            "Your PDF is waiting. The preview opens automatically when your handwriting is ready.")
        creating && route=="review" -> tr("Nach dem Speichern wählst du die getippte PDF mit deinem Text.",
            "After saving, choose the typed PDF with your text.")
        creating -> tr("Sobald deine Schrift bereit ist, wählst du die getippte PDF mit deinem Text.",
            "Once your handwriting is ready, choose the typed PDF with your text.")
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
                },fontSize=17.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                Spacer(Modifier.size(48.dp))
            }
        }
    }) { padding ->
        NavHost(nav,Routes.Home,Modifier.padding(padding).imePadding()) {
            composable(Routes.Home) {
                Home(vm,profile,vm.readyProfile()!=null,name,{screen="personal"},{setup(profile?.usable()==false)},{go("studio-editor")},{go("library")},::create,::chooseLunaWorksheet) {
                    worksheetCloud=false
                }
            }
            composable("library") {
                BackHandler { back() }
                LibraryScreen(vm) { go("studio-editor") }
            }
            composable("sheets") {
                Sheets(profile,{book,included -> vm.publish(null,choose={template.launch(book.exportName(com.handscript.app.i18n.AppLanguage.german)+".pdf")},book=book,included=included)},::collectSheet)
            }
            composable(Routes.Handwriting) {
                BackHandler { back() }
                Profiles(vm,profile,all,nextStep,expanded,{go("sheets")},
                    { notebook.launch(arrayOf("application/pdf")) },::create) { profileFile.launch(arrayOf("application/json","text/plain","application/octet-stream")) }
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
fun Confirm(label: String,cancel: ()->Unit,yes: ()->Unit) {
    AlertDialog(onDismissRequest=cancel,title={Text(label)},confirmButton={TextButton(yes) { Text(tr("Löschen","Delete")) }},
        dismissButton={TextButton(cancel) { Text(tr("Abbrechen","Cancel")) }})
}
