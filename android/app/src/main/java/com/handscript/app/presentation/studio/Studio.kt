@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.handscript.app.presentation.studio

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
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
    val msg by vm.notice.collectAsState()
    val pdf by vm.incoming.collectAsState()
    val intent by received.collectAsState()
    val all by vm.store.profiles.collectAsState()
    val active by vm.store.activeProfileId.collectAsState()
    val profile=all.find { it.id==active } ?: all.firstOrNull()
    val snackbar=remember { SnackbarHostState() }
    fun go(page: String) { nav.navigate(page) { launchSingleTop=true } }
    fun back() {
        if (route=="studio-editor") vm.flush()
        if (route=="notes") vm.notes.value=emptyList()
        if (route=="scan") vm.scans.value=emptyList()
        if (route=="review") vm.review.value=emptyList()
        nav.popBackStack()
    }
    fun read(uri: Uri, mode: PdfMode) {
        vm.incoming.value=null
        vm.read(uri,mode) { go(when(mode) { PdfMode.NOTES -> "notes"; PdfMode.SAMPLE -> "review"; PdfMode.SCAN -> "scan"; else -> "studio-editor" }) }
    }
    val template=rememberLauncherForActivityResult(CreateDocument("application/pdf")) { uri ->
        vm.finishSave(uri)
    }
    val collect=rememberLauncherForActivityResult(OpenDocument()) { it?.let { read(it,PdfMode.SAMPLE) } }
    val notebook=rememberLauncherForActivityResult(OpenDocument()) { it?.let { read(it,PdfMode.NOTES) } }
    val typed=rememberLauncherForActivityResult(OpenDocument()) { it?.let { vm.incoming.value=it } }
    LaunchedEffect(Unit) { vm.restore() }
    LaunchedEffect(msg) {
        if (msg.isNotBlank()) {
            snackbar.showSnackbar(msg)
            vm.notice.value=""
        }
    }
    val prefs=remember { context.getSharedPreferences("entry",0) }
    var name by remember { mutableStateOf(prefs.getString("name","").orEmpty()) }
    var screen by rememberSaveable { mutableStateOf(
        if (prefs.getBoolean("entered",false) || profile!=null || intent?.action==Intent.ACTION_SEND) "app" else "welcome"
    ) }
    var showAccount by rememberSaveable { mutableStateOf(false) }
    if (showAccount) Account(account) { showAccount=false }
    LaunchedEffect(intent,work,screen) {
        val i=intent ?: return@LaunchedEffect
        if (work!=null) return@LaunchedEffect
        if (i.action==Intent.ACTION_SEND && screen!="app") {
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
        if (i.action==Intent.ACTION_SEND) {
            when(i.type) {
                "application/pdf" -> {
                    val uri=IntentCompat.getParcelableExtra(i,Intent.EXTRA_STREAM,Uri::class.java) ?: i.clipData?.getItemAt(0)?.uri
                    if (uri?.scheme=="content" && uri.authority!=context.packageName+".fileprovider") vm.incoming.value=uri
                }
                "text/plain" -> i.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.takeIf { it.length in 1..50000 }?.let {
                    vm.new(it)
                    go("studio-editor")
                }
            }
        }
    }
    pdf?.let { uri ->
        ImportOptions({vm.incoming.value=null},{read(uri,PdfMode.POSITIONED)},{read(uri,PdfMode.FLOW)},{read(uri,PdfMode.SAMPLE)},{read(uri,PdfMode.SCAN)},{read(uri,PdfMode.NOTES)})
    }
    val copying=work?.label==tr("Datei schreiben","Writing file")
    if (work!=null) AlertDialog(onDismissRequest={if(!copying) vm.cancel()},title={Text(work!!.label)},text={
        val w=work!!
        Column {
            if (w.total>0) {
                LinearProgressIndicator(progress={ w.done.toFloat()/w.total })
                Text("${w.done} / ${w.total}")
            } else LinearProgressIndicator()
        }
    },confirmButton={if(!copying) TextButton(vm::cancel) { Text(tr("Abbrechen","Cancel")) }})

    fun enter(value: String) {
        name=value
        prefs.edit().putString("name",value).putBoolean("entered",true).apply()
        screen="app"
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
            Personal(name,screen=="first",::leave,::enter,{showAccount=true}) { screen="app";go("legacy") }
            return
        }
    }
    Scaffold(snackbarHost={ SnackbarHost(snackbar) },topBar={
        if (route!=Routes.Home && route!=null) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal=14.dp,vertical=5.dp),
                horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                RoundButton(Icons.Outlined.ChevronLeft,tr("Zurück","Back")) { back() }
                Text(when(route) {
                    Routes.Handwriting -> tr("Handschrift","Handwriting")
                    "notes" -> tr("Mitschrift prüfen","Review notes")
                    "correct","forms" -> tr("Wortformen","Word forms")
                    "scan" -> tr("Scan prüfen","Review scan")
                    "review" -> tr("Schrift prüfen","Review samples")
                    "studio-editor" -> tr("Dokument","Document")
                    Routes.Capture -> tr("Schreibfläche","Writing pad")
                    "sheets" -> tr("Vorlagen","Templates")
                    else -> "Handwriting"
                },fontSize=17.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                if (route=="studio-editor") RoundButton(Icons.Outlined.Check,tr("Speichern","Save")) { vm.save {} }
                else Spacer(Modifier.size(48.dp))
            }
        }
    }) { padding ->
        NavHost(nav,Routes.Home,Modifier.padding(padding).imePadding()) {
            composable(Routes.Home) {
                Home(vm,profile,name,{screen="personal"},{go(Routes.Handwriting)},{go("studio-editor")},
                    { typed.launch(arrayOf("application/pdf")) },{go("sheets")})
            }
            composable("sheets") {
                Sheets({book -> vm.publish(null,choose={template.launch(book.filename+".pdf")},book=book)},::collectSheet)
            }
            if (com.handscript.app.BuildConfig.DEBUG) composable("legacy") {
                com.handscript.app.presentation.navigation.AppNavigation(startAtWelcome=false)
            }
            composable(Routes.Handwriting) {
                Profiles(vm,profile,all,
                    {go("sheets")},::collectSheet,
                    {go(Routes.capture(it))},{vm.new(); go("studio-editor")},
                    { notebook.launch(arrayOf("application/pdf")) },{go("forms")})
            }
            composable("notes") {
                BackHandler { back() }
                val lines by vm.notes.collectAsState()
                if(lines.isEmpty()) Detail(tr("PDF erneut öffnen.","Reopen the PDF."))
                else NoteReview(vm,lines,profile) {
                    vm.notes.value=emptyList()
                    nav.navigate(Routes.Handwriting) { popUpTo(Routes.Home); launchSingleTop=true }
                }
            }
            composable("forms") { WordLibrary(vm,profile,null) { back() } }
            composable("correct") {
                val draft by vm.draft.collectAsState()
                draft?.let { d -> WordLibrary(vm,all.find { it.id==d.profile.id },d) { back() } }
            }
            composable("scan") {
                BackHandler { back() }
                val pages by vm.scans.collectAsState()
                if (pages.isEmpty()) {
                    Detail(tr("Prüfung beendet. Scan erneut öffnen.","Review closed. Reopen scan."))
                } else ScanReview(pages) { text ->
                    vm.new(text)
                    vm.scans.value=emptyList()
                    nav.navigate("studio-editor") { popUpTo("scan") { inclusive=true } }
                }
            }
            composable("review") {
                BackHandler { back() }
                Review(vm) {
                    nav.navigate(Routes.Handwriting) {
                        popUpTo(Routes.Home)
                        launchSingleTop=true
                    }
                }
            }
            composable(Routes.Capture) { entry ->
                val ch=entry.arguments?.getString("char")?.toIntOrNull()?.toChar() ?: 'a'
                Capture(vm,ch,profile) { updated ->
                    if (nav.previousBackStackEntry?.destination?.route=="studio-editor") {
                        vm.draft.value?.let { vm.change(it.doc,updated) }
                    }
                    nav.popBackStack()
                }
            }
            composable("studio-editor") {
                BackHandler { back() }
                Editor(vm,all,{ ch ->
                    val p=vm.draft.value?.profile ?: standard
                    if (p==standard) vm.saveProfile(HandwritingProfile.create(tr("Meine Schrift","My writing"))) { go(Routes.capture(ch)) }
                    else vm.store.setActive(p.id).also { go(Routes.capture(ch)) }
                },{go(Routes.Handwriting)},{go("correct")})
            }
        }
    }
}

@Composable
fun Confirm(label: String,cancel: ()->Unit,yes: ()->Unit) {
    AlertDialog(onDismissRequest=cancel,title={Text(label)},confirmButton={TextButton(yes) { Text(tr("Löschen","Delete")) }},
        dismissButton={TextButton(cancel) { Text(tr("Abbrechen","Cancel")) }})
}
