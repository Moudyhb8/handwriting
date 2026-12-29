@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.handscript.app.presentation.studio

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
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*

import androidx.compose.foundation.shape.CircleShape
import com.handscript.app.data.model.DocumentContent

@Composable
fun Home(vm: StudioModel,p: HandwritingProfile?,canChoosePdf:Boolean,name: String,account: ()->Unit,profiles: ()->Unit,
         editor: ()->Unit,documents: ()->Unit,typed: ()->Unit,luna: ()->Unit,homework: ()->Unit) {
    val recent by vm.recent.collectAsState()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 680.dp
        val compact = maxHeight < 610.dp || LocalDensity.current.fontScale >= 1.3f
        LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(22.dp,14.dp,22.dp,40.dp),
            verticalArrangement=Arrangement.spacedBy(16.dp)) {
            item {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                    Logo()
                    Spacer(Modifier.weight(1f))
                    RoundButton(Icons.Outlined.FolderOpen,tr("Meine Dokumente","My documents"),documents)
                    Spacer(Modifier.width(10.dp))
                    ProfileShortcut(name, account)
                }
            }
            if (!compact || wide) {
                item { Heading(if(name.isBlank()) tr("Übersicht","Overview") else tr("Hallo, $name","Hi, $name"),34) }
            }
            if (wide) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Column(Modifier.weight(1f)) {
                            ProfileCard(p, canChoosePdf, profiles, typed)
                        }
                        Column(Modifier.weight(1f)) {
                            PdfChoice(p, canChoosePdf, typed)
                            Spacer(Modifier.height(16.dp))
                            HomeworkChoices(luna, homework)
                        }
                    }
                }
            } else {
                if (compact) item { PdfChoice(p, canChoosePdf, typed) }
                item { ProfileCard(p, canChoosePdf, profiles, typed) }
                if (!compact) item { PdfChoice(p, canChoosePdf, typed) }
                item { HomeworkChoices(luna, homework) }
            }
            item { Spacer(Modifier.height(5.dp)); SectionTitle(tr("Zuletzt bearbeitet","Recently edited")) }
            if (recent.isEmpty()) item {
                Detail(tr("Dein erstes Dokument erscheint hier.","Your first document will appear here."))
            }
            items(recent.take(3),key={it.id}) { row -> DocumentRow(vm,row,editor) }
            if(recent.size>3) item {
                TextButton(documents,Modifier.fillMaxWidth()) { Text(tr("Alle Dokumente","All documents")+" ("+recent.size+")") }
            }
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
private fun ProfileCard(p: HandwritingProfile?, canChoosePdf: Boolean, profiles: () -> Unit, typed: () -> Unit) {
    val dark=isSystemInDarkTheme()
    val coverage=remember(p) { p?.coverage() }
    val bg=if(dark) listOf(Color(0xff272e52),Color(0xff363553)) else listOf(Color(0xffdce7ff),Color(0xffe6e3ff))
    Column(Modifier.fillMaxWidth().clip(panel).background(Brush.linearGradient(bg)).clickable(onClick=if(canChoosePdf) profiles else typed)
        .padding(start=19.dp,top=18.dp,bottom=18.dp,end=12.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        if(p==null) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    SectionTitle(tr("PDF in deiner Schrift","PDF in your handwriting"))
                    Text(tr("Richte zuerst deine Handschrift ein. Danach wählst du die getippte PDF.",
                        "Set up your handwriting first, then choose your typed PDF."),fontSize=14.sp,lineHeight=19.sp,color=scheme.onSurface.copy(.73f))
                }
                if (LocalDensity.current.fontScale < 1.3f) Stationery(Modifier.fillMaxWidth(.42f).height(104.dp))
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(end=6.dp),verticalAlignment=Alignment.CenterVertically) {
                Text(p.name,Modifier.weight(1f),fontSize=17.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                if(coverage?.ready==true) Text(if(coverage.text) tr("Bereit","Ready") else tr("Mathematik","Mathematics"),fontSize=13.sp,color=muted)
            }
            if(coverage!=null && !coverage.ready) Detail(progressLabel(coverage))
            else {
                val sample=remember(p) {
                    val phrase=listOf(tr("Meine Notizen","My notes"),tr("Am See ist es still.","A star is in sight."),tr("so sieht es aus","a sample")).firstOrNull {
                        p.missingCharacters(it.toList()).isEmpty()
                    } ?: p.glyphs.values.mapNotNull { it.firstOrNull()?.char }.take(12).joinToString(" ")
                    preparePaper(DocumentContent(body=phrase,renderVersion=4,sizePt=34f,marginMm=10f,pageNumbers=false,naturalness=.8f),p)
                }
                Box(Modifier.padding(end=7.dp).clip(RoundedCornerShape(14.dp))) { PageView(sample,0,true) }
            }
        }
        if(canChoosePdf) Row(Modifier.background(scheme.surface,CircleShape).padding(15.dp,10.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(if(coverage?.ready!=true) tr("Schriftprobe ergänzen","Add handwriting sample")
                else tr("Meine Handschrift","My handwriting"),
                color=accent,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Outlined.ArrowForward,null,Modifier.size(16.dp),tint=accent)
        }
    }
}

