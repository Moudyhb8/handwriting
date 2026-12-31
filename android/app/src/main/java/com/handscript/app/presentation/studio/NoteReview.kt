@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.handscript.app.presentation.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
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
    val line=lines[index]
    val image=remember(line) { line.preview().asImageBitmap() }
    var text by rememberSaveable(index) { mutableStateOf(line.hint) }
    var left by rememberSaveable(index) { mutableFloatStateOf(0f) }
    var right by rememberSaveable(index) { mutableFloatStateOf(1f) }
    var learnLetters by rememberSaveable(index,text,left,right) { mutableStateOf(false) }
    var learnConnections by rememberSaveable(index,text,left,right) { mutableStateOf(false) }
    var part by rememberSaveable(index,text,left,right) { mutableStateOf(false) }
    var extraForms by rememberSaveable(index) { mutableStateOf(false) }
    var suggestedChoice by rememberSaveable(index) { mutableStateOf<String?>(null) }
    val needsText by vm.needsText.collectAsState()
    if (symbols) {
        ReviewSymbols(lines,p,needsText, { symbols=false }) { updated -> vm.saveProfile(updated,done) }
        return
    }
    val known=remember(p) { NoteMatch(p) }
    val words=text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    val valid=words.isNotEmpty() && words.all(::validLabel)
    val range=(left*(line.width-1)).roundToInt()..(right*(line.width-1)).roundToInt()
    val fullLine = range.first == 0 && range.last == line.width-1
    val uneditedHint = line.hint.isNotBlank() && text.trim() == line.hint.trim()
    val issue = remember(line,range,words) { line.reviewIssue(range,words) }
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
    val pieces=remember(samples,words,known) {
        if(ready) words.zip(samples).flatMap { (label,tile) -> tile.reviewedLetters(label,known).map { (letter,cut,i) ->
            Triple(letter,cut,label to i) } } else emptyList()
    }
    val links=remember(samples,words) {
        if(ready) words.zip(samples).flatMap { (label,tile) -> tile.connections(label) } else emptyList()
    }
    val connection=part && words.size==1 && words.first().length>1
    val canNext=index<lines.lastIndex
    val hasSketch=remember(lines) { lines.any { it.possibleSketch } }
    key(index) { PageColumn {
        Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
            val unit = if (hasSketch) tr("Bereich ","Area ") else tr("Zeile ","Line ")
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    SectionTitle(tr("Seite ","Page ")+line.page+"  ·  "+unit+(index+1)+" / "+lines.size)
                }
                TextButton(done) { Text(tr("Fertig","Done")) }
            }
            LinearProgressIndicator(progress={ (index+1f)/lines.size },modifier=Modifier.fillMaxWidth())
            val evidence=remember(p) { p.coverage() }
            Detail(progressLabel(evidence,needsText))
        }
        Group {
            Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                if (line.possibleSketch) Detail(tr(
                    "Mögliche Zeichnung. Wähle nur die Schrift oder überspringe den Bereich.",
                    "Possible drawing. Select just the writing or skip this area."))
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
                val cropLabel=tr("Ausschnitt der Zeile","Line selection")
                RangeSlider(left..right, { selection ->
                    if (uneditedHint && fullLine && (selection.start > 0f || selection.endInclusive < 1f)) {
                        text = ""
                    }
                    left = selection.start
                    right = selection.endInclusive
                }, modifier=Modifier.fillMaxWidth().semantics { contentDescription=cropLabel })
                val tip=when (issue) {
                    NoteIssue.CUT_STROKE -> tr("Ein Strich ist abgeschnitten. Ziehe den Regler in eine Lücke.",
                        "A stroke is cut off. Move the slider into a gap.")
                    NoteIssue.FAINT -> tr("Blasse Schrift. Wähle einen engeren Ausschnitt.",
                        "Faint writing. Try a tighter crop.")
                    NoteIssue.SMALL -> tr("Sehr kleine Schrift. Importiere eine Vergrößerung.",
                        "Tiny writing. Import an enlarged copy.")
                    NoteIssue.BLUR -> tr("Unscharfe Schrift. Prüfe die Striche vor dem Speichern.",
                        "Blurry writing. Check the strokes before saving.")
                    NoteIssue.WORD_GAPS -> tr("Prüfe die blauen Trennlinien oder wähle ein einzelnes Wort.",
                        "Check the blue dividers or select one word.")
                    null -> null
                }
                if(tip!=null) Detail(tip)
                if(uneditedHint) Detail(tr("Prüfe den Vorschlag und korrigiere Fehler.",
                    "Check the suggestion and correct any mistakes."))
                else if(text.isBlank() && tip==null) Detail(tr("Wähle ein Wort oder Zeichen. Keine Unterschriften.",
                    "Select a word or character. Leave out signatures."))
                NoteSuggestions(suggestions,text) { label ->
                    text=label
                    suggestedChoice=label
                    confirmed=false
                }
                OutlinedTextField(text,{text=it.take(250)},Modifier.fillMaxWidth(),
                    keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(autoCorrectEnabled=false),
                    label={ Text(tr("Was steht im Ausschnitt?","Text in selection")) },
                    isError=!ready && text.isNotBlank(),
                    supportingText=if(ready) null else ({
                        Text(when {
                            text.isBlank() -> tr("Trenne Wörter mit Leerzeichen.","Separate words with spaces.")
                            words.any { it.length>MAX_FORM_LENGTH } -> tr("Bis zu $MAX_FORM_LENGTH Buchstaben je Wort.",
                                "Up to $MAX_FORM_LENGTH letters per word.")
                            !valid -> tr("Gib ein Wort, eine Ziffer oder ein einzelnes Zeichen ein.",
                                "Enter a word, digit or single symbol.")
                            else -> tr("Aufteilung unklar. Wähle nur ein Wort mit dem Regler.",
                                "Unclear split. Select just one word with the slider.")
                        })
                    }))
            }
        }
        if(ready) {
            SectionTitle(tr("Vorschau","Preview")+" · "+p.name)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                samples.forEachIndexed { i,tile ->
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Image(remember(tile) { tile.preview().asImageBitmap() },null,
                            Modifier.height(60.dp).width((tile.width*60f/tile.height).coerceIn(40f,300f).dp).background(Color.White))
                        Text(words[i])
                    }
                }
            }
            if(pieces.isNotEmpty()) {
                FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    pieces.forEach { (letter,tile) ->
                        Column(horizontalAlignment=Alignment.CenterHorizontally) {
                            Image(remember(tile) { tile.preview().asImageBitmap() },null,
                                Modifier.size(42.dp,50.dp).background(Color.White))
                            Text(letter)
                        }
                    }
                }
                Toggle(tr("Geprüfte Einzelzeichen ins Profil aufnehmen","Include reviewed letters"),learnLetters) { learnLetters=it }
            } else if(words.any { it.length>1 }) Detail(tr("Nur ganze Wörter erkannt. Für einzelne Buchstaben grenze den Ausschnitt ein.",
                "Only whole words detected. Narrow the crop for individual letters."))
            val singleWord=words.size==1 && words.first().length>1
            if(singleWord || links.isNotEmpty()) {
                if(!extraForms) TextButton({extraForms=true}) {
                    Text(tr("Weitere Wortformen","More word options"))
                } else {
                    if(singleWord) Toggle(tr("Auch innerhalb anderer Wörter verwenden","Use within other words"),part) { part=it }
                    if(links.isNotEmpty()) Toggle(tr("Verbindungen übernehmen · ","Also learn connections · ")+
                        links.joinToString(" ") { it.first },learnConnections) { learnConnections=it }
                }
            }
        }
        if(ready && nextStep!=null) Detail(nextStep)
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
        FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            if(index>0) TextButton({index--}) { Text(tr("Vorherige","Previous")) }
            if(canNext) TextButton({index++}) { Text(tr("Überspringen","Skip line")) }
        }
        HorizontalDivider()
        Action(tr("Einzelzeichen prüfen", "Review individual characters")) { symbols=true }
        if(vm.lunaAvailable && !line.possibleSketch) {
            var separate by rememberSaveable { mutableStateOf(false) }
            Detail(tr("Mit Luna kannst du bis zu 32 Ausschnitte ab dieser Zeile prüfen. Online-Konto erforderlich.",
                "Use Luna to check up to 32 samples starting here. Online account required."))
            if(profile!=null) Toggle(tr("Neues Profil anlegen","Create a separate profile"),separate) { separate=it }
            Action(tr("Ausschnitte mit Luna zuordnen","Label samples with Luna")) {
                vm.analyzeNotes(lines,index,if(separate) HandwritingProfile.create(tr("Meine Mitschrift","My notes")) else p)
            }
        }
    } }
}

