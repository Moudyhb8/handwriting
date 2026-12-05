package com.handscript.app.handwriting.render

import com.handscript.app.handwriting.model.BoundingBox
import com.handscript.app.handwriting.model.Stroke
import kotlinx.serialization.Serializable

@Serializable
data class PlacedGlyph(
    val character: String,
    val unicode: Int,
    val variantId: String,
    val isFallback: Boolean,
    val x: Float,
    val y: Float,
    val scale: Float,
    val strokes: List<Stroke>,
    val bounds: BoundingBox,
)

@Serializable
data class RenderedPage(
    val pageIndex: Int,
    val width: Float,
    val height: Float,
    val glyphs: List<PlacedGlyph>,
    val structuralStrokes: List<Stroke> = emptyList(),
)

@Serializable
data class HandwritingRenderResult(
    val pages: List<RenderedPage>,
    val totalWidth: Float,
    val totalHeight: Float,
    val seed: Long,
    val missingCharacters: List<String> = emptyList(),
) {
    val pageCount: Int get() = pages.size
}