@Composable
private fun PdfChoice(p: HandwritingProfile?, canChoosePdf: Boolean, typed: () -> Unit) {
    when {
        canChoosePdf -> {
            Action(tr("Getippte PDF wählen","Choose typed PDF"),true,icon=Icons.Outlined.PictureAsPdf,onClick=typed)
            Spacer(Modifier.height(6.dp))
            Detail(tr("Wähle eine getippte PDF mit markierbarem Text für die Vorschau in deiner Handschrift.",
                "Choose a typed PDF with selectable text to preview it in your handwriting."))
        }
        p==null -> Action(tr("Handschrift einrichten","Set up handwriting"),true,icon=Icons.Outlined.Gesture,onClick=typed)
        else -> Action(tr("Schriftprobe ergänzen","Add handwriting sample"),true,icon=Icons.Outlined.Add,onClick=typed)
    }
}

@Composable
private fun HomeworkChoices(luna: () -> Unit, homework: () -> Unit) {
    if(com.handscript.app.BuildConfig.HW_LUNA) {
        Action(tr("Hausaufgaben mit Luna lösen","Solve with Luna"),icon=Icons.Outlined.Calculate,onClick=luna)
        Detail(tr("Mit Online-Konto. Prüfe die Daten vor dem Senden an OpenAI.",
            "Online account required. Review the data before sending it to OpenAI."))
        Spacer(Modifier.height(10.dp))
    }
    Action(if(com.handscript.app.BuildConfig.HW_LUNA) tr("Lokal rechnen","Solve offline")
        else tr("Hausaufgaben lösen","Solve homework"),false,icon=Icons.Outlined.Calculate,onClick=homework)
    Spacer(Modifier.height(6.dp))
    Detail(tr("Lokal für Grundrechenarten, Prozent, Brüche, Wurzeln, lineare Gleichungen, einfache 2×2-Systeme, Mittelwert, Median und Tabellen. Unklares bleibt offen.",
        "Offline for arithmetic, percentages, fractions, roots, linear equations, simple 2×2 systems, mean, median and tables. Unclear tasks stay open."))
}

@Composable
fun Sheets(profile:HandwritingProfile?,download: (Workbook,Set<Char>?)->Unit,collect: ()->Unit) {
    var selected by rememberSaveable { mutableStateOf(Workbook.FULL) }
    var focused by rememberSaveable { mutableStateOf(true) }
    val missing=remember(profile,selected) { profile?.let { CompactSheet.missingFor(selected,it.coverage().real) }.orEmpty() }
    val included=missing.takeIf { focused && it.isNotEmpty() }
    val pages=CompactSheet.pagesFor(selected,included)
    val preview=remember(selected,included) {
        android.graphics.Bitmap.createBitmap(595,842,android.graphics.Bitmap.Config.ARGB_8888).also {
            CompactSheet.draw(android.graphics.Canvas(it),pages.first(),included)
        }.asImageBitmap()
    }
    PageColumn {
        Heading(tr("Schreibvorlagen","Writing sheets"),30)
        Detail(tr("Speichere die Vorlage. Fülle sie in einer Schreib-App aus und importiere sie hier als PDF.",
            "Save the template. Fill it in using a handwriting app, then import the completed PDF here."))
        Row(Modifier.fillMaxWidth().clip(panel).background(scheme.primaryContainer).padding(20.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(18.dp)) {
            Image(preview,tr("A4-Vorlage","A4 sheet"),Modifier.width(104.dp).aspectRatio(595f/842)
                .rotate(-5f).shadow(7.dp,RoundedCornerShape(5.dp)))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(if(pages.size==2) tr("2 Seiten · A4","2 pages · A4") else tr("1 Seite · A4","1 page · A4"),
                    fontWeight=FontWeight.Bold,color=accent)
                Text(if(included!=null) included.joinToString("  ") else when(selected) {
                    Workbook.QUICK -> tr("a–z, Umlaute, Zahlen, Mathe und drei Varianten für s.","a–z, umlauts, numbers, math and three samples of s.")
                    Workbook.FULL -> tr("Klein- und Großbuchstaben, Umlaute, Zahlen und Satzzeichen.","Lowercase and uppercase letters, umlauts, numbers and punctuation.")
                    Workbook.MATH -> tr("Zahlen, Klammern, Wurzeln, griechische Buchstaben und Operatoren.","Numbers, brackets, roots, Greek letters and operators.")
                },fontSize=15.sp,lineHeight=21.sp)
            }
        }
        Group {
            listOf(Workbook.FULL,Workbook.MATH).forEachIndexed { index,book ->
                if(index>0) HorizontalDivider(Modifier.padding(start=50.dp),color=scheme.outlineVariant)
                Row(Modifier.fillMaxWidth().clickable { selected=book }.padding(17.dp,14.dp),
                    horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
                    Icon(listOf(Icons.Outlined.Layers,Icons.Outlined.Functions)[index],null,tint=accent)
                    Text(listOf(tr("Allgemein","General"),tr("Mathematik","Mathematics"))[index],Modifier.weight(1f),fontWeight=FontWeight.Medium)
                    Icon(if (selected==book) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        if (selected==book) tr("Ausgewählt","Selected") else null,tint=if(selected==book) accent else scheme.outlineVariant)
                }
            }
        }
        if(missing.isNotEmpty()) Toggle(tr("Nur fehlende Zeichen","Missing characters only"),focused) { focused=it }
        Action(tr("Vorlage speichern","Save template"),true,icon=Icons.Outlined.FileDownload) {download(selected,included)}
        Action(tr("Ausgefüllte Vorlage importieren","Import completed template"),icon=Icons.Outlined.UploadFile,onClick=collect)
        Detail(tr("Verwende dunkle Tinte und lass die vier Eckmarken frei.",
            "Use dark ink and leave the four corner marks clear."))
    }
}
