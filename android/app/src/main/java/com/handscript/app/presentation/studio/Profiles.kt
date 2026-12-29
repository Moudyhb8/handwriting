@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.handscript.app.presentation.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.*
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*

import com.handscript.app.data.model.DocumentContent

fun progressLabel(c:Coverage,requiresText:Boolean=false):String = when {
    c.text -> tr("Handschrift bereit","Handwriting ready")
    !requiresText && c.math -> tr("Mathematik bereit","Ready for math")
    requiresText || c.letters>0 || (c.operators.isEmpty() && c.numbers.isEmpty()) ->
        tr("${c.letters} von 8 Buchstaben erkannt","${c.letters} of 8 letters recognized")
    else -> tr("Mathezeichen ergänzen · ", "Add math characters · ") +
        c.suggestedMath().take(c.missingMathCount).toList().joinToString(" ")
}

@Composable
fun Profiles(vm: StudioModel,p: HandwritingProfile?,profiles: List<HandwritingProfile>,
             nextStep:String?,expanded:Boolean,template:()->Unit,notes:()->Unit,typed:()->Unit,profileFile:()->Unit) {
    val needsText by vm.needsText.collectAsState()
    val c=remember(p) { p?.coverage() }
    var choose by rememberSaveable(p?.id,p?.revision,expanded) { mutableStateOf(expanded || p==null) }
    var details by rememberSaveable(p?.id) { mutableStateOf(false) }
    var name by remember(p?.id,p?.revision) { mutableStateOf(p?.name.orEmpty()) }
    var remove by remember { mutableStateOf(false) }
    var manage by remember { mutableStateOf(false) }
    if (remove && p!=null) Confirm(tr("Schrift mit allen Varianten löschen? Die Texte bleiben erhalten.",
        "Delete all variants? Your documents keep their text."),{remove=false}) {
        vm.removeProfile(p.id)
        remove=false
    }
    PageColumn {
        Heading(if(c?.fits(needsText)==true) tr("Meine Handschrift","My handwriting")
            else tr("Meine Handschrift einrichten","Set up my handwriting"),28)
        if(p==null) Detail(tr("Aus deiner Schriftprobe übernimmt die App die Formen deiner Zeichen.",
            "The app uses your sample to see how you write each character."))
        if(nextStep!=null) Detail(nextStep)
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
            if(c!=null) {
                SectionTitle(progressLabel(c,needsText))
                if(!c.fits(needsText)) {
                    Detail(if(needsText || c.letters>0 || (c.numbers.isEmpty() && c.operators.isEmpty()))
                        tr("Ergänze weitere Buchstaben, bis du acht verschiedene hast.",
                            "Add more letters until you have eight different ones.")
                    else tr("Für Rechnungen brauchst du acht verschiedene Zeichen, darunter zwei Mathe-Symbole.",
                        "For math, add eight different characters including two math symbols."))
                } else {
                    TestLine(p)
                    if(nextStep==null) Action(tr("Getippte PDF wählen","Choose typed PDF"),true,
                        icon=Icons.Outlined.PictureAsPdf,onClick=typed)
                }
            }
        }
        p?.let { ReportButton(vm,it.cloudRunId,true) }
        if(vm.waitingRun.isNotEmpty()) ReportButton(vm,vm.waitingRun)
        if(choose || p==null) {
            Group {
                Option(Icons.Outlined.GridView,tr("Vorlage verwenden","Use a template"),
                    tr("Felder ausfüllen und die PDF importieren.",
                        "Fill in the boxes and import the completed PDF."),onClick=template)
                Rule()
                Option(Icons.Outlined.HistoryEdu,tr("Eigene Notizen importieren","Import my notes"),
                    if(com.handscript.app.BuildConfig.HW_LUNA) tr("Lokal prüfen oder ausgewählte Ausschnitte mit Luna zuordnen.",
                        "Review locally or use Luna to label selected samples.") else tr("Bis zu sechs handgeschriebene PDF-Seiten Zeile für Zeile prüfen.",
                        "Review up to six PDF pages of handwritten notes line by line."),onClick=notes)
                Rule()
                Option(Icons.Outlined.FileOpen,tr("Schriftprofil importieren","Import writing profile"),
                    tr("Gespeicherte Formen aus einer JSON-Datei als neue Schrift verwenden.",
                        "Use saved shapes from a JSON file as a new profile."),onClick=profileFile)
            }
        } else Action(tr("Schriftprobe ergänzen","Add handwriting sample"),
            primary=nextStep!=null || c?.fits(needsText)!=true,icon=Icons.Outlined.Add) { choose=true }
        if(p!=null) {
            TextButton({details=!details}) {
                Text(if(details) tr("Details ausblenden","Hide details") else tr("Erkennungsdetails","Recognition details"))
            }
            if(details) CoverageInfo(p)
        }
    }
}

