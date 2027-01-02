@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.handscript.app.presentation.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*

import androidx.compose.foundation.shape.CircleShape
import com.handscript.app.data.model.DocumentContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun Home(vm: StudioModel,p: HandwritingProfile?,canChoosePdf:Boolean,name: String,account: ()->Unit,profiles: ()->Unit,
         editor: ()->Unit,documents: ()->Unit,typed: ()->Unit,luna: ()->Unit) {
    HomeContent(p,canChoosePdf,name,account,profiles,documents,typed,luna) {
        RecentDocuments(vm,editor,documents)
    }
}

@Composable
internal fun HomeContent(profile: HandwritingProfile?, ready: Boolean, name: String,
                         account: () -> Unit, profiles: () -> Unit, documents: () -> Unit,
                         typed: () -> Unit, luna: () -> Unit, recent: @Composable () -> Unit = {}) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val scale = LocalDensity.current.fontScale
        val wide = maxWidth >= 700.dp && scale < 1.4f
        val compact = maxHeight < 540.dp || scale >= 1.4f
        val markOnly = maxWidth < (if (compact) 190 else 130).dp + (138 * scale).dp
        val inset = if (maxWidth < 360.dp) 14.dp else if (wide) 28.dp else 20.dp
        LazyColumn(Modifier.widthIn(max = if (wide) 1000.dp else 620.dp).fillMaxSize(),
            contentPadding=PaddingValues(inset,12.dp,inset,36.dp),
            verticalArrangement=Arrangement.spacedBy(14.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                    Logo(markOnly)
                    Spacer(Modifier.weight(1f))
                    if (compact) {
                        RoundButton(Icons.Outlined.FolderOpen,tr("Meine Dokumente","My documents"),documents)
                        Spacer(Modifier.width(8.dp))
                    }
                    ProfileShortcut(name, account)
                }
            }
            if (name.isNotBlank() && !compact) item {
                Text(tr("Hallo, $name","Hi, $name"), fontSize=24.sp, lineHeight=30.sp,
                    fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
            }
            item {
                if (ready && profile != null) ActiveHandwriting(profile, profiles)
                else SetupInvitation(profile != null, profiles)
            }
            if (wide) item {
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    WorkflowCard(true,luna,Modifier.weight(1f).fillMaxHeight())
                    WorkflowCard(false,typed,Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                item { WorkflowCard(true,luna) }
                item { WorkflowCard(false,typed) }
            }
            if (!compact) item {
                val label=tr("Meine Dokumente","My documents")
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .semantics { contentDescription=label }
                    .clickable(role=Role.Button, onClick=documents)
                    .heightIn(min=56.dp).padding(horizontal=6.dp,vertical=10.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Outlined.FolderOpen,null,tint=accent)
                    Text(label,Modifier.weight(1f),fontSize=18.sp,lineHeight=24.sp,fontWeight=FontWeight.SemiBold)
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null,tint=muted)
                }
            }
            item { recent() }
        }
    }
}

