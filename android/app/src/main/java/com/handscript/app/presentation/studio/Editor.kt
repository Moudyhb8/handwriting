@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.handscript.app.presentation.studio

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.*
import kotlin.math.*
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

import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.TextStyle

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PageView(paper: Paper,page: Int,strip: Boolean=false, reveal: FitNote?=null, revealed: ()->Unit={}) {
    val painter=remember(paper) { PaperPainter(paper) }
    val cfg=paper.dimensions(page)
    val ctx=LocalContext.current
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
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        p.render(bmp,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    } } }
                }
            } catch(e: CancellationException) { throw e }
            catch (_: Exception) { failed=true }
        }
    }
    if(layer!=null && background==null) {
        if(failed) Detail(tr("PDF-Hintergrund fehlt. Quelle erneut importieren.","Background missing. Reimport the source."))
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
fun Tabs(labels: List<String>,active: Int,select: (Int)->Unit) {
    Row(Modifier.fillMaxWidth().background(scheme.onSurface.copy(.065f),CircleShape).padding(4.dp)) {
        labels.forEachIndexed { index,label ->
            val selected=index==active
            Box(Modifier.weight(1f).clip(CircleShape)
                .background(if (selected) scheme.surface else Color.Transparent)
                .clickable(role=Role.Tab) { select(index) }.semantics { this.selected=selected }
                .heightIn(min=42.dp).padding(horizontal=5.dp),contentAlignment=Alignment.Center) {
                Text(label,fontSize=15.sp,color=if(selected) scheme.onSurface else muted,fontWeight=if(selected) FontWeight.SemiBold else FontWeight.Medium)
            }
        }
    }
}

@Composable
fun Editor(vm: StudioModel,profiles: List<HandwritingProfile>,capture: (Char)->Unit,setup: ()->Unit,correct: ()->Unit) {
    val current by vm.draft.collectAsState()
    val d=current ?: return
    val preview by vm.preview.collectAsState()
    val paper=preview?.takeIf { it.first==vm.layoutKey(d) }?.second
    val doc=d.doc
    val fixed=doc.originalLayout!=null
    val firstTab=if(fixed) "Layout" else "Text"
    var tab by rememberSaveable(d.id) { mutableIntStateOf(0) }
    var page by rememberSaveable(d.id) { mutableIntStateOf(0) }
    val context=LocalContext.current
    val keyboard=LocalSoftwareKeyboardController.current
    val save=rememberLauncherForActivityResult(CreateDocument("application/pdf"),vm::finishSave)
    val fallback=paper?.missing.orEmpty()
    val unchanged=doc.pageKinds.indices.filter { doc.pageKinds[it] !in listOf("mixed","text") }
    var accepted by rememberSaveable(d.id) { mutableStateOf(false) }
    var jump by remember(d.id,tab) { mutableStateOf(false) }
    val issues=paper?.pages.orEmpty().flatMapIndexed { i,p -> p.fitNotes.filter { it.overflow }.map { i+1 to it } }
    val enabled=issues.isEmpty() && (unchanged.isEmpty() || accepted) && paper!=null && (doc.layerId!=null || doc.body.isNotBlank() || doc.mathLatex.isNotBlank()) &&
        (fallback.isEmpty() || doc.fallbackAllowed)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide=maxWidth>=840.dp
        Row(Modifier.fillMaxSize()) {
            if (wide || tab!=2) Column(Modifier.weight(1f).padding(horizontal=20.dp),
                verticalArrangement=Arrangement.spacedBy(14.dp)) {
                Tabs(listOf(firstTab,tr("Stil","Style"))+if(wide) emptyList() else listOf(tr("Vorschau","Preview")),tab) {
                    keyboard?.hide()
                    tab=it
                }
                Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom=24.dp),
                    verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    if (tab==0 || tab==2) {
                        if(fixed) LayoutInfo(vm,d,paper,page,{page=it},{tab=if(wide) 1 else 2},wide)
                        else {
                            EditorText(vm,d)
                            Group {
                                Option(Icons.Outlined.Tune,d.profile.name+"   ·   ${doc.sizePt.toInt()} pt",tr("Schrift und Papier","Writing and paper")) {tab=1}
                            }
                        }
                    } else {
                        Action(tr("Wort korrigieren","Correct a word"),icon=Icons.Outlined.Gesture,onClick=correct)
                        StyleControls(vm,d,profiles,setup)
                    }
                }
            }
            if (tab==2 || wide) Column(Modifier.weight(1f).padding(horizontal=20.dp),
                verticalArrangement=Arrangement.spacedBy(10.dp)) {
                if(!wide) Tabs(listOf(firstTab,tr("Stil","Style"),tr("Vorschau","Preview")),tab) {tab=it}
                Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom=28.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    if (paper!=null && paper.pages.isNotEmpty()) {
                        val index=page.coerceIn(paper.pages.indices)
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                            IconButton({page=index-1},enabled=index>0) { Icon(Icons.Outlined.ChevronLeft,tr("Vorherige Seite","Previous page")) }
                            val format=paper.pages[index].source?.let { dimensionsLabel(it) } ?: doc.pageSize
                            Text("$format   ·   ${index+1} / ${paper.pages.size}",color=muted,fontSize=14.sp,modifier=Modifier.weight(1f),textAlign=TextAlign.Center)
                            IconButton({page=index+1},enabled=index<paper.pages.lastIndex) { Icon(Icons.Outlined.ChevronRight,tr("Nächste Seite","Next page")) }
                        }
                        Box(Modifier.padding(6.dp,0.dp).shadow(5.dp,RoundedCornerShape(8.dp))) {
                            val target=issues.firstOrNull()?.takeIf { jump && it.first==index+1 }
                            key(index) { PageView(paper,index,reveal=target?.second, revealed={jump=false}) }
                        }
                        if (doc.layerId!=null) {
                            Detail(pageStatus(doc.pageKinds[index]))
                            val fitted=paper.pages.flatMap { it.fitNotes }.filterNot { it.overflow }
                            if(fitted.isNotEmpty()) Detail(tr("Abstände angepasst · verkleinerte Bereiche","Spacing adjusted · scaled runs")+
                                " "+fitted.count { it.factor<.999f }+" · "+(doc.originalScale*100+.5f).toInt()+" %")
                            if(issues.isNotEmpty()) {
                                Text(tr("Überlauf · Seite und Position in pt","Overflow · page and position in pt"),color=scheme.error)
                                Text(issues.joinToString("   ",limit=24) { (p,n)-> "$p (${n.x.toInt()}, ${n.y.toInt()})" })
                                Action(tr("Zum ersten Überlauf","Go to first overflow")) {
                                    page=issues.first().first-1
                                    jump=true
                                }
                                Action(tr("Größe unter Stil anpassen","Adjust size under Style")) {tab=1}
                                Action(tr("Bearbeitbare Kopie","Editable copy")) {vm.editableCopy(d)}
                            }
                            if(unchanged.isNotEmpty()) {
                                Text(unchanged.joinToString("\n") { "${it+1} · "+pageStatus(doc.pageKinds[it]) },color=muted)
                                Row(Modifier.fillMaxWidth().clickable { accepted=!accepted },verticalAlignment=Alignment.CenterVertically) {
                                    Checkbox(accepted,{accepted=it})
                                    Text(tr("Diese Seiten unverändert übernehmen","Keep these pages unchanged"))
                                }
                                if(doc.body.isNotBlank()) TextButton({vm.editableCopy(d)}) {
                                    Text(tr("Nur Text neu umbrechen","Reflow text only"))
                                }
                            }
                        } else if (fixed) Detail(tr("Älteres Dokument ohne PDF-Hintergrund. Für Grafiken bitte neu importieren.",
                            "Legacy document without a background. Reimport to include graphics."))
                        val estimates=remember(paper) {
                            paper.pages.flatMap { it.letters }.filter { it.glyph?.source=="caveat-estimate" }.map { it.value }.distinct()
                        }
                        if(estimates.isNotEmpty()) Detail(tr("Angepasste Ersatzformen · ","Adjusted estimates · ")+estimates.joinToString(" "))
                        if (fallback.isNotEmpty()) {
                            val possible=LetterDrafts.eligible(fallback)
                            if(possible.isNotEmpty() && doc.renderVersion>=2 && d.profile in profiles &&
                                (d.profile.glyphs.isNotEmpty() || d.profile.words.isNotEmpty() || d.profile.joins.isNotEmpty())) {
                                Detail(tr("Caveat an deine Proportionen anpassen und als Ersatz im Profil speichern. Eigene Proben haben Vorrang.",
                                    "Fit Caveat to your proportions and save estimates in your profile. Your samples take priority."))
                                Action(tr("Buchstaben annähern","Estimate letters")+" · "+possible.joinToString("",limit=12)) {
                                    vm.approximate(d,fallback)
                                }
                            }
                            Detail(tr("Fehlende Zeichen","Missing characters")+" · "+fallback.joinToString(" ",limit=80))
                            val next=fallback.firstOrNull { it.length==1 }
                            if (next!=null) Action(tr("Jetzt schreiben","Write now")+" · $next") { capture(next.first()) }
                            Action(if(doc.fallbackAllowed) tr("Standardschrift deaktivieren","Disable fallback")
                                else tr("Als Standardschrift darstellen","Use standard font"),!doc.fallbackAllowed) {
                                vm.change(doc.copy(fallbackAllowed=!doc.fallbackAllowed))
                            }
                            if(!wide) TextButton({tab=0}) {Text(if(fixed) tr("Zum Layout","Back to layout") else tr("Zurück zum Text","Back to text"))}
                        }
                        Spacer(Modifier.height(2.dp))
                        Action(tr("PDF speichern","Save PDF"),true,enabled,Icons.Outlined.FileDownload) { vm.publish(paper,choose={save.launch("HANDWRITING.pdf")}) }
                        Action(tr("Teilen","Share"),false,enabled,Icons.Outlined.IosShare) { vm.publish(paper,share={ context.startActivity(it) }) }
                    } else Detail(tr("Vorschau wird vorbereitet. Bei Fehlern Text oder Formel prüfen.",
                        "Preparing preview. Check text or formula if an error appears."))
                }
            }
        }
    }
}

