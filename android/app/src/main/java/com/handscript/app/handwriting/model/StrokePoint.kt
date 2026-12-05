package com.handscript.app.handwriting.model

import kotlinx.serialization.Serializable

/**
 * A single sampled point within a handwriting stroke.
 * Pressure and tilt are optional (finger input often lacks them).
 */
@Serializable
data class StrokePoint(
    val x: Float,
    val y: Float,
    val timestampMs: Long,
    val pressure: Float = 1f,
    val tiltX: Float = 0f,
    val tiltY: Float = 0f,
    val orientation: Float = 0f,
)
