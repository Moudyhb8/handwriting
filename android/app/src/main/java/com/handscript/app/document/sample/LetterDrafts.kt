package com.handscript.app.document.sample

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.Base64
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.estimate
import com.handscript.app.handwriting.render.withHandEstimates
import kotlin.math.*

/** Personal umlauts from existing ink, then handwritten estimates in the user's style. */
object LetterDrafts {
    fun eligible(missing:Set<String>)=missing.filter { it.length==1 && it.first() in CompactSheet.alphabet }

    fun create(context:Context,p:HandwritingProfile,missing:Set<String>):Map<String,Glyph> {
        require(p.glyphs.isNotEmpty() || p.words.isNotEmpty() || p.joins.isNotEmpty())
        val drafts=mutableMapOf<String,Glyph>()
        for(label in eligible(missing)) {
            val ch=label.first()
            if(p.hasCharacter(ch)) continue
            val composite=umlaut(p,ch)
            drafts[label]=composite ?: p.estimate(ch)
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

    fun complete(context: Context, p: HandwritingProfile): HandwritingProfile =
        withPersonalMarks(p).withHandEstimates()

    // A profile may have had only one letter when the first estimates were made.
    // Once the base and a reliable dot exist, reuse that ink on a render copy.
    internal fun withPersonalMarks(p: HandwritingProfile): HandwritingProfile {
        val replacements = "äöüÄÖÜ".mapNotNull { ch ->
            val key = ch.toString()
            val old = p.approximations[key]
            if (p.hasCharacter(ch) || old != null &&
                old.source != "caveat-estimate" && old.source != "style-estimate") return@mapNotNull null
            val form = umlaut(p, ch) ?: return@mapNotNull null
            key to if (old == null) form else form.copy(variantId = old.variantId + "-dots")
        }.toMap()
        return if (replacements.isEmpty()) p else p.copy(approximations = p.approximations + replacements)
    }
}