@Composable
fun EditorText(vm: StudioModel,d: Draft) {
    val doc=d.doc
    var value by rememberSaveable(d.id,stateSaver=TextFieldValue.Saver) { mutableStateOf(TextFieldValue(doc.body,TextRange(doc.body.length))) }
    val field=if (value.text==doc.body) value else TextFieldValue(doc.body,TextRange(doc.body.length))
    val bodyHint=tr("Text schreiben oder einfügen","Type or paste text")
    val titleHint=tr("Dokumentname","Document name")
    var showSymbols by rememberSaveable(d.id) { mutableStateOf(false) }
    val keyboard=LocalSoftwareKeyboardController.current
    val ink=scheme.onSurface
    Group {
        Column(Modifier.padding(20.dp,20.dp,20.dp,4.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            BasicTextField(doc.title,{vm.change(doc.copy(title=it.take(100)))},Modifier.fillMaxWidth().semantics {contentDescription=titleHint},
                singleLine=true,textStyle=TextStyle(fontSize=23.sp,fontWeight=FontWeight.Bold,color=ink,letterSpacing=(-.6).sp),
                cursorBrush=SolidColor(accent),decorationBox={ input ->
                    Box { if(doc.title.isEmpty()) Text(titleHint,fontSize=23.sp,fontWeight=FontWeight.Bold,color=muted.copy(.68f));input() }
                })
            HorizontalDivider(color=scheme.outlineVariant)
            BasicTextField(field,{ value=it; if(it.text!=doc.body) vm.change(doc.copy(body=it.text)) },
                Modifier.fillMaxWidth().heightIn(min=232.dp).semantics {contentDescription=bodyHint},
                keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Sentences),
                textStyle=TextStyle(fontSize=17.sp,lineHeight=26.sp,color=ink),cursorBrush=SolidColor(accent),
                minLines=8,maxLines=15,decorationBox={ input ->
                    Box { if(field.text.isEmpty()) Text(bodyHint,fontSize=17.sp,color=muted);input() }
                })
        }
        HorizontalDivider(color=scheme.outlineVariant)
        Row(Modifier.fillMaxWidth().padding(8.dp,3.dp),verticalAlignment=Alignment.CenterVertically) {
            IconButton({vm.history(true)},enabled=vm.undo.isNotEmpty()) { Icon(Icons.AutoMirrored.Outlined.Undo,tr("Rückgängig","Undo")) }
            IconButton({vm.history(false)},enabled=vm.redo.isNotEmpty()) { Icon(Icons.AutoMirrored.Outlined.Redo,tr("Wiederholen","Redo")) }
            Spacer(Modifier.weight(1f))
            TextButton({
                if (!showSymbols) keyboard?.hide()
                showSymbols=!showSymbols
            }) { Text("√  "+tr("Mathe","Math"),fontSize=15.sp) }
        }
    }
    if(showSymbols) {
        Group {
            FlowRow(Modifier.padding(8.dp),horizontalArrangement=Arrangement.Center) {
                (CompactSheet.OPERATORS+CompactSheet.MORE).forEach { ch ->
                    Box(Modifier.size(48.dp).clip(CircleShape).clickable {
                        val pos=field.selection.min
                        val s=doc.body.replaceRange(pos,field.selection.max,ch.toString())
                        value=TextFieldValue(s,TextRange(pos+1))
                        vm.change(doc.copy(body=s))
                    },contentAlignment=Alignment.Center) { Text("$ch",fontSize=19.sp,color=accent) }
                }
            }
        }
    }
}

