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

@Composable
fun Home(vm: StudioModel,p: HandwritingProfile?,canChoosePdf:Boolean,name: String,account: ()->Unit,profiles: ()->Unit,
         editor: ()->Unit,documents: ()->Unit,typed: ()->Unit,luna: ()->Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val scale = LocalDensity.current.fontScale
        val wide = maxWidth >= 700.dp && scale < 1.5f
        val compact = maxHeight < 540.dp || scale >= 1.4f
        val markOnly = maxWidth < 150.dp + (140 * scale).dp
        val inset = if (maxWidth < 360.dp) 14.dp else 20.dp
        LazyColumn(Modifier.widthIn(max = if (wide) 1024.dp else 600.dp).fillMaxSize(),
            contentPadding=PaddingValues(inset,12.dp,inset,36.dp),
            verticalArrangement=Arrangement.spacedBy(16.dp)) {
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
                if (canChoosePdf && p != null) {
                    OutlinedButton(profiles, Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Gesture,null)
                        Spacer(Modifier.width(10.dp))
                        Text(tr("Meine Handschrift","My handwriting") + " · " + p.name)
                    }
                } else Action(if (p == null) tr("Handschrift anlegen","Set up handwriting")
                    else tr("Handschrift fertigstellen","Finish handwriting setup"), true,
                    icon=Icons.Outlined.Gesture,onClick=profiles)
            }
            if (wide) item {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    WorkflowCard(true,luna,Modifier.weight(1f))
                    WorkflowCard(false,typed,Modifier.weight(1f))
                }
            } else {
                item { WorkflowCard(true,luna) }
                item { WorkflowCard(false,typed) }
            }
            item {
                val label=tr("Meine Dokumente","My documents")
                TextButton(documents,Modifier.fillMaxWidth().semantics { if (!compact) contentDescription=label }) {
                    Icon(Icons.Outlined.FolderOpen,null)
                    Spacer(Modifier.width(8.dp))
                    Text(label)
                }
            }
            item { RecentDocuments(vm,editor,documents) }
        }
    }
}

@Composable
internal fun WorkflowCard(solve:Boolean, start:()->Unit, modifier:Modifier=Modifier, preview:Boolean=false) {
    Card(onClick=start,modifier=modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),
        colors=CardDefaults.cardColors(containerColor=if(solve) scheme.primaryContainer else scheme.surfaceContainerHigh)) {
        Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Icon(if (solve) Icons.Outlined.Functions else Icons.Outlined.PictureAsPdf,null)
                Text(if(solve) tr("Aufgaben lösen","Solve homework") else tr("PDF umwandeln","Convert a PDF"),
                    Modifier.weight(1f),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                Icon(Icons.Outlined.ChevronRight,null)
            }
            Text(if(solve) tr("Lade dein Aufgabenblatt hoch. Die KI erklärt den Lösungsweg und du bekommst eine PDF in deiner Handschrift.",
                "Upload a worksheet. AI explains the steps and you get a PDF in your handwriting.")
                else tr("Verwandle getippten oder handgeschriebenen Text aus einer PDF in deine eigene Handschrift.",
                    "Turn typed or handwritten text in a PDF into your own handwriting."))
            if(preview) {
                val line=if(solve) tr("2x + 4 = 10   also x = 3","2x + 4 = 10   so x = 3") else tr("Heute ist es sonnig.","Today is sunny.")
                val sample=remember(line) { preparePaper(DocumentContent(body=line,renderVersion=4,
                    sizePt=30f,marginMm=10f,pageNumbers=false,naturalness=.8f),standard) }
                Box(Modifier.clip(RoundedCornerShape(12.dp))) { PageView(sample,0,true) }
            }
        }
    }
}

@Composable
internal fun Introduction(start:(Boolean)->Unit, finish:()->Unit) {
    Box(Modifier.fillMaxSize().safeDrawingPadding(),contentAlignment=Alignment.TopCenter) {
        Column(Modifier.widthIn(max=620.dp).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Heading(tr("So geht’s","How it works"),28)
            Detail(tr("Beispiele mit einer Musterschrift","Examples using sample handwriting"))
            WorkflowCard(true,{ start(true) },preview=true)
            WorkflowCard(false,{ start(false) },preview=true)
            Action(tr("Weiter","Continue"),true,onClick=finish)
            TextButton(finish,Modifier.fillMaxWidth()) { Text(tr("Überspringen","Skip")) }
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
