@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.handscript.app.presentation.studio

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.handscript.app.document.pdf.TextPage
import com.handscript.app.handwriting.render.Paper
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.selection.SelectionContainer
import java.text.DecimalFormat

@Composable
fun ImportOptions(close: ()->Unit, fixed: ()->Unit, flow: ()->Unit, sample: ()->Unit) {
    ModalBottomSheet(onDismissRequest=close,containerColor=scheme.background) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp,0.dp,20.dp,28.dp),
            verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Heading(tr("PDF öffnen","Open PDF"),28)
            Detail(tr("Wie möchtest du den Text übernehmen?","How would you like to import the text?"))
            Group {
                Option(Icons.Outlined.Dashboard,tr("Originalpositionen","Original positions"),
                    tr("Schriftgrößen, Spalten und Seitenformat beibehalten","Keep type sizes, columns and page dimensions"),onClick=fixed)
                Rule()
                Option(Icons.AutoMirrored.Outlined.Notes,tr("Text neu umbrechen","Reflow text"),
                    tr("Text bearbeiten und Papier frei wählen","Edit text and choose your own paper"),onClick=flow)
            }
            Detail(tr("Beide Optionen übernehmen lesbaren PDF-Text. Bilder und Grafiken entfallen.",
                "Both options use readable PDF text. Images and graphics are omitted."))
            Group {
                Option(Icons.Outlined.Draw,tr("Goodnotes-Vorlage","Goodnotes sheet"),
                    tr("Ausgefüllte Schriftprobe importieren","Import handwriting samples"),onClick=sample)
            }
        }
    }
}

private fun Float.pt()=DecimalFormat("0.##").format(this)
fun dimensionsLabel(sheet: TextPage)="${sheet.width.pt()} × ${sheet.height.pt()} pt"

@Composable
fun LayoutInfo(vm: StudioModel,d: Draft,paper: Paper?,page: Int,select: (Int)->Unit,show: ()->Unit,wide: Boolean) {
    val doc=d.doc
    val current=paper?.pages?.getOrNull(page)?.source
    var details by rememberSaveable(d.id,page) { mutableStateOf(false) }
    val hint=tr("Dokumentname","Document name")
    Column(Modifier.fillMaxWidth().clip(panel).background(scheme.surface).padding(18.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Outlined.Dashboard,null,Modifier.size(18.dp),accent)
            Text(tr("Originalpositionen","Original positions"),color=accent,fontWeight=FontWeight.SemiBold,fontSize=14.sp)
        }
        BasicTextField(doc.title,{vm.change(doc.copy(title=it.take(100)))},Modifier.fillMaxWidth().semantics {contentDescription=hint},
            singleLine=true,textStyle=TextStyle(fontSize=21.sp,fontWeight=FontWeight.Bold,color=scheme.onSurface),
            cursorBrush=SolidColor(accent),decorationBox={ input ->
                Box { if(doc.title.isBlank()) Text(hint,color=muted);input() }
            })
        Text("${doc.pageCount} "+(if(doc.pageCount==1) tr("Seite","page") else tr("Seiten","pages"))+
            "    ·    "+d.profile.name,color=muted,fontSize=14.sp)
    }
    if(current!=null) {
        val standardPage=remember(paper,page) {
            val part=paper.pages[page]
            paper.copy(pages=listOf(part.copy(letters=part.letters.map { it.copy(glyph=null) })))
        }
        val sizes=remember(current) { current.anchors.map { it.pt }.distinct().sorted() }
        Group {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                IconButton({select(page-1)},enabled=page>0) { Icon(Icons.Outlined.ChevronLeft,tr("Vorherige PDF-Seite","Previous PDF page")) }
                Text(tr("Text der PDF","PDF text")+"   ·   ${page+1} / ${doc.pageCount}",fontWeight=FontWeight.SemiBold)
                IconButton({select(page+1)},enabled=page+1<doc.pageCount) { Icon(Icons.Outlined.ChevronRight,tr("Nächste PDF-Seite","Next PDF page")) }
            }
            Box(Modifier.fillMaxWidth().background(scheme.primaryContainer).padding(14.dp),
                contentAlignment=Alignment.Center) {
                Box(Modifier.widthIn(max=if(wide) 340.dp else 196.dp).shadow(4.dp,RoundedCornerShape(4.dp))) {
                    PageView(standardPage,0)
                }
            }
            Row(Modifier.fillMaxWidth().padding(15.dp),horizontalArrangement=Arrangement.SpaceBetween,
                verticalAlignment=Alignment.CenterVertically) {
                Text(dimensionsLabel(current),color=muted,fontSize=13.sp)
                Text(when(sizes.size) {
                    0 -> tr("Kein Text","No text")
                    1 -> "${sizes.first().pt()} pt"
                    else -> "${sizes.first().pt()}–${sizes.last().pt()} pt"
                },fontSize=13.sp,color=accent,fontWeight=FontWeight.SemiBold)
            }
        }
        Action(if(wide) tr("Schrift wählen","Choose handwriting") else tr("Vorschau öffnen","Open preview"),true,
            icon=if(wide) Icons.Outlined.Draw else Icons.Outlined.Visibility,onClick=show)
        Group {
            Option(Icons.AutoMirrored.Outlined.Subject,if(details) tr("Text ausblenden","Hide text") else tr("Text prüfen","Review text"),
                tr("Erkannte Zeichen und Schriftgrößen","Extracted text and sizes")) {details=!details}
            if(details) {
                Column(Modifier.padding(18.dp,0.dp,18.dp,18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Text(sizes.joinToString("   ·   ",limit=18) { it.pt()+" pt" },fontSize=14.sp,color=accent)
                    SelectionContainer { Text(current.text,fontSize=15.sp,lineHeight=22.sp) }
                }
            }
            Rule()
            Option(Icons.Outlined.ContentCopy,tr("Bearbeitbare Kopie","Editable copy"),
                tr("Text in einem neuen Dokument umbrechen","Reflow text in a new document")) {
                vm.editableCopy(d)
            }
        }
    } else LinearProgressIndicator(Modifier.fillMaxWidth())
}
