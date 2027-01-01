package com.handscript.app.presentation.studio

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import com.handscript.app.auth.*
import com.handscript.app.data.local.dao.DocumentDao
import com.handscript.app.data.local.entity.DocumentEntity
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.storage.HandwritingProfileStore
import java.util.UUID
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.*
import kotlinx.serialization.json.*

@Serializable
internal data class DocumentConflict(val id:String, val local:DocumentContent, val copyId:String, val copyName:String) {
    init {
        require(id!=copyId && UUID.fromString(id).toString()==id && UUID.fromString(copyId).toString()==copyId)
        require(local.newPaper && local.originalLayout==null && local.layerId==null)
        require(validTitle(copyName)==copyName)
    }
    fun asCopy()=copiedContent(local,copyId,copyName)
}

/** Local heads are acknowledgements. Never use a just-downloaded index as the base of an open editor. */
internal class AccountReplica(context:Context, private val owner:String, private val auth:AuthRepository,
    private val login:StudioAccess, private val store:HandwritingProfileStore, private val docs:DocumentDao) {
    private val heads=context.getSharedPreferences("flow-v1-$owner",Context.MODE_PRIVATE)
    private val lock=Mutex()
    private val conflictDir=File(context.filesDir,"unresolved")
    val conflict=MutableStateFlow<DocumentConflict?>(null)
    private fun snapshot(id:String)=AtomicFile(File(conflictDir,UUID.fromString(id).toString()+".json"))

    // An unanswered comparison must survive a process restart, even for an unaccepted proposal.
    // Keep an independent account-private snapshot until the server has acknowledged the copy.
    private suspend fun unresolved(id:String):DocumentConflict?=withContext(Dispatchers.IO) {
        val raw=try { snapshot(id).readFully() } catch (_:java.io.FileNotFoundException) { return@withContext null }
        DocumentContent.defaultJson.decodeFromString<DocumentConflict>(raw.decodeToString()).also {
            check(it.id==id)
        }
    }

    private suspend fun remember(row:DocumentEntity,doc:DocumentContent) {
        val item=DocumentConflict(row.id,doc,UUID.randomUUID().toString(),
            (tr("Kopie von ","Copy of ")+row.title).take(100).trimEnd())
        withContext(Dispatchers.IO) {
            val file=snapshot(row.id)
            val bytes=DocumentContent.defaultJson.encodeToString(DocumentConflict.serializer(),item).encodeToByteArray()
            val output=file.startWrite()
            try { output.write(bytes); file.finishWrite(output) }
            catch(e:Exception) { file.failWrite(output); throw e }
        }
        checkLogin()
        conflict.value=item
    }

    suspend fun showIfUnresolved(id:String):Boolean=lock.withLock {
        val item=unresolved(id) ?: return@withLock false
        checkLogin()
        conflict.value=item
        true
    }

    private suspend fun protect(id:String) {
        unresolved(id)?.let { checkLogin(); conflict.value=it; throw FlowFailure(409) }
    }

    private var active:String?=null
    private var cursor=-1L

    private fun checkLogin() = check(auth.currentAccess() === login && auth.currentSession()?.userId==owner)
    internal fun base(id:String)=heads.getInt("rev-$id",0)

    private suspend fun mutate(action:String,id:String,basis:Int,fields:JsonObject=buildJsonObject {}):Int {
        checkLogin()
        val signature=UUID.nameUUIDFromBytes("$action|$id|$basis|$fields".encodeToByteArray()).toString()
        val operation=heads.getString("pending-$id",null)?.split("/")?.takeIf { it.size==2 && it[0]==signature }?.last()
            ?: UUID.randomUUID().toString()
        withContext(Dispatchers.IO) { check(heads.edit().putString("pending-$id","$signature/$operation").commit()) }
        val result=auth.flowRequest(login,action,buildJsonObject {
            put("id",id); put("baseRevision",basis); put("operation",operation)
            for ((key,value) in fields) put(key,value)
        })
        checkLogin()
        val rev=result.getValue("revision").jsonPrimitive.int
        check(result["id"]?.jsonPrimitive?.content==id && result["operation"]?.jsonPrimitive?.content==operation)
        check(rev==basis+(if (action=="activate") 0 else 1))
        val ack=result.getValue("cursor").jsonPrimitive.long
        cursor=maxOf(cursor,ack)
        withContext(Dispatchers.IO) { check(heads.edit().putInt("rev-$id",rev).remove("pending-$id").commit()) }
        return rev
    }

    suspend fun publish(profile:HandwritingProfile) = lock.withLock {
        val payload=withContext(Dispatchers.Default) { AccountInk.from(profile).encode() }
        mutate("put",profile.id,profile.revision.toInt(),buildJsonObject {
            put("kind","profile"); put("title",profile.name)
            put("makeActive",true); put("baseActive",active?.let(::JsonPrimitive) ?: JsonNull)
            put("content",buildJsonObject { put("ink",payload) })
        })
        active=profile.id
    }

    suspend fun activate(id:String) = lock.withLock {
        if (id!=active) {
            mutate("activate",id,base(id),buildJsonObject { put("baseActive",active?.let(::JsonPrimitive) ?: JsonNull) })
            active=id
        }
    }

    suspend fun remove(id:String) = lock.withLock {
        protect(id)
        if (base(id)>0) mutate("delete",id,base(id))
        heads.edit().remove("pdf-$id").apply()
        if (active==id) active=null
    }

    private fun pdf(id:String) = heads.getString("pdf-$id",null)?.split("/")?.takeIf {
        it.size==3 && it[0]==base(id).toString()
    }

    fun hasPdf(id:String) = pdf(id)!=null

    suspend fun download(id:String,target:File) = lock.withLock {
        checkLogin()
        val ref=requireNotNull(pdf(id))
        auth.transferPdf(login,id,ref[1],ref[2],target,false)
        checkLogin()
    }

    suspend fun attach(id:String,expected:Int,path:File) = lock.withLock {
        checkLogin()
        protect(id)
        if (expected<=0 || base(id)!=expected) throw FlowFailure(409)
        val sha=withContext(Dispatchers.IO) {
            val digest=MessageDigest.getInstance("SHA-256")
            path.inputStream().use { input ->
                val buffer=ByteArray(32768)
                while (true) {
                    val count=input.read(buffer)
                    if (count<0) break
                    digest.update(buffer,0,count)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }
        if (pdf(id)?.last()==sha) return@withLock
        val current=auth.flowRequest(login,"get",buildJsonObject { put("id",id) })
        if (current.getValue("revision").jsonPrimitive.int!=expected) throw FlowFailure(409)
        val file=UUID.nameUUIDFromBytes("$id/$expected/$sha".encodeToByteArray()).toString()
        auth.transferPdf(login,id,file,sha,path,true)
        checkLogin()
        val revision=mutate("put",id,expected,buildJsonObject {
            put("kind","document"); put("title",current.getValue("title"))
            put("content",buildJsonObject {
                for ((name,value) in current.getValue("content").jsonObject) put(name,value)
                put("files",buildJsonArray { add(file) })
                put("pdfDigest",sha)
            })
        })
        heads.edit().putString("pdf-$id","$revision/$file/$sha").apply()
    }

    suspend fun publish(row:DocumentEntity,doc:DocumentContent) = lock.withLock {
        protect(row.id)
        try { publishLocked(row,doc) }
        catch (e:FlowFailure) {
            // A new document can also receive 409 when the library is full.
            if (e.status in listOf(409,410) && base(row.id)>0)
                withContext(NonCancellable) { remember(row,doc) }
            throw e
        }
    }

    private suspend fun publishLocked(row:DocumentEntity,doc:DocumentContent) {
        require(doc.newPaper && doc.layerId==null && doc.originalLayout==null)
        val fields=buildJsonObject {
            put("kind","document"); put("title",row.title.take(120))
            put("content",buildJsonObject {
                put("format","note/1"); put("text",doc.body)
                put("seed",doc.seed.toString()); put("size",doc.sizePt); put("margin",doc.marginMm)
                put("paper",doc.pageBackground); put("naturalness",doc.naturalness)
                put("pageSize",doc.pageSize); put("inkArgb",doc.inkArgb); put("renderVersion",doc.renderVersion)
                put("followRuling",doc.followRuling)
                put("writing",DocumentContent.defaultJson.encodeToJsonElement(doc.writing))
                put("numbers",doc.pageNumbers); put("solution",doc.solution!=null)
                put("profile",doc.selectedProfileId?.takeUnless { it=="standard" }?.let(::JsonPrimitive) ?: JsonNull)
                put("profileRevision",doc.profileRevision)
                doc.solution?.let { put("structure",Json.encodeToJsonElement(it)) }
            })
        }
        val raw=fields.toString().encodeToByteArray()
        val signature=java.util.Base64.getEncoder().encodeToString(java.security.MessageDigest.getInstance("SHA-256").digest(raw))
        if (signature == heads.getString("content-"+row.id,null) && !heads.contains("pending-"+row.id)) return
        mutate("put",row.id,base(row.id),fields)
        heads.edit().putString("content-"+row.id,signature).apply()
    }

    suspend fun compare(item:DocumentConflict):DocumentContent? = lock.withLock {
        checkLogin()
        check(conflict.value===item)
        val index=AccountIndex.decode(auth.flowRequest(login,"state"),owner)
        val row=index.items.single { it.id==item.id && it.kind=="document" }
        if(row.deleted) return@withLock null
        val latest=auth.flowRequest(login,"get",buildJsonObject { put("id",row.id); put("revision",row.revision) })
        checkLogin()
        check(latest.getValue("id").jsonPrimitive.content==item.id &&
            latest.getValue("revision").jsonPrimitive.int==row.revision)
        decodeNote(row,latest.getValue("content").jsonObject)
    }

    suspend fun keepCopy(item:DocumentConflict) = lock.withLock {
        checkLogin()
        check(conflict.value===item && unresolved(item.id)==item)
        val doc=item.asCopy()
        val now=System.currentTimeMillis()
        val copy=DocumentEntity(item.copyId,item.copyName,"account","edited",doc.toJson(),doc.selectedProfileId,now,now)
        // The identifier and title survive retries. A lost response replays the original operation.
        if (base(item.copyId)==0) publishLocked(copy,doc)
        checkLogin()
        val index=AccountIndex.decode(auth.flowRequest(login,"state"),owner)
        check(index.items.any { it.id==item.copyId && !it.deleted })
        check(index.items.any { it.id==item.id && it.revision>=base(item.id) })
        check(index.cursor>=cursor)
        pullLocked(index.copy(items=index.items.filter { it.id==item.id || it.id==item.copyId }),null,item.id)
        checkLogin()
        withContext(Dispatchers.IO) {
            check(heads.edit().remove("pending-"+item.id).commit())
            snapshot(item.id).delete()
        }
        conflict.value=null
    }

    suspend fun pull(index:AccountIndex, editing:String?) = lock.withLock {
        pullLocked(index,editing)
    }

    private suspend fun pullLocked(index:AccountIndex, editing:String?, resolving:String?=null) {
        checkLogin()
        require(owner==index.owner)
        if (cursor>index.cursor) return
        val awaiting=withContext(Dispatchers.IO) {
            conflictDir.list().orEmpty().mapTo(mutableSetOf()) { it.substringBefore('.') }
        }
        val rows=index.items.sortedBy { when(it.id) { index.active -> 0; else -> if(it.kind=="profile") 1 else 2 } }
        for (row in rows) {
            val id=row.id
            if (id==editing || row.kind=="sample") continue
            if (row.kind=="document" && id!=resolving) {
                val waiting=if(id in awaiting) unresolved(id) else null
                if (waiting!=null) {
                    conflict.compareAndSet(null,waiting)
                    continue
                }
                if (heads.contains("pending-$id")) continue
            }
            val exists=if(row.kind=="profile") store.get(id)?.revision==row.revision.toLong() else docs.getById(id)!=null
            if (row.revision < base(id) || (row.revision==base(id) && exists!=row.deleted)) continue
            if (row.deleted) {
                heads.edit().remove("pdf-$id").apply()
                if (row.kind=="profile") store.delete(id) else docs.delete(id)
            } else {
                val result=auth.flowRequest(login,"get",buildJsonObject { put("id",id); put("revision",row.revision) })
                checkLogin()
                check(result["id"]?.jsonPrimitive?.content==id && result["revision"]?.jsonPrimitive?.int==row.revision)
                val data=result.getValue("content").jsonObject
                if(row.kind=="profile") {
                    val p=withContext(Dispatchers.Default) {
                        AccountInk.decode(data.getValue("ink").jsonPrimitive.content).profile(id,row.title,row.revision.toLong())
                    }
                    checkLogin()
                    store.restore(p)
                } else {
                    val doc=decodeNote(row,data)
                    val file=(data["files"] as? JsonArray)?.singleOrNull()?.jsonPrimitive?.content
                    val sha=data["pdfDigest"]?.jsonPrimitive?.content
                    val ref=if (file!=null && sha!=null && sha.matches(Regex("[a-f0-9]{64}")))
                        "${row.revision}/${UUID.fromString(file)}/$sha" else null
                    heads.edit().putString("pdf-$id",ref).apply()
                    val now=System.currentTimeMillis()
                    docs.upsert(DocumentEntity(id,row.title,"account","edited",doc.toJson(),doc.selectedProfileId,now,now))
                }
            }
            heads.edit().putInt("rev-$id",row.revision).remove("content-$id").apply()
        }
        if (resolving==null) {
            index.active?.let { store.setActiveAsync(it) }
            active=index.active
            cursor=index.cursor
        }
    }

    private fun decodeNote(row:AccountItem,data:JsonObject):DocumentContent {
        require(data.getValue("format").jsonPrimitive.content=="note/1")
        val profile=data["profile"]?.jsonPrimitive?.contentOrNull?.let { UUID.fromString(it).toString() }
        return DocumentContent(title=row.title,body=data.getValue("text").jsonPrimitive.content.also { require(it.length<=100000) },
            selectedProfileId=profile,profileRevision=data.getValue("profileRevision").jsonPrimitive.long.also { require(it>=0) },
            seed=data.getValue("seed").jsonPrimitive.long, newPaper=true,
            pageSize=(data["pageSize"]?.jsonPrimitive?.content ?: "A4").also { require(it in setOf("A4","LETTER")) },
            renderVersion=(data["renderVersion"]?.jsonPrimitive?.int ?: 4).also { require(it in 1..4) },
            followRuling=data["followRuling"]?.jsonPrimitive?.boolean ?: true,
            inkArgb=(data["inkArgb"]?.jsonPrimitive?.int ?: 0xff1b2426.toInt()).also { require(it ushr 24==255) },
            writing=data["writing"]?.let {
                DocumentContent.defaultJson.decodeFromJsonElement<com.handscript.app.data.model.WritingOptions>(it)
                    .also { w -> require(w.tracking in 0..8) }
            } ?: com.handscript.app.data.model.WritingOptions(),
            pageNumbers=data.getValue("numbers").jsonPrimitive.boolean,
            sizePt=data.getValue("size").jsonPrimitive.float.also { require(it in 1f..100f) },
            marginMm=data.getValue("margin").jsonPrimitive.float.also { require(it in 0f..100f) },
            naturalness=data.getValue("naturalness").jsonPrimitive.float.also { require(it in 0f..1f) },
            pageBackground=when(val value=data.getValue("paper").jsonPrimitive.content) {
                "GRID" -> "SQUARED"
                "DOTS" -> "DOTTED"
                else -> com.handscript.app.handwriting.render.PageBackground.valueOf(value).name
            },
            solution=data["structure"]?.let { DocumentContent.defaultJson.decodeFromJsonElement<com.handscript.app.ai.model.SolutionDocument>(it) })
    }
}
