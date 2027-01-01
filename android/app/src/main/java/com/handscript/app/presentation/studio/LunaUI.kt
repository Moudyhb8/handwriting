package com.handscript.app.presentation.studio

import com.handscript.app.ai.remote.AnswerMode
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.handscript.app.BuildConfig
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*

@Composable
internal fun LunaDialogs(vm:StudioModel, plan:Disclosure?, login:(Uri?)->Unit, retry:(Uri)->Unit) {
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
        if (vm.retryCloud.value != null && vm.pendingSheet.value == vm.retryCloud.value) vm.forgetSheet()
        vm.discardWorksheet(vm.retryCloud.value)
        vm.luna.failure.value=null
        vm.retryCloud.value=null
        vm.luna.reported.value=false
    }
    if(failure!=null || reported) {
        AlertDialog(onDismissRequest=::close,
            title={Text(if(reported) tr("Meldung erhalten","Report received") else "Luna")},
            text={Text(if(reported) tr("Danke. Deine Meldung wurde zur Prüfung gespeichert.",
                "Thank you. Your report was saved for review.") else cloudMessage(failure),
                Modifier.verticalScroll(rememberScrollState()))},
            confirmButton={
                if(failure=="unauthorized") TextButton({val uri=vm.retryCloud.value;vm.retryCloud.value=null;close();login(uri)}) { Text(tr("Zum Konto","Open account")) }
                else source?.takeIf { failure in listOf("network","timeout","incomplete","provider_unavailable","invalid_output") }?.let { uri ->
                    TextButton({vm.retryCloud.value=null;close();retry(uri)}) { Text(tr("Erneut prüfen","Review again")) }
                }
            },
            dismissButton={TextButton(::close) { Text(tr("Schließen","Close")) }})
    }
}

