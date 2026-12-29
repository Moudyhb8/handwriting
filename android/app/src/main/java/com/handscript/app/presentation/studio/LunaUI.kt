package com.handscript.app.presentation.studio

import com.handscript.app.ai.remote.AnswerMode
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.handscript.app.BuildConfig
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*

@Composable
internal fun LunaDialogs(vm:StudioModel, plan:Disclosure?, login:()->Unit, retry:(Uri)->Unit) {
    if(plan!=null) key(plan) {
        Consent(plan,vm::cancel) {
            vm.cancel()
            vm.luna.failure.value="image_failed"
        }
    }
    val failure by vm.luna.failure.collectAsState()
    val reported by vm.luna.reported.collectAsState()
    val source by vm.retryCloud.collectAsState()
    fun close() {
        vm.discardWorksheet(vm.retryCloud.value)
        vm.luna.failure.value=null
        vm.retryCloud.value=null
        vm.luna.reported.value=false
    }
    if(failure!=null || reported) {
        AlertDialog(onDismissRequest=::close,
            title={Text(if(reported) tr("Meldung erhalten","Report received") else "Luna")},
            text={Text(if(reported) tr("Danke. Deine Meldung wurde zur Prüfung gespeichert.",
                "Thank you. Your report was saved for review.") else cloudMessage(failure))},
            confirmButton={
                if(failure=="unauthorized") TextButton({close();login()}) { Text(tr("Zum Konto","Open account")) }
                else source?.takeIf { failure in listOf("network","timeout","incomplete","provider_unavailable","invalid_output") }?.let { uri ->
                    TextButton({vm.retryCloud.value=null;close();retry(uri)}) { Text(tr("Erneut prüfen","Review again")) }
                }
            },
            dismissButton={TextButton(::close) { Text(tr("Schließen","Close")) }})
    }
}

private fun cloudMessage(code:String?)=when(code) {
    "duplicate_request"->tr("Dieser Auftrag wurde bereits angenommen. Für die Wiederholung wird keine weitere Anfrage berechnet.",
        "This request was already accepted. The duplicate won’t be charged again.")
    "unauthorized"->tr("Für Luna mit einem bestätigten Konto anmelden. Für Meldungen das ursprüngliche Konto verwenden.",
        "Sign in with a confirmed account for Luna. Use the original account for reports.")
    "not_configured"->tr("In dieser App ist noch kein Supabase-Projekt für Luna eingerichtet.",
        "No Supabase project has been configured for Luna in this app.")
    "missing_secret"->tr("Der OpenAI-Schlüssel fehlt auf dem Server. Bitte den Betreiber informieren.",
        "The server is missing its OpenAI key. Please contact the operator.")
    "image_failed"->tr("Bildvorschau fehlgeschlagen. Wähle eine andere Seite oder Probe.",
        "Could not preview the image. Choose a different page or sample.")
    "network"->tr("Verbindung fehlgeschlagen. Prüfe deinen Internetzugang.","Connection failed. Check your internet access.")
    "timeout","incomplete"->tr("Keine vollständige Antwort erhalten. Versuche es mit weniger Material.",
        "No complete response received. Try a smaller selection.")
    "limit"->tr("Anfragelimit erreicht. Bitte später erneut versuchen.","Request limit reached. Try again later.")
    "limit_size","invalid_input"->tr("Auswahl zu groß oder ungültig. Wähle weniger Ausschnitte oder bis zu sechs Seiten mit insgesamt höchstens 32.000 Zeichen.",
        "Invalid or oversized input. Select fewer samples or up to six pages with at most 32,000 characters in total.")
    "invalid_output"->tr("Die Antwort war unvollständig oder ungültig. Wähle eine klarere Vorlage.",
        "The response was incomplete or invalid. Try a clearer sample.")
    "unsafe"->tr("Diese Anfrage oder Antwort wurde aus Sicherheitsgründen blockiert.",
        "This request or response was blocked for safety reasons.")
    "profile_failed"->tr("Schriftprobe konnte nicht verarbeitet werden. Prüfe den Speicherplatz und wähle weniger Ausschnitte.",
        "Could not process the handwriting sample. Check available storage and select fewer samples.")
    "no_samples"->tr("Keine neue brauchbare Probe. Wähle weitere gut lesbare Ausschnitte.",
        "No new usable samples. Choose more clearly written samples.")
    "provider_key"->tr("OpenAI hat den Serverzugang abgelehnt. Bitte den Betreiber informieren.",
        "OpenAI rejected the server credentials. Please contact the operator.")
    "provider_unavailable"->tr("Luna ist derzeit nicht verfügbar. Bitte später erneut versuchen.",
        "Luna is currently unavailable. Try again later.")
    "unknown_run"->tr("Diese Ausgabe ist für dein Konto nicht verfügbar.","This output is unavailable for your account.")
    else->tr("Die Cloud-Funktion ist noch nicht bereit oder nicht erreichbar. Die lokalen Funktionen bleiben verfügbar.",
        "The cloud function is not ready or cannot be reached. Local features are still available.")
}

