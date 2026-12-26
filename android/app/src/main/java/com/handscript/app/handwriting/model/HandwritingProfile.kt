package com.handscript.app.handwriting.model

import kotlinx.serialization.Serializable

@Serializable
data class HandwritingProfile(
    val id: String,
    val name: String,
    val glyphs: Map<String, List<Glyph>> = emptyMap(),
    val averageCharacterSize: Float = 48f,
    val writingAngleDegrees: Float = 0f,
    val baselineSlack: Float = 2f,
    val letterSpacing: Float = 4f,
    val wordSpacing: Float = 18f,
    val lineSpacing: Float = 28f,
    val strokeThickness: Float = 2.2f,
    val stylePreferences: WritingStylePreferences = WritingStylePreferences(),
    val revision: Long = 0,
    val language: String = "de-en",
    val direction: String = "ltr",
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault
    val modifiedAtEpochMs: Long = System.currentTimeMillis(),
    val words: Map<String,List<Glyph>> = emptyMap(),
    val joins: Map<String,List<Glyph>> = emptyMap(),
    val approximations: Map<String,Glyph> = emptyMap(),
    val uncertainCharacters: String = "",
    val cloudRunId: String = "",
) {
    fun variantsFor(char: Char): List<Glyph> =
        glyphs[Glyph.idFor(char)].orEmpty()

    fun hasCharacter(char: Char): Boolean =
        variantsFor(char).isNotEmpty()

    fun missingCharacters(required: Collection<Char>): List<Char> =
        required.filter { !hasCharacter(it) && !it.isWhitespace() }.distinct()

    fun withGlyph(glyph: Glyph): HandwritingProfile {
        val key = glyph.characterId
        val existing = glyphs[key].orEmpty().toMutableList()
        val idx = existing.indexOfFirst { it.variantId == glyph.variantId }
        if (idx >= 0) existing[idx] = glyph else existing.add(glyph)
        return copy(
            glyphs = glyphs + (key to existing),
            approximations = approximations - glyph.char.toString(),
            uncertainCharacters = uncertainCharacters.filterNot { it==glyph.char },
            modifiedAtEpochMs = System.currentTimeMillis(),
        )
    }

    fun flagUncertain(chars:String) = copy(
        uncertainCharacters=(uncertainCharacters+chars).toSet().filterNot { hasCharacter(it) }.joinToString("")
    )

    fun addSamples(samples: List<Glyph>): HandwritingProfile = samples.fold(this) { current, g ->
        val variants=current.variantsFor(g.char)
        val duplicate=variants.any {
            if (g.maskPng!=null) it.maskPng==g.maskPng else it.strokes==g.strokes
        }
        if (variants.size>=5 || duplicate) current else current.withGlyph(g)
    }

    fun removeVariant(characterId: String, variantId: String): HandwritingProfile {
        val remaining = glyphs[characterId].orEmpty().filterNot { it.variantId == variantId }
        val updated = if (remaining.isEmpty()) glyphs - characterId else glyphs + (characterId to remaining)
        return copy(glyphs = updated, modifiedAtEpochMs = System.currentTimeMillis())
    }

    fun coveredCharacterCount(): Int = glyphs.keys.size

    companion object {
        const val CURRENT_SCHEMA_VERSION = 2

        fun create(name: String, id: String = java.util.UUID.randomUUID().toString()): HandwritingProfile =
            HandwritingProfile(id = id, name = name)
    }
}

@Serializable
data class WritingStylePreferences(
    val enableVariantRotation: Boolean = true,
    val enableBaselineJitter: Boolean = true,
    val enablePositionJitter: Boolean = true,
    val maxBaselineJitterPx: Float = 1.5f,
    val maxPositionJitterPx: Float = 1.0f,
    val penColorArgb: Long = 0xFF1A1A2E,
)
