package com.handscript.app.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.handscript.app.handwriting.capture.StrokeRecorder
import com.handscript.app.handwriting.model.Stroke as HwStroke

@Composable
fun StrokeCaptureCanvas(
    recorder: StrokeRecorder,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 4f,
    strokeColor: Color = MaterialTheme.colorScheme.onSurface,
    guideCharacter: Char? = null,
) {
    val strokes by recorder.strokes.collectAsState()
    val guideColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(recorder) {
                    awaitEachGesture {
                        val down=awaitFirstDown(requireUnconsumed=false)
                        down.consume()
                        recorder.onDown(down.position,down.uptimeMillis,down.pressure)
                        while (true) {
                            val event=awaitPointerEvent()
                            val point=event.changes.find { it.id==down.id } ?: break
                            point.consume()
                            if (!point.pressed) break
                            recorder.onMove(point.position,point.uptimeMillis,point.pressure)
                        }
                        recorder.onUp()
                    }
                },
        ) {
            // baseline guide
            drawLine(
                color = guideColor,
                start = Offset(size.width * 0.08f, size.height * 0.72f),
                end = Offset(size.width * 0.92f, size.height * 0.72f),
                strokeWidth = 2f,
            )
            drawLine(
                color = guideColor,
                start = Offset(size.width * 0.08f, size.height * 0.42f),
                end = Offset(size.width * 0.92f, size.height * 0.42f),
                strokeWidth = 1.5f,
            )

            strokes.forEach { stroke ->
                drawHwStroke(stroke, strokeColor, strokeWidth)
            }
        }
    }
}

@Composable
fun HandwritingPreviewCanvas(
    strokes: List<HwStroke>,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 2.4f,
    strokeColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val pathStroke = remember(strokeWidth) {
        Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    }
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White),
    ) {
        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val path = Path()
            path.moveTo(stroke.points.first().x, stroke.points.first().y)
            for (i in 1 until stroke.points.size) {
                path.lineTo(stroke.points[i].x, stroke.points[i].y)
            }
            drawPath(path, color = strokeColor, style = pathStroke)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHwStroke(
    stroke: HwStroke,
    color: Color,
    width: Float,
) {
    if (stroke.points.isEmpty()) return
    if (stroke.points.size==1) drawCircle(color,width/2,Offset(stroke.points[0].x,stroke.points[0].y))
    val path = Path()
    path.moveTo(stroke.points.first().x, stroke.points.first().y)
    for (i in 1 until stroke.points.size) {
        path.lineTo(stroke.points[i].x, stroke.points[i].y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}
