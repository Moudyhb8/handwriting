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

@Composable
fun Profiles(vm: StudioModel,p: HandwritingProfile?,profiles: List<HandwritingProfile>,
             pending:Boolean,template:()->Unit,notes:()->Unit,create:()->Unit) {
    var name by remember(p?.id,p?.revision) { mutableStateOf(p?.name.orEmpty()) }
    var remove by remember { mutableStateOf(false) }
    var manage by remember { mutableStateOf(false) }
    if (remove && p!=null) Confirm(tr("Schrift mit allen Varianten löschen? Die Texte bleiben erhalten.",
        "Delete all variants? Your documents keep their text."),{remove=false}) {
        vm.removeProfile(p.id)
        remove=false
    }
    PageColumn {
        val ready=profiles.any { it.usable() }
        if(!ready) Heading(tr("Richte zuerst deine Handschrift ein","Set up your handwriting first"),27)
        Detail(if(pending && ready) tr("Deine Handschrift ist bereit. Fahre mit der geteilten PDF fort.",
            "Your handwriting is ready. Continue with the shared PDF.")
            else if(pending) tr("Deine getippte PDF wartet. Wähle jetzt eine andere Datei als Schriftprobe.",
            "Your typed PDF is waiting. Choose a different file for the handwriting sample.")
            else tr("Die Schriftprobe bestimmt den Stil. Die getippte PDF liefert später Inhalt und Layout.",
                "The handwriting sample provides the style. Your typed PDF supplies the content and layout."))
        Group {
            Option(Icons.Outlined.GridView,tr("HANDWRITING-Vorlage verwenden","Use a HANDWRITING sheet"),
                tr("Extern ausfüllen und als PDF importieren","Complete outside the app and import as PDF"),onClick=template)
            Rule()
            Option(Icons.Outlined.HistoryEdu,tr("Eigene handgeschriebene Seiten","Your handwritten pages"),
                tr("Gut lesbare Notizen als PDF · bis zu 6 Seiten","Legible notes in PDF format · up to 6 pages"),onClick=notes)
        }
        if(p!=null) {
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
            CoverageInfo(p)
            TestLine(p)
            if(ready) Action(if(pending) tr("Mit geteilter PDF fortfahren","Continue with shared PDF")
                else tr("PDF erstellen","Create PDF"),true,icon=Icons.Outlined.PictureAsPdf,onClick=create)
            if(!p.usable() && ready) Detail(tr("Für die Ausgabe wird das erste einsatzbereite Profil verwendet.",
                "The first usable profile will be used."))
        }
    }
}

@Composable
fun CoverageInfo(p:HandwritingProfile) {
    val c=remember(p) { p.coverage() }
    Text(tr("Echte Zeichen","Real characters")+" · ${c.real.size}",fontWeight=FontWeight.SemiBold)
    Detail("a–z  ${c.lower.length}/30    A–Z  ${c.upper.length}/29    0–9  ${c.numbers.length}/10    "+
        tr("Mathe","Math")+"  ${c.operators.length}")
    if(!c.ready) Detail(tr("Weitere Proben nötig. Mindestens 8 verschiedene Buchstaben oder 8 Zahlen und Mathezeichen zusammen, davon 2 Symbole.",
        "Add more samples. Provide 8 different letters or 8 digits and math symbols including 2 symbols."))
    val gaps="enisratdhulcgmo".filter { it !in c.real }
    if(gaps.isNotEmpty() && !c.math) Detail(tr("Hilfreich auf weiteren Seiten · ","Useful on additional pages · ")+gaps.toList().joinToString(" "))
    if(p.uncertainCharacters.isNotEmpty()) Detail(tr("Unsichere Proben · nicht übernommen · ","Uncertain samples · excluded · ")+p.uncertainCharacters.toList().joinToString(" "))
    if(p.approximations.isNotEmpty()) Detail(tr("Geschätzt · ","Estimated · ")+p.approximations.keys.joinToString(" "))
    if(c.ready && !c.strong && !c.math) Detail(tr("Noch wenig Stilmerkmale. Für mehr automatische Schätzungen weitere Buchstaben ergänzen.",
        "Limited style evidence. Add more letters for automatic estimates."))
    if(p.words.isNotEmpty() || p.joins.isNotEmpty()) Detail("${p.words.size} "+tr("Wörter","words")+" · ${p.joins.size} "+tr("Verbindungen","connections"))
}

@Composable
fun TestLine(p:HandwritingProfile) {
    val sample=remember(p) {
        val lines=mutableListOf<String>()
        val c=p.coverage()
        if(c.letters>0 || !c.math) lines+=tr("Heute ist ein schöner Tag.","Today is a beautiful day.")
        if(c.operators.isNotEmpty()) lines+="√(9) + 2² = 7"
        val body=lines.joinToString("\n")
        preparePaper(DocumentContent(body=body,renderVersion=2,sizePt=23f,marginMm=9f,pageNumbers=false,naturalness=.8f),p)
    }
    Group { PageView(sample,0,true) }
    if(sample.missing.isNotEmpty()) Detail(tr("Ersatzschrift im Beispiel · ","Fallback in example · ")+sample.missing.joinToString(" "))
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
            
            val uncertain=items.filter { it.quality==Quality.EDGE || it.quality==Quality.UNCLEAR }
            Detail(tr("Leer · ","Empty · ")+items.count { it.quality==Quality.EMPTY }+"   ·   "+
                tr("Unsicher · ","Uncertain · ")+uncertain.size)
            if(uncertain.isNotEmpty()) Detail(uncertain.map { it.char }.joinToString(" ")+
                tr(" · Nicht übernommen. Ausschnitt prüfen."," · Excluded. Check crop."))
            TestLine(p)
            if (previous!=null) {
                val merged=previous.addSamples(p.glyphs.values.flatten()).flagUncertain(p.uncertainCharacters)
                Action(tr("Ergänzen · ","Add to · ")+previous.name,true,merged!=previous) {
                    vm.saveProfile(merged,done)
                }
                Detail(tr("Erweitert das Profil um neue Zeichen und Varianten. Die bisherigen Proben bleiben erhalten.",
                    "Adds new characters and variants while keeping existing samples."))
            }
            OutlinedTextField(name,{name=it.take(60)},label={Text(tr("Profilname","Profile name"))},singleLine=true,modifier=Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Action(if(previous==null) tr("Profil speichern","Save profile") else tr("Als neues Profil speichern","Save new profile"),
                previous==null,name.isNotBlank() && p.glyphs.isNotEmpty()) { vm.saveProfile(p.copy(name=name.trim()),done) }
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