@Composable
fun StyleControls(vm: StudioModel,d: Draft,profiles: List<HandwritingProfile>,setup: ()->Unit) {
    val doc=d.doc
    val p=d.profile
    val preview=remember(p,doc.seed,doc.renderVersion,doc.naturalness,doc.sizePt,doc.pageBackground) {
        val sample=listOf("so sieht es aus  sss","miagä?","√(9) + 2² = 7").firstOrNull {
            p.missingCharacters(it.toList()).isEmpty()
        } ?: if(p==standard) tr("Meine Notizen","My notes") else p.example()
        preparePaper(DocumentContent(body=sample,renderVersion=doc.renderVersion,sizePt=(doc.sizePt*1.6f).coerceIn(18f,32f),marginMm=10f,seed=doc.seed,
            pageNumbers=false,pageBackground=doc.pageBackground,naturalness=doc.naturalness),p)
    }
    Column(Modifier.fillMaxWidth().clip(panel).background(scheme.surface).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text(tr("Handschrift","Handwriting"),fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
            TextButton(setup) { Text(tr("Einrichten","Set up")) }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            (profiles+standard).forEach { item ->
                FilterChip(item==p,{vm.change(doc,item)},{Text(item.name)},shape=CircleShape)
            }
        }
        Box(Modifier.clip(RoundedCornerShape(14.dp)).border(1.dp,scheme.outlineVariant,RoundedCornerShape(14.dp))) {
            PageView(preview,0,true)
        }
        if (p!=standard) {
            Level(tr("Natürliche Variation","Natural variation"),"${(doc.naturalness*100+.5f).toInt()} %",doc.naturalness,0f..1f,19) {
                vm.change(doc.copy(naturalness=it))
            }
            TextButton({vm.shuffle()}) {
                Icon(Icons.Outlined.Shuffle,null)
                Spacer(Modifier.width(6.dp))
                Text(tr("Varianten neu mischen","Shuffle variants"))
            }
            Detail(if(doc.originalLayout!=null) tr("Die Proben wechseln. Prüfe Abstände und Größe in der Vorschau.",
                "Samples alternate. Review spacing and size in the preview.") else tr("Deine Proben wechseln sich ab. Größe, Neigung und Abstand variieren leicht.",
                "Your samples alternate with gentle changes in size, angle and spacing."))
        }
    }
    if (doc.originalLayout!=null) {
        if (doc.layerId!=null) Level(tr("Schrift im Original","Writing scale"),"${(doc.originalScale*100+.5f).toInt()} %",
            doc.originalScale,.45f..1f,10) { vm.change(doc.copy(originalScale=it)) }
        if(doc.body.isBlank()) return
        Group {
            Option(Icons.Outlined.GridView,tr("Originalpositionen","Original positions"),
                tr("Für andere Ränder oder Schriftgrößen eine bearbeitbare Kopie anlegen.","Make an editable copy to change margins or type size.")) {
                vm.editableCopy(d)
            }
        }
        return
    }
    Column(Modifier.fillMaxWidth().clip(panel).background(scheme.surface).padding(18.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        Text(tr("Papier","Paper"),fontWeight=FontWeight.Bold)
        val labels=listOf(tr("Blanko","Blank"),tr("Liniert","Lined"),tr("Kariert","Grid"),tr("Punkte","Dots"))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            PageBackground.entries.forEachIndexed { i,bg ->
                val selected=doc.pageBackground==bg.name
                val color=if(selected) accent else muted
                Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable {vm.change(doc.copy(pageBackground=bg.name))}
                    .padding(vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Canvas(Modifier.size(44.dp,54.dp).clip(RoundedCornerShape(8.dp)).background(scheme.background)
                        .border(if(selected) 2.dp else 1.dp,if(selected) accent else scheme.outlineVariant,RoundedCornerShape(8.dp))) {
                        for(j in 1..6) {
                            val y=j*size.height/7
                            if(i==1 || i==2) drawLine(color.copy(.42f),Offset(0f,y),Offset(size.width,y),1.6f)
                            if(i==2) drawLine(color.copy(.42f),Offset(y,0f),Offset(y,size.height),1.6f)
                            if(i==3) for(k in 1..5) drawCircle(color.copy(.6f),2f,Offset(k*size.width/6,y))
                        }
                    }
                    Text(labels[i],color=color,fontSize=12.sp,fontWeight=FontWeight.Medium)
                }
            }
        }
        Level(tr("Schriftgröße","Font size"),"${doc.sizePt.toInt()} pt",doc.sizePt,10f..32f,21) {vm.change(doc.copy(sizePt=it))}
        Level(tr("Seitenrand","Margins"),"${doc.marginMm.toInt()} mm",doc.marginMm,8f..35f,26) {vm.change(doc.copy(marginMm=it))}
        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            listOf("A4","LETTER").forEach { type ->
                FilterChip(doc.pageSize==type,{vm.change(doc.copy(pageSize=type))},{Text(type)},shape=CircleShape)
            }
            FilterChip(doc.pageNumbers,{vm.change(doc.copy(pageNumbers=!doc.pageNumbers))},{Text(tr("Seitenzahlen","Numbers"))},shape=CircleShape)
        }
        if (com.handscript.app.BuildConfig.DEBUG) {
            FilterChip(doc.studyCards,{vm.change(doc.copy(studyCards=!doc.studyCards))},
                { Text(tr("Vier Lernkarten · Beta","Four study cards · Beta")) })
            if (doc.studyCards) Detail(tr("Eine Leerzeile startet eine neue Karte.","Leave an empty line to start a new card."))
        }
        OutlinedTextField(doc.mathLatex,{vm.change(doc.copy(mathLatex=it.take(500)))},Modifier.fillMaxWidth(),
            label={Text(tr("Formelseite · LaTeX Beta","Formula page · LaTeX beta"))})
    }
}

@Composable
private fun Level(label: String,text: String,value: Float,range: ClosedFloatingPointRange<Float>,steps: Int,change: (Float)->Unit) {
    Column {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            Text(label,Modifier.weight(1f),fontWeight=FontWeight.Medium)
            Text(text,color=accent,fontWeight=FontWeight.SemiBold)
        }
        Slider(value,change,Modifier.semantics { contentDescription=label },valueRange=range,steps=steps,
            colors=SliderDefaults.colors(activeTickColor=Color.Transparent,inactiveTickColor=Color.Transparent))
    }
}
