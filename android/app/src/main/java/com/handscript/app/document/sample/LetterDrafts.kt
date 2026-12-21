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
        val samples=p.glyphs.values.flatten().filter { it.usableSample }
        val descenders=samples.filter { it.char in "gjpqy" }.map { it.baseline/it.height }
        val gap=samples.map { it.advanceWidth-it.width }.average().toFloat().let {
            if(it.isFinite()) it.coerceIn(5f,14f) else 9f
        }
        val widths=samples.filter { it.char in "acenosuvxz" }.map { it.width/50f } +
            (p.words+p.joins).flatMap { (label,samples) -> samples.map { it.width/(label.length*49f) } }
        val ratio=widths.sorted().getOrNull(widths.size/2)?.coerceIn(.73f,1.3f) ?: 1f
        val slants="Il1".flatMap { p.variantsFor(it) }.map(::lean).sorted()
        val slant=slants.getOrNull(slants.size/2) ?: .12f
        pen.textSkewX=.12f-slant
        val thickness=mutableListOf<Float>()
        val corners=mutableListOf<Float>()
        for(sample in samples.filter { it.char in "olIOu" }.take(12)) {
            val tile=mask(sample) ?: continue
            val w=tile.width
            val h=tile.height
            val spans=mutableListOf<Int>()
            var edge=0
            var total=0
            for(y in 0 until h) {
                var run=0
                for(x in 0..w) {
                    if(x<w && (tile.alpha[y*w+x].toInt() and 255)>100) {
                        run++
                        total++
                        if((x<w/5 || x>=w*4/5) && (y<h/5 || y>=h*4/5)) edge++
                    } else if(run>0) { spans+=run; run=0 }
                }
            }
            if(spans.isNotEmpty()) thickness+=spans.sorted()[spans.size/2].toFloat()/h
            if(sample.char in "oO" && total>0) corners+=edge.toFloat()/total
        }
        if(thickness.isNotEmpty()) {
            pen.strokeWidth=((thickness.average().toFloat()-.085f)*35f).coerceIn(0f,2.8f)
            if(pen.strokeWidth>0f) pen.style=Paint.Style.FILL_AND_STROKE
        }
        if(corners.isNotEmpty() && corners.average()<.14) {
            pen.strokeJoin=Paint.Join.ROUND
            pen.pathEffect=CornerPathEffect(2f)
        }
        val drafts=mutableMapOf<String,Glyph>()
        for(label in eligible(missing)) {
            val ch=label.first()
            if(p.hasCharacter(ch) || !pen.hasGlyph(label)) continue
            val composite=umlaut(p,ch)
            if(composite!=null) {
                drafts[label]=composite
                continue
            }
            val rect=Rect()
            pen.getTextBounds(label,0,1,rect)
            val image=Bitmap.createBitmap(rect.width()+12,rect.height()+12,Bitmap.Config.ARGB_8888)
            try {
                Canvas(image).drawText(label,6f-rect.left,6f-rect.top,pen)
                val bytes=ByteArray(image.width*image.height) { Color.alpha(image.getPixel(it%image.width,it/image.width)).toByte() }
                val tile=NoteLine(0,image.width,image.height,bytes).crop(0 until image.width) ?: continue
                val g=tile.sample(label)
                val w=g.width*ratio
                val base=if(ch in "gjpqy" && descenders.isNotEmpty())
                    g.height*descenders.average().toFloat().coerceIn(.63f,.82f) else g.baseline
                drafts[label]=g.copy(width=w,advanceWidth=w+gap,leftBearing=gap/2,rightBearing=gap/2,
                    baseline=base,boundingBox=g.boundingBox.copy(maxX=w),source="caveat-estimate",inkGrid="")
            } finally { image.recycle() }
        }
        return drafts
    }

    private fun mask(g:Glyph):NoteLine? {
        val raw=g.maskPng ?: return null
        val bytes=Base64.decode(raw,Base64.DEFAULT)
        val b=BitmapFactory.decodeByteArray(bytes,0,bytes.size) ?: return null
        return try {
            NoteLine(0,b.width,b.height,ByteArray(b.width*b.height) { Color.alpha(b.getPixel(it%b.width,it/b.width)).toByte() })
        } finally { b.recycle() }
    }

    private fun umlaut(p:HandwritingProfile,ch:Char):Glyph? {
        val i="äöüÄÖÜ".indexOf(ch)
        if(i<0) return null
        val base=p.variantsFor("aouAOU"[i]).firstOrNull { it.usableSample && it.maskPng!=null } ?: return null
        val body=mask(base) ?: return null
        for(other in if(ch.isUpperCase()) "ÄÖÜi" else "äöüi") {
            val donor=p.variantsFor(other).firstOrNull { it.usableSample } ?: continue
            val source=mask(donor) ?: continue
            val cut=(1 until source.height/3).firstOrNull { y ->
                (0 until source.width).all { x -> source.alpha[y*source.width+x].toInt()==0 }
            } ?: continue
            if(cut<2 || body.width<6) continue
            val topBand=NoteLine(0,source.width,cut,source.alpha.copyOf(cut*source.width))
            val dots=if(other=='i') {
                // A detached, verified i-dot is usable even without another umlaut.
                val dot=topBand.crop(0 until source.width) ?: continue
                if(dot.regions().size!=1 || dot.width !in 2..dot.height*2 ||
                    dot.height>source.height/3 || dot.alpha.count { it.toInt()!=0 }<5) continue
                val w=dot.width*4
                NoteLine(0,w,dot.height,ByteArray(w*dot.height) { k ->
                    val col=(k%w)%(2*dot.width)-dot.width/2
                    if(col in 0 until dot.width) dot.alpha[(k/w)*dot.width+col] else 0
                })
            } else topBand
            if(dots.regions().size!=2) continue
            val h=(dots.height.toFloat()*body.width/dots.width).roundToInt().coerceIn(2,max(2,body.height/3))
            val top=h+max(2,body.height/10)
            val alpha=ByteArray(body.width*(body.height+top))
            body.alpha.copyInto(alpha,top*body.width)
            for(y in 0 until h) for(x in 0 until body.width)
                alpha[y*body.width+x]=dots.alpha[(y*dots.height/h)*dots.width+x*dots.width/body.width]
            val extra=base.height*top/body.height
            val composite=Ink(alpha,0,0,body.width,body.height+top,Quality.OK).glyph(ch)
            return base.copy(unicode=ch.code,characterId=Glyph.idFor(ch),variantId=composite.variantId,
                maskPng=composite.maskPng,source="personal-umlaut",inkGrid="",height=base.height+extra,
                baseline=base.baseline+extra,boundingBox=base.boundingBox.copy(maxY=base.height+extra))
        }
        return null
    }

    fun complete(context:Context,p:HandwritingProfile):HandwritingProfile {
        val evidence=p.coverage()
        if(!evidence.ready) return p
        // An older draft must not hide a newly confirmed source for a personal umlaut.
        val upgrades=p.approximations.mapNotNull { (label,draft) ->
            if(draft.source!="caveat-estimate" || p.hasCharacter(draft.char)) null
            else umlaut(p,draft.char)?.let { label to it }
        }.toMap()
        val current=if(upgrades.isEmpty()) p else p.copy(approximations=p.approximations+upgrades)
        val missing=alphabet.filter { !p.hasCharacter(it) && it.toString() !in p.approximations &&
            ((evidence.strong && (it.isLowerCase() || evidence.upper.length>=3)) || it in "äöüÄÖÜ") }
        if(missing.isEmpty()) return current
        val estimates=create(context,p,missing.map { it.toString() }.toSet()).filterValues {
            it.source=="personal-umlaut" || (evidence.strong && (it.char.isLowerCase() || evidence.upper.length>=3))
        }
        return if(estimates.isEmpty()) current else current.copy(approximations=current.approximations+estimates)
    }
}
