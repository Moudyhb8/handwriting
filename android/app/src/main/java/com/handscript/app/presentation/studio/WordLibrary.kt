package com.handscript.app.presentation.studio

import com.handscript.app.handwriting.model.HandwritingProfile

fun HandwritingProfile.example()=(words.keys+joins.keys).take(4).joinToString(" ").ifBlank {
    glyphs.values.mapNotNull { it.firstOrNull()?.char }.take(12).joinToString(" ")
}
