package com.handscript.app.presentation.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.handscript.app.data.local.dao.DocumentSummary
import com.handscript.app.i18n.AppLanguage
import java.text.DateFormat
import java.util.Date

@Composable
internal fun LibraryScreen(vm:StudioModel, open:()->Unit) {
    val rows by vm.recent.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var order by rememberSaveable { mutableStateOf(DocumentOrder.RECENT) }
    var sorting by remember { mutableStateOf(false) }
    val visible=remember(rows,query,order,AppLanguage.current) { libraryRows(rows,query,order,AppLanguage.locale) }
    val labels=mapOf(DocumentOrder.RECENT to tr("Neueste zuerst","Newest first"),
        DocumentOrder.OLDEST to tr("Älteste zuerst","Oldest first"),DocumentOrder.TITLE to tr("Name","Name"))
    LazyColumn(Modifier.fillMaxSize().wrapContentWidth().widthIn(max=760.dp).fillMaxWidth(),contentPadding=PaddingValues(20.dp,10.dp,20.dp,34.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        if(rows.size>1 || query.isNotEmpty()) item {
            OutlinedTextField(query,{ query=it.take(100) },Modifier.fillMaxWidth(),singleLine=true,
                shape=RoundedCornerShape(18.dp),leadingIcon={ Icon(Icons.Outlined.Search,null) },
                label={ Text(tr("Dokument suchen","Search documents")) },
                trailingIcon={ if(query.isNotEmpty()) IconButton({query=""}) {
                    Icon(Icons.Outlined.Close,tr("Suche löschen","Clear search"))
                } })
        }
        if(rows.size>1) item {
            Box {
                TextButton({sorting=true}) {
                    Icon(Icons.AutoMirrored.Outlined.Sort,null)
                    Spacer(Modifier.width(8.dp))
                    Text(labels.getValue(order))
                }
                DropdownMenu(sorting,{sorting=false}) {
                    labels.forEach { (key,title) ->
                        DropdownMenuItem(text={Text(title)},onClick={ order=key;sorting=false })
                    }
                }
            }
        }
        if (visible.isEmpty()) item {
            if(rows.isEmpty()) {
                Group {
                    Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        Badge(Icons.Outlined.FolderOpen)
                        SectionTitle(tr("Noch keine Dokumente","No documents yet"))
                        Detail(tr("Hier findest du deine PDFs und Lösungen, sobald du sie erstellt hast.",
                            "Your PDFs and solutions will appear here when you create them."))
                    }
                }
            } else Detail(tr("Kein Treffer. Versuche einen anderen Namen.","No matches. Try another name."))
        }
        items(visible,key={it.id}) { row -> DocumentRow(vm,row,open) }
        if(query.isEmpty()) item { ExampleSheet(vm) }
    }
}

@Composable
internal fun DocumentRow(vm:StudioModel,row:DocumentSummary,open:()->Unit) {
    var menu by remember { mutableStateOf(false) }
    var rename by rememberSaveable { mutableStateOf(false) }
    var remove by rememberSaveable { mutableStateOf(false) }
    var title by rememberSaveable(row.title) { mutableStateOf(row.title) }
    if(remove) Confirm(tr("Auf allen Geräten löschen?\n„${row.title}“","Delete on all devices?\n“${row.title}”"),{remove=false}) {
        remove=false
        vm.remove(row.id)
    }
    if(rename) AlertDialog(onDismissRequest={rename=false},title={Text(tr("Umbenennen","Rename"))},
        text={ OutlinedTextField(title,{title=it.take(100)},singleLine=true,
            label={Text(tr("Dokumentname","Document name"))}) },
        confirmButton={ TextButton({vm.rename(row.id,title);rename=false},
            enabled=title.isNotBlank() && title.none(Char::isISOControl) && title.trim()!=row.title) {
            Text(tr("Speichern","Save"))
        } },dismissButton={TextButton({rename=false}) {Text(tr("Abbrechen","Cancel"))}})
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(scheme.surface)
        .clickable(onClickLabel=tr("Öffnen","Open")) { vm.open(row.id,open) }
        .padding(start=16.dp,end=4.dp,top=10.dp,bottom=10.dp),
        horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
        Badge(Icons.Outlined.Description)
        Column(Modifier.weight(1f)) {
            Text(row.title,fontSize=16.sp,fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis)
            Text(DateFormat.getDateTimeInstance(3,3,AppLanguage.locale).format(Date(row.updatedAtEpochMs)),fontSize=13.sp,color=muted)
        }
        Box {
            IconButton({menu=true}) {
                Icon(Icons.Outlined.MoreHoriz,tr("Optionen für ","Options for ")+row.title,tint=muted)
            }
            DropdownMenu(expanded=menu,onDismissRequest={menu=false}) {
                DropdownMenuItem(text={ Text(tr("Umbenennen","Rename")) },
                    onClick={menu=false;title=row.title;rename=true})
                DropdownMenuItem(text={ Text(tr("Duplizieren","Duplicate")) },
                    onClick={menu=false;vm.duplicate(row.id)})
                DropdownMenuItem(text={ Text(tr("Löschen","Delete"),color=scheme.error) },
                    onClick={menu=false;remove=true})
            }
        }
    }
}