@Composable
private fun UploadImage(data:String,page:Boolean,onFailure:()->Unit) {
    val bitmap=remember(data) {
        val bytes=Base64.decode(data,Base64.NO_WRAP)
        BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply {
            inSampleSize=if(page) 2 else 1
        })?.asImageBitmap()
    }
    if(bitmap==null) {
        LaunchedEffect(data) { onFailure() }
        return
    }
    Image(bitmap,tr("Bild zur Freigabe","Image for review"),
        Modifier.fillMaxWidth().height(if(page) 320.dp else 70.dp).background(Color.White))
}

@Composable
private fun Consent(plan:Disclosure,cancel:()->Unit,onFailure:()->Unit) {
    val sheet=plan.worksheet
    var selected by remember { mutableStateOf(sheet?.suggested.orEmpty()) }
    var pages by remember { mutableStateOf(sheet?.pages?.map { it.number }?.toSet().orEmpty()) }
    var mode by remember { mutableStateOf(AnswerMode.WORKING) }
    fun select(id:Int,on:Boolean) { selected=if(on) selected+id else selected-id }
    AlertDialog(onDismissRequest=cancel,title={Text(tr("An OpenAI senden?","Send to OpenAI?"))},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(if(sheet!=null) tr("Luna erhält den Text der ausgewählten Seiten und die markierten vollständigen Seitenbilder. Scans ohne Text benötigen das Bild.",
                "Luna receives the text of selected pages and the selected full page images. Scans without text require the image.")
            else tr("Luna erhält nur die markierten Bilder zur Zeichenzuordnung. Die Formen bleiben lokal im Profil.",
                "Luna receives only the selected images for labeling. Your profile uses the local shapes."))
            Text(tr("Über Supabase mit Sprachvorgabe und Seiten- oder Bildnummer. Supabase prüft dein Konto und zählt Anfragen. Keine Namen, Unterschriften oder fremden Daten senden. Nach dem Senden kann Abbrechen die Übertragung nicht rückgängig machen.",
                "Sent via Supabase with a language hint and page or image numbers. Supabase checks your account and counts requests. Exclude names, signatures and other people's data. Cancelling cannot undo a transfer."))
            if (sheet != null) {
                Text(tr("Antwortmodus","Answer mode"),style=MaterialTheme.typography.titleSmall)
                for ((option,label) in listOf(
                    AnswerMode.RESULT to tr("Nur Ergebnis","Result only"),
                    AnswerMode.WORKING to tr("Mit Lösungsweg","Show working"),
                    AnswerMode.DETAILED to tr("Ausführlich erklärt","Explain in detail")
                )) {
                    Row(Modifier.fillMaxWidth().clickable { mode=option },
                        verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                        RadioButton(mode==option,{mode=option})
                        Text(label)
                    }
                }
                Text(tr("Die Auswahl wird mitgesendet. Geforderte Begründungen bleiben erhalten.",
                    "Your choice is sent with the worksheet. Required explanations are kept."))
            }
            sheet?.pages?.forEach { p ->
                HorizontalDivider()
                Toggle(tr("Seite ","Page ")+p.number,p.number in pages) { pages=if(it) pages+p.number else pages-p.number }
                if(p.number !in pages) return@forEach
                if(p.text.isNotBlank()) {
                    Text(p.text)
                    Toggle(tr("Seitenbild mitsenden","Include page image"),p.number in selected) { select(p.number,it) }
                } else Text(tr("Seitenbild erforderlich","Page image required"))
                if(p.number in selected) p.image?.let { UploadImage(it,true,onFailure) }
            }
            plan.crops.forEach { item ->
                HorizontalDivider()
                UploadImage(item.crop.image,false,onFailure)
                Toggle(tr("Seite ","Page ")+item.part.page+" · "+item.crop.id,item.crop.id in selected) { select(item.crop.id,it) }
            }
        }
    },confirmButton={
        TextButton({ plan.accepted.complete(Selection(selected,pages,mode)) },enabled=if(sheet==null) selected.isNotEmpty() else pages.isNotEmpty()) {
            Text(tr("Jetzt senden","Send now"))
        }
    },dismissButton={TextButton(cancel) { Text(tr("Abbrechen","Cancel")) }})
}

@Composable
internal fun ReportButton(vm:StudioModel,run:String,profile:Boolean=false) {
    if(!BuildConfig.HW_LUNA || run.isBlank()) return
    var open by remember(run) { mutableStateOf(false) }
    TextButton({open=true}) {
        Text(if(profile) tr("KI-Zuordnung melden","Report AI label") else tr("KI-Lösung melden","Report AI solution"))
    }
    if(!open) return
    val reasons=listOf("harm" to tr("Gefährlich","Harmful"),"offensive" to tr("Anstößig","Offensive"),
        "privacy" to tr("Datenschutz","Privacy"),"misleading" to tr("Irreführend","Misleading"),"other" to tr("Sonstiges","Other"))
    var reason by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest={open=false},title={Text(tr("KI-Ausgabe melden","Report AI output"))},text={
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(tr("Der Betreiber erhält über Supabase die Kategorie und die deinem Konto zugeordnete Vorgangs-ID. Dokument, Bilder und Antwort werden nicht mitgesendet.",
                "The operator receives the category and the run ID linked to your account via Supabase. No document, images or response are attached."))
            reasons.forEach { (id,label) ->
                FilterChip(reason==id,{reason=id},{Text(label)})
            }
        }
    },confirmButton={TextButton({open=false;vm.reportAi(run,reason)},enabled=reason.isNotEmpty()) {
        Text(tr("Meldung senden","Send report"))
    }},dismissButton={TextButton({open=false}) { Text(tr("Abbrechen","Cancel")) }})
}

