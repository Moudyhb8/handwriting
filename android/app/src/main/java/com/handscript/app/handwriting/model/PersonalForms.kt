package com.handscript.app.handwriting.model

import kotlin.math.min

const val MAX_FORM_LENGTH=24
const val MAX_FORMS=300
private const val MAX_VARIANTS = 5

internal fun List<Glyph>.acceptsSample(sample: Glyph): Boolean =
    size < MAX_VARIANTS && none { it.sameInk(sample) }

// Import timestamps and stroke indices can change when a saved path is replayed.
// Retain distinct paths, pressures and pen angles even if the labels match.
private fun Glyph.sameInk(other: Glyph): Boolean {
    if (maskPng != null || other.maskPng != null) return maskPng == other.maskPng
    if (strokes.size != other.strokes.size) return false
    return strokes.indices.all { i ->
        val a = strokes[i].points
        val b = other.strokes[i].points
        a.size == b.size && a.indices.all { j ->
            val left = a[j]
            val right = b[j]
            left.x == right.x && left.y == right.y && left.pressure == right.pressure &&
                left.tiltX == right.tiltX && left.tiltY == right.tiltY && left.orientation == right.orientation
        }
    }
}


fun validLabel(text:String) = (text.length==1 && (text[0] in "0123456789:.,?!„“”" || text[0] in MATH_SYMBOLS)) || text.length in 1..MAX_FORM_LENGTH &&
    text.all { it.isLetter() && it in 'A'..'ɏ' }

fun HandwritingProfile.learn(text:String, sample:Glyph, part:Boolean=false, replace:Boolean=false):HandwritingProfile {
    require(validLabel(text) && sample.char==text.first())
    if(text.length==1) return if(replace) copy(glyphs=glyphs-sample.characterId).withGlyph(sample)
        else addSamples(listOf(sample))
    val library=if(part) joins else words
    val current=library[text].orEmpty()
    if (!replace && !current.acceptsSample(sample)) return this
    if(current.isEmpty() && words.size+joins.size>=MAX_FORMS) return this
    val updated=library+(text to if(replace) listOf(sample) else current+sample)
    return if(part) copy(joins=updated) else copy(words=updated)
}

/** Only attach neighbours from a confirmed, manually checked transcription. */
fun Glyph.inWord(word:String,index:Int):Glyph {
    require(word[index]==char)
    if(word.length==1) return this
    return copy(wordForm=when(index) { 0 -> "start"; word.lastIndex -> "end"; else -> "middle" },
        previousLetter=word.getOrNull(index-1)?.toString().orEmpty(),
        nextLetter=word.getOrNull(index+1)?.toString().orEmpty())
}

fun sampleDimensions(text:String,w:Float,h:Float):Pair<Float,Float> {
    require(w>0f && h>0f)
    val below=text.any { it in "gjpqy" }
    val above=text.any { it.isUpperCase() || it in "bdfhijkltäöüß" }
    val baseline=if(above) 100f else 74f
    val scale=min((baseline+if(below) 30f else 0f)/h, (text.length*90f+32f)/w)
    return scale to baseline*scale*h/(baseline+if(below) 30f else 0f)
}

fun writtenForm(text:String, strokes:List<Stroke>):Glyph {
    require(validLabel(text) && strokes.isNotEmpty())
    val b=BoundingBox.fromStrokes(strokes)
    require(b.height>1f && b.width>1f)
    val (k,base)=sampleDimensions(text,b.width,b.height)
    val w=b.width*k
    val h=b.height*k
    return Glyph(Glyph.idFor(text.first()),text.first().code,
        strokes.map { it.transformed(k,k,-b.minX*k,-b.minY*k) },
        BoundingBox(0f,0f,w,h),base,w,h,w+9f,4f,5f,
        variantId=java.util.UUID.randomUUID().toString(),source="word-pad")
}
