package com.handscript.app.handwriting

import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.model.Stroke
import com.handscript.app.handwriting.model.StrokePoint
import com.handscript.app.handwriting.normalize.GlyphNormalizer
import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Test

class ProfileSerializationTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun roundTrip_preservesGlyphs() {
        val normalizer = GlyphNormalizer()
        val glyph = normalizer.normalize(
            'B',
            listOf(
                Stroke(
                    listOf(
                        StrokePoint(0f, 0f, 0),
                        StrokePoint(0f, 50f, 10),
                        StrokePoint(25f, 25f, 20),
                        StrokePoint(0f, 0f, 30),
                    )
                )
            )
        )
        val original = HandwritingProfile.create("roundtrip").withGlyph(glyph)
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<HandwritingProfile>(encoded)

        assertThat(decoded.id).isEqualTo(original.id)
        assertThat(decoded.schemaVersion).isEqualTo(HandwritingProfile.CURRENT_SCHEMA_VERSION)
        assertThat(decoded.hasCharacter('B')).isTrue()
        assertThat(decoded.variantsFor('B').first().strokes).hasSize(1)
        assertThat(decoded.variantsFor('B').first().width).isWithin(0.01f).of(glyph.width)
    }
}
