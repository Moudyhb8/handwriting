@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.handscript.app.presentation.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.dp
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*
import kotlin.math.*

@Composable
internal fun Toggle(label:String,checked:Boolean,set:(Boolean)->Unit) {
    Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()
        .heightIn(min=48.dp).toggleable(value=checked,role=Role.Checkbox,onValueChange=set)) {
        Checkbox(checked,onCheckedChange=null,modifier=Modifier.size(48.dp))
        Text(label)
    }
}

@Composable
fun NoteReview(vm:StudioModel,lines:List<NoteLine>,profile:HandwritingProfile?,nextStep:String?,onReady:()->Unit,done:()->Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val p=profile ?: remember { HandwritingProfile.create(tr("Meine Mitschrift","My notes")) }
    val aiReview by vm.luna.review.collectAsState()
    aiReview?.let { sample ->
        LunaReview(vm,sample,done)
        return
    }
    var symbols by rememberSaveable { mutableStateOf(false) }
    if (symbols) {
        ReviewSymbols(lines,p, { symbols=false }) { updated -> vm.saveProfile(updated,done) }
        return
    }
    val line=lines[index]
    val image=remember(line) { line.preview().asImageBitmap() }
    var text by rememberSaveable(index) { mutableStateOf(line.hint) }
    var left by rememberSaveable(index) { mutableFloatStateOf(0f) }
    var right by rememberSaveable(index) { mutableFloatStateOf(1f) }
    var learnLetters by rememberSaveable(index,text,left,right) { mutableStateOf(false) }
    var learnConnections by rememberSaveable(index,text,left,right) { mutableStateOf(false) }
    var part by rememberSaveable(index) { mutableStateOf(false) }
    val known=remember(p) { NoteMatch(p) }
    val words=text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    val valid=words.isNotEmpty() && words.all(::validLabel)
    val range=(left*(line.width-1)).roundToInt()..(right*(line.width-1)).roundToInt()
    val fullLine = range.first == 0 && range.last == line.width-1
    val uneditedHint = line.hint.isNotBlank() && text.trim() == line.hint.trim()
    val issue = remember(line,range,words) { line.reviewIssue(range,words) }
    var suggestedChoice by rememberSaveable(index) { mutableStateOf<String?>(null) }
    val needsReview = uneditedHint || issue != null || line.possibleSketch || text.trim()==suggestedChoice
    var confirmed by rememberSaveable(index, text, range.first, range.last) { mutableStateOf(false) }
    val suggestions by key(line,known,range) {
        produceState<List<String>>(emptyList()) {
            if(line.possibleSketch) return@produceState
            kotlinx.coroutines.delay(180)
            value=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                line.crop(range)?.let(known::choices).orEmpty()
            }
        }
    }
    val cuts=remember(line,range,words.size) { line.regions(range,words.size.takeIf { it>0 }) }
    val samples=remember(line,cuts) { cuts.mapNotNull { line.crop(it) } }
    val ready=valid && samples.size==words.size && words.zip(samples).all { (word,tile) ->
        tile.plausibleFor(word)
    }
    val pieces=remember(samples,words) {
        if(ready) words.zip(samples).flatMap { (label,tile) -> tile.isolated(label).mapIndexed { i,(letter,cut) ->
            Triple(letter,cut,label to i) } }.filter { it.second.plausibleLetter() } else emptyList()
    }
    val links=remember(samples,words) {
        if(ready) words.zip(samples).flatMap { (label,tile) -> tile.connections(label) } else emptyList()
    }
    val connection=part && words.size==1 && words.first().length>1
    val canNext=index<lines.lastIndex
    val hasSketch=remember(lines) { lines.any { it.possibleSketch } }
    val needsText by vm.needsText.collectAsState()
    key(index) { PageColumn {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            val unit = if (hasSketch) tr("Bereich ","Area ") else tr("Zeile ","Line ")
            SectionTitle(tr("Seite ","Page ")+line.page+"  ·  "+unit+(index+1)+" / "+lines.size)
            TextButton(done) { Text(tr("Fertig","Done")) }
        }
        if(com.handscript.app.BuildConfig.HW_LUNA && !line.possibleSketch) {
            var separate by rememberSaveable { mutableStateOf(false) }
            if(profile!=null) Toggle(tr("Neues Profil anlegen","Create a separate profile"),separate) { separate=it }
            Action(tr("Ausschnitte mit Luna zuordnen","Label samples with Luna")) {
                vm.analyzeNotes(lines,index,if(separate) HandwritingProfile.create(tr("Meine Mitschrift","My notes")) else p)
            }
            Detail(tr("Ab dieser Zeile bis zu 32 Ausschnitte auswählen. Online-Konto erforderlich.",
                "Choose up to 32 crops starting here. Online account required."))
        }
        Action(tr("Einzelzeichen prüfen", "Review individual characters")) { symbols=true }
        LinearProgressIndicator(progress={ (index+1f)/lines.size },modifier=Modifier.fillMaxWidth())
        when (issue) {
            NoteIssue.CUT_STROKE -> Detail(tr("Der Ausschnitt trennt einen Strich. Ziehe den Regler bis in eine Lücke.",
                "The crop cuts through a stroke. Move the slider to a gap."))
            NoteIssue.FAINT -> Detail(tr("Wenig Tinte sichtbar. Grenze die Schrift enger ein oder lade eine kontrastreichere Seite.",
                "Very little ink is visible. Tighten the crop or import a page with more contrast."))
            NoteIssue.SMALL -> Detail(tr("Die Schrift ist sehr klein. Importiere einen vergrößerten Ausschnitt der Notiz.",
                "The writing is very small. Import an enlarged crop of the note."))
            NoteIssue.BLUR -> Detail(tr("Die Striche wirken unscharf. Prüfe den Ausschnitt oder importiere die Notiz in höherer Auflösung.",
                "The strokes look blurry. Check the crop or import a higher-resolution copy of the note."))
            NoteIssue.WORD_GAPS -> Detail(tr("Wortgrenzen unsicher. Prüfe die blauen Linien oder wähle nur ein Wort aus.",
                "Word boundaries are uncertain. Check the blue lines or select a single word."))
            null -> Unit
        }
        if (line.possibleSketch) Detail(tr(
            "Mögliche Zeichnung. Wähle nur die Schrift aus oder lass das Feld leer. Dieser Bereich ist von Luna ausgeschlossen.",
            "Possible drawing. Select just the writing or leave the field blank. This area is excluded from Luna."))
        else if (line.hint.isBlank()) Detail(tr(
            "Beschrifte den Ausschnitt oder überspringe die Zeile. Keine Unterschriften.",
            "Label the selection or skip this line. Leave out signatures."))
        val evidence=remember(p) { p.coverage() }
        Detail(progressLabel(evidence,needsText))
        Group {
            Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Image(image,tr("Zeile der Mitschrift","Handwriting line"),
                    Modifier.fillMaxWidth().aspectRatio((line.width.toFloat()/line.height).coerceIn(2f,9f)).background(Color.White)
                        .drawWithContent {
                            drawContent()
                            val ratio=image.width.toFloat()/image.height
                            val w=min(size.width,size.height*ratio)
                            val origin=(size.width-w)/2
                            val shade=Color(0x889da7bf)
                            drawRect(shade,size=androidx.compose.ui.geometry.Size(origin+w*left,size.height))
                            drawRect(shade,topLeft=androidx.compose.ui.geometry.Offset(origin+w*right,0f))
                            for(cut in cuts.drop(1)) {
                                val x=origin+w*cut.first/line.width
                                drawLine(Color(0xff5353dc),androidx.compose.ui.geometry.Offset(x,0f),
                                    androidx.compose.ui.geometry.Offset(x,size.height),2.dp.toPx())
                            }
                        })
                RangeSlider(left..right, { selection ->
                    if (uneditedHint && fullLine && (selection.start > 0f || selection.endInclusive < 1f)) {
                        text = ""
                    }
                    left = selection.start
                    right = selection.endInclusive
                }, modifier=Modifier.fillMaxWidth())
                Detail(if (uneditedHint) tr(
                    "Prüfe den ${line.hintSource}-Vorschlag. Korrigiere falsch gelesene Zeichen.",
                    "Check the ${line.hintSource} suggestion and correct any mistakes.")
                    else tr("Ausschnitt eingrenzen oder die ganze Zeile abtippen.",
                        "Narrow the selection or type the complete line."))
                NoteSuggestions(suggestions,text) { label ->
                    text=label
                    suggestedChoice=label
                    confirmed=false
                }
                OutlinedTextField(text,{text=it.take(250)},Modifier.fillMaxWidth(),
                    label={ Text(tr("Was steht im Ausschnitt?","Text in selection")) },
                    supportingText={Text(tr("Wörter mit Leerzeichen trennen. Ziffern, Mathe- und Satzzeichen einzeln auswählen.",
                        "Separate words with spaces. Select digits, math symbols and punctuation individually."))})
            }
        }
        if(!ready && text.isNotBlank()) Detail(tr("Aufteilung unklar. Wähle ein Wort mit dem Regler aus. Bis zu 24 lateinische Buchstaben je Wort.",
            "Unclear split. Select one word with the slider. Up to 24 Latin letters per word."))
        if(ready) {
            SectionTitle(tr("Vorschau","Preview")+" · "+p.name)
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                samples.forEachIndexed { i,tile ->
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Image(remember(tile) { tile.preview().asImageBitmap() },null,
                            Modifier.height(60.dp).width((tile.width*60f/tile.height).coerceIn(40f,300f).dp).background(Color.White))
                        Text(words[i])
                    }
                }
            }
            if(words.size==1 && words.first().length>1)
                Toggle(tr("Auch innerhalb anderer Wörter verwenden","Use within other words"),part) { part=it }
            if(links.isNotEmpty()) Toggle(tr("Verbindungen übernehmen · ","Also learn connections · ")+
                links.joinToString(" ") { it.first },learnConnections) { learnConnections=it }
            if(pieces.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    pieces.forEach { (letter,tile) ->
                        Column(horizontalAlignment=Alignment.CenterHorizontally) {
                            Image(remember(tile) { tile.preview().asImageBitmap() },letter,
                                Modifier.size(42.dp,50.dp).background(Color.White))
                            Text(letter)
                        }
                    }
                }
                Toggle(tr("Geprüfte Einzelzeichen ins Profil aufnehmen","Include reviewed letters"),learnLetters) { learnLetters=it }
            } else if(words.any { it.length>1 }) Detail(tr("Einzelzeichen unsicher. Nur ganze Formen werden übernommen.",
                "Uncertain letter boundaries. Only complete forms will be saved."))
        }
        if(nextStep!=null) Detail(nextStep)
        if (ready && needsReview) {
            Toggle(tr("Text und Aufteilung stimmen", "Text and spacing match"),confirmed) { confirmed=it }
        }
        Action(tr("Auswahl ins Profil übernehmen","Add selection to profile"),true,
            ready && (!needsReview || confirmed)) {
            var next=p
            val before=p.words.values.sumOf { it.size }+p.joins.values.sumOf { it.size }+p.glyphs.values.sumOf { it.size }
            for((label,tile) in words.zip(samples)) next=next.learn(label,tile.sample(label),connection)
            if(learnConnections) for((label,tile) in links) next=next.learn(label,tile.sample(label),true)
            if(learnLetters) for((label,tile,context) in pieces)
                next=next.learn(label,tile.sample(label).inWord(context.first,context.second))
            if(next==p) vm.notice.value=UiMessage("Schon vorhanden oder kein Platz für weitere Varianten.",
                "Already saved or no room for more variants.")
            else vm.saveProfile(next) {
                val count=next.words.values.sumOf { it.size }+next.joins.values.sumOf { it.size }+next.glyphs.values.sumOf { it.size }-before
                vm.notice.value=if(count==1) UiMessage("1 neue Probe · "+next.name,"1 new sample · "+next.name)
                    else UiMessage("$count neue Proben · "+next.name,"$count new samples · "+next.name)
                if(next.coverage().fits(needsText)) onReady()
                else if(range.first==0 && range.last==line.width-1 && canNext) index++
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            TextButton({index--},enabled=index>0) { Text(tr("Vorherige","Previous")) }
            if(canNext) TextButton({index++}) { Text(tr("Zeile ausschließen","Skip line")) }
        }
    } }
}

