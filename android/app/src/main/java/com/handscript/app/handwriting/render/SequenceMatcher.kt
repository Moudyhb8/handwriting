package com.handscript.app.handwriting.render

import com.handscript.app.document.pdf.*
import com.handscript.app.handwriting.model.*
import kotlin.math.*

/** Exact words take priority. Within a word, consume the longest taught connection. */
internal class SequenceMatcher(private val p:HandwritingProfile) {
    private val lengths=p.joins.keys.map { it.length }.distinct().sortedDescending()

    fun match(text:String, at:Int, allowed:(Int)->Boolean = { true }):String? {
        if((p.words.isEmpty() && lengths.isEmpty()) || !text[at].isLetter()) return null
        var end=at+1
        while(end<text.length && end-at<=MAX_FORM_LENGTH && text[end].isLetter()) end++
        if(p.words.isNotEmpty() && (at==0 || !text[at-1].isLetterOrDigit()) &&
            end-at in 2..MAX_FORM_LENGTH && (end==text.length || !text[end].isLetterOrDigit())) {
            val word=text.substring(at,end)
            if(word in p.words && allowed(word.length)) return word
        }
        for(n in lengths) if(n in 2..(end-at)) {
            val join=text.substring(at,at+n)
            if(join in p.joins && allowed(n)) return join
        }
        return null
    }

    fun options(text:String, at:Int, value:String):List<Glyph> {
        if(value.length==1) return p.variantsFor(value[0]).ifEmpty { listOfNotNull(p.approximations[value]) }
        val end=at+value.length
        if((at==0 || !text[at-1].isLetterOrDigit()) && (end==text.length || !text[end].isLetterOrDigit()))
            p.words[value]?.let { return it }
        return p.joins[value].orEmpty()
    }

    fun fitting(text:String,anchor:Anchor,value:String,scale:Float):List<Glyph> {
        val choices=options(text,anchor.offset,value)
        if(value.length==1) return choices
        // Discard just the oversized alternatives, even if the longest form also
        // has a specimen wide enough to cross the next word boundary.
        val unit=anchor.pt*anchor.cap*scale/100f
        return choices.filter { (it.width*.83f+8f)*unit<=anchor.advance }
    }

    fun groups(page:TextPage,scale:Float?=null):List<Pair<Anchor,String>> = buildList {
        val anchors=page.anchors
        var i=0
        while(i<anchors.size) {
            val first=anchors[i]
            val t=Math.toRadians(first.angle.toDouble())
            val dx=cos(t).toFloat()
            val dy=sin(t).toFloat()
            fun along(a:Anchor)=(a.x-first.x)*dx+(a.y-first.y)*dy
            val joined=match(page.text,first.offset) { n ->
                if(i+n>anchors.size) return@match false
                if(scale!=null) {
                    val last=anchors[i+n-1]
                    val available=along(last)+last.advance
                    val value=page.text.substring(first.offset,first.offset+n)
                    if(fitting(page.text,first.copy(advance=available),value,scale).isEmpty()) return@match false
                }
                (1 until n).all { k ->
                    val a=anchors[i+k]
                    val prev=anchors[i+k-1]
                    a.offset==first.offset+k && abs(first.angle-a.angle)<.05f &&
                        abs(first.pt-a.pt)<.02f && abs(first.cap-a.cap)<.01f &&
                        abs((a.y-first.y)*dx-(a.x-first.x)*dy)<.25f &&
                        along(a)-along(prev)-prev.advance in -first.pt*.2f..first.pt*.18f
                }
            }
            if(joined==null) {
                add(first to String(Character.toChars(page.text.codePointAt(first.offset))))
                i++
            } else {
                val last=anchors[i+joined.length-1]
                add(first.copy(advance=along(last)+last.advance) to joined)
                i+=joined.length
            }
        }
    }
}
