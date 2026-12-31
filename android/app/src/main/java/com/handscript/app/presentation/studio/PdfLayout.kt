@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.handscript.app.presentation.studio

import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.fillMaxWidth
import com.handscript.app.document.pdf.*
import com.handscript.app.handwriting.render.Paper
import java.text.DecimalFormat

private fun Float.pt()=DecimalFormat("0.##", java.text.DecimalFormatSymbols(com.handscript.app.i18n.AppLanguage.locale)).format(this)
fun dimensionsLabel(sheet: TextPage)="${sheet.width.pt()} × ${sheet.height.pt()} pt"

@Composable
fun DocumentDetails(vm:StudioModel,d:Draft,paper:Paper,index:Int) {
    val doc=d.doc
    OutlinedTextField(doc.title,{vm.change(doc.copy(title=it.take(100)))},modifier=Modifier.fillMaxWidth(),
        singleLine=true,label={Text(tr("Dokumentname","Document name"))})
    val source=paper.pages[index].source
    if(source!=null) {
        Detail(tr("Seite ${index+1}","Page ${index+1}")+" · "+dimensionsLabel(source))
        if(doc.pageKinds.getOrNull(index) in listOf("mixed","text")) Detail(pageStatus(doc.pageKinds[index]))
    }
    val body=remember(source,doc.originalLayout,doc.body) {
        source?.readingText() ?: doc.originalLayout?.let { TextLayout.fromSaved(it).readingText(doc.pageKinds) } ?: doc.body
    }
    if(body.isNotBlank()) {
        Text(if(source!=null) tr("Text dieser Seite","Text on this page") else tr("Dokumenttext","Document text"),
            modifier=Modifier.semantics { heading() },style=MaterialTheme.typography.titleMedium)
        SelectionContainer { Text(body) }
    }
}

fun pageStatus(kind:String): String = when(kind) {
    "mixed" -> tr("Text ersetzt · Bilder und Grafiken bleiben erhalten.","Text replaced · images and graphics retained.")
    "text" -> tr("Text ersetzt · Grafiken und Konturen bleiben erhalten.","Text replaced · graphics and outlines retained.")
    "image" -> tr("Bild, Konturen oder leere Seite · unverändert","Image, outlines or blank page · unchanged")
    "form" -> tr("Eingebettetes Formular · ganze Seite unverändert","Embedded form · whole page unchanged")
    "clip" -> tr("Verdeckter oder unsichtbarer Text · unverändert","Covered or hidden text · unchanged")
    "unicode" -> tr("Zeichen nicht eindeutig erkannt · unverändert","Unclear characters · unchanged")
    else -> tr("Komplexe Seite · unverändert","Complex page · unchanged")
}
