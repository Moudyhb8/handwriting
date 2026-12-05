package com.handscript.app.handwriting.model

import kotlinx.serialization.Serializable

/**
 * Ordered sequence of points representing one continuous pen-down gesture.
 */
@Serializable
data class Stroke(
    val points: List<StrokePoint>,
    val strokeIndex: Int = 0,
) {
    val durationMs: Long
        get() = if (points.size < 2) 0L else points.last().timestampMs - points.first().timestampMs

    val isEmpty: Boolean get() = points.isEmpty()

    fun bounds(): BoundingBox {
        if (points.isEmpty()) return BoundingBox.EMPTY
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for (p in points) {
            if (p.x < minX) minX = p.x
            if (p.y < minY) minY = p.y
            if (p.x > maxX) maxX = p.x
            if (p.y > maxY) maxY = p.y
        }
        return BoundingBox(minX, minY, maxX, maxY)
    }

    fun transformed(scaleX: Float, scaleY: Float, translateX: Float, translateY: Float): Stroke {
        return copy(
            points = points.map { p ->
                p.copy(
                    x = p.x * scaleX + translateX,
                    y = p.y * scaleY + translateY,
                )
            }
        )
    }
}
