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

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import com.handscript.app.data.model.DocumentContent

import com.handscript.app.handwriting.capture.StrokeRecorder
import com.handscript.app.handwriting.normalize.GlyphNormalizer
import com.handscript.app.presentation.components.StrokeCaptureCanvas

@Composable
fun Profiles(vm: StudioModel,p: HandwritingProfile?,profiles: List<HandwritingProfile>,template: ()->Unit,
             collect: ()->Unit,capture: (Char)->Unit,create: ()->Unit,notes: ()->Unit,forms: ()->Unit) {
    var name by remember(p?.id,p?.revision) { mutableStateOf(p?.name.orEmpty()) }
    var remove by remember { mutableStateOf(false) }
    var manage by remember { mutableStateOf(false) }
    var custom by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableIntStateOf(0) }
    if (remove && p!=null) Confirm(tr("Schrift mit allen Varianten löschen? Die Texte bleiben erhalten.",
        "Delete all variants? Your documents keep their text."),{remove=false}) {
        vm.removeProfile(p.id)
        remove=false
    }
    PageColumn {
        if(p==null) {
            Heading(tr("Deine Schrift","Your handwriting"))
            Detail(tr("Nutze die Vorlage in Goodnotes oder schreibe direkt mit dem Stift oder Finger.",
                "Use the Goodnotes sheet or write here with your finger or stylus."))
            Box(Modifier.fillMaxWidth().clip(panel).background(scheme.primaryContainer).padding(10.dp)) {
                Stationery(Modifier.fillMaxWidth().height(170.dp),true)
            }
        } else {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Heading(p.name,29) }
                RoundButton(Icons.Outlined.MoreHoriz,tr("Profil verwalten","Manage profile")) {manage=!manage}
            }
            if(profiles.size>1) Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                profiles.forEach { item -> FilterChip(item.id==p.id,{vm.select(item.id)},{Text(item.name)}) }
            }
            if(manage) {
                OutlinedTextField(name,{name=it.take(60)},label={Text(tr("Profilname","Profile name"))},singleLine=true,modifier=Modifier.fillMaxWidth())
                FlowRow {
                    TextButton({vm.saveProfile(p.copy(name=name.trim())) {manage=false}},enabled=name.isNotBlank() && name!=p.name) {
                        Text(tr("Umbenennen","Rename"))
                    }
                    TextButton({remove=true}) { Text(tr("Löschen","Delete"),color=scheme.error) }
                }
            }
            Detail("${p.coveredCharacterCount()} "+tr("Zeichen","characters")+"   ·   ${p.glyphs.values.sumOf { it.size }} "+tr("Proben","samples"))
            Detail("${p.words.size} "+tr("Wörter","words")+" · ${p.joins.size} "+tr("Verbindungen","connections"))
            if(p.approximations.isNotEmpty()) {
                Detail(tr("Ersatzformen · ","Estimates · ")+p.approximations.keys.joinToString(" "))
                TextButton({ vm.saveProfile(p.copy(approximations=emptyMap())) {} }) {
                    Text(tr("Ersatzformen entfernen","Remove estimates"))
                }
            }
            TestLine(p)
            Action(tr("Neues Dokument","New document"),true,icon=Icons.Outlined.Add,onClick=create)
        }
        SectionTitle(if (p==null) tr("So geht’s","Get started") else tr("Weitere Proben","More samples"))
        Group {
            Option(Icons.Outlined.HistoryEdu,tr("Aus Mitschrift lernen","Learn from notes"),
                tr("Eigene PDF · bis zu 6 Seiten","Your PDF · up to 6 pages"),onClick=notes)
            Rule()
            Option(Icons.Outlined.Gesture,tr("Wörter und Verbindungen","Words and connections"),
                tr("Schreibschrift, etwa sch, ch, ei und st","Joined handwriting, e.g. sch, ch, ei and st"),onClick=forms)
            Rule()
            Option(Icons.Outlined.GridView,tr("Schreibvorlagen","Writing sheets"),tr("Startblatt, Alphabet und Mathe","Starter, alphabet and math"),onClick=template)
            Rule()
            Option(Icons.Outlined.UploadFile,tr("PDF importieren","Import PDF"),tr("Aus Goodnotes oder Dateien","From Goodnotes or files"),onClick=collect)
            Rule()
            Option(Icons.Outlined.Edit,if(p==null) tr("Direkt schreiben","Write here") else tr("Neue Schrift","New profile"),
                tr("Mit Stift oder Finger","With a pen or finger")) {
                vm.saveProfile(HandwritingProfile.create(tr("Meine Schrift","My writing")+" ${profiles.size+1}")) { capture('a') }
            }
        }
        if(p!=null) {
            SectionTitle(tr("Zeichen ergänzen","Add characters"))
            Detail(tr("Tippe auf ein Zeichen und ergänze bis zu fünf Varianten.","Tap a character to add up to five variants."))
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                listOf("a–z","A–Z",tr("Mathe","Math"),"!?").forEachIndexed { i,title ->
                    FilterChip(group==i,{group=i},{Text(title)})
                }
            }
            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                val letters=listOf(CompactSheet.LOWER,CompactSheet.UPPER,CompactSheet.sets[2],CompactSheet.PUNCT+CompactSheet.OTHER)
                letters[group].forEach { ch ->
                    val n=p.variantsFor(ch).size
                    Box(Modifier.size(50.dp).clip(RoundedCornerShape(14.dp)).background(if(n>0) scheme.primaryContainer else scheme.surface)
                        .clickable {capture(ch)},contentAlignment=Alignment.Center) {
                        Text(ch.toString(),fontSize=20.sp)
                        if(n>1) Text("$n",Modifier.align(Alignment.TopEnd).padding(4.dp),fontSize=10.sp,color=accent)
                    }
                }
            }
            OutlinedTextField(custom,{custom=it.take(1).filterNot { c -> c.isSurrogate() || c.isWhitespace() }},
                singleLine=true,label={Text(tr("Anderes Zeichen","Other character"))},trailingIcon={
                    TextButton({capture(custom.first())},enabled=custom.isNotEmpty()) { Text(tr("Schreiben","Write")) }
                },modifier=Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun TestLine(p: HandwritingProfile) {
    val initial=remember(p) {
        listOf("so sieht es aus","miagä?","√(9) + 2² = 7").firstOrNull { p.missingCharacters(it.toList()).isEmpty() }
            ?: p.example()
    }
    var text by remember(p.id,p.revision) { mutableStateOf(initial) }
    val paper = remember(text,p) { preparePaper(DocumentContent(body=text,renderVersion=2,sizePt=30f,marginMm=9f,pageNumbers=false,naturalness=.8f),p) }
    Group {
        TextField(text,{text=it.take(100)},modifier=Modifier.fillMaxWidth(),label={Text(tr("Probesatz","Try a sentence"))},
            singleLine=true,colors=TextFieldDefaults.colors(unfocusedContainerColor=scheme.surface,focusedContainerColor=scheme.surface,
                unfocusedIndicatorColor=scheme.outlineVariant))
        PageView(paper,0,true)
    }
    if (paper.missing.isNotEmpty()) Detail(tr("Fehlt · ","Missing · ")+paper.missing.joinToString(" "))
}

@Composable
fun Review(vm: StudioModel,done: ()->Unit) {
    val items by vm.review.collectAsState()
    val p=remember(items) { vm.imported() }
    var editing by remember { mutableIntStateOf(-1) }
    if (editing in items.indices) CropDialog(items[editing],{ editing=-1 }) { updated ->
        vm.review.value=items.toMutableList().apply { set(editing,updated) }
        editing=-1
    }
    val profiles by vm.store.profiles.collectAsState()
    val activeId by vm.store.activeProfileId.collectAsState()
    val previous=profiles.find { it.id==activeId }
    val suggested=tr("Meine Schrift","My writing")
    val used=profiles.map { it.name }
    var name by rememberSaveable { mutableStateOf(if (suggested !in used) suggested else
        (2..used.size+2).map { "$suggested $it" }.first { it !in used }) }
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {
            val start=items.count { it.glyph!=null }
            Heading("$start / ${items.size} "+tr("erkannt","detected"),28)
            
            Detail(tr("Tippe zum Zuschneiden auf eine Probe. Fehlende Zeichen kannst du später ergänzen.","Tap a sample to crop it. Add missing characters later."))
            Spacer(Modifier.height(16.dp))
            TestLine(p)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(name,{name=it.take(60)},label={Text(tr("Profilname","Profile name"))},singleLine=true,modifier=Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Action(tr("Profil speichern","Save profile"),true,name.isNotBlank() && p.glyphs.isNotEmpty()) {
                vm.saveProfile(p.copy(name=name.trim()),done)
            }
            if (previous!=null) {
                val merged=previous.addSamples(p.glyphs.values.flatten())
                Text(tr("Optional bis zu fünf verschiedene Varianten pro Zeichen in der aktuellen Schrift sammeln.",
                    "Optionally keep up to five distinct variants per character in your current profile."))
                Action(tr("Ergänzen · ","Add to · ")+previous.name,enabled=merged!=previous) {
                    vm.saveProfile(merged,done)
                }
            }
        }
        itemsIndexed(items) { index,sample ->
            ListItem(modifier=Modifier.clip(RoundedCornerShape(18.dp)).clickable(enabled=sample.crop!=null,onClickLabel=tr("Zuschneiden","Crop")) { editing=index },headlineContent={Text(sample.char.toString(),style=MaterialTheme.typography.titleLarge)},
                supportingContent={Text(when(sample.quality) {
                    Quality.OK -> tr("Erkannt","Detected")
                    Quality.EMPTY -> tr("Leer","Empty")
                    Quality.EDGE -> tr("Am Rand · erneut schreiben","Clipped · write again")
                    Quality.UNCLEAR -> tr("Unklar · erneut schreiben","Unclear · write again")
                })},
                trailingContent={
                    sample.crop?.let { Image(it.asImageBitmap(),sample.char.toString(),Modifier.size(80.dp)) }
                })
        }
    }
}

@Composable
fun Capture(vm: StudioModel,ch: Char,profile: HandwritingProfile?,done: (HandwritingProfile)->Unit) {
    val recorder=remember(ch) { StrokeRecorder() }
    val strokes by recorder.strokes.collectAsState()
    val count=profile?.variantsFor(ch)?.size ?: 0
    var form by rememberSaveable(ch) { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        Text("„$ch“",style=MaterialTheme.typography.displayLarge)
        Text(tr("Mit Finger oder Stift schreiben. Varianten","Use a finger or stylus. Variants")+" $count / 5")
        StrokeCaptureCanvas(recorder,Modifier.fillMaxWidth().height(260.dp).semantics {contentDescription=tr("Schreibfläche","Writing pad")})
        FlowRow {
            TextButton({recorder.undoLastStroke()}) { Text(tr("Rückgängig","Undo")) }
            TextButton({recorder.clear()}) { Text(tr("Leeren","Clear")) }
        }
        if(ch.isLetter()) FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf("" to "Standard","sentence" to tr("Satzanfang","Sentence start"),"start" to tr("Wortanfang","Word start"),
                "middle" to tr("Wortmitte","Middle"),"end" to tr("Wortende","End")).forEach { (key,title) ->
                FilterChip(form==key,{form=key},{Text(title)})
            }
        }
        Action(if (count>=5) tr("Älteste Variante ersetzen","Replace oldest variant") else tr("Zeichen speichern","Save character"),
            true,strokes.isNotEmpty() && profile!=null) {
            val p=profile ?: return@Action
            val data=recorder.snapshot()
            if (data.isEmpty()) return@Action
            val glyph=GlyphNormalizer().normalize(ch,data).copy(wordForm=form)
            val old=p.variantsFor(ch).minByOrNull { it.createdAtEpochMs }
            val base=if (count>=5 && old!=null) p.removeVariant(old.characterId,old.variantId) else p
            vm.saveProfile(base.withGlyph(glyph)) { vm.store.activeProfile()?.let(done) }
        }
    }
}