@Composable
fun CoverageInfo(p:HandwritingProfile) {
    val c=remember(p) { p.coverage() }
    Text(tr("Echte Zeichen","Real characters")+" · ${c.real.size}",fontWeight=FontWeight.SemiBold)
    Detail("a–z  ${c.lower.length}/30    A–Z  ${c.upper.length}/29    0–9  ${c.numbers.length}/10    "+
        tr("Mathe","Math")+"  ${c.operators.length}")
    if(p.glyphs.values.any { group -> group.any { it.traced } })
        Detail(tr("Konturen aus dem importierten Profil. Stiftdruck und Strichfolge sind geschätzt.",
            "Imported outlines. Pressure and stroke order are estimates."))
    val letters = c.suggestedLetters().take(c.missingLetterCount).toList().joinToString(" ")
    val math = c.suggestedMath().take(c.missingMathCount).toList().joinToString(" ")
    Detail(if (c.text) tr("Fließtext bereit", "Ready for text")
        else tr("Für Fließtext ergänzen · $letters", "Add for text · $letters"))
    Detail(if (c.math) tr("Mathematik bereit", "Ready for math")
        else tr("Für Mathematik ergänzen · $math", "Add for math · $math"))
    if (c.text && !c.strong) {
        val extra = c.suggestedLetters().take(6).toList().joinToString(" ")
        Detail(tr("Für mehr eigene Formen · $extra", "For more personal shapes · $extra"))
    }
    if(p.uncertainCharacters.isNotEmpty()) Detail(tr("Unsichere Proben · nicht übernommen · ","Uncertain samples · excluded · ")+p.uncertainCharacters.toList().joinToString(" "))
    if(p.approximations.isNotEmpty()) Detail(tr("Geschätzt · ","Estimated · ")+p.approximations.keys.joinToString(" "))
    if(p.words.isNotEmpty() || p.joins.isNotEmpty()) Detail("${p.words.size} "+(if(p.words.size==1) tr("Wort","word") else tr("Wörter","words"))+" · ${p.joins.size} "+(if(p.joins.size==1) tr("Verbindung","connection") else tr("Verbindungen","connections")))
}

@Composable
fun TestLine(p:HandwritingProfile) {
    val sample=remember(p) {
        val lines=mutableListOf<String>()
        val c=p.coverage()
        if(c.letters>0 || !c.math) {
            val samples=listOf(tr("Am See ist es still.","A star is in sight."),
                tr("Heute ist ein schöner Tag.","Today is a beautiful day."))
            lines+=samples.minBy { p.missingCharacters(it.toList()).size }
        }
        if(c.operators.isNotEmpty()) lines+="√(9) + 2² = 7"
        val body=lines.joinToString("\n")
        preparePaper(DocumentContent(body=body,renderVersion=4,sizePt=23f,marginMm=9f,pageNumbers=false,naturalness=.8f),p)
    }
    Group { PageView(sample,0,true) }
    if(sample.missing.isNotEmpty()) Detail(tr("Einige Zeichen im Beispiel sind noch ohne Form.","Some characters in the example still have no form."))
    else if(sample.pages.flatMap { it.letters }.any { it.glyph.origin==Origin.ESTIMATE })
        Detail(tr("Fehlende Zeichen sind aus deiner Schrift geschätzt.","Missing characters are estimated from your handwriting."))
}

