package com.handscript.app.handwriting.render

import com.handscript.app.handwriting.model.Glyph
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.model.centreLine
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// Early profiles store a word gap as small as 18 units, barely wider than a
// letter gap after fitting. Retain the writer's larger separations.
internal val HandwritingProfile.readableWordGap get() = wordSpacing.coerceAtLeast(36f)

internal data class InkEdges(val left: Float, val right: Float) {
    val width get() = right - left
}

/** Extents after variation, including the pen. PDF fitting can scale x down to
 * 80%, but the painter applies shear after that scale, so allow both limits. */
internal fun Glyph.inkEdges(pose: Pose): InkEdges {
    val tilt = pose.shear * pose.height
    val nib = when {
        maskPng != null -> 0f
        centreLine -> strokeThickness * .58f
        else -> 3.2f
    }
    val radius = nib * (pose.width + abs(tilt) * 1.25f)
    if (!centreLine || maskPng != null || strokes.isEmpty()) {
        val margin = radius + abs(tilt) * max(abs(baseline), abs(height - baseline)) * 1.25f
        return InkEdges(-margin, width * pose.width + margin)
    }
    var left = Float.POSITIVE_INFINITY
    var right = Float.NEGATIVE_INFINITY
    for (stroke in strokes) for (point in stroke.points) {
        val shift = tilt * (point.y - baseline)
        val x = point.x * pose.width
        left = min(left, x + min(shift, shift * 1.25f))
        right = max(right, x + max(shift, shift * 1.25f))
    }
    return if (left <= right) InkEdges(left - radius, right + radius)
        else InkEdges(-radius, width * pose.width + radius)
}
