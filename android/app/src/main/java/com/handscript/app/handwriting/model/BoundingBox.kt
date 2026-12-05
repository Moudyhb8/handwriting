package com.handscript.app.handwriting.model

import kotlinx.serialization.Serializable

@Serializable
data class BoundingBox(
    val minX: Float,
    val minY: Float,
    val maxX: Float,
    val maxY: Float,
) {
    val width: Float get() = (maxX - minX).coerceAtLeast(0f)
    val height: Float get() = (maxY - minY).coerceAtLeast(0f)
    val centerX: Float get() = (minX + maxX) / 2f
    val centerY: Float get() = (minY + maxY) / 2f

    fun union(other: BoundingBox): BoundingBox {
        if (this == EMPTY) return other
        if (other == EMPTY) return this
        return BoundingBox(
            minX = minOf(minX, other.minX),
            minY = minOf(minY, other.minY),
            maxX = maxOf(maxX, other.maxX),
            maxY = maxOf(maxY, other.maxY),
        )
    }

    fun scaled(sx: Float, sy: Float): BoundingBox =
        BoundingBox(minX * sx, minY * sy, maxX * sx, maxY * sy)

    fun translated(dx: Float, dy: Float): BoundingBox =
        BoundingBox(minX + dx, minY + dy, maxX + dx, maxY + dy)

    companion object {
        val EMPTY = BoundingBox(0f, 0f, 0f, 0f)

        fun fromStrokes(strokes: List<Stroke>): BoundingBox {
            if (strokes.isEmpty()) return EMPTY
            return strokes.map { it.bounds() }.reduce { a, b -> a.union(b) }
        }
    }
}
