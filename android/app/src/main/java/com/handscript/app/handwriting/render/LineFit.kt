package com.handscript.app.handwriting.render

import kotlin.math.*
import com.handscript.app.handwriting.model.centreLine

data class FitNote(val x:Float,val y:Float,val length:Float,val pt:Float,val angle:Float,
                   val factor:Float,val overflow:Boolean)

/** A run ends at a gap, direction change or font change. Never borrow space across columns. */
internal fun fitRuns(page: PaperPage, requested: Float, personal:Boolean=false): PaperPage {
    val result=page.letters.toMutableList()
    val notes=mutableListOf<FitNote>()
    val bounds=mutableListOf<InkBox>()
    // A missing digit still occupies space inside its number. Keep its origin as
    // fallback and its original Unicode value, including around a decimal or colon.
    fun eligible(l:Letter)=l.glyph!=null || (personal && l.value.singleOrNull()?.let { it in "0123456789:" }==true)
    var start=0
    while(start<result.size) {
        val first=result[start]
        val a=requireNotNull(first.anchor)
        if(!eligible(first)) { start++; continue }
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
            if (!eligible(l) || abs(a.pt-b.pt)>.02f || abs(a.angle-b.angle)>.05f ||
                abs((l.baseline-a.y)*dx-(l.x-a.x)*dy)>.25f || abs(a.cap-b.cap)>.01f || gap !in -a.pt*.2f..a.pt*.18f ||
                b.offset!=prev.anchor!!.offset+prev.value.length) break
            end++
        }
        val run=result.subList(start,end).toList()
        val width=along(run.last())+run.last().advance
        // Keep the word's start and available end. The printed font's internal advances
        // are not side bearings for handwriting. Large gaps and new columns start new runs.
        val count=run.size
        val em=a.cap*a.pt/100f*requested.coerceIn(.45f,1f)
        val ink=FloatArray(count)
        val edge=FloatArray(count)
        for ((i,l) in run.withIndex()) {
            val g=l.glyph
            if(g==null) {
                ink[i]=em*when(l.value) { ":" -> 20f; "1" -> 38f; else -> 62f }
                continue
            }
            val extent=max(abs(g.baseline),abs(g.height-g.baseline))
            val pen=if(g.centreLine) g.strokeThickness*.58f else if(g.maskPng==null) 3.3f else 0f
            edge[i]=(pen+abs(l.pose.shear)*(extent+pen)*l.pose.height)*em
            ink[i]=g.width*l.pose.width*em
        }
        val solid=ink.sum()
        val edges=edge.sum()*2f
        val gaps=max(0,count-1)
        val minimum=em*4f
        // Measure the nearest facing strokes at equal heights above the baseline.
        // Punctuation stays close to the preceding word, with a nonzero safety margin.
        val desired=FloatArray(gaps) { i ->
            val left=run[i]
            val right=run[i+1]
            val r=left.glyph?.rightContour.orEmpty()
            val l=right.glyph?.leftContour.orEmpty()
            val inset=if(r.isEmpty() || l.isEmpty()) 0f else r.indices.minOf { r[it]+l[it] }
            val space=when {
                !personal -> 8.5f
                right.value.first() in ".,:;!?”“" || left.value.last() in "„:" -> 5.5f
                else -> 10.5f-inset.coerceAtMost(6f)*.7f+left.pose.spacing*100f
            }
            space.coerceIn(4f,13f)*em
        }
        val ideal=desired.sum()
        val maximum=em*13f
        // For a tight word spend bearings first, then a bounded horizontal correction.
        // Never let one wide sample change the lowercase height of a whole word.
        val stretch=if(solid>0f) ((width-edges-minimum*gaps)/solid).coerceIn(.80f,1f) else 1f
        val required=edges+solid*stretch+minimum*gaps
        val overflow=required>width+.01f
        val spare=width-edges
        val grow=if(count>1 && solid>0f && stretch==1f)
            ((spare-ideal)/solid).coerceIn(1f,if(personal) 1.055f else 1.10f) else stretch
        val gap=if(gaps>0) ((spare-solid*grow)/gaps).coerceIn(minimum,maximum) else 0f
        val spaces=if(!personal) FloatArray(gaps) { gap } else {
            // Distribute spare space by interpolation, without violating either bound.
            val target=gap*gaps
            val limit=if(target<ideal) minimum else maximum
            val delta=limit*gaps-ideal
            val mix=if(abs(delta)<.0001f) 0f else ((target-ideal)/delta).coerceIn(0f,1f)
            FloatArray(gaps) { desired[it]+(limit-desired[it])*mix }
        }
        val occupied=solid*grow+edges+spaces.sum()
        // Small symmetric insets, even for an isolated narrow character in a wide cell.
        var cursor=((width-occupied)*.5f).coerceIn(0f,em*6f)
        var adjusted=false
        for ((i,l) in run.withIndex()) {
            val g=l.glyph
            val side=edge[i]
            val span=ink[i]*grow+2f*edge[i]
            val origin=cursor+side
            if(abs(origin-along(l))>.02f) adjusted=true
            val shift=if(personal) l.pose.shift*em*100f else 0f
            val x=a.x+dx*origin-dy*shift
            val y=a.y+dy*origin+dx*shift
            result[start+i]=l.copy(x=x,baseline=y,fitted=em,
                widthFit=grow,advance=if(g==null) span else l.advance)
            val pen=if(g?.centreLine==true) g.strokeThickness*.58f else if(g!=null && g.maskPng==null) 3.3f else 0f
            val base=dx*y-dy*x
            val left=dx*x+dy*y-side
            val vertical=em*l.pose.height
            val top=g?.baseline ?: if(l.value==":") 68f else 100f
            val height=g?.height ?: if(l.value==":") 64f else 100f
            bounds+=InkBox(left,left+span,base-(top+pen)*vertical,
                base+(height-top+pen)*vertical,a.angle.roundToInt(),start+i)
            cursor+=span+spaces.getOrElse(i) { 0f }
        }
        if(adjusted || grow!=1f || overflow)
            notes+=FitNote(a.x,a.y,width,a.pt,a.angle,grow,overflow)
        start=end
    }
    checkOverlaps(bounds,result,notes)
    return page.copy(letters=result,fitNotes=notes)
}

internal data class InkBox(val left:Float, val right:Float, val top:Float, val bottom:Float,
                          val direction:Int, val index:Int)

// Compare parallel lines in local writing coordinates, including rotated text.
// Only disjoint vertical intervals enter the active set. Each test is O(log n).
internal fun checkOverlaps(bounds:List<InkBox>,letters:List<Letter>,notes:MutableList<FitNote>) {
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