@Composable
private fun SetupInvitation(unfinished: Boolean, onClick: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().clip(panel).background(blueGradient)
        .clickable(role=Role.Button,onClick=onClick)) {
        // Leave the whole width for enlarged text. Decorative artwork never covers the label.
        val scale = LocalDensity.current.fontScale
        val wide = maxWidth >= 560.dp
        val space = if (wide) 28.dp else 20.dp
        val art = when {
            maxWidth < (290 * scale).dp -> 0.dp
            wide -> 222.dp
            else -> (maxWidth * .38f).coerceIn(102.dp,182.dp)
        }
        if (art > 0.dp) {
            Stationery(Modifier.align(Alignment.CenterEnd).width(art).aspectRatio(1.18f), monogram=true)
        }
        val size = when {
            wide -> 34
            maxWidth < 330.dp -> 25
            else -> 28
        }
        Column(Modifier.fillMaxWidth().heightIn(min=if(wide) 192.dp else 176.dp)
            .padding(start=space,top=space,end=maxOf(space,art),bottom=space),
            verticalArrangement=Arrangement.spacedBy(10.dp,Alignment.CenterVertically)) {
            Text(if (unfinished) tr("Handschrift fertigstellen","Finish handwriting setup")
                else tr("Handschrift hinterlegen","Set up handwriting"),
                color=Color.White,fontWeight=FontWeight.Bold,fontSize=size.sp,lineHeight=(size+4).sp,
                letterSpacing=(-.65).sp)
            Text(if (unfinished) tr("Ergänze die fehlenden Zeichen deiner Schriftprobe.",
                "Add the missing characters to your sample.")
                else tr("Nutze eine Vorlage oder deine eigene Mitschrift.",
                    "Use a template or a page of your own notes."),
                color=Color.White,fontSize=16.sp,lineHeight=22.sp)
            Box(Modifier.size(34.dp).background(Color.White,CircleShape),contentAlignment=Alignment.Center) {
                Icon(Icons.AutoMirrored.Outlined.ArrowForward,null,tint=actionColors.last(),modifier=Modifier.size(21.dp))
            }
        }
    }
}

@Composable
private fun ActiveHandwriting(profile: HandwritingProfile, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(scheme.primaryContainer)
        .clickable(role=Role.Button,onClick=onClick).heightIn(min=68.dp).padding(16.dp,12.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        if (LocalDensity.current.fontScale < 1.4f) ProfileSample(profile)
        Column(Modifier.weight(1f)) {
            Text(tr("Meine Handschrift","My handwriting"),fontWeight=FontWeight.SemiBold,color=scheme.onPrimaryContainer)
            Text(profile.name,fontSize=15.sp,color=accent,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null,tint=accent)
    }
}

/** Only draw characters the person actually supplied. Never substitute sample handwriting. */
@Composable
private fun ProfileSample(profile: HandwritingProfile) = key(profile.id,profile.revision) {
    val page by produceState<Paper?>(null,profile) {
        value = withContext(Dispatchers.Default) {
            val real = profile.coverage().real
            val chars = "AaBbCcDd".plus("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789")
                .filter { it in real }.toList().distinct().take(4).joinToString("")
            if (chars.isEmpty()) return@withContext null
            val sample = profile.copy(glyphs=chars.associate { c ->
                Glyph.idFor(c) to profile.variantsFor(c).filter { it.usableSample }
            },words=emptyMap(),joins=emptyMap(),approximations=emptyMap())
            preparePaper(DocumentContent(body=chars,renderVersion=1,sizePt=32f,marginMm=10f,pageNumbers=false),sample)
                .takeIf { it.pages.firstOrNull()?.letters?.isNotEmpty()==true }
        }
    }
    Box(Modifier.size(76.dp,42.dp).clip(RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center) {
        val paper=page
        if (paper == null) Icon(Icons.Outlined.Gesture,null,tint=accent)
        else {
            val painter=remember(paper) { PaperPainter(paper) }
            Canvas(Modifier.fillMaxSize().testTag("profile-sample")) {
                val letters=paper.pages.first().letters
                val left=letters.first().x
                val right=letters.last().let { it.x+it.advance }
                val zoom=minOf(size.height/(paper.size*1.95f),size.width/(right-left+paper.size*.65f))
                val c=drawContext.canvas.nativeCanvas
                c.save()
                c.translate(size.width/2,size.height/2)
                c.scale(zoom,zoom)
                c.translate(-(left+right)/2,-letters.first().baseline+paper.size*.32f)
                painter.draw(c,0)
                c.restore()
            }
        }
    }
}

@Composable
internal fun WorkflowCard(solve:Boolean, start:()->Unit, modifier:Modifier=Modifier, preview:Boolean=false) {
    val largeText = LocalDensity.current.fontScale >= 1.35f
    val tint = if (solve) accent else scheme.secondary
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(scheme.surface)
        .border(1.dp,scheme.outlineVariant,RoundedCornerShape(20.dp))
        .clickable(role=Role.Button,onClick=start).padding(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.CenterVertically) {
            if (!largeText) Badge(if (solve) Icons.Outlined.Functions else Icons.Outlined.PictureAsPdf,tint)
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(if(solve) tr("Aufgaben lösen","Solve homework") else tr("PDF umwandeln","Convert a PDF"),
                    style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,color=scheme.onSurface)
                Detail(when {
                    preview && solve -> tr("Lade dein Aufgabenblatt hoch. Die KI erklärt den Lösungsweg und du bekommst eine PDF in deiner Handschrift.",
                        "Upload a worksheet. AI explains the steps and you get a PDF in your handwriting.")
                    preview -> tr("Verwandle getippten oder handgeschriebenen Text aus einer PDF in deine eigene Handschrift.",
                        "Turn typed or handwritten text in a PDF into your own handwriting.")
                    solve -> tr("Die KI erklärt jeden Schritt.","AI explains each step.")
                    else -> tr("Gleicher Inhalt in deiner Handschrift.","The same content in your handwriting.")
                })
            }
            if (!largeText) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null,tint=muted)
        }
        if (preview) {
            val line=if(solve) tr("2x + 4 = 10   also x = 3","2x + 4 = 10   so x = 3") else tr("Heute ist es sonnig.","Today is sunny.")
            val sample=remember(line) { preparePaper(DocumentContent(body=line,renderVersion=4,
                sizePt=30f,marginMm=10f,pageNumbers=false,naturalness=.8f),standard) }
            Box(Modifier.clip(RoundedCornerShape(12.dp)).clearAndSetSemantics { contentDescription = line }) {
                PageView(sample,0,true)
            }
        }
    }
}