@Composable
fun Review(vm: StudioModel,nextStep:String?,done: ()->Unit) {
    val items by vm.review.collectAsState()
    val p=remember(items) { vm.imported() }
    var editing by remember { mutableIntStateOf(-1) }
    if (editing in items.indices) CropDialog(items[editing],{ editing=-1 }) { updated ->
        vm.review.value=items.toMutableList().apply { set(editing,updated) }
        editing=-1
    }
    val profiles by vm.store.profiles.collectAsState()
    val activeId by vm.store.activeProfileId.collectAsState()
    val previous=profiles.find { it.id==activeId } ?: profiles.firstOrNull()
    val needsText by vm.needsText.collectAsState()
    val merged=remember(p,previous) {
        previous?.addSamples(p.glyphs.values.flatten())?.flagUncertain(p.uncertainCharacters) ?: p
    }
    var details by rememberSaveable { mutableStateOf(false) }
    var separate by rememberSaveable { mutableStateOf(false) }
    val suggested=tr("Meine Schrift","My writing")
    val used=profiles.map { it.name }
    var name by rememberSaveable { mutableStateOf(if (suggested !in used) suggested else
        (2..used.size+2).map { "$suggested $it" }.first { it !in used }) }
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {
            val target=if(separate) p else merged
            val c=target.coverage()
            val usable=p.coverage().real.isNotEmpty() && (previous==null || separate || merged.glyphs!=previous.glyphs)
            Heading(progressLabel(c,needsText),26)
            if(previous!=null && !separate) Detail(tr("Ergänzt „${previous.name}“. Deine bisherigen Proben bleiben erhalten.",
                "Adds to “${previous.name}” and keeps your earlier samples."))
            if(!usable) Detail(tr("Keine neuen klaren Zeichen. Prüfe die Ausschnitte oder fülle weitere Felder mit dunkler Tinte aus.",
                "No new clear characters. Check the crops or fill in more fields with dark ink."))
            else if(!c.fits(needsText)) Detail(tr("Speichere diese Zeichen. Ergänze danach eine weitere Schriftprobe.",
                "Save these characters, then add another handwriting sample."))
            if(c.fits(needsText)) {
                TestLine(target)
                if(usable && nextStep!=null) Detail(nextStep)
            }
            if(previous==null || separate) OutlinedTextField(name,{name=it.take(60)},label={Text(tr("Profilname","Profile name"))},
                singleLine=true,modifier=Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            Action(if(previous!=null && !separate) tr("Schriftprobe ergänzen","Add handwriting sample")
                else tr("Profil speichern","Save profile"),true,usable && (previous!=null && !separate || name.isNotBlank())) {
                vm.saveProfile(if(previous!=null && !separate) merged else p.copy(name=name.trim()),done)
            }
            val uncertain=items.count { it.quality==Quality.EDGE || it.quality==Quality.UNCLEAR }
            if(uncertain==1) Detail(tr("Ein unsicheres Feld ausgelassen. Prüfe es unter Erkennungsdetails.",
                "One unclear field was skipped. Check it in recognition details."))
            else if(uncertain>1) Detail(tr("$uncertain unsichere Felder ausgelassen. Prüfe sie unter Erkennungsdetails.",
                "$uncertain uncertain fields skipped. Check them in recognition details."))
            TextButton({ details=!details }) { Text(if(details) tr("Details ausblenden","Hide details") else tr("Erkennungsdetails","Recognition details")) }
            if(details) {
                CoverageInfo(target)
                Detail(tr("Leere Felder","Empty fields")+" · "+items.count { it.quality==Quality.EMPTY })
                if(previous!=null) Toggle(tr("Als neues Profil speichern","Save as a separate profile"),separate) { separate=it }
            }
        }
        if(details) itemsIndexed(items) { index,sample ->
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