private fun cloudMessage(code:String?)=when(code) {
    "revision_conflict"->tr("Auf dem anderen Gerät wurde eine neuere Fassung gespeichert. Öffne das Dokument erneut.",
        "A newer version was saved on the other device. Reopen this document.")
    "duplicate_request"->tr("Dieser Auftrag wurde bereits angenommen. Für die Wiederholung wird keine weitere Anfrage berechnet.",
        "This request was already accepted. The duplicate won’t be charged again.")
    "unauthorized"->tr("Für Luna mit einem bestätigten Konto anmelden. Für Meldungen das ursprüngliche Konto verwenden.",
        "Sign in with a confirmed account for Luna. Use the original account for reports.")
    "not_configured"->tr("Der KI-Dienst ist in dieser Version nicht eingerichtet.",
        "The AI service is not configured in this version.")
    "missing_secret","provider_key"->tr("Luna kann gerade keine Anfragen bearbeiten. Bitte kontaktiere den Support.",
        "Luna can’t handle requests right now. Please contact support.")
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
private fun AnswerOptions(mode:AnswerMode,choose:(AnswerMode)->Unit) {
    val options=listOf(
        AnswerMode.RESULT to tr("Nur Ergebnis","Result only"),
        AnswerMode.WORKING to tr("Mit Lösungsweg","Show working"),
        AnswerMode.DETAILED to tr("Ausführlich erklärt","Explain in detail")
    )
    var open by remember { mutableStateOf(false) }
    val current=options.first { it.first==mode }.second
    val state=if(open) tr("Ausgeklappt","Expanded") else tr("Eingeklappt","Collapsed")
    TextButton({open=!open},Modifier.fillMaxWidth().semantics { stateDescription=state }) {
        Text(tr("Antwort","Answer")+" · "+current,Modifier.weight(1f))
        Icon(if(open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,null)
    }
    if(open) Column(Modifier.selectableGroup()) {
        for ((option,label) in options) {
            Row(Modifier.fillMaxWidth().heightIn(min=48.dp)
                .selectable(mode==option,role=Role.RadioButton) { choose(option);open=false },
                verticalAlignment=Alignment.CenterVertically) {
                RadioButton(mode==option,null,Modifier.size(48.dp))
                Text(label)
            }
        }
        Detail(tr("Geforderte Begründungen bleiben erhalten.","Required explanations are kept."))
    }
}

@Composable
private fun Consent(plan:Disclosure,cancel:()->Unit,onFailure:()->Unit) {
    val sheet=plan.worksheet
    var selected by remember { mutableStateOf(sheet?.suggested.orEmpty()) }
    var pages by remember { mutableStateOf(sheet?.pages?.map { it.number }?.toSet().orEmpty()) }
    var mode by remember { mutableStateOf(AnswerMode.WORKING) }
    fun select(id:Int,on:Boolean) { selected=if(on) selected+id else selected-id }
    WorksheetDialog(tr("An OpenAI senden?","Send to OpenAI?"),cancel,confirm={
        Button({ plan.accepted.complete(Selection(selected,pages,mode)) },enabled=if(sheet==null) selected.isNotEmpty() else pages.isNotEmpty()) {
            Text(tr("Jetzt senden","Send now"))
        }
    }) {
        Text(if(sheet!=null) tr("OpenAI erhält den Text der gewählten Seiten, die markierten ganzen Seitenbilder und deinen Antwortwunsch.",
            "OpenAI receives the text of selected pages, checked full-page images and your answer preference.")
        else tr("OpenAI erhält die markierten Ausschnitte zur Zuordnung. Dein gespeichertes Profil wird nicht mitgesendet.",
            "OpenAI receives the selected samples for labeling. Your saved profile is not included."))
        Detail(tr("Supabase prüft dein Konto, zählt Anfragen und leitet die Auswahl mit Sprache und Seiten- oder Bildnummern weiter.",
            "Supabase checks your account, counts requests and forwards your selection with language and page or image numbers."))
        Text(tr("Keine Namen, Unterschriften oder fremden Daten senden. Der Versand lässt sich nicht rückgängig machen.",
            "Exclude names, signatures and other people’s data. Sending cannot be undone."),
            style=MaterialTheme.typography.bodyMedium)
        if(sheet!=null) {
            AnswerOptions(mode) { mode=it }
            val count=pages.count { it in selected }
            Text(tr("Seiten · ${pages.size} von ${sheet.pages.size}   Bilder · $count",
                "Pages · ${pages.size} of ${sheet.pages.size}   Images · $count"),
                Modifier.semantics { liveRegion=LiveRegionMode.Polite },style=MaterialTheme.typography.titleSmall)
            sheet.pages.forEach { p ->
                HorizontalDivider()
                Toggle(tr("Seite ","Page ")+p.number,p.number in pages) { pages=if(it) pages+p.number else pages-p.number }
                if(p.number !in pages) return@forEach
                if(p.text.isNotBlank()) {
                    Toggle(tr("Seitenbild mitsenden","Include page image"),p.number in selected) { select(p.number,it) }
                } else Detail(tr("Ohne erkannten Text ist das Seitenbild nötig.","A page image is required when no text was detected."))
                if(p.number in selected) p.image?.let { UploadImage(it,true,onFailure) }
                if(p.text.isNotBlank()) Text(p.text,style=MaterialTheme.typography.bodyMedium)
            }
        } else {
            Text(tr("Ausschnitte · ${selected.size} von ${plan.crops.size}",
                "Samples · ${selected.size} of ${plan.crops.size}"),
                Modifier.semantics { liveRegion=LiveRegionMode.Polite },style=MaterialTheme.typography.titleSmall)
            plan.crops.forEach { item ->
                HorizontalDivider()
                UploadImage(item.crop.image,false,onFailure)
                Toggle(tr("Seite ${item.part.page} · Ausschnitt ${item.crop.id}",
                    "Page ${item.part.page} · Sample ${item.crop.id}"),item.crop.id in selected) { select(item.crop.id,it) }
            }
        }
    }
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
    WorksheetDialog(tr("KI-Ausgabe melden","Report AI output"),cancel={ open=false },confirm={
        Button({open=false;vm.reportAi(run,reason)},enabled=reason.isNotEmpty()) {
            Text(tr("Meldung senden","Send report"))
        }
    }) {
        Detail(tr("Der Betreiber erhält über Supabase den Grund und die Vorgangsnummer zu deinem Konto. Dokument, Bilder und Antwort werden nicht mitgesendet.",
            "Supabase sends the operator the reason and the run ID linked to your account. No document, images or response are attached."))
        Column(Modifier.selectableGroup()) {
            reasons.forEach { (id,label) ->
                Row(Modifier.fillMaxWidth().heightIn(min=48.dp)
                    .selectable(reason==id,role=Role.RadioButton) { reason=id },
                    verticalAlignment=Alignment.CenterVertically) {
                    RadioButton(reason==id,null,Modifier.size(48.dp))
                    Text(label)
                }
            }
        }
    }
}

@Composable
internal fun LunaReview(vm:StudioModel,sample:SampleReview,done:()->Unit) {
    val preview by vm.luna.preview.collectAsState()
    val matcher=remember(sample) { NoteMatch(sample.base) }
    val labels=remember(sample) { mutableStateMapOf<Int,String>() }
    val accepted=remember(sample) { mutableStateMapOf<Int,Boolean>() }
    val letters=remember(sample) { mutableStateMapOf<Int,Boolean>() }
    fun back() {
        if(preview!=null) vm.luna.preview.value=null else vm.luna.discard()
    }
    BackHandler { back() }
    var index by remember(sample) { mutableIntStateOf(0) }
    val items=sample.candidates.mapNotNull { c ->
        val id=c.reading.id
        val label=labels[id] ?: c.reading.label
        if(c.reading.usable && accepted[id]==true && validLabel(label)) Approved(c,label,letters[id]==true) else null
    }
    key(preview!=null,index) {
        PageColumn {
            SectionTitle(if(preview==null) tr("Zuordnungen prüfen","Review labels") else tr("Schriftvorschau","Writing preview"))
            val p=preview
            if(p!=null) {
                var name by remember(p) { mutableStateOf(p.name) }
                var details by remember { mutableStateOf(false) }
                TestLine(p)
                OutlinedTextField(name,{name=it.take(60)},Modifier.fillMaxWidth(),
                    label={Text(tr("Profilname","Profile name"))},singleLine=true)
                val evidence=remember(p) { p.coverage() }
                if(!evidence.text) Detail(tr("Für Texte brauchst du acht verschiedene Buchstaben. Du kannst nach dem Speichern weitere hinzufügen.",
                    "Text needs eight different letters. You can add more after saving."))
                Action(tr("Profil speichern","Save profile"),true,name.isNotBlank()) { vm.saveProfile(p.copy(name=name.trim())) { vm.luna.discard();done() } }
                Action(tr("Zuordnungen ändern","Edit labels")) { back() }
                TextButton({details=!details}) {
                    Text(if(details) tr("Details ausblenden","Hide details") else tr("Erkennungsdetails","Recognition details"))
                }
                if(details) CoverageInfo(p)
            } else {
                Detail(tr("Prüfe den Vorschlag der KI. Nur bestätigte Ausschnitte werden übernommen.",
                    "Check the AI suggestion. Only confirmed samples will be added."))
                if(sample.candidates.size>1) Row(Modifier.fillMaxWidth(),
                    horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    IconButton({index--},enabled=index>0) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack,tr("Vorheriger Ausschnitt","Previous sample"))
                    }
                    Text(tr("Ausschnitt ${index+1} von ${sample.candidates.size}",
                        "Sample ${index+1} of ${sample.candidates.size}"),
                        Modifier.weight(1f).semantics { liveRegion=LiveRegionMode.Polite })
                }
                sample.candidates.getOrNull(index)?.let { candidate ->
                    val r=candidate.reading
                    val tile=candidate.tile
                    val id=r.id
                    val text=labels[id] ?: r.label
                    val valid=validLabel(text) && tile.plausibleFor(text)
                    Detail(tr("Seite ${tile.page}","Page ${tile.page}"))
                    Image(remember(tile) { tile.preview().asImageBitmap() },tr("Schriftprobe","Sample"),
                        Modifier.fillMaxWidth().height(80.dp).background(Color.White))
                    if(!r.usable) {
                        Detail(tr("Nicht lesbar. Dieser Ausschnitt wird übersprungen.","Unreadable. This sample will be skipped."))
                        return@let
                    }
                    if(r.uncertain) Text(tr("Unsichere Zuordnung. Prüfe jeden Buchstaben.",
                        "Uncertain match. Check each letter."),color=scheme.error)
                    OutlinedTextField(text,{ labels[id]=it.take(24);accepted[id]=false;letters[id]=false },
                        Modifier.fillMaxWidth(),label={Text(tr("Zeichen oder Wort","Character or word"))},singleLine=true,isError=!valid)
                    if(valid) {
                        val parts=remember(text,tile,matcher) { tile.reviewedLetters(text,matcher) }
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
                            Toggle(tr("Getrennte Buchstaben lernen · ","Learn separate letters · ")+parts.joinToString(" ") { it.label },
                                letters[id]==true) { letters[id]=it;accepted[id]=false }
                        }
                        Toggle(tr("Zuordnung bestätigen","Confirm label"),accepted[id]==true) { accepted[id]=it }
                    } else Detail(tr("Ein einzelnes Zeichen oder ein lesbares Wort eingeben.","Enter a single character or a legible word."))
                }
                if(index<sample.candidates.lastIndex) {
                    val checked=accepted[sample.candidates[index].reading.id]==true
                    Action(if(checked) tr("Weiter","Next") else tr("Überspringen","Skip"),primary=checked) { index++ }
                }
                if(items.isNotEmpty()) Action(tr("Vorschau","Preview")+" · "+items.size,
                    primary=index==sample.candidates.lastIndex) { vm.previewNotes(items) }
                else if(index==sample.candidates.lastIndex) Detail(if(sample.candidates.any { it.reading.usable })
                    tr("Bestätige mindestens eine Zuordnung für die Vorschau.",
                        "Confirm at least one label to preview your handwriting.")
                    else tr("Verwirf diese Auswahl und wähle besser lesbare Ausschnitte.",
                        "Discard this selection and choose clearer samples."))
                TextButton({ back() }) { Text(tr("Verwerfen","Discard")) }
            }
            ReportButton(vm,sample.run,true)
        }
    }
}