@Composable
internal fun Introduction(start:(Boolean)->Unit, finish:()->Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(),contentAlignment=Alignment.TopCenter) {
        val wide = maxWidth >= 760.dp && LocalDensity.current.fontScale < 1.35f
        Column(Modifier.widthIn(max=if (wide) 1000.dp else 620.dp).fillMaxWidth()
            .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Heading(tr("So geht’s","How it works"),30)
            Detail(tr("Beispiele mit einer Musterschrift","Examples using sample handwriting"))
            if (wide) {
                Row(horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                    WorkflowCard(true,{ start(true) },Modifier.weight(1f),preview=true)
                    WorkflowCard(false,{ start(false) },Modifier.weight(1f),preview=true)
                }
            } else {
                WorkflowCard(true,{ start(true) },preview=true)
                WorkflowCard(false,{ start(false) },preview=true)
            }
            Action(tr("Weiter","Continue"),true,onClick=finish)
            TextButton(finish,Modifier.fillMaxWidth().heightIn(min=52.dp)) { Text(tr("Überspringen","Skip")) }
        }
    }
}

@Composable
private fun RecentDocuments(vm:StudioModel,editor:()->Unit,documents:()->Unit) {
    val recent by vm.recent.collectAsState()
    if(recent.isEmpty()) return
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
        SectionTitle(tr("Zuletzt bearbeitet","Recently edited"))
        recent.take(3).forEach { row -> key(row.id) { DocumentRow(vm,row,editor) } }
        if(recent.size>3) TextButton(documents,Modifier.fillMaxWidth()) {
            Text(tr("Alle Dokumente","All documents")+" ("+recent.size+")")
        }
    }
}

@Composable
internal fun ProfileShortcut(name: String, onClick: () -> Unit) {
    val label = tr("Mein Profil", "My profile")
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(scheme.primaryContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        if (name.isBlank()) Icon(Icons.Outlined.PersonOutline, null, tint = accent)
        else Text(
            name.take(Character.charCount(name.codePointAt(0))).uppercase(),
            Modifier.clearAndSetSemantics {}, color = accent, fontWeight = FontWeight.Bold,
            fontSize = 19.sp, maxLines = 1
        )
    }
}

