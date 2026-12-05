package com.handscript.app.presentation.screens.handwriting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.model.Stroke
import com.handscript.app.handwriting.normalize.GlyphNormalizer
import com.handscript.app.handwriting.render.HandwritingEngine
import com.handscript.app.handwriting.render.PageConfig
import com.handscript.app.handwriting.render.RenderConfig
import com.handscript.app.handwriting.storage.HandwritingProfileStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HandwritingViewModel @Inject constructor(
    private val profileStore: HandwritingProfileStore,
    private val normalizer: GlyphNormalizer,
    private val engine: HandwritingEngine,
) : ViewModel() {

    val profiles: StateFlow<List<HandwritingProfile>> = profileStore.profiles

    val activeProfile: StateFlow<HandwritingProfile?> =
        combine(profileStore.profiles, profileStore.activeProfileId) { list, id ->
            list.find { it.id == id } ?: list.firstOrNull()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _previewStrokes = MutableStateFlow<List<Stroke>>(emptyList())
    val previewStrokes: StateFlow<List<Stroke>> = _previewStrokes.asStateFlow()

    private val _liveCapturePreview = MutableStateFlow<List<Stroke>>(emptyList())
    val liveCapturePreview: StateFlow<List<Stroke>> = _liveCapturePreview.asStateFlow()

    init {
        viewModelScope.launch { profileStore.loadAll() }
    }

    fun setActive(profileId: String) {
        viewModelScope.launch { profileStore.setActiveAsync(profileId) }
    }

    fun deleteActive() {
        viewModelScope.launch {
            val id = activeProfile.value?.id ?: return@launch
            profileStore.delete(id)
        }
    }

    suspend fun createProfile(name: String): HandwritingProfile {
        val profile = HandwritingProfile.create(name)
        profileStore.save(profile)
        profileStore.setActiveAsync(profile.id)
        return profile
    }

    suspend fun saveGlyph(character: Char, strokes: List<Stroke>): Boolean {
        val active = activeProfile.value ?: return false
        val glyph = normalizer.normalize(character, strokes, strokeThickness = active.strokeThickness)
        val existingCount = active.variantsFor(character).size
        val updated = if (existingCount >= 5) {
            val oldest = active.variantsFor(character).minByOrNull { it.createdAtEpochMs }
            if (oldest != null) {
                active.removeVariant(oldest.characterId, oldest.variantId).withGlyph(glyph)
            } else {
                active.withGlyph(glyph)
            }
        } else {
            active.withGlyph(glyph)
        }
        profileStore.save(updated)
        return true
    }

    fun updateLiveCapturePreview(character: Char, strokes: List<Stroke>) {
        if (strokes.isEmpty()) {
            _liveCapturePreview.value = emptyList()
            return
        }
        runCatching {
            val glyph = normalizer.normalize(character, strokes)
            _liveCapturePreview.value = glyph.strokes
        }
    }

    fun clearLiveCapturePreview() {
        _liveCapturePreview.value = emptyList()
    }

    suspend fun renderPreview(text: String, characterSize: Float) {
        val profile = activeProfile.value ?: HandwritingProfile.create("Fallback preview")
        val result = engine.renderText(
            text = text,
            profile = profile,
            pageConfig = PageConfig(
                pageWidthPt = 900f,
                pageHeightPt = 1200f,
                marginLeftPt = 24f,
                marginRightPt = 24f,
                marginTopPt = 24f,
                marginBottomPt = 24f,
            ),
            renderConfig = RenderConfig(
                characterSizePx = characterSize,
                seed = 42L,
            ),
        )
        _previewStrokes.value = result.pages.firstOrNull()?.glyphs?.flatMap { it.strokes }.orEmpty()
    }
}
