package com.handscript.app.handwriting.render

import com.handscript.app.handwriting.model.Glyph
import com.handscript.app.handwriting.model.HandwritingProfile
import kotlin.random.Random

/**
 * Deterministic variant selection so the same seed reproduces the same page.
 */
class VariantSelector(
    private val profile: HandwritingProfile,
    seed: Long,
) {
    private val random = Random(seed)
    private val occurrenceCounters = mutableMapOf<Int, Int>()

    fun select(char: Char): Glyph {
        val variants = profile.variantsFor(char).ifEmpty {
            listOfNotNull(profile.approximations[char.toString()])
        }
        if (variants.isEmpty()) {
            return profile.estimate(char)
        }
        if (variants.size == 1 || !profile.stylePreferences.enableVariantRotation) {
            return variants.first()
        }
        val occurrence = occurrenceCounters.merge(char.code, 1) { a, _ -> a + 1 } ?: 1
        // Mix occurrence with seeded randomness for natural but reproducible choice.
        val index = (occurrence + random.nextInt(variants.size * 3)) % variants.size
        return variants[index]
    }
}
