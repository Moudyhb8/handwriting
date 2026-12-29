package com.handscript.app.math.layout

import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.render.HandwritingEngine
import com.handscript.app.handwriting.render.PageConfig
import com.handscript.app.handwriting.render.PlacedGlyph
import com.handscript.app.handwriting.render.RenderConfig
import com.handscript.app.handwriting.render.RenderedPage
import com.handscript.app.handwriting.model.BoundingBox
import com.handscript.app.handwriting.model.Stroke
import com.handscript.app.handwriting.model.StrokePoint
import com.handscript.app.math.ast.MathExpression
import kotlin.math.max

data class MathBox(
    val width: Float,
    val height: Float,
    val baseline: Float,
    val glyphs: List<PlacedGlyph> = emptyList(),
    val structuralStrokes: List<Stroke> = emptyList(),
) {
    companion object {
        val EMPTY = MathBox(0f, 0f, 0f)
    }
}

/**
 * Recursive 2D mathematical layout that places characters via the handwriting engine.
 */
class MathLayoutEngine(
    private val handwritingEngine: HandwritingEngine = HandwritingEngine(),
) {
    fun layout(
        expression: MathExpression,
        profile: HandwritingProfile,
        renderConfig: RenderConfig = RenderConfig(characterSizePx = 36f),
        originX: Float = 0f,
        originY: Float = 0f,
    ): MathBox {
        return layoutNode(expression, profile, renderConfig, originX, originY, scale = 1f)
    }

    fun renderToPages(
        expressions: List<MathExpression>,
        profile: HandwritingProfile,
        pageConfig: PageConfig = PageConfig.a4(),
        renderConfig: RenderConfig = RenderConfig(characterSizePx = 36f),
        lineGap: Float = 24f,
    ): List<RenderedPage> {
        val pages = mutableListOf<RenderedPage>()
        var glyphs = mutableListOf<PlacedGlyph>()
        var structural = mutableListOf<Stroke>()
        var cursorY = pageConfig.marginTopPt + renderConfig.characterSizePx
        var pageIndex = 0
        val maxY = pageConfig.pageHeightPt - pageConfig.marginBottomPt

        fun flush() {
            pages += RenderedPage(
                pageIndex = pageIndex++,
                width = pageConfig.pageWidthPt,
                height = pageConfig.pageHeightPt,
                glyphs = glyphs.toList(),
                structuralStrokes = structural.toList(),
            )
            glyphs = mutableListOf()
            structural = mutableListOf()
            cursorY = pageConfig.marginTopPt + renderConfig.characterSizePx
        }

        for (expr in expressions) {
            val box = layout(expr, profile, renderConfig, pageConfig.marginLeftPt, cursorY)
            if (cursorY + (box.height - box.baseline) > maxY) {
                flush()
                val relocated = layout(expr, profile, renderConfig, pageConfig.marginLeftPt, cursorY)
                glyphs += relocated.glyphs
                structural += relocated.structuralStrokes
                cursorY += relocated.height + lineGap
            } else {
                glyphs += box.glyphs
                structural += box.structuralStrokes
                cursorY += box.height + lineGap
            }
        }
        if (glyphs.isNotEmpty() || pages.isEmpty()) flush()
        return pages
    }

    private fun layoutNode(
        node: MathExpression,
        profile: HandwritingProfile,
        config: RenderConfig,
        x: Float,
        y: Float,
        scale: Float,
    ): MathBox {
        val sized = config.copy(characterSizePx = config.characterSizePx * scale)
        return when (node) {
            is MathExpression.Text -> layoutText(node.value, profile, sized, x, y)
            is MathExpression.NumberLiteral -> layoutText(node.value, profile, sized, x, y)
            is MathExpression.Variable -> layoutText(node.name, profile, sized, x, y)
            is MathExpression.Operator -> layoutText(node.symbol, profile, sized, x, y)
            is MathExpression.Sequence -> layoutSequence(node.items, profile, sized, x, y, scale)
            is MathExpression.Fraction -> layoutFraction(node, profile, sized, x, y, scale)
            is MathExpression.Power -> layoutPower(node, profile, sized, x, y, scale)
            is MathExpression.Subscript -> layoutSubscript(node, profile, sized, x, y, scale)
            is MathExpression.Root -> layoutRoot(node, profile, sized, x, y, scale)
            is MathExpression.Group -> layoutGroup(node, profile, sized, x, y, scale)
            is MathExpression.Absolute -> layoutGroup(
                MathExpression.Group(node.expression, "|", "|"),
                profile, sized, x, y, scale,
            )
            is MathExpression.Equation -> layoutSequence(
                listOf(node.left, MathExpression.Operator(node.relation), node.right),
                profile, sized, x, y, scale,
            )
            is MathExpression.Summation -> layoutBigOp("∑", node.lower, node.upper, node.body, profile, sized, x, y, scale)
            is MathExpression.Product -> layoutBigOp("∏", node.lower, node.upper, node.body, profile, sized, x, y, scale)
            is MathExpression.Integral -> layoutBigOp("∫", node.lower, node.upper, node.integrand, profile, sized, x, y, scale)
            is MathExpression.Limit -> layoutLimit(node, profile, sized, x, y, scale)
            is MathExpression.Matrix -> layoutMatrix(node, profile, sized, x, y, scale)
            is MathExpression.Vector -> layoutMatrix(
                MathExpression.Matrix(node.components.map { listOf(it) }),
                profile, sized, x, y, scale,
            )
            is MathExpression.Piecewise -> layoutPiecewise(node, profile, sized, x, y, scale)
        }
    }

    private fun layoutText(
        text: String,
        profile: HandwritingProfile,
        config: RenderConfig,
        x: Float,
        y: Float,
    ): MathBox {
        if (text.isEmpty()) return MathBox.EMPTY
        // Render into a temporary unbounded canvas space then translate.
        val page = PageConfig(
            pageWidthPt = 4000f,
            pageHeightPt = 4000f,
            marginLeftPt = 0f,
            marginRightPt = 0f,
            marginTopPt = 0f,
            marginBottomPt = 0f,
        )
        val rendered = handwritingEngine.renderText(text, profile, page, config)
        val glyphs = rendered.pages.firstOrNull()?.glyphs.orEmpty()
        if (glyphs.isEmpty()) return MathBox.EMPTY

        val minX = glyphs.minOf { it.bounds.minX }
        val minY = glyphs.minOf { it.bounds.minY }
        val maxX = glyphs.maxOf { it.bounds.maxX }
        val maxY = glyphs.maxOf { it.bounds.maxY }
        val dx = x - minX
        val dy = y - (minY + (maxY - minY) * 0.75f)

        val shifted = glyphs.map { g ->
            g.copy(
                x = g.x + dx,
                y = g.y + dy,
                strokes = g.strokes.map { s ->
                    s.copy(points = s.points.map { p -> p.copy(x = p.x + dx, y = p.y + dy) })
                },
                bounds = g.bounds.translated(dx, dy),
            )
        }
        val width = maxX - minX
        val height = maxY - minY
        return MathBox(width, height, height * 0.75f, shifted)
    }

    private fun layoutSequence(
        items: List<MathExpression>,
        profile: HandwritingProfile,
        config: RenderConfig,
        x: Float,
        y: Float,
        scale: Float,
    ): MathBox {
        var cursor = x
        val glyphs = mutableListOf<PlacedGlyph>()
        val structural = mutableListOf<Stroke>()
        var maxAscent = 0f
        var maxDescent = 0f
        for (item in items) {
            val box = layoutNode(item, profile, config, cursor, y, scale)
            glyphs += box.glyphs
            structural += box.structuralStrokes
            maxAscent = max(maxAscent, box.baseline)
            maxDescent = max(maxDescent, box.height - box.baseline)
            val gap = if (item is MathExpression.Operator) max(4f,config.characterSizePx*.3f) else 4f
            cursor += box.width + gap * scale
        }
        return MathBox(
            width = (cursor - x).coerceAtLeast(0f),
            height = maxAscent + maxDescent,
            baseline = maxAscent,
            glyphs = glyphs,
            structuralStrokes = structural,
        )
    }

    private fun layoutFraction(
        node: MathExpression.Fraction,
        profile: HandwritingProfile,
        config: RenderConfig,
        x: Float,
        y: Float,
        scale: Float,
    ): MathBox {
        val num = layoutNode(node.numerator, profile, config, 0f, 0f, scale * 0.9f)
        val den = layoutNode(node.denominator, profile, config, 0f, 0f, scale * 0.9f)
        val width = max(num.width, den.width) + 12f * scale
        val gap = 8f * scale
        val barY = y
        val numY = barY - gap - (num.height - num.baseline)
        val denY = barY + gap + den.baseline
        val numX = x + (width - num.width) / 2f
        val denX = x + (width - den.width) / 2f

        val numBox = layoutNode(node.numerator, profile, config, numX, numY, scale * 0.9f)
        val denBox = layoutNode(node.denominator, profile, config, denX, denY, scale * 0.9f)
        val bar = horizontalLine(x + 2f * scale, barY, width - 4f * scale)

        return MathBox(
            width = width,
            height = numBox.height + denBox.height + 2 * gap,
            baseline = numBox.height + gap,
            glyphs = numBox.glyphs + denBox.glyphs,
            structuralStrokes = listOf(bar) + numBox.structuralStrokes + denBox.structuralStrokes,
        )
    }

    private fun layoutPower(
        node: MathExpression.Power,
        profile: HandwritingProfile,
        config: RenderConfig,
        x: Float,
        y: Float,
        scale: Float,
    ): MathBox {
        val base = layoutNode(node.base, profile, config, x, y, scale)
        val exp = layoutNode(
            node.exponent, profile, config,
            x + base.width + 2f * scale,
            y - base.baseline * 0.45f,
            scale * 0.65f,
        )
        return MathBox(
            width = base.width + exp.width + 2f * scale,
            height = max(base.height, exp.height + base.baseline * 0.45f),
            baseline = base.baseline,
            glyphs = base.glyphs + exp.glyphs,
            structuralStrokes = base.structuralStrokes + exp.structuralStrokes,
        )
    }

    private fun layoutSubscript(
        node: MathExpression.Subscript,
        profile: HandwritingProfile,
        config: RenderConfig,
        x: Float,
        y: Float,
        scale: Float,
    ): MathBox {
        val base = layoutNode(node.base, profile, config, x, y, scale)
        val idx = layoutNode(
            node.index, profile, config,
            x + base.width + 1f * scale,
            y + base.height * 0.25f,
            scale * 0.65f,
        )
        return MathBox(
            width = base.width + idx.width + 1f * scale,
            height = max(base.height, idx.height + base.height * 0.25f),
            baseline = base.baseline,
            glyphs = base.glyphs + idx.glyphs,
            structuralStrokes = base.structuralStrokes + idx.structuralStrokes,
        )
    }

    private fun layoutRoot(
        node: MathExpression.Root,
        profile: HandwritingProfile,
        config: RenderConfig,
        x: Float,
        y: Float,
        scale: Float,
    ): MathBox {
        val rad = layoutNode(node.radicand, profile, config, 0f, 0f, scale)
        val indexBox = node.index?.let {
            layoutNode(it, profile, config, 0f, 0f, scale * 0.55f)
        } ?: MathBox.EMPTY

        val pad = 8f * scale
        val radicalWidth = 18f * scale
        val width = radicalWidth + rad.width + pad
        val height = rad.height + pad
        val contentX = x + radicalWidth
        val contentY = y
        val placed = layoutNode(node.radicand, profile, config, contentX, contentY, scale)
        val indexPlaced = node.index?.let {
            layoutNode(it, profile, config, x + 2f * scale, y - height * 0.35f, scale * 0.55f)
        }

        val strokes = mutableListOf(
            // radical sign
            line(x + 2f * scale, y, x + 8f * scale, y + height * 0.35f),
            line(x + 8f * scale, y + height * 0.35f, x + radicalWidth - 2f * scale, y - placed.baseline - 3f),
            line(x + radicalWidth - 2f * scale, y - placed.baseline - 3f, x + width - 2f * scale, y - placed.baseline - 3f),
        )

        return MathBox(
            width = width + indexBox.width * 0.3f,
            height = height + indexBox.height * 0.3f,
            baseline = placed.baseline,
            glyphs = placed.glyphs + indexPlaced?.glyphs.orEmpty(),
            structuralStrokes = strokes + placed.structuralStrokes + indexPlaced?.structuralStrokes.orEmpty(),
        )
    }

    private fun layoutGroup(
        node: MathExpression.Group,
        profile: HandwritingProfile,
        config: RenderConfig,
        x: Float,
        y: Float,
        scale: Float,
    ): MathBox {
        val inner = layoutNode(node.expression, profile, config, 0f, 0f, scale)
        // Tall matrix fences are pen paths. Scaling a single glyph to the full height
        // otherwise also scales its width and leaves the bottom row outside the fence.
        if (node.expression is MathExpression.Matrix && node.leftDelimiter in listOf("(","[")) {
            val width = inner.width
            val h = inner.height/2f + 2f*scale
            val content = layoutNode(node.expression,profile,config,x,y,scale)
            val fences = listOf(1f,-1f).map { side ->
                val edge = if (side > 0) x else x + width
                val depth = 6f*scale*side
                val points = if (node.leftDelimiter == "[") listOf(
                    StrokePoint(edge+depth,y-h,0L),StrokePoint(edge,y-h,5L),
                    StrokePoint(edge,y+h,10L),StrokePoint(edge+depth,y+h,15L)
                ) else (0..24).map { step ->
                    val t=step/12f-1f
                    StrokePoint(edge+depth*t*t,y+t*h,step*5L)
                }
                Stroke(points=points)
            }
            return content.copy(height=2*h,baseline=h,structuralStrokes=content.structuralStrokes+fences)
        }
        val left = layoutText(node.leftDelimiter, profile, config.copy(characterSizePx = max(inner.height, config.characterSizePx)), x, y)
        val content = layoutNode(node.expression, profile, config, x + left.width + 2f * scale, y, scale)
        val right = layoutText(
            node.rightDelimiter,
            profile,
            config.copy(characterSizePx = max(inner.height, config.characterSizePx)),
            x + left.width + content.width + 4f * scale,
            y,
        )
        return MathBox(
            width = left.width + content.width + right.width + 6f * scale,
            height = maxOf(left.height, content.height, right.height),
            baseline = maxOf(left.baseline, content.baseline, right.baseline),
            glyphs = left.glyphs + content.glyphs + right.glyphs,
            structuralStrokes = left.structuralStrokes + content.structuralStrokes + right.structuralStrokes,
        )
    }

    private fun layoutBigOp(
        symbol: String,
        lower: MathExpression?,
        upper: MathExpression?,
        body: MathExpression,
        profile: HandwritingProfile,
        config: RenderConfig,
        x: Float,
        y: Float,
        scale: Float,
    ): MathBox {
        val op = layoutText(symbol, profile, config.copy(characterSizePx = config.characterSizePx * 1.4f), x, y)
        val up = upper?.let {
            layoutNode(it, profile, config, x + (op.width - 20f) / 2f, y - op.height * 0.55f, scale * 0.55f)
        } ?: MathBox.EMPTY
        val lo = lower?.let {
            layoutNode(it, profile, config, x + (op.width - 20f) / 2f, y + op.height * 0.35f, scale * 0.55f)
        } ?: MathBox.EMPTY
        val bodyBox = layoutNode(body, profile, config, x + op.width + 8f * scale, y, scale)
        return MathBox(
            width = op.width + bodyBox.width + 8f * scale,
            height = maxOf(op.height + up.height + lo.height, bodyBox.height),
            baseline = bodyBox.baseline,
            glyphs = op.glyphs + up.glyphs + lo.glyphs + bodyBox.glyphs,
            structuralStrokes = op.structuralStrokes + up.structuralStrokes + lo.structuralStrokes + bodyBox.structuralStrokes,
        )
    }

    private fun layoutLimit(
        node: MathExpression.Limit,
        profile: HandwritingProfile,
        config: RenderConfig,
        x: Float,
        y: Float,
        scale: Float,
    ): MathBox {
        val lim = layoutText("lim", profile, config, x, y)
        val sub = layoutSequence(
            listOf(node.variable, MathExpression.Operator("→"), node.approaching),
            profile, config, x, y + lim.height * 0.4f, scale * 0.55f,
        )
        val body = layoutNode(node.body, profile, config, x + max(lim.width, sub.width) + 8f * scale, y, scale)
        return MathBox(
            width = max(lim.width, sub.width) + body.width + 8f * scale,
            height = lim.height + sub.height,
            baseline = lim.baseline,
            glyphs = lim.glyphs + sub.glyphs + body.glyphs,
            structuralStrokes = lim.structuralStrokes + sub.structuralStrokes + body.structuralStrokes,
        )
    }

    private fun layoutMatrix(
        node: MathExpression.Matrix,
        profile: HandwritingProfile,
        config: RenderConfig,
        x: Float,
        y: Float,
        scale: Float,
    ): MathBox {
        if (node.rows.isEmpty()) return MathBox.EMPTY
        val cellBoxes = node.rows.map { row ->
            row.map { cell -> layoutNode(cell, profile, config, 0f, 0f, scale * 0.9f) }
        }
        val colCount = cellBoxes.maxOf { it.size }
        val colWidths = FloatArray(colCount) { c ->
            cellBoxes.maxOf { row -> row.getOrNull(c)?.width ?: 0f }
        }
        val ascents = cellBoxes.map { row -> row.maxOfOrNull { it.baseline } ?: 0f }
        val rowHeights = cellBoxes.mapIndexed { r,row ->
            ascents[r] + (row.maxOfOrNull { it.height-it.baseline } ?: 0f)
        }
        val gapX = 16f * scale
        val gapY = 12f * scale
        val glyphs = mutableListOf<PlacedGlyph>()
        val structural = mutableListOf<Stroke>()
        val height = rowHeights.sum() + gapY * (rowHeights.size - 1).coerceAtLeast(0)
        var yy = y - height / 2f
        cellBoxes.forEachIndexed { r, row ->
            var xx = x + 10f * scale
            row.forEachIndexed { c, _ ->
                val centered = xx + (colWidths[c]-row[c].width)/2f
                val placed = layoutNode(node.rows[r][c], profile, config, centered, yy+ascents[r], scale * 0.9f)
                glyphs += placed.glyphs
                structural += placed.structuralStrokes
                xx += colWidths[c] + gapX
            }
            yy += rowHeights[r] + gapY
        }
        val width = colWidths.sum() + gapX * (colCount - 1).coerceAtLeast(0) + 20f * scale
        return MathBox(width, height, height / 2f, glyphs, structural)
    }

    private fun layoutPiecewise(
        node: MathExpression.Piecewise,
        profile: HandwritingProfile,
        config: RenderConfig,
        x: Float,
        y: Float,
        scale: Float,
    ): MathBox {
        val brace = layoutText("{", profile, config.copy(characterSizePx = config.characterSizePx * 2f), x, y)
        var cursorY = y
        val glyphs = brace.glyphs.toMutableList()
        val structural = brace.structuralStrokes.toMutableList()
        var maxWidth = 0f
        for (piece in node.cases) {
            val line = layoutSequence(
                listOf(piece.expression, MathExpression.Text(", "), piece.condition),
                profile, config, x + brace.width + 8f * scale, cursorY, scale,
            )
            glyphs += line.glyphs
            structural += line.structuralStrokes
            maxWidth = max(maxWidth, line.width)
            cursorY += line.height + 10f * scale
        }
        return MathBox(
            width = brace.width + maxWidth + 8f * scale,
            height = cursorY - y,
            baseline = (cursorY - y) / 2f,
            glyphs = glyphs,
            structuralStrokes = structural,
        )
    }

    private fun horizontalLine(x: Float, y: Float, width: Float): Stroke =
        line(x, y, x + width, y)

    private fun line(x1: Float, y1: Float, x2: Float, y2: Float): Stroke {
        val steps = 12
        return Stroke(
            points = (0..steps).map { i ->
                val t = i / steps.toFloat()
                StrokePoint(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, i * 5L)
            }
        )
    }
}
