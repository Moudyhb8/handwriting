package com.handscript.app.handwriting.storage

import android.content.Context
import com.handscript.app.data.prefs.AppPreferences
import com.handscript.app.handwriting.model.HandwritingProfile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HandwritingProfileStore @Inject constructor(
    @ApplicationContext context: Context,
    private val preferences: AppPreferences,
) {
    private val rootDir = File(context.filesDir, "handwriting/profiles").also { it.mkdirs() }
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _profiles = MutableStateFlow<List<HandwritingProfile>>(emptyList())
    val profiles: StateFlow<List<HandwritingProfile>> = _profiles.asStateFlow()

    private val _activeProfileId = MutableStateFlow<String?>(null)
    val activeProfileId: StateFlow<String?> = _activeProfileId.asStateFlow()

    suspend fun loadAll() = withContext(Dispatchers.IO) {
        val loaded = rootDir.listFiles { f -> f.extension == "json" }
            ?.mapNotNull { file ->
                runCatching { json.decodeFromString<HandwritingProfile>(file.readText()) }.getOrNull()
            }
            ?.sortedByDescending { it.modifiedAtEpochMs }
            .orEmpty()
        _profiles.value = loaded
        val persisted = preferences.activeProfileId.first()
        _activeProfileId.value = when {
            persisted != null && loaded.any { it.id == persisted } -> persisted
            else -> loaded.firstOrNull()?.id
        }
    }

    suspend fun save(profile: HandwritingProfile): HandwritingProfile = withContext(Dispatchers.IO) {
        val updated = profile.copy(modifiedAtEpochMs = System.currentTimeMillis())
        val file = File(rootDir, "${updated.id}.json")
        file.writeText(json.encodeToString(updated))
        val others = _profiles.value.filterNot { it.id == updated.id }
        _profiles.value = (listOf(updated) + others).sortedByDescending { it.modifiedAtEpochMs }
        if (_activeProfileId.value == null) {
            setActive(updated.id)
        }
        updated
    }

    suspend fun delete(profileId: String) = withContext(Dispatchers.IO) {
        File(rootDir, "$profileId.json").delete()
        _profiles.value = _profiles.value.filterNot { it.id == profileId }
        if (_activeProfileId.value == profileId) {
            val next = _profiles.value.firstOrNull()?.id
            setActive(next ?: "")
            if (next == null) {
                _activeProfileId.value = null
                preferences.setActiveProfileId(null)
            }
        }
    }

    suspend fun get(profileId: String): HandwritingProfile? = withContext(Dispatchers.IO) {
        _profiles.value.find { it.id == profileId } ?: run {
            val file = File(rootDir, "$profileId.json")
            if (!file.exists()) return@run null
            runCatching { json.decodeFromString<HandwritingProfile>(file.readText()) }.getOrNull()
        }
    }

    fun setActive(profileId: String) {
        if (profileId.isBlank()) return
        _activeProfileId.value = profileId
        // Fire-and-forget persistence via blocking-safe coroutine callers; use runBlocking-free path.
        // Callers on main thread should prefer setActiveAsync.
    }

    suspend fun setActiveAsync(profileId: String) {
        _activeProfileId.value = profileId
        preferences.setActiveProfileId(profileId)
    }

    fun activeProfile(): HandwritingProfile? =
        _profiles.value.find { it.id == _activeProfileId.value } ?: _profiles.value.firstOrNull()

    suspend fun exportJson(profileId: String): String? {
        val profile = get(profileId) ?: return null
        return json.encodeToString(profile)
    }
}
