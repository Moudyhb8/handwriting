package com.handscript.app.handwriting.render

import kotlin.math.*

data class FitNote(val x:Float,val y:Float,val length:Float,val pt:Float,val angle:Float,
                   val factor:Float,val overflow:Boolean)

/** A run ends at a gap, direction change or font change. Never borrow space across columns. */
internal fun fitRuns(page: PaperPage, requested: Float): PaperPage {
    val result=page.letters.toMutableList()
    val notes=mutableListOf<FitNote>()
    val bounds=mutableListOf<InkBox>()
    var start=0
    while(start<result.size) {
        val first=result[start]
        val a=requireNotNull(first.anchor)
        if(first.glyph==null) { start++; continue }
        val theta=Math.toRadians(a.angle.toDouble())
        val dx=cos(theta).toFloat()
        val dy=sin(theta).toFloat()
        fun along(l:Letter)=(l.x-a.x)*dx+(l.baseline-a.y)*dy
        var end=start+1
        while(end<result.size) {
            val l=result[end]
            val b=requireNotNull(l.anchor)
            val prev=result[end-1]
            val gap=along(l)-along(prev)-prev.advance
            if (l.glyph==null || abs(a.pt-b.pt)>.02f || abs(a.angle-b.angle)>.05f ||
                abs((l.baseline-a.y)*dx-(l.x-a.x)*dy)>.25f || gap !in -a.pt*.2f..a.pt*.5f ||
                b.offset!=prev.anchor!!.offset+prev.value.length) break
            end++
        }
        val run=result.subList(start,end).toList()
        val width=along(run.last())+run.last().advance
        val scale=requested.coerceIn(.45f,1f)
        // Each bounding interval includes tip thickness, skew and both side bearings.
        val before=FloatArray(run.size)
        val edgeUnits=FloatArray(run.size)
        val ink=FloatArray(run.size)
        val space=FloatArray(run.size)
        val origins=FloatArray(run.size)
        for ((i,l) in run.withIndex()) {
            val glyph=requireNotNull(l.glyph)
            val h=l.anchor!!.cap*a.pt/100f*scale
            val pen=if(glyph.maskPng==null) 3f else 0f
            val skew=abs(l.pose.shear)*max(abs(glyph.baseline),abs(glyph.height-glyph.baseline))*l.pose.height
            val edge=pen+skew
            edgeUnits[i]=edge
            before[i]=max(0f,glyph.leftBearing-edge)*h
            ink[i]=(glyph.width*l.pose.width+2f*edge)*h
            space[i]=max(0f,(glyph.rightBearing-edge)*h+l.pose.spacing*a.pt)
            origins[i]=along(l)
        }
        val solid=ink.sum()
        val gaps=space.sum()+before.sum()
        val spacing=if(gaps>0f) ((width-solid)/gaps).coerceIn(.2f,1f) else 1f
        val need=solid+gaps*spacing
        val factor=if(need>0f) (width/need).coerceIn(.94f,1f) else 1f
        val overflow=need*factor>width+.01f
        var remaining=need*factor
        var cursor=0f
        var adjusted=false
        for ((i,l) in run.withIndex()) {
            val g=l.glyph!!
            val em=l.anchor!!.cap*a.pt/100f*scale*factor
            val span=(ink[i]+(before[i]+space[i])*spacing)*factor
            val slot=origins[i].coerceIn(cursor,max(cursor,width-remaining))
            val shift=slot-origins[i]
            if(abs(shift)>.02f) adjusted=true
            val side=max(edgeUnits[i]*em,g.leftBearing*em-before[i]*factor*(1f-spacing))
            val x=a.x+dx*(slot+side)-dy*l.pose.shift*a.pt
            val y=a.y+dy*(slot+side)+dx*l.pose.shift*a.pt
            result[start+i]=l.copy(x=x,baseline=y,fitted=em)
            val pen=if(g.maskPng==null) 3f else 0f
            val base=dx*y-dy*x
            val left=dx*x+dy*y-edgeUnits[i]*em
            bounds+=InkBox(left,left+ink[i]*factor,base-(g.baseline+pen)*em*l.pose.height,
                base+(g.height-g.baseline+pen)*em*l.pose.height,a.angle.roundToInt(),start+i)
            remaining-=span
            cursor=slot+span
        }
        if(adjusted || spacing<.999f || factor<.999f || overflow)
            notes+=FitNote(a.x,a.y,width,a.pt,a.angle,factor,overflow)
        start=end
    }
    checkOverlaps(bounds,result,notes)
    return page.copy(letters=result,fitNotes=notes)
}

private data class InkBox(val left:Float, val right:Float, val top:Float, val bottom:Float,
                          val direction:Int, val index:Int)

// Compare parallel lines in local writing coordinates, including rotated text.
// Only disjoint vertical intervals enter the active set. Each test is O(log n).
private fun checkOverlaps(bounds:List<InkBox>,letters:List<Letter>,notes:MutableList<FitNote>) {
    for (group in bounds.groupBy { it.direction }.values) {
        val byRight=java.util.PriorityQueue<InkBox>(compareBy { it.right })
        val byTop=java.util.TreeMap<Float,InkBox>()
        for (box in group.sortedBy { it.left }) {
            while (byRight.isNotEmpty() && byRight.element().right<=box.left+.01f)
                byTop.remove(byRight.remove().top)
            val previous=byTop.lowerEntry(box.bottom-.01f)?.value
            if (previous!=null && previous.bottom>box.top+.01f) {
                val a=requireNotNull(letters[box.index].anchor)
                notes+=FitNote(a.x,a.y,a.advance,a.pt,a.angle,1f,true)
            } else {
                byTop[box.top]=box
                byRight.add(box)
            }
        }
    }
}
