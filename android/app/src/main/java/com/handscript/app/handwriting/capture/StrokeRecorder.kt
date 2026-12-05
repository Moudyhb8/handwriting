package com.handscript.app.handwriting.capture

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import com.handscript.app.handwriting.model.Stroke
import com.handscript.app.handwriting.model.StrokePoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Captures finger/stylus strokes as structured vector data.
 */
class StrokeRecorder {
    private val completed = mutableListOf<Stroke>()
    private var currentPoints = mutableListOf<StrokePoint>()
    private var strokeIndex = 0

    private val _strokes = MutableStateFlow<List<Stroke>>(emptyList())
    val strokes: StateFlow<List<Stroke>> = _strokes.asStateFlow()

    private val _isDrawing = MutableStateFlow(false)
    val isDrawing: StateFlow<Boolean> = _isDrawing.asStateFlow()

    fun onDown(
        position: Offset,
        timeMillis: Long,
        pressure: Float = 1f,
        tiltX: Float = 0f,
        tiltY: Float = 0f,
    ) {
        currentPoints = mutableListOf(
            StrokePoint(
                x = position.x,
                y = position.y,
                timestampMs = timeMillis,
                pressure = pressure.coerceIn(0.05f, 1f),
                tiltX = tiltX,
                tiltY = tiltY,
            )
        )
        _isDrawing.value = true
        publishPreview()
    }

    fun onMove(
        position: Offset,
        timeMillis: Long,
        pressure: Float = 1f,
        tiltX: Float = 0f,
        tiltY: Float = 0f,
    ) {
        if (!_isDrawing.value) return
        currentPoints.add(
            StrokePoint(
                x = position.x,
                y = position.y,
                timestampMs = timeMillis,
                pressure = pressure.coerceIn(0.05f, 1f),
                tiltX = tiltX,
                tiltY = tiltY,
            )
        )
        publishPreview()
    }

    fun onUp() {
        if (!_isDrawing.value) return
        if (currentPoints.isNotEmpty()) {
            completed += Stroke(points = currentPoints.toList(), strokeIndex = strokeIndex++)
        }
        currentPoints = mutableListOf()
        _isDrawing.value = false
        _strokes.value = completed.toList()
    }

    fun undoLastStroke() {
        if (completed.isEmpty()) return
        completed.removeAt(completed.lastIndex)
        strokeIndex = completed.size
        _strokes.value = completed.toList()
    }

    fun clear() {
        completed.clear()
        currentPoints = mutableListOf()
        strokeIndex = 0
        _isDrawing.value = false
        _strokes.value = emptyList()
    }

    fun snapshot(): List<Stroke> = completed.toList()

    private fun publishPreview() {
        val preview = completed.toMutableList()
        if (currentPoints.isNotEmpty()) {
            preview += Stroke(points = currentPoints.toList(), strokeIndex = strokeIndex)
        }
        _strokes.value = preview
    }
}

fun PointerInputChange.capturePressure(): Float =
    pressure.takeIf { it > 0f } ?: 1f
