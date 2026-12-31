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
         editor: ()->Unit,documents: ()->Unit,typed: ()->Unit,luna: ()->Unit,homework: ()->Unit) {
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
                    RoundButton(Icons.Outlined.FolderOpen,tr("Meine Dokumente","My documents"),documents)
                    Spacer(Modifier.width(8.dp))
                    ProfileShortcut(name, account)
                }
            }
            if (name.isNotBlank() && !compact) item {
                Text(tr("Hallo, $name","Hi, $name"), fontSize=24.sp, lineHeight=30.sp,
                    fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
            }
            if (wide) item {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Column(Modifier.weight(1.1f)) { PdfStart(p,canChoosePdf,compact,profiles,typed) }
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                        HomeworkChoices(vm.lunaAvailable,luna,homework)
                        RecentDocuments(vm,editor,documents)
                    }
                }
            } else {
                item { PdfStart(p,canChoosePdf,compact,profiles,typed) }
                item { HomeworkChoices(vm.lunaAvailable,luna,homework) }
                item { RecentDocuments(vm,editor,documents) }
            }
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
private fun PdfStart(p: HandwritingProfile?, ready: Boolean, compact: Boolean,
                      profiles: () -> Unit, typed: () -> Unit) {
    val coverage=remember(p) { p?.coverage() }
    val dark=isSystemInDarkTheme()
    val wash=if(dark) listOf(Color(0xff242e50),Color(0xff34324f))
        else listOf(Color(0xffe0eaff),Color(0xffebe6ff))
    Column(Modifier.fillMaxWidth().clip(panel).background(Brush.linearGradient(wash))
        .padding(if(compact) 14.dp else 18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        if (!compact || !ready) Row(verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                SectionTitle(tr("PDF in deiner Schrift","PDF in your handwriting"))
                when {
                    ready && !compact -> Detail(tr("Wähle eine PDF mit markierbarem Text.","Choose a PDF with selectable text."))
                    !ready && coverage!=null -> Detail(progressLabel(coverage))
                    !ready -> Detail(tr("Erst die Schriftprobe, dann die getippte PDF.",
                        "Add a handwriting sample, then choose a typed PDF."))
                }
            }
            if(p==null && !compact && LocalDensity.current.fontScale<1.2f)
                Stationery(Modifier.fillMaxWidth(.34f).height(90.dp))
        }
        if(ready && p!=null && !compact) {
            val sample=remember(p,com.handscript.app.i18n.AppLanguage.current) {
                val phrase=listOf(tr("Meine Notizen","My notes"),tr("Am See ist es still.","A star is in sight."),tr("so sieht es aus","a sample")).firstOrNull {
                    p.missingCharacters(it.toList()).isEmpty()
                } ?: p.glyphs.values.mapNotNull { it.firstOrNull()?.char }.take(12).joinToString(" ")
                preparePaper(DocumentContent(body=phrase,renderVersion=4,sizePt=34f,marginMm=10f,pageNumbers=false,naturalness=.8f),p)
            }
            Box(Modifier.clip(RoundedCornerShape(14.dp))) { PageView(sample,0,true) }
        }
        when {
            ready -> Action(tr("Getippte PDF wählen","Choose typed PDF"),true,icon=Icons.Outlined.PictureAsPdf,onClick=typed)
            p==null -> Action(tr("Handschrift einrichten","Set up handwriting"),true,icon=Icons.Outlined.Gesture,onClick=typed)
            else -> Action(tr("Schriftprobe ergänzen","Add handwriting sample"),true,icon=Icons.Outlined.Add,onClick=typed)
        }
        if(ready && p!=null) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .clickable(role=Role.Button,onClick=profiles).heightIn(min=48.dp).padding(horizontal=6.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.Gesture,null,tint=scheme.onSurface)
                Column(Modifier.weight(1f)) {
                    Text(tr("Meine Handschrift","My handwriting"),fontWeight=FontWeight.SemiBold)
                    Text(p.name,style=MaterialTheme.typography.bodyMedium,color=muted,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
                Icon(Icons.Outlined.ChevronRight,null,tint=muted)
            }
        }
    }
}

@Composable
private fun HomeworkChoices(online:Boolean,luna: () -> Unit, homework: () -> Unit) {
    Group {
        Option(Icons.Outlined.Calculate, if(online) tr("Lokal rechnen","Solve offline")
            else tr("Hausaufgaben lösen","Solve homework"),
            tr("Rechenaufgaben aus PDF oder Foto","Math problems from a PDF or photo"),onClick=homework)
        if(online) {
            Rule()
            Option(Icons.Outlined.AutoAwesome,tr("Hausaufgaben mit Luna lösen","Solve with Luna"),
                tr("Mit Konto · Senden an OpenAI erst nach Freigabe",
                   "Account required · Review before sending to OpenAI"),onClick=luna)
        }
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
