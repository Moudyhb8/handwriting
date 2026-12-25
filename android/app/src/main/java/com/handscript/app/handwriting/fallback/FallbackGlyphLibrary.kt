package com.handscript.app.handwriting.fallback

import com.handscript.app.handwriting.model.Glyph
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.render.estimate

/** Last-resort handwritten estimate. Output never uses a keyboard or system font. */
object FallbackGlyphLibrary {
    fun glyphFor(char: Char, targetHeight: Float = 100f): Glyph =
        HandwritingProfile.create("estimate").estimate(char)
}
