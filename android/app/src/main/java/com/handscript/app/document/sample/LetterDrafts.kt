package com.handscript.app.document.sample

import android.content.Context
import android.graphics.*
import android.util.Base64
import com.handscript.app.handwriting.model.*
import kotlin.math.*

/** Deterministic optical adjustments to a bundled outline. Never used as training material. */
object LetterDrafts {
    private const val alphabet=CompactSheet.LOWER+CompactSheet.UPPER
    fun eligible(missing:Set<String>)=missing.filter { it.length==1 && it.first() in alphabet }

    private fun lean(g:Glyph):Float {
        // Compare centres of the upper and lower bands of a narrow, upright sample.
        val points=mutableListOf<Pair<Float,Float>>()
        if(g.maskPng!=null) {
            val bytes=Base64.decode(g.maskPng,Base64.DEFAULT)
            val b=BitmapFactory.decodeByteArray(bytes,0,bytes.size) ?: return 0f
            try {
                for(y in 0 until b.height) for(x in 0 until b.width)
                    if(Color.alpha(b.getPixel(x,y))>100) points+=x.toFloat()/b.height to y.toFloat()/b.height
            } finally { b.recycle() }
        } else for(stroke in g.strokes) for(pt in stroke.points) points+=pt.x/g.height to pt.y/g.height
        fun band(range:ClosedFloatingPointRange<Float>)=points.filter { it.second in range }.map { it.first }.average()
        val slope=((band(.12f.. .38f)-band(.62f.. .88f))*2).toFloat()
        return if(slope.isFinite()) slope.coerceIn(-.22f,.32f) else 0f
    }

    fun create(context:Context,p:HandwritingProfile,missing:Set<String>):Map<String,Glyph> {
        require(p.glyphs.isNotEmpty() || p.words.isNotEmpty() || p.joins.isNotEmpty())
        val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface=Typeface.createFromAsset(context.assets,"fonts/caveat.ttf")
            textSize=145f
        }
        val widths=p.glyphs.values.flatten().filter { it.char in "acenosuvxz" }.map { it.width/50f } +
            (p.words+p.joins).flatMap { (label,samples) -> samples.map { it.width/(label.length*49f) } }
        val ratio=widths.sorted().getOrNull(widths.size/2)?.coerceIn(.73f,1.3f) ?: 1f
        val slants="Il1".flatMap { p.variantsFor(it) }.map(::lean).sorted()
        val slant=slants.getOrNull(slants.size/2) ?: .12f
        pen.textSkewX=.12f-slant
        val drafts=mutableMapOf<String,Glyph>()
        for(label in eligible(missing)) {
            val ch=label.first()
            if(p.hasCharacter(ch) || !pen.hasGlyph(label)) continue
            val rect=Rect()
            pen.getTextBounds(label,0,1,rect)
            val image=Bitmap.createBitmap(rect.width()+12,rect.height()+12,Bitmap.Config.ARGB_8888)
            try {
                Canvas(image).drawText(label,6f-rect.left,6f-rect.top,pen)
                val bytes=ByteArray(image.width*image.height) { Color.alpha(image.getPixel(it%image.width,it/image.width)).toByte() }
                val tile=NoteLine(0,image.width,image.height,bytes).crop(0 until image.width) ?: continue
                val g=tile.sample(label)
                val w=g.width*ratio
                drafts[label]=g.copy(width=w,advanceWidth=w+9f,boundingBox=g.boundingBox.copy(maxX=w),source="caveat-estimate",inkGrid="")
            } finally { image.recycle() }
        }
        return drafts
    }
}
