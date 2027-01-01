package com.handscript.app.handwriting.storage

import android.content.Context
import androidx.room.withTransaction
import com.handscript.app.data.local.*
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.data.prefs.AppPreferences
import com.handscript.app.handwriting.model.HandwritingProfile
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class HandwritingProfileStore(context: Context, private val preferences: AppPreferences, private val db: HandScriptDatabase, private val scope: String = "") {
    private val root = File(context.filesDir,"handwriting/profiles").apply { mkdirs() }
    private val revisions = File(root,"versions").apply { mkdirs() }
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val lock = Mutex()
    private val heads = db.profiles()
    private val current = MutableStateFlow<List<HandwritingProfile>>(emptyList())
    val profiles = current.asStateFlow()
    private val active = MutableStateFlow<String?>(null)
    val activeProfileId = active.asStateFlow()
    private val valid = Regex("[a-zA-Z0-9_-]{1,128}")
    private var loaded = false

    private fun file(id: String, revision: Long): File {
        require(valid.matches(id))
        return File(revisions,"$id.$revision.json")
    }

    private fun decode(f: File) = runCatching {
        json.decodeFromString<HandwritingProfile>(f.readText()).also { require(it.schemaVersion in 1..2) }
    }.getOrNull()

    suspend fun loadAll() = withContext(Dispatchers.IO) {
        lock.withLock {
            if (loaded) return@withLock
            val known = heads.all().map { it.id }.toMutableSet()
            for (legacy in root.listFiles().orEmpty().filter { it.extension=="json" }) {
                val p = decode(legacy) ?: continue
                if (legacy.nameWithoutExtension != p.id || !valid.matches(p.id)) continue
                if (known.add(p.id)) publish(p,1)
                legacy.delete()
            }
            val all = heads.all()
            current.value = all.mapNotNull { decode(file(it.id,it.revision)) }
            val persisted = preferences.activeProfile(scope).first()
            active.value = current.value.find { it.id == persisted }?.id ?: current.value.firstOrNull()?.id
            // Collect only after a restart. An open editor may still hold the previous revision.
            val keep = all.mapTo(mutableSetOf()) { file(it.id,it.revision) }
            db.documentDao().contents().forEach { raw ->
                val d = DocumentContent.fromJson(raw)
                d.selectedProfileId?.takeIf { it in known }?.let { keep += file(it,d.profileRevision) }
            }
            revisions.listFiles()?.filter { it !in keep }?.forEach { it.delete() }
            loaded = true
        }
    }

    private suspend fun publish(p: HandwritingProfile, rev: Long): HandwritingProfile {
        val updated = p.copy(revision=rev,schemaVersion=2,modifiedAtEpochMs=System.currentTimeMillis())
        val target = file(p.id,rev)
        val tmp = File.createTempFile("new",".part",revisions)
        try {
            tmp.outputStream().use { out ->
                out.write(json.encodeToString(updated).toByteArray())
                out.fd.sync()
            }
            currentCoroutineContext().ensureActive()
            check(tmp.renameTo(target))
            db.withTransaction { heads.publish(ProfileHead(p.id,rev,p.name,updated.modifiedAtEpochMs)) }
            return updated
        } finally { tmp.delete() }
    }

    suspend fun save(profile: HandwritingProfile): HandwritingProfile = withContext(Dispatchers.IO) {
        lock.withLock {
            val head = heads.all().find { it.id==profile.id }
            require((head?.revision ?: 0L)==profile.revision)
            val updated = publish(profile,profile.revision+1)
            current.value = listOf(updated)+current.value.filterNot { it.id==updated.id }
            if (active.value==null) setActiveAsync(updated.id)
            updated
        }
    }

    // Verified server revisions may skip intermediate versions on a newly enrolled device.
    internal suspend fun restore(profile: HandwritingProfile) = withContext(Dispatchers.IO) {
        lock.withLock {
            require(profile.revision > 0)
            val head = heads.all().find { it.id == profile.id }
            if ((head?.revision ?: 0) >= profile.revision && current.value.any { it.id == profile.id }) return@withLock
            val restored = publish(profile,profile.revision)
            current.value = listOf(restored) + current.value.filterNot { it.id == restored.id }
        }
    }

    suspend fun delete(profileId: String) = withContext(Dispatchers.IO) {
        require(valid.matches(profileId))
        lock.withLock {
            heads.remove(profileId)
            current.value = current.value.filterNot { it.id==profileId }
            revisions.listFiles()?.filter { it.name.startsWith("$profileId.") }?.forEach { it.delete() }
            File(root,"$profileId.json").delete()
            if (active.value==profileId) {
                active.value = current.value.firstOrNull()?.id
                preferences.setActiveProfileId(active.value,scope)
            }
        }
    }

    suspend fun get(profileId: String, revision: Long = 0): HandwritingProfile? = withContext(Dispatchers.IO) {
        val head = current.value.find { it.id==profileId } ?: return@withContext null
        if (revision==0L || revision==head.revision) head else decode(file(profileId,revision))
    }

    fun setActive(profileId: String) { active.value=profileId }
    suspend fun setActiveAsync(profileId: String) {
        preferences.setActiveProfileId(profileId,scope)
        setActive(profileId)
    }
    fun activeProfile() = current.value.find { it.id==active.value } ?: current.value.firstOrNull()
    suspend fun exportJson(profileId: String) = get(profileId)?.let { json.encodeToString(it) }
}
