package com.handscript.app.handwriting.model

import kotlinx.serialization.Serializable

/**
 * A reusable vector representation of a single character sample.
 * Coordinates are stored in a normalized local space after capture processing.
 */
@Serializable
data class Glyph(
    val characterId: String,
    val unicode: Int,
    val strokes: List<Stroke>,
    val boundingBox: BoundingBox,
    val baseline: Float,
    val width: Float,
    val height: Float,
    val advanceWidth: Float,
    val leftBearing: Float = 0f,
    val rightBearing: Float = 0f,
    val pressureProfile: List<Float> = emptyList(),
    val strokeThickness: Float = 1f,
    val variantId: String,
    val maskPng: String? = null,
    val form: String = "strokes",
    val source: String = "pad",
    val wordForm: String = "",
    val quality: String = "OK",
    val isFallback: Boolean = false,
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val inkGrid: String = "",
    val previousLetter: String = "",
    val nextLetter: String = "",
    @kotlinx.serialization.Transient val leftContour: List<Float> = emptyList(),
    @kotlinx.serialization.Transient val rightContour: List<Float> = emptyList(),
) {
    val char: Char get() = unicode.toChar()

    companion object {
        fun idFor(char: Char): String = "U+%04X".format(char.code)
    }
}
