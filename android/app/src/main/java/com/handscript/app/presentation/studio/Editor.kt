@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.handscript.app.presentation.studio

import com.handscript.app.ai.local.allowsLocalCorrection
import com.handscript.app.ai.remote.keyForReview
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.*
import kotlin.math.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.geometry.Offset
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.ai.local.WorksheetMessage
import com.handscript.app.ai.model.SolutionDocument
import com.handscript.app.i18n.AppLanguage

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.layout.onSizeChanged

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PageView(paper: Paper,page: Int,strip: Boolean=false, reveal: FitNote?=null, revealed: ()->Unit={}) {
    val painter=remember(paper) { PaperPainter(paper) }
    val cfg=paper.dimensions(page)
    val ctx=LocalLibraryContext.current ?: LocalContext.current
    val sourceIndex=paper.pages[page].originalPage
    val layer=paper.layerId
    var failed by remember(layer,sourceIndex) { mutableStateOf(false) }
    val background by produceState<Bitmap?>(null,layer,sourceIndex) {
        value=null
        if(layer!=null) {
            try {
                value=withContext(Dispatchers.IO) {
                    val fd=ParcelFileDescriptor.open(layerFile(ctx,layer),ParcelFileDescriptor.MODE_READ_ONLY)
                    fd.use { PdfRenderer(it).use { pdf -> pdf.openPage(sourceIndex).use { p ->
                        val scale=min(2.5f,1600f/max(p.width,p.height))
                        val bmp=Bitmap.createBitmap(max(1,(p.width*scale).roundToInt()),max(1,(p.height*scale).roundToInt()),Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.TRANSPARENT)
                        p.render(bmp,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    } } }
                }
            } catch(e: CancellationException) { throw e }
            catch (_: Exception) { failed=true }
        }
    }
    if(layer!=null && background==null) {
        if(failed) Detail(tr("Seite ${page+1} · Hintergrund fehlt. Wähle neues Papier oder importiere die PDF erneut.","Page ${page+1} · Background missing. Choose new paper or import the PDF again."))
        else LinearProgressIndicator(Modifier.fillMaxWidth())
        return
    }
    val desc=tr("Papiervorschau, Seite ","Paper preview, page ")+(page+1)
    val requester=remember { BringIntoViewRequester() }
    var pixels by remember(page) { mutableIntStateOf(0) }
    // Wait for the requested page to have an actual size. Its bitmap is loaded asynchronously.
    LaunchedEffect(reveal,pixels) {
        if (reveal!=null && pixels>0) {
            val scale=pixels/cfg.pageWidthPt
            val radius=(reveal.pt*1.5f+12f)*scale
            requester.bringIntoView(androidx.compose.ui.geometry.Rect(
                center=Offset(reveal.x*scale,reveal.y*scale),radius=radius))
            revealed()
        }
    }
    Canvas(Modifier.fillMaxWidth().bringIntoViewRequester(requester).onSizeChanged { pixels=it.width }
        .aspectRatio(cfg.pageWidthPt/(if(strip) 130f else cfg.pageHeightPt))
        .clipToBounds().semantics {contentDescription=desc}) {
        val c=drawContext.canvas.nativeCanvas
        c.save()
        val scale=size.width/cfg.pageWidthPt
        c.scale(scale,scale)
        painter.draw(c,page,background)
        for(note in paper.pages[page].fitNotes.filter { it.overflow }) {
            c.save()
            c.translate(note.x,note.y)
            c.rotate(note.angle)
            c.drawRect(0f,-note.pt,note.length,note.pt*.35f,android.graphics.Paint().apply {
                color=0x70ed4035
            })
            c.restore()
        }
        c.restore()
    }
}

@Composable
fun Editor(vm: StudioModel,profiles: List<HandwritingProfile>,setup: ()->Unit) {
    val current by vm.draft.collectAsState()
    val d=current ?: return
    val preview by vm.preview.collectAsState()
    val attempt by vm.previewAttempt.collectAsState()
    val rendering = preview?.takeIf { it.key == vm.layoutKey(d) && it.attempt == attempt }
    val paper = rendering?.paper
    val doc=d.doc
    val context=LocalContext.current
    val save=rememberLauncherForActivityResult(CreateDocument("application/pdf"),vm::finishSave)
    var style by rememberSaveable(d.id) { mutableStateOf(false) }
    var page by rememberSaveable(d.id,doc.newPaper) { mutableIntStateOf(0) }
    var accepted by rememberSaveable(d.id,doc.newPaper) { mutableStateOf(false) }
    var jump by remember(d.id) { mutableStateOf(false) }
    var details by rememberSaveable(d.id) { mutableStateOf(false) }
    var adjusting by remember(d.id) { mutableStateOf(false) }
    if (adjusting) ReviewDialog(vm,d) {
        vm.proposal.value=null
        adjusting=false
    }
    var correction by remember(d.id) { mutableStateOf<Int?>(null) }
    correction?.let { position ->
        doc.solution?.exercises?.getOrNull(position)?.let { item ->
            LocalCorrectionDialog(item, onDismiss = { correction = null }) { question ->
                correction = null
                vm.correctLocal(d, position, question)
            }
        }
    }
    val unchanged=remember(doc.pageKinds) { doc.pageKinds.indices.filter { doc.pageKinds[it] !in listOf("mixed","text") } }
    val graphics=remember(doc.pageKinds,doc.newPaper) {
        doc.pageKinds.indices.filter { doc.newPaper && doc.pageKinds[it]=="mixed" }
    }
    val issues=remember(paper) { paper?.pages.orEmpty().mapIndexedNotNull { i,p ->
        p.fitNotes.firstOrNull { it.overflow }?.let { i to it }
    } }
    val gaps=remember(paper) { paper?.pages.orEmpty().mapIndexedNotNull { i,part ->
        val values=(part.letters.filter { it.glyph==null }.map { it.value }+
            part.formula?.glyphs.orEmpty().filter { it.isFallback }.map { it.character }).distinct()
        if(values.isEmpty()) null else i to values
    } }
    val estimates=remember(paper) { paper?.pages.orEmpty().flatMap { part ->
        part.letters.filter { it.glyph.origin==Origin.ESTIMATE }.map { it.value } +
            part.formula?.glyphs.orEmpty().filter { g ->
                paper?.profile?.variantsFor(g.unicode.toChar())?.find { it.variantId==g.variantId }.origin==Origin.ESTIMATE
            }.map { it.character }
    }.distinct() }
    val (own,total)=remember(paper) {
        val letters=paper?.pages.orEmpty().flatMap { it.letters }
        val formulas=paper?.pages.orEmpty().flatMap { it.formula?.glyphs.orEmpty() }
        val total=letters.sumOf { it.value.length }+formulas.size
        val own=letters.filter { it.glyph.origin==Origin.SAMPLE }.sumOf { it.value.length }+
            formulas.count { g -> paper?.profile?.variantsFor(g.unicode.toChar())?.find { it.variantId==g.variantId }.origin==Origin.SAMPLE }
        own to total
    }
    val pageLabel={ numbers:List<Int> ->
        val label=if(numbers.size==1) tr("Seite ","Page ") else tr("Seiten ","Pages ")
        label+numbers.joinToString(", ") { (it+1).toString() }
    }
    val invalidProfile=remember(d.profile,d.needsLetters) {
        d.profile.coverage().let { it.math && !it.text && d.needsLetters }
    }
    val enabled=!invalidProfile && paper!=null && issues.isEmpty() && ((unchanged.isEmpty() && graphics.isEmpty()) || accepted) &&
        (doc.layerId!=null || doc.body.isNotBlank() || doc.mathLatex.isNotBlank()) &&
        paper.missing.isEmpty()
    if(style) {
        ModalBottomSheet(onDismissRequest={style=false},sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
            Column(Modifier.fillMaxWidth().padding(horizontal=20.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        SectionTitle(tr("Stil ändern","Change style"))
                    }
                    TextButton({style=false},Modifier.heightIn(min=52.dp)) { Text(tr("Fertig","Done")) }
                }
                Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    val suitable=remember(profiles,d.needsLetters) {
                        val needsText=d.needsLetters
                        profiles.filter { it.coverage().fits(needsText) }
                    }
                    StyleControls(vm,d,suitable) { style=false; setup() }
                }
            }
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal=12.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Column(Modifier.weight(1f).widthIn(max=680.dp).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(bottom=12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            doc.solution?.cloudRunId?.takeIf { it.isNotBlank() }?.let {
                Detail(tr("Prüfe die KI-Antworten. Rechenwege oder Ergebnisse können falsch sein.",
                    "AI can make mistakes. Check the steps and results."))
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    TextButton({ adjusting=true }) { Text(tr("Lösung anpassen","Adjust solution")) }
                    TextButton({vm.history(true)}) { Text(tr("Rückgängig","Undo")) }
                }
                ReportButton(vm,it)
            }
            if(paper!=null && paper.pages.isNotEmpty()) {
                val index=page.coerceIn(paper.pages.indices)
                doc.solution?.let { sheet -> SolutionSummary(sheet,paper.expressionWarnings) }
                if(!doc.newPaper && doc.pageKinds.getOrNull(index)=="mixed")
                    Detail(tr("Prüfe die Beschriftungen. Text in Bildern bleibt unverändert.",
                        "Check the labels. Text in images stays unchanged."))
                if(invalidProfile) {
                    Text(tr("Wähle unter „Stil ändern“ eine Handschrift mit Buchstaben.",
                        "Choose a handwriting profile with letters under Change style."),color=scheme.error)
                }
                if(issues.isNotEmpty()) {
                    val pages=pageLabel(issues.map { it.first })
                    val shrink = !doc.newPaper && doc.layerId!=null && doc.originalScale>.45f
                    Text(if (shrink) tr("$pages · Der Text braucht mehr Platz. Verkleinere die Schrift.",
                        "$pages · The text needs more room. Reduce the writing size.")
                        else tr("$pages · Text passt nicht. Passe das Layout unter „Stil ändern“ an.",
                            "$pages · Text doesn’t fit. Adjust the layout under Change style."),
                        color=scheme.error,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        if(shrink) {
                            val scale=(doc.originalScale-.05f).coerceAtLeast(.45f)
                            val size="${(scale*100).roundToInt()} %"
                            TextButton({ vm.change(doc.copy(originalScale=scale)) }) {
                                Text(tr("Auf $size verkleinern","Reduce to $size"))
                            }
                        }
                        TextButton({page=issues.first().first; jump=true}) { Text(tr("Stelle anzeigen","Show problem")) }
                    }
                }
                if(unchanged.isNotEmpty() || graphics.isNotEmpty()) {
                    if(unchanged.isNotEmpty()) Detail(pageLabel(unchanged)+if(doc.newPaper)
                        tr(" · Diese Seiten entfallen vollständig."," · These pages will be omitted.")
                        else tr(" · Diese Seiten bleiben unverändert."," · These pages stay unchanged."))
                    if(graphics.isNotEmpty()) Detail(pageLabel(graphics)+tr(
                        " · Nur Text. Bilder, Linien und Tabellenrahmen entfallen.",
                        " · Text only. Pictures, lines and table borders will be omitted."))
                    Toggle(if(doc.newPaper) tr("Nur den angegebenen Text übernehmen","Use only the indicated text")
                        else tr("Diese Seiten unverändert übernehmen","Keep these pages unchanged"),accepted) { accepted=it }
                }
                if(paper.missing.isNotEmpty()) {
                    val unsupported=paper.missing.filterNot { validLabel(it) || it in CompactSheet.alphabet }
                    val missing=unsupported.ifEmpty { paper.missing.toList() }.joinToString(" ",limit=8,truncated="…")
                    when {
                        unsupported.isNotEmpty() -> Text(tr("Ersetze diese Zeichen in der Vorlage und öffne sie erneut · $missing",
                            "Replace these characters in the source file and reopen it · $missing"),color=scheme.error)
                        d.profile==standard -> {
                            Text(tr("Zum Speichern brauchst du eine Handschrift.","Choose a handwriting profile to save."),color=scheme.error)
                            TextButton(setup) { Text(tr("Handschrift einrichten","Set up handwriting")) }
                        }
                        else -> {
                            Text(tr("Zum Speichern fehlen noch Zeichen in deiner Schrift · $missing",
                                "Add these missing characters before saving · $missing"),color=scheme.error)
                            TextButton(setup) { Text(tr("Schriftprobe ergänzen","Add handwriting sample")) }
                        }
                    }
                }
                if (own*2<total && paper.missing.isEmpty())
                    Detail(tr("Nur $own von $total Zeichen stammen aus deinen Proben.",
                        "Only $own of $total characters come from your samples."))
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    if(paper.pages.size>1) IconButton({page=index-1},enabled=index>0) {
                        Icon(Icons.Outlined.ChevronLeft,tr("Vorherige Seite","Previous page"))
                    }
                    val format=if(doc.originalLayout!=null && !doc.newPaper) tr("Originalformat","Original format") else pageSizeName(doc.pageSize)
                    val position=if (paper.pages.size==1) format else
                        tr("Seite ${index+1} von ${paper.pages.size}", "Page ${index+1} of ${paper.pages.size}")
                    Text(position,color=muted,fontSize=14.sp,
                        modifier=Modifier.weight(1f),textAlign=TextAlign.Center)
                    if(paper.pages.size>1) IconButton({page=index+1},enabled=index<paper.pages.lastIndex) {
                        Icon(Icons.Outlined.ChevronRight,tr("Nächste Seite","Next page"))
                    }
                }
                Box(Modifier.shadow(5.dp,RoundedCornerShape(8.dp))) {
                    val target=issues.firstOrNull()?.takeIf { jump && it.first==index }
                    key(index) { PageView(paper,index,reveal=target?.second,revealed={jump=false}) }
                }
                if(own*2>=total && estimates.isNotEmpty())
                    Detail(tr("Einige Zeichen sind deiner Schrift angenähert.",
                        "Some characters are approximations of your handwriting."))
                if (own*2<total && paper.missing.isEmpty())
                    TextButton(setup) { Text(tr("Schriftprobe ergänzen","Add handwriting sample")) }
                Disclosure(details,tr("Details anzeigen","Show details"),tr("Details ausblenden","Hide details")) { details=!details }
                if(details) {
                    if (vm.hasSavedPdf(d.id)) TextButton(onClick={
                        vm.saveExistingPdf(d) { save.launch("HANDWRITING.pdf") }
                    }) { Text(tr("Gespeicherte PDF laden","Download saved PDF")) }
                    if(total>0 && (own*2>=total || paper.missing.isNotEmpty()))
                        Detail(tr("$own von $total Zeichen aus deinen Proben","$own of $total characters from your samples"))
                    if(estimates.isNotEmpty()) Detail(tr("Angenähert · ","Estimated · ")+estimates.joinToString(" "))
                    gaps.forEach { (i,values) -> Detail(tr("Seite ${i+1} · Es fehlen ","Page ${i+1} · Missing ")+values.joinToString(" ",limit=40)) }
                    if(!doc.newPaper) unchanged.forEach { i -> Detail("${i+1} · "+pageStatus(doc.pageKinds[i])) }
                    doc.solution?.exercises?.forEachIndexed { position, q ->
                        Detail(tr("Seite ","Page ")+q.sourcePage+" · "+q.exerciseId+" · "+q.recognizedQuestion)
                        if(q.finalResult.isNotBlank()) Detail(q.finalResult+" · "+if(q.verification?.verified==true)
                            tr("Ergebnis lokal nachgerechnet","Result checked locally") else tr("Nicht nachgerechnet","Not checked"))
                        q.uncertainty?.let { Detail(WorksheetMessage.display(it, !AppLanguage.german)) }
                        if (doc.allowsLocalCorrection()) {
                            TextButton(onClick = { correction = position }) {
                                Text(tr("Aufgabe ${q.exerciseId} korrigieren", "Correct exercise ${q.exerciseId}"))
                            }
                        }
                    }
                    if(doc.solution==null) DocumentDetails(vm,d,paper,index)
                }
            } else if (rendering != null) {
                SectionTitle(tr("Vorschau nicht möglich", "Preview unavailable"))
                Detail(tr("Prüfe das Seitenformat oder teile die PDF in kleinere Dateien.",
                    "Check the page size or split the PDF into smaller files."))
                TextButton(onClick = vm::retryPreview) {
                    Text(tr("Vorschau erneut laden", "Retry preview"))
                }
            } else {
                Detail(tr("Handschrift wird erzeugt", "Rendering handwriting"))
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
        PreviewActions(enabled, onStyle={style=true}, onShare={
            if(paper!=null) vm.publish(paper,share={ context.startActivity(it) })
        }) {
            if(paper!=null) vm.publish(paper,choose={save.launch(if(doc.solution!=null) tr("hausaufgaben_loesung.pdf","homework_solutions.pdf") else "HANDWRITING.pdf")})
        }
    }
}

@Composable
private fun PreviewActions(enabled:Boolean,onStyle:()->Unit,onShare:()->Unit,onSave:()->Unit) {
    val fontScale=LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.widthIn(max=680.dp).fillMaxWidth().padding(bottom=8.dp)) {
        val wide=maxWidth >= (430*fontScale).dp
        val secondary: @Composable ()->Unit = {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween,
                modifier=if(wide) Modifier else Modifier.fillMaxWidth()) {
                val styleSize=if(wide) Modifier else Modifier.weight(1f,fill=false)
                TextButton(onStyle,styleSize.heightIn(min=52.dp)) {
                    Icon(Icons.Outlined.Tune,null)
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Stil ändern","Change style"))
                }
                IconButton(onShare,enabled=enabled) { Icon(Icons.Outlined.IosShare,tr("Teilen","Share")) }
            }
        }
        val primary: @Composable ()->Unit = {
            Action(tr("PDF speichern","Save PDF"),true,enabled,Icons.Outlined.FileDownload,onSave)
        }
        if(wide) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                secondary()
                Box(Modifier.weight(1f)) { primary() }
            }
        } else Column { secondary(); primary() }
    }
}

