package com.handscript.app.document.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import com.handscript.app.handwriting.model.Stroke
import com.handscript.app.handwriting.render.HandwritingRenderResult
import com.handscript.app.handwriting.render.PageBackground
import com.handscript.app.handwriting.render.PageConfig
import com.handscript.app.handwriting.render.RenderConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class PdfExporter @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun export(
        result: HandwritingRenderResult,
        pageConfig: PageConfig,
        renderConfig: RenderConfig,
        fileName: String = "handscript_${System.currentTimeMillis()}.pdf",
    ): File {
        val outDir = File(context.cacheDir, "exports").also { it.mkdirs() }
        val outFile = File(outDir, fileName)

        val document = PdfDocument()
        val penPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = renderConfig.strokeWidthPx
            color = renderConfig.penColorArgb.toInt()
        }
        val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.6f
            color = Color.argb(40, 30, 60, 120)
        }

        try {
            result.pages.forEach { page ->
                val pageInfo = PdfDocument.PageInfo.Builder(
                    page.width.roundToInt(),
                    page.height.roundToInt(),
                    page.pageIndex + 1,
                ).create()
                val pdfPage = document.startPage(pageInfo)
                val canvas = pdfPage.canvas

                drawBackground(canvas, pageConfig, guidePaint)
                page.glyphs.forEach { glyph ->
                    glyph.strokes.forEach { stroke ->
                        canvas.drawPath(stroke.toAndroidPath(), penPaint)
                    }
                }
                page.structuralStrokes.forEach { stroke ->
                    canvas.drawPath(stroke.toAndroidPath(), penPaint)
                }
                document.finishPage(pdfPage)
            }

            FileOutputStream(outFile).use { document.writeTo(it) }
        } finally {
            document.close()
        }
        return outFile
    }

    private fun drawBackground(canvas: Canvas, pageConfig: PageConfig, paint: Paint) {
        canvas.drawColor(Color.WHITE)
        when (pageConfig.background) {
            PageBackground.BLANK -> Unit
            PageBackground.LINED -> {
                var y = pageConfig.marginTopPt
                while (y < pageConfig.pageHeightPt - pageConfig.marginBottomPt) {
                    canvas.drawLine(
                        pageConfig.marginLeftPt,
                        y,
                        pageConfig.pageWidthPt - pageConfig.marginRightPt,
                        y,
                        paint,
                    )
                    y += 28f
                }
            }
            PageBackground.SQUARED -> {
                var y = pageConfig.marginTopPt
                while (y < pageConfig.pageHeightPt - pageConfig.marginBottomPt) {
                    canvas.drawLine(
                        pageConfig.marginLeftPt, y,
                        pageConfig.pageWidthPt - pageConfig.marginRightPt, y, paint,
                    )
                    y += 20f
                }
                var x = pageConfig.marginLeftPt
                while (x < pageConfig.pageWidthPt - pageConfig.marginRightPt) {
                    canvas.drawLine(
                        x, pageConfig.marginTopPt,
                        x, pageConfig.pageHeightPt - pageConfig.marginBottomPt, paint,
                    )
                    x += 20f
                }
            }
            PageBackground.DOTTED -> {
                val dotPaint = Paint(paint).apply {
                    style = Paint.Style.FILL
                    strokeWidth = 0f
                }
                var y = pageConfig.marginTopPt
                while (y < pageConfig.pageHeightPt - pageConfig.marginBottomPt) {
                    var x = pageConfig.marginLeftPt
                    while (x < pageConfig.pageWidthPt - pageConfig.marginRightPt) {
                        canvas.drawCircle(x, y, 1.1f, dotPaint)
                        x += 18f
                    }
                    y += 18f
                }
            }
        }
    }
}

fun Stroke.toAndroidPath(): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    for (i in 1 until points.size) {
        path.lineTo(points[i].x, points[i].y)
    }
    return path
}

fun pageMediaSize(pageConfig: PageConfig): PrintAttributes.MediaSize {
    return if (
        pageConfig.pageWidthPt == PageConfig.LETTER_WIDTH_PT &&
        pageConfig.pageHeightPt == PageConfig.LETTER_HEIGHT_PT
    ) {
        PrintAttributes.MediaSize.NA_LETTER
    } else {
        PrintAttributes.MediaSize.ISO_A4
    }
}