@Composable
internal fun LunaReview(vm:StudioModel,sample:SampleReview,done:()->Unit) {
    val preview by vm.luna.preview.collectAsState()
    val labels=remember(sample) { mutableStateMapOf<Int,String>() }
    val accepted=remember(sample) { mutableStateMapOf<Int,Boolean>() }
    val letters=remember(sample) { mutableStateMapOf<Int,Boolean>() }
    fun back() {
        if(preview!=null) vm.luna.preview.value=null else vm.luna.discard()
    }
    BackHandler { back() }
    val items=sample.candidates.mapNotNull { c ->
        val id=c.reading.id
        val label=labels[id] ?: c.reading.label
        if(accepted[id]==true && validLabel(label)) Approved(c,label,letters[id]==true) else null
    }
    key(preview!=null) {
        PageColumn {
            SectionTitle(if(preview==null) tr("Zuordnungen prüfen","Review labels") else tr("Schriftvorschau","Writing preview"))
            ReportButton(vm,sample.run,true)
            val p=preview
            if(p!=null) {
                var name by remember(p) { mutableStateOf(p.name) }
                OutlinedTextField(name,{name=it.take(60)},label={Text(tr("Profilname","Profile name"))},singleLine=true)
                TestLine(p)
                CoverageInfo(p)
                val evidence=remember(p) { p.coverage() }
                if(!evidence.text) Detail(tr("Für Fließtext brauchst du acht verschiedene Buchstaben. Ergänze bei Bedarf eine Vorlage mit einzelnen Buchstaben.",
                    "You need eight distinct letters for text. Add a template with separate letters if needed."))
                Detail(tr("Nur bestätigte Proben werden übernommen. Geschätzte Formen bleiben getrennt.",
                    "Only confirmed samples will be added. Estimated shapes stay separate."))
                Action(tr("Profil speichern","Save profile"),true,name.isNotBlank()) { vm.saveProfile(p.copy(name=name.trim())) { vm.luna.discard();done() } }
                Action(tr("Zuordnungen ändern","Edit labels")) { back() }
            } else {
                Detail(tr("Prüfe jede KI-Zuordnung. Gleiche Zeichen können mehrere Varianten haben. Unmarkierte Proben werden übersprungen.",
                    "Check each AI label. A character can have several variants. Unchecked samples will be skipped."))
                sample.candidates.forEach { candidate ->
                    val r=candidate.reading
                    val tile=candidate.tile
                    val id=r.id
                    val text=labels[id] ?: r.label
                    val valid=validLabel(text) && tile.plausibleFor(text)
                    HorizontalDivider()
                    Detail(tr("Seite ","Page ")+tile.page+" · "+id+" · "+when {
                        !r.usable -> tr("Ungeeignet oder unleserlich","Unusable or unreadable")
                        r.uncertain -> tr("Unsicher","Uncertain")
                        else -> tr("Vorgeschlagene Variante","Suggested variant")
                    })
                    Image(remember(tile) { tile.preview().asImageBitmap() },tr("Schriftprobe","Sample"),
                        Modifier.fillMaxWidth().height(80.dp).background(Color.White))
                    OutlinedTextField(text,{ labels[id]=it.take(24);accepted[id]=false;letters[id]=false },
                        label={Text(tr("Zeichen oder Wort","Character or word"))},singleLine=true,isError=!valid)
                    if(valid) {
                        val parts=remember(text,tile) { tile.isolated(text).filter { it.second.plausibleLetter() } }
                        if(text.length>1 && parts.isNotEmpty()) {
                            Row(Modifier.horizontalScroll(rememberScrollState())) {
                                parts.forEach { (letter,part) ->
                                    Column(Modifier.padding(end=8.dp)) {
                                        Image(remember(part) { part.preview().asImageBitmap() },letter,
                                            Modifier.size(44.dp).background(Color.White))
                                        Text(letter)
                                    }
                                }
                            }
                            Toggle(tr("Getrennte Buchstaben lernen · ","Learn separate letters · ")+parts.joinToString(" ") { it.first.toString() },
                                letters[id]==true) { letters[id]=it;accepted[id]=false }
                        }
                        Toggle(tr("Zuordnung bestätigen","Confirm label"),accepted[id]==true) { accepted[id]=it }
                    } else Detail(tr("Ein einzelnes Zeichen oder ein lesbares Wort eingeben.","Enter a single character or a legible word."))
                }
                Action(tr("Vorschau","Preview")+" · "+items.size,true,items.isNotEmpty()) { vm.previewNotes(items) }
                Action(tr("Verwerfen","Discard")) { back() }
            }
        }
    }
}
