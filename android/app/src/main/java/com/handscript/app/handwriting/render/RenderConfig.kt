package com.handscript.app.handwriting.render

import kotlinx.serialization.Serializable

@Serializable
data class RenderConfig(
    val characterSizePx: Float = 42f,
    val letterSpacingPx: Float = 3f,
    val wordSpacingPx: Float = 16f,
    val lineSpacingPx: Float = 58f,
    val writingAngleDegrees: Float = 0f,
    val strokeWidthPx: Float = 2.2f,
    val penColorArgb: Long = 0xFF1A1A2E,
    val enableVariantRotation: Boolean = true,
    val enableBaselineJitter: Boolean = true,
    val enablePositionJitter: Boolean = true,
    val maxBaselineJitterPx: Float = 1.2f,
    val maxPositionJitterPx: Float = 0.8f,
    val seed: Long = 42L,
)

@Serializable
data class PageConfig(
    val pageWidthPt: Float = A4_WIDTH_PT,
    val pageHeightPt: Float = A4_HEIGHT_PT,
    val marginLeftPt: Float = 56f,
    val marginRightPt: Float = 56f,
    val marginTopPt: Float = 56f,
    val marginBottomPt: Float = 56f,
    val background: PageBackground = PageBackground.BLANK,
    val dpi: Float = 72f,
) {
    val contentWidthPt: Float get() = pageWidthPt - marginLeftPt - marginRightPt
    val contentHeightPt: Float get() = pageHeightPt - marginTopPt - marginBottomPt

    companion object {
        const val A4_WIDTH_PT = 595.27f
        const val A4_HEIGHT_PT = 841.89f
        const val LETTER_WIDTH_PT = 612f
        const val LETTER_HEIGHT_PT = 792f

        fun a4(margins: Float = 56f) = PageConfig(
            marginLeftPt = margins,
            marginRightPt = margins,
            marginTopPt = margins,
            marginBottomPt = margins,
        )

        fun letter(margins: Float = 56f) = PageConfig(
            pageWidthPt = LETTER_WIDTH_PT,
            pageHeightPt = LETTER_HEIGHT_PT,
            marginLeftPt = margins,
            marginRightPt = margins,
            marginTopPt = margins,
            marginBottomPt = margins,
        )
    }
}

@Serializable
enum class PageBackground {
    BLANK, LINED, SQUARED, DOTTED;

    val stepPt get()=(if(this==LINED) 7f else 5f)*72f/25.4f
    fun firstRule(height:Float)=height/2 % stepPt
}
