package com.handscript.app.handwriting.render

import com.handscript.app.handwriting.model.BoundingBox
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.model.Stroke
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Offline personalized handwriting renderer.
 * Accepts text + profile + configs and returns vector page instructions.
 * No AI calls are involved.
 */
class HandwritingEngine {

    fun renderText(
        text: String,
        profile: HandwritingProfile,
        pageConfig: PageConfig = PageConfig.a4(),
        renderConfig: RenderConfig = RenderConfig(),
    ): HandwritingRenderResult {
        val profile = profile.readyForRender()
        val effectiveConfig = renderConfig.copy(
            characterSizePx = renderConfig.characterSizePx.takeIf { it > 0 }
                ?: profile.averageCharacterSize,
            letterSpacingPx = renderConfig.letterSpacingPx.takeIf { it >= 0 }
                ?: profile.letterSpacing,
            wordSpacingPx = renderConfig.wordSpacingPx.takeIf { it >= 0 }
                ?: profile.wordSpacing,
            lineSpacingPx = renderConfig.lineSpacingPx.takeIf { it > 0 }
                ?: (profile.averageCharacterSize + profile.lineSpacing),
            writingAngleDegrees = if (renderConfig.writingAngleDegrees != 0f) {
                renderConfig.writingAngleDegrees
            } else {
                profile.writingAngleDegrees
            },
            strokeWidthPx = renderConfig.strokeWidthPx.takeIf { it > 0 }
                ?: profile.strokeThickness,
            penColorArgb = renderConfig.penColorArgb.takeIf { it != 0xFF1A1A2E }
                ?: profile.stylePreferences.penColorArgb,
            enableVariantRotation = profile.stylePreferences.enableVariantRotation &&
                renderConfig.enableVariantRotation,
            enableBaselineJitter = profile.stylePreferences.enableBaselineJitter &&
                renderConfig.enableBaselineJitter,
            enablePositionJitter = profile.stylePreferences.enablePositionJitter &&
                renderConfig.enablePositionJitter,
        )

        val selector = VariantSelector(profile, effectiveConfig.seed)
        val jitter = Random(effectiveConfig.seed xor 0x5F3759DF)
        val missing = mutableSetOf<String>()

        val pages = mutableListOf<RenderedPage>()
        var pageGlyphs = mutableListOf<PlacedGlyph>()
        var cursorX = pageConfig.marginLeftPt
        var cursorY = pageConfig.marginTopPt + effectiveConfig.characterSizePx
        var pageIndex = 0
        val maxX = pageConfig.pageWidthPt - pageConfig.marginRightPt
        val maxY = pageConfig.pageHeightPt - pageConfig.marginBottomPt
        val angleRad = Math.toRadians(effectiveConfig.writingAngleDegrees.toDouble())
        val cosA = cos(angleRad).toFloat()
        val sinA = sin(angleRad).toFloat()

        fun flushPage() {
            pages += RenderedPage(
                pageIndex = pageIndex,
                width = pageConfig.pageWidthPt,
                height = pageConfig.pageHeightPt,
                glyphs = pageGlyphs.toList(),
            )
            pageIndex++
            pageGlyphs = mutableListOf()
            cursorX = pageConfig.marginLeftPt
            cursorY = pageConfig.marginTopPt + effectiveConfig.characterSizePx
        }

        fun newLine() {
            cursorX = pageConfig.marginLeftPt
            cursorY += effectiveConfig.lineSpacingPx
            if (cursorY > maxY) {
                flushPage()
            }
        }

        for (char in text) {
            when {
                char == '\n' -> newLine()
                char == ' ' || char == '\t' -> {
                    cursorX += effectiveConfig.wordSpacingPx
                    if (cursorX > maxX) newLine()
                }
                else -> {
                    val glyph = selector.select(char)
                    if (glyph.isFallback) missing += glyph.characterId

                    // Scale relative to a consistent EM box so mixed glyph heights stay aligned.
                    val em = 100f
                    val scale = effectiveConfig.characterSizePx / em
                    val advance = glyph.advanceWidth * scale + effectiveConfig.letterSpacingPx

                    if (cursorX + advance > maxX) {
                        newLine()
                    }

                    val baselineJitter = if (effectiveConfig.enableBaselineJitter) {
                        (jitter.nextFloat() - 0.5f) * 2f * effectiveConfig.maxBaselineJitterPx
                    } else 0f
                    val posJitterX = if (effectiveConfig.enablePositionJitter) {
                        (jitter.nextFloat() - 0.5f) * 2f * effectiveConfig.maxPositionJitterPx
                    } else 0f
                    val posJitterY = if (effectiveConfig.enablePositionJitter) {
                        (jitter.nextFloat() - 0.5f) * 2f * effectiveConfig.maxPositionJitterPx * 0.6f
                    } else 0f

                    // Slight slant follows writing angle without shearing each glyph independently.
                    val originX = cursorX + glyph.leftBearing * scale + posJitterX
                    val originY = cursorY - glyph.baseline * scale + baselineJitter + posJitterY

                    val placedStrokes = glyph.strokes.map { stroke ->
                        transformStroke(
                            stroke = stroke,
                            originX = originX,
                            originY = originY,
                            scale = scale,
                            cosA = cosA,
                            sinA = sinA,
                            pivotX = originX,
                            pivotY = cursorY,
                            pressureScale = effectiveConfig.strokeWidthPx / glyph.strokeThickness.coerceAtLeast(0.5f),
                        )
                    }
                    val placedBounds = if (glyph.maskPng != null) glyph.boundingBox.scaled(scale,scale).translated(originX,originY)
                        else BoundingBox.fromStrokes(placedStrokes)

                    pageGlyphs += PlacedGlyph(
                        character = char.toString(),
                        unicode = char.code,
                        variantId = glyph.variantId,
                        isFallback = glyph.isFallback,
                        x = originX,
                        y = originY,
                        scale = scale,
                        strokes = placedStrokes,
                        bounds = placedBounds,
                    )
                    cursorX += advance
                }
            }
        }

        if (pageGlyphs.isNotEmpty() || pages.isEmpty()) {
            flushPage()
        }

        return HandwritingRenderResult(
            pages = pages,
            totalWidth = pageConfig.pageWidthPt,
            totalHeight = pageConfig.pageHeightPt * pages.size,
            seed = effectiveConfig.seed,
            missingCharacters = missing.sorted(),
        )
    }

    private fun transformStroke(
        stroke: Stroke,
        originX: Float,
        originY: Float,
        scale: Float,
        cosA: Float,
        sinA: Float,
        pivotX: Float,
        pivotY: Float,
        pressureScale: Float = 1f,
    ): Stroke {
        return stroke.copy(
            points = stroke.points.map { p ->
                val sx = p.x * scale + originX
                val sy = p.y * scale + originY
                val dx = sx - pivotX
                val dy = sy - pivotY
                p.copy(
                    x = pivotX + dx * cosA - dy * sinA,
                    y = pivotY + dx * sinA + dy * cosA,
                    pressure = (p.pressure * pressureScale).coerceIn(0.05f, 2f),
                )
            }
        )
    }
}