@Composable
private fun ReviewSymbols(lines:List<NoteLine>, base:HandwritingProfile, needsText:Boolean, back:()->Unit,
                          save:(HandwritingProfile)->Unit) {
    val candidates = remember(lines) {
        lines.asSequence().flatMap { it.singleCandidates() }.take(600).toList()
    }
    val labels = remember(lines) { mutableStateMapOf<Int,String>() }
    var preview by remember { mutableStateOf<HandwritingProfile?>(null) }
    val state = rememberLazyGridState()
    val shown = preview
    androidx.activity.compose.BackHandler { if(shown!=null) preview=null else back() }
    if (shown != null) {
        var details by rememberSaveable { mutableStateOf(false) }
        PageColumn {
            Heading(tr("Schriftvorschau","Writing preview"),28)
            Detail(progressLabel(shown.coverage(),needsText))
            TestLine(shown)
            Action(tr("Profil speichern","Save profile"),true) { save(shown) }
            Action(tr("Ändern","Edit")) { preview=null }
            TextButton({details=!details}) {
                Text(if(details) tr("Details ausblenden","Hide details") else tr("Erkennungsdetails","Recognition details"))
            }
            if(details) CoverageInfo(shown)
        }
        return
    }
    if(candidates.isEmpty()) {
        PageColumn {
            Detail(tr("Keine getrennten Zeichen gefunden. Wähle stattdessen einen Ausschnitt der Zeile.",
                "No separate characters found. Select part of a line instead."))
            Action(tr("Zurück zur Zeile","Back to line"),true,onClick=back)
        }
        return
    }
    Column(Modifier.fillMaxSize().padding(horizontal=14.dp)) {
        val cellWidth=48.dp + 22.dp * LocalDensity.current.fontScale
        LazyVerticalGrid(columns=GridCells.Adaptive(cellWidth),modifier=Modifier.weight(1f),state=state,
            verticalArrangement=Arrangement.spacedBy(12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),
            contentPadding=PaddingValues(vertical=12.dp)) {
            item(span={GridItemSpan(maxLineSpan)}) {
                Detail(tr("Tippe jedes klare Zeichen in das Feld darunter. Lass den Rest frei.",
                    "Type each clear character in the box below it. Leave the rest blank."))
            }
            itemsIndexed(candidates) { index,sample ->
                val description=tr("Seite ","Page ")+sample.page+" · "+tr("Zeichen ","Character ")+(index+1)
                Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Image(remember(sample) { sample.preview().asImageBitmap() },null,
                        Modifier.fillMaxWidth().height(48.dp).background(Color.White))
                    OutlinedTextField(labels[index].orEmpty(),{ text ->
                        when {
                            text.isEmpty() -> labels.remove(index)
                            text.length==1 && validLabel(text) -> labels[index]=text
                        }
                    },singleLine=true,modifier=Modifier.fillMaxWidth().semantics { contentDescription=description },
                        keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(autoCorrectEnabled=false))
                }
            }
        }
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
    if (options.size in 2..3) {
        if (options.size==3) Detail(tr("Welches Zeichen passt? Du kannst es auch eintippen.",
            "Which character fits? You can also type it."))
        else Detail(tr("Zwei ähnliche Zeichen. Wähle das passende oder tippe es ein.",
            "Two similar characters. Choose the correct one or type it."))
        FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            options.forEach { label ->
                FilterChip(text==label,{choose(label)},{Text(label)},Modifier.heightIn(min=48.dp))
            }
        }
    } else options.singleOrNull()?.takeIf { it!=text }?.let { label ->
        TextButton({choose(label)}) { Text(tr("Ähnliche Form · ","Similar shape · ")+label) }
    }
}