@Composable
fun Sheets(profile:HandwritingProfile?,saved:Boolean,reset:()->Unit,download: (Workbook,Set<Char>?)->Unit,collect: ()->Unit) {
    var selected by rememberSaveable { mutableStateOf(Workbook.FULL) }
    var focused by rememberSaveable { mutableStateOf(true) }
    val missing=remember(profile,selected) { profile?.let { CompactSheet.missingFor(selected,it.coverage().real) }.orEmpty() }
    val included=missing.takeIf { focused && it.isNotEmpty() }
    val pages=CompactSheet.pagesFor(selected,included)
    PageColumn {
        if (saved) {
            Heading(tr("Vorlage gespeichert","Template saved"),26)
            Detail(tr("Fülle die PDF in deiner Schreib-App mit dunkler Tinte aus. Lass die vier Eckmarken frei.",
                "Fill out the PDF in your writing app using dark ink. Keep all four corner marks clear."))
            Action(tr("Ausgefüllte Vorlage importieren","Import completed template"),true,icon=Icons.Outlined.UploadFile,onClick=collect)
            TextButton(reset) { Text(tr("Andere Vorlage wählen","Choose another template")) }
            return@PageColumn
        }
        SectionTitle(tr("Welche Vorlage brauchst du?","Which template do you need?"))
        Group {
            Column(Modifier.selectableGroup()) {
                listOf(Workbook.FULL,Workbook.MATH).forEachIndexed { index,book ->
                    if(index>0) HorizontalDivider(Modifier.padding(start=54.dp),color=scheme.outlineVariant)
                    Row(Modifier.fillMaxWidth().selectable(selected==book,role=Role.RadioButton) { selected=book }
                        .heightIn(min=56.dp).padding(14.dp,10.dp),
                        horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
                        RadioButton(selected==book,onClick=null)
                        Column(Modifier.weight(1f)) {
                            Text(if(index==0) tr("Allgemein","General") else tr("Mathematik","Mathematics"),
                                fontWeight=FontWeight.SemiBold)
                            Detail(if(index==0) tr("Buchstaben, Zahlen und Satzzeichen","Letters, numbers and punctuation")
                                else tr("Zahlen und Rechenzeichen","Numbers and math symbols"))
                        }
                    }
                }
            }
        }
        if(missing.isNotEmpty()) Toggle(tr("Nur fehlende Zeichen","Missing characters only"),focused) { focused=it }
        Row(Modifier.fillMaxWidth().clip(panel).background(scheme.primaryContainer).padding(16.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
            if(LocalDensity.current.fontScale<1.4f) {
                val preview=remember(selected,included) {
                    android.graphics.Bitmap.createBitmap(595,842,android.graphics.Bitmap.Config.ARGB_8888).also {
                        CompactSheet.draw(android.graphics.Canvas(it),pages.first(),included)
                    }.asImageBitmap()
                }
                Image(preview,tr("A4-Vorlage","A4 sheet"),
                    Modifier.width(70.dp).aspectRatio(595f/842).rotate(-4f).shadow(4.dp,RoundedCornerShape(4.dp)))
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(if(pages.size==2) tr("2 Seiten · A4","2 pages · A4") else tr("1 Seite · A4","1 page · A4"),
                    fontWeight=FontWeight.SemiBold)
                Detail(tr("Speichere die PDF und fülle sie in deiner Schreib-App aus.",
                    "Save the PDF and fill it in using your writing app."))
            }
        }
        Action(tr("Vorlage speichern","Save template"),true,icon=Icons.Outlined.FileDownload) {download(selected,included)}
        Action(tr("Ausgefüllte Vorlage importieren","Import completed template"),icon=Icons.Outlined.UploadFile,onClick=collect)
    }
}