@Composable
private fun ReviewSymbols(lines:List<NoteLine>, base:HandwritingProfile, back:()->Unit,
                          save:(HandwritingProfile)->Unit) {
    androidx.activity.compose.BackHandler(onBack=back)
    val candidates = remember(lines) {
        lines.asSequence().flatMap { it.singleCandidates() }.take(600).toList()
    }
    val labels = remember(lines) { mutableStateMapOf<Int,String>() }
    var preview by remember { mutableStateOf<HandwritingProfile?>(null) }
    val state = androidx.compose.foundation.lazy.rememberLazyListState()
    val shown = preview
    if (shown != null) {
        PageColumn {
            Heading(tr("Schriftvorschau","Writing preview"),28)
            TestLine(shown)
            CoverageInfo(shown)
            Action(tr("Profil speichern","Save profile"),true) { save(shown) }
            Action(tr("Ändern","Edit")) { preview=null }
        }
        return
    }
    Column(Modifier.fillMaxSize().padding(horizontal=14.dp)) {
        Detail(tr("Nur klare Einzelzeichen beschriften. Lass unklare oder verbundene Formen frei.",
            "Label clear individual characters. Leave unclear or joined shapes blank."))
        androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f),state=state) {
            items((candidates.size+4)/5) { row ->
                Row(Modifier.fillMaxWidth()) {
                    repeat(5) { col ->
                        val index=row*5+col
                        val sample=candidates.getOrNull(index)
                        Column(Modifier.weight(1f).padding(3.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                            if (sample!=null) {
                                val label=labels[index].orEmpty()
                                Image(remember(sample) { sample.preview().asImageBitmap() },
                                    tr("Seite ","Page ")+sample.page+" · "+(index+1),
                                    Modifier.fillMaxWidth().height(44.dp).background(Color.White))
                                OutlinedTextField(label,{ text ->
                                    when {
                                        text.isEmpty() -> labels.remove(index)
                                        text.length==1 && validLabel(text) -> labels[index]=text
                                    }
                                },singleLine=true,modifier=Modifier.fillMaxWidth(),
                                    placeholder={ Text((index+1).toString(),style=MaterialTheme.typography.labelSmall) },
                                    keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(
                                        autoCorrectEnabled=false, keyboardType=androidx.compose.ui.text.input.KeyboardType.Text))
                            }
                        }
                    }
                }
            }
        }
        if(candidates.isEmpty()) Detail(tr("Keine getrennten Formen gefunden.","No separate shapes found."))
        Action(tr("Vorschau","Preview")+" · "+labels.size,true,labels.isNotEmpty()) {
            preview=labels.toSortedMap().entries.fold(base) { profile,(i,text) ->
                profile.learn(text,candidates[i].sample(text))
            }
        }
        TextButton(back) { Text(tr("Zurück","Back")) }
    }
}

@Composable
internal fun NoteSuggestions(options:List<String>,text:String,choose:(String)->Unit) {
    if (options.size==2) {
        Detail(tr("Zwei ähnliche Zeichen. Wähle das passende oder tippe es ein.",
            "Two similar characters. Choose the correct one or type it."))
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            options.forEach { label ->
                FilterChip(text==label,{choose(label)},{Text(label)},Modifier.heightIn(min=48.dp))
            }
        }
    } else options.singleOrNull()?.takeIf { it!=text }?.let { label ->
        TextButton({choose(label)}) { Text(tr("Ähnliche Form · ","Similar shape · ")+label) }
    }
}