@Composable
private fun Disclosure(expanded:Boolean,show:String,hide:String,onClick:()->Unit) {
    TextButton(onClick,Modifier.heightIn(min=48.dp)) {
        Icon(if(expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,null)
        Spacer(Modifier.width(6.dp))
        Text(if(expanded) hide else show)
    }
}

@Composable
private fun SolutionSummary(sheet:SolutionDocument,formulas:List<String>) {
    val count=sheet.exercises.count { it.finalResult.isNotBlank() }
    val total=sheet.exercises.size
    val en=!AppLanguage.german
    val scans=remember(sheet) { WorksheetMessage.scanPages(sheet.warnings) }
    Detail(if(sheet.cloudRunId.isNotBlank()) tr("$count von $total mit KI beantwortet","$count of $total answered by AI")
        else if(total==1) tr("$count von 1 Aufgabe lokal gelöst","$count of 1 exercise solved locally")
        else tr("$count von $total Aufgaben lokal gelöst","$count of $total exercises solved locally"))
    if(scans.isNotEmpty()) Detail(WorksheetMessage.scanLabel(scans,en))
    val warnings=remember(sheet,formulas,en) {
        buildList<String> {
            sheet.warnings.map { WorksheetMessage.display(it,en) }.filterNotTo(this) { text ->
                scans.any { text==WorksheetMessage.SCAN.onPage(it,en) }
            }
            for(q in sheet.exercises) {
                val issue=WorksheetMessage.display(q.uncertainty.orEmpty(),en)
                if(q.finalResult.isNotBlank() && (issue.isBlank() ||
                    (q.sourcePage in scans && issue==WorksheetMessage.CHECK_SCAN.text(en)))) continue
                val reason=issue.ifBlank { tr("Keine Lösung gefunden.","No solution found.") }
                add(tr("Seite ${q.sourcePage} · Aufgabe ${q.exerciseId}","Page ${q.sourcePage} · Exercise ${q.exerciseId}")+" · "+reason)
            }
            for(formula in formulas) add(tr("Formelsatz prüfen · ","Review formula · ")+formula)
        }.distinct()
    }
    var expanded by rememberSaveable(sheet.documentId) { mutableStateOf(false) }
    warnings.firstOrNull()?.let { Detail(it) }
    if(warnings.size>1) {
        val rest=warnings.size-1
        val label=if(rest==1) tr("Einen weiteren Hinweis prüfen","Review one more note")
            else tr("$rest weitere Hinweise prüfen","Review $rest more notes")
        Disclosure(expanded,label,tr("Weniger anzeigen","Show less")) { expanded=!expanded }
        if(expanded) warnings.drop(1).forEach { Detail(it) }
    }
}

@Composable
private fun PaperChoices(background:String,original:Boolean,select:(String)->Unit) {
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(tr("Papier","Paper"),fontWeight=FontWeight.Bold)
        val labels=listOf(if(original) tr("Original","Original") else tr("Blanko","Blank"),tr("Liniert","Lined"),tr("Kariert","Grid"),tr("Punkte","Dots"))
        FlowRow(Modifier.fillMaxWidth().selectableGroup(),horizontalArrangement=Arrangement.spacedBy(4.dp),
            maxItemsInEachRow=if(LocalDensity.current.fontScale>1.2f) 2 else 4) {
            PageBackground.entries.forEachIndexed { i,bg ->
                val selected=background==bg.name
                val color=if(selected) accent else muted
                Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                    .selectable(selected,role=Role.RadioButton,onClick={ select(bg.name) })
                    .padding(vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Canvas(Modifier.size(44.dp,54.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xfffcfdff))
                        .border(if(selected) 2.dp else 1.dp,if(selected) accent else scheme.outlineVariant,RoundedCornerShape(8.dp))) {
                        for(j in 1..6) {
                            val y=j*size.height/7
                            if(i==1 || i==2) drawLine(color.copy(.42f),Offset(0f,y),Offset(size.width,y),1.6f)
                            if(i==2) drawLine(color.copy(.42f),Offset(y,0f),Offset(y,size.height),1.6f)
                            if(i==3) for(k in 1..5) drawCircle(color.copy(.6f),2f,Offset(k*size.width/6,y))
                        }
                    }
                    Text(labels[i],color=color,fontSize=13.sp,fontWeight=FontWeight.Medium,textAlign=TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun StyleControls(vm: StudioModel,d: Draft,profiles: List<HandwritingProfile>,setup: ()->Unit) {
    val doc=d.doc
    val p=d.profile
    if(doc.originalLayout!=null) {
        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            FilterChip(!doc.newPaper,{vm.change(doc.copy(newPaper=false))},{Text(tr("Originalformat","Original format"))})
            FilterChip(doc.newPaper,{vm.change(doc.copy(newPaper=true))},{Text(tr("Neues Papier","New paper"))})
        }
        if(doc.newPaper) Detail(tr("Nur Text, ohne Grafiken. Prüfe Tabellen, Spalten und Formeln. Hoch- und Tiefstellungen bleiben im Originalformat erhalten.",
            "Text only, without graphics. Check tables, columns and formulas. The original format preserves superscripts and subscripts."))
        else if("mixed" in doc.pageKinds) Detail(tr("Erkannte Tabellen werden neu gezeichnet.",
            "Recognized tables are redrawn."))
    }
    val fixed=doc.originalLayout!=null && !doc.newPaper
    val background=if(fixed) doc.originalBackground else doc.pageBackground
    PaperChoices(background,fixed) {
        vm.change(if(fixed) doc.copy(originalBackground=it) else doc.copy(pageBackground=it))
    }
    if(fixed) {
        if(background=="SQUARED" || background=="LINED") {
            Toggle(tr("Größer auf den Linien schreiben","Write larger on the lines"),doc.followRuling && doc.renderVersion>=4) {
                vm.change(doc.copy(followRuling=it,renderVersion=4))
            }
        }
        if(background!="BLANK") Detail(tr("Bilder und Flächen können das Muster verdecken.",
            "Images and filled areas can hide the pattern."))
    }
    Text(tr("Tintenfarbe","Ink color"),fontWeight=FontWeight.Bold)
    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        listOf(0xff1b2426.toInt() to tr("Schwarz","Black"),0xff204198.toInt() to tr("Blau","Blue"),
            0xff116558.toInt() to tr("Grün","Green"),0xff8e2243.toInt() to tr("Rot","Red")).forEach { (ink,label) ->
            FilterChip(doc.inkArgb==ink,{vm.change(doc.copy(inkArgb=ink))},{Text(label)},
                leadingIcon={ Box(Modifier.size(14.dp).background(Color(ink),CircleShape)) })
        }
    }
    if(fixed) {
        if(doc.layerId!=null) Level(tr("Schrift im Original","Writing scale"),"${(doc.originalScale*100+.5f).toInt()} %",
            doc.originalScale,.45f..1f,10) { vm.change(doc.copy(originalScale=it)) }
    } else {
        Level(tr("Schriftgröße","Font size"),"${doc.sizePt.toInt()} pt",doc.sizePt,10f..32f,21) {vm.change(doc.copy(sizePt=it))}
    }
    val preview=remember(p,doc.inkArgb,doc.seed,doc.renderVersion,doc.naturalness,doc.sizePt,background,doc.writing) {
        val sample=listOf(tr("Meine Notizen","My notes"),tr("Am See ist es still.","A star is in sight."),"√(9) + 2² = 7").firstOrNull {
            p.missingCharacters(it.toList()).isEmpty()
        } ?: if(p==standard) tr("Meine Notizen","My notes") else p.example()
        preparePaper(DocumentContent(body=sample,writing=doc.writing,inkArgb=doc.inkArgb,renderVersion=doc.renderVersion,sizePt=(doc.sizePt*1.6f).coerceIn(18f,32f),marginMm=10f,seed=doc.seed,
            pageNumbers=false,pageBackground=background,naturalness=doc.naturalness),p)
    }
    Column(Modifier.fillMaxWidth().clip(panel).background(scheme.surface).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text(if(p==standard) tr("Handschrift","Handwriting") else p.name,
                fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
            TextButton(setup) { Text(if(p==standard) tr("Einrichten","Set up") else tr("Verwalten","Manage")) }
        }
        if(profiles.any { it!=p }) {
            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                profiles.forEach { item ->
                    FilterChip(item==p,{vm.change(doc,item)},{Text(item.name)},shape=CircleShape)
                }
            }
        }
        Box(Modifier.clip(RoundedCornerShape(14.dp)).border(1.dp,scheme.outlineVariant,RoundedCornerShape(14.dp))) {
            PageView(preview,0,true)
        }
        if(p!=standard) {
            var advanced by rememberSaveable(d.id) { mutableStateOf(false) }
            Disclosure(advanced,tr("Schrift anpassen","Adjust handwriting"),tr("Weniger anzeigen","Show less")) {
                advanced=!advanced
            }
            if(advanced) WritingControls(vm,doc)
        }
    }
    if(fixed) return
    Column(Modifier.fillMaxWidth().clip(panel).background(scheme.surface).padding(18.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        Level(tr("Seitenrand","Margins"),"${doc.marginMm.toInt()} mm",doc.marginMm,8f..35f,26) {vm.change(doc.copy(marginMm=it))}
        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            listOf("A4","LETTER").forEach { type ->
                FilterChip(doc.pageSize==type,{vm.change(doc.copy(pageSize=type))},{Text(pageSizeName(type))},shape=CircleShape)
            }
            FilterChip(doc.pageNumbers,{vm.change(doc.copy(pageNumbers=!doc.pageNumbers))},{Text(tr("Seitenzahlen","Page numbers"))},shape=CircleShape)
        }
    }
}

@Composable
private fun WritingControls(vm:StudioModel,doc:DocumentContent) {
    val w=doc.writing
    fun update(options:com.handscript.app.data.model.WritingOptions) =
        vm.change(doc.copy(writing=options,renderVersion=4))
    Toggle(tr("Jeden Buchstaben variieren","Vary each letter"),w.vary) { update(w.copy(vary=it)) }
    if(w.vary && !w.rotating) Detail(tr("Variation pausiert. Setze den Zusatzabstand auf 0 und schalte die Neigung aus.",
        "Variation paused. Set extra spacing to 0 and turn off tilt."))
    Level(tr("Zusätzlicher Buchstabenabstand","Extra letter spacing"),"${w.tracking} %",w.tracking.toFloat(),0f..8f,7) {
        update(w.copy(tracking=(it+.5f).toInt()))
    }
    Toggle(tr("Natürliche Bewegung","Natural movement"),w.moving) {
        update(w.copy(movement=it,tilt=w.tilt && !it))
    }
    Toggle(tr("Strichstärke ausgleichen","Balance stroke weight"),w.inkflow) { update(w.copy(inkflow=it)) }
    Toggle(tr("Jeden Buchstaben neigen","Tilt each letter"),w.tilt) { update(w.withTilt(it)) }
    Detail(tr("Die Neigung trennt verbundene Buchstaben und schaltet die natürliche Bewegung aus.",
        "Tilt separates joined letters and turns off natural movement."))
    Level(tr("Natürliche Variation","Natural variation"),"${(doc.naturalness*100+.5f).toInt()} %",doc.naturalness,0f..1f,19) {
        vm.change(doc.copy(naturalness=it))
    }
    TextButton({vm.shuffle()}) {
        Icon(Icons.Outlined.Shuffle,null)
        Spacer(Modifier.width(6.dp))
        Text(tr("Varianten neu mischen","Shuffle variants"))
    }
}

@Composable
private fun Level(label: String,text: String,value: Float,range: ClosedFloatingPointRange<Float>,steps: Int,change: (Float)->Unit) {
    Column {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            Text(label,Modifier.weight(1f),fontWeight=FontWeight.Medium)
            Text(text,color=accent,fontWeight=FontWeight.SemiBold)
        }
        Slider(value,change,Modifier.semantics { contentDescription=label; stateDescription=text },valueRange=range,steps=steps,
            colors=SliderDefaults.colors(activeTickColor=Color.Transparent,inactiveTickColor=Color.Transparent))
    }
}

private fun pageSizeName(value: String) = if (value == "LETTER") tr("US-Briefformat", "US Letter") else value

@Composable
private fun ReviewDialog(vm:StudioModel,d:Draft,close:()->Unit) {
    val items=d.doc.solution?.exercises.orEmpty()
    val reply by vm.proposal.collectAsState()
    val work by vm.busy.collectAsState()
    var selected by remember(d.id) { mutableStateOf(items.singleOrNull()) }
    var edit by remember { mutableStateOf(false) }
    var instruction by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }
    val nextRequest by vm.nextReviewAt.collectAsState()
    var cooldown by remember(nextRequest) {
        val left=nextRequest-android.os.SystemClock.elapsedRealtime()
        mutableIntStateOf(((left.coerceAtLeast(0L)+999L)/1000L).toInt())
    }
    LaunchedEffect(nextRequest) {
        while (true) {
            val left=nextRequest-android.os.SystemClock.elapsedRealtime()
            cooldown=((left.coerceAtLeast(0L)+999L)/1000L).toInt()
            if (left<=0) break
            withContext(Dispatchers.Default) { delay(minOf(left,250L)) }
        }
    }
    var show by remember { mutableStateOf(false) }
    val current=selected
    val answer=reply?.takeIf { it.taskId==current?.keyForReview && it.documentId==d.id }
    val preview=remember(answer,d) { answer?.let { runCatching { it.preview(d.doc,vm.revision(d.id)) }.getOrNull() } }
    fun reset() { vm.proposal.value=null; show=false; consent=false }
    ModalBottomSheet(onDismissRequest={ if(work==null) close() },
        sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(20.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            SectionTitle(tr("Lösung anpassen","Adjust solution"))
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    FilterChip(selected==item,{ reset(); instruction=""; selected=item },
                        { Text(item.exerciseId.trimEnd(')', '.')+")") },enabled=work==null)
                }
            }
            if (current!=null) {
                Text(current.recognizedQuestion)
                Text(current.finalResult,fontWeight=FontWeight.Bold)
                if (answer==null) {
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        FilterChip(!edit,{ edit=false; consent=false },{ Text(tr("Frage stellen","Ask a question")) })
                        FilterChip(edit,{ edit=true; consent=false },{ Text(tr("Lösung ändern","Revise answer")) })
                    }
                    val hints=if(edit) listOf(tr("Kürzer","Shorter"),tr("Mehr Rechenschritte","More steps"),
                        tr("Anderer Lösungsweg","Another method")) else
                        listOf(tr("Einfacher erklären","Explain simply"),tr("Ergebnis prüfen","Check the result"))
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        hints.forEach { hint -> AssistChip({ instruction=hint; consent=false },{ Text(hint) }) }
                    }
                    OutlinedTextField(instruction,{instruction=it.take(600);consent=false},Modifier.fillMaxWidth().testTag("review.question"),
                        minLines=2,maxLines=5,label={Text(tr("Was möchtest du ändern oder verstehen?",
                            "What do you want to change or understand?"))})
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        Checkbox(consent,{consent=it},Modifier.testTag("review.consent"))
                        Text(tr("Die ausgewählte Aufgabe, ihre Lösung und meine Nachricht an OpenAI senden. Das verbraucht Kontingent.",
                            "Send the selected exercise, its answer and my message to OpenAI. This uses quota."))
                    }
                    Action(if (cooldown>0) tr("Weiter in $cooldown s","Continue in $cooldown s")
                        else if(edit) tr("Vorschlag anfordern","Request proposal") else tr("Frage senden","Send question"),
                        true,enabled=cooldown==0 && consent && instruction.isNotBlank() && work==null && vm.lunaAvailable) {
                        vm.review(d,current.keyForReview,instruction.trim(),edit)
                    }
                } else {
                    Text(answer.reason)
                    if (answer.kind=="explanation" && !show && preview!=null)
                        TextButton({show=true}) { Text(tr("In Lösung übernehmen","Include in solution")) }
                    if (preview!=null && (show || answer.kind=="proposal")) {
                        listOf(d.doc,preview).forEachIndexed { index,doc ->
                            Detail(if(index==0) tr("Bisher","Current") else tr("Vorschlag","Proposed"))
                            val paper=remember(doc) { preparePaper(doc,d.profile) }
                            for (page in paper.pages.indices) PageView(paper,page)
                        }
                        Action(tr("Übernehmen","Apply"),true,enabled=work==null) {vm.accept(d,answer,close)}
                    }
                    TextButton({ reset(); instruction="" }) { Text(tr("Weiter anpassen","Adjust again")) }
                }
            }
            TextButton(close,enabled=work==null) { Text(tr("Verwerfen","Discard")) }
        }
    }
}
