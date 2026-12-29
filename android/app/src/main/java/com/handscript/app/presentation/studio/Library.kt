package com.handscript.app.presentation.studio

import android.content.Context
import com.handscript.app.data.local.dao.DocumentDao
import com.handscript.app.data.local.dao.DocumentSummary
import com.handscript.app.data.local.entity.DocumentEntity
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.sample.layerFile
import java.util.UUID
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.*

internal enum class DocumentOrder { RECENT, OLDEST, TITLE }

internal fun validTitle(text:String):String = text.trim().also {
    require(it.length in 1..100 && it.none(Char::isISOControl))
}

internal fun libraryRows(rows:List<DocumentSummary>, query:String, order:DocumentOrder, locale:Locale):List<DocumentSummary> {
    val term=query.trim()
    val found=if (term.isEmpty()) rows else rows.filter { it.title.contains(term,ignoreCase=true) }
    return when(order) {
        DocumentOrder.RECENT -> found // Ordered by the Room query, with id as a stable tiebreaker.
        DocumentOrder.OLDEST -> found.sortedBy { it.updatedAtEpochMs }
        DocumentOrder.TITLE -> {
            val collator=Collator.getInstance(locale).apply { strength=Collator.SECONDARY }
            found.sortedWith { a,b -> collator.compare(a.title,b.title) }
        }
    }
}

internal fun copiedContent(content:DocumentContent,id:String,title:String):DocumentContent =
    content.copy(title=validTitle(title),layerId=content.layerId?.let { id },
        solution=content.solution?.copy(documentId=id))

/** Publish the complete file first. Startup removes orphans after an unexpected shutdown. */
internal suspend fun duplicateDocument(context:Context,dao:DocumentDao,row:DocumentEntity,name:String):String {
    val doc=DocumentContent.fromJson(row.contentJson)
    val id=UUID.randomUUID().toString()
    val copy=copiedContent(doc,id,name)
    val target=copy.layerId?.let { layerFile(context,it) }
    val now=System.currentTimeMillis()
    var created=false
    var complete=false
    try {
        if(target!=null) {
            require(doc.layerId==row.id)
            val source=layerFile(context,row.id)
            require(source.isFile && source.length()>0)
            check(target.createNewFile())
            created=true
            source.inputStream().use { input ->
                target.outputStream().use { out ->
                    val buffer=ByteArray(65536)
                    while(true) {
                        currentCoroutineContext().ensureActive()
                        val size=input.read(buffer)
                        if(size<0) break
                        out.write(buffer,0,size)
                    }
                    out.fd.sync()
                }
            }
            check(target.length()==source.length())
        }
        currentCoroutineContext().ensureActive()
        withContext(NonCancellable) {
            dao.copyWithPages(row.id,row.copy(id=id,title=copy.title,contentJson=copy.toJson(),
                createdAtEpochMs=now,updatedAtEpochMs=now))
            complete=true
        }
        return id
    } finally {
        if(created && !complete) target?.delete()
    }
}
