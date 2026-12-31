package com.handscript.app.handwriting.render

import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.handwriting.model.*
import kotlin.math.*

private data class Cell(val table:Int,val row:Int,val col:Int)
private data class Span(val index:Int,val width:Float,val bearing:Float,val gap:Float,val space:Boolean)

/** A source line or cell owns its text. Preserve UTF-16 offsets even when wrapping. */
internal fun typeset(page:PaperPage,doc:DocumentContent,profile:HandwritingProfile,key:Long):PaperPage {
    val source=requireNotNull(page.source)
    val letters=page.letters.toMutableList()
    val grids=source.grids
    val issues=mutableListOf<FitNote>()
    val boxes=mutableListOf<InkBox>()
    val movement=if(doc.writing.moving) doc.naturalness else 0f
    val extra=doc.writing.tracking.coerceIn(0,8)
    val scale=doc.originalScale.coerceIn(.45f,1f)
    val ruling=PageBackground.entries.firstOrNull {
        doc.followRuling && it.name==doc.originalBackground && (it==PageBackground.SQUARED || it==PageBackground.LINED)
    }
    val inkLeft=FloatArray(letters.size)
    val rows=grids.map { FloatArray(it.ys.size-1) }
    fun cell(l:Letter):Cell? {
        val n=grids.indexOfFirst { it.contains(l.x,l.baseline) }
        if(n<0) return null
        val g=grids[n]
        return Cell(n,g.ys.indexOfLast { it<l.baseline }.coerceIn(0,g.ys.size-2),
            g.xs.indexOfLast { it<=l.x }.coerceIn(0,g.xs.size-2))
    }
    val cells=letters.map(::cell)
    fun anchor(i:Int)=requireNotNull(letters[i].anchor)
    val traced=profile.glyphs.values.any { group -> group.any { it.traced } }
    val wordGap=if(traced) profile.readableWordGap else 52f
    val letterGap=if(traced) profile.letterSpacing else 10f
    fun place(start:Int,end:Int) {
        val a=anchor(start)
        val last=anchor(end-1)
        val c=cells[start]
        val table=c?.let { grids[it.table] }
        val printed=last.x+last.advance-a.x
        // Grow body text more than display headings, retaining the original hierarchy.
        val magnification=if(ruling==null) 1f else 1.42f-((a.pt-12f)*.015f).coerceIn(0f,.19f)
        val em=a.pt*a.cap*scale*magnification*(if(traced) 1.075f else 1f)/100
        val phase=(key%65536)*.002f+a.y*.036f
        var left=0f
        var right=source.width
        if(c!=null && table!=null) {
            left=table.xs[c.col]+3
            right=table.xs[c.col+1]-3
        }
        val centered=abs((a.x-left)-(right-last.x-last.advance))<a.pt*.55f
        val alignedRight=!centered && right-last.x-last.advance<min(a.x-left,a.pt*1.35f)
        val next=letters.getOrNull(end)?.anchor
        val sameLine=next!=null && abs(next.y-a.y)<a.pt*.65f && next.x>=last.x && cells[end]==c
        val slack=if(sameLine) 0f else min(a.pt*1.1f,printed*.075f)
        val margin=min(a.x,source.width*.1f).coerceAtLeast(0f)
        val available=when {
            c!=null && !sameLine -> if(centered) right-left else if(alignedRight) last.x+last.advance-left else right-a.x
            ruling!=null && !sameLine && c==null -> {
                val room=when {
                    centered -> source.width-2*min(margin,source.width*.05f)
                    alignedRight -> last.x+last.advance-margin
                    else -> right-a.x-margin
                }
                min(printed*magnification+slack,max(printed,room))
            }
            else -> min(printed+slack,if(alignedRight) last.x+last.advance-left else right-a.x)
        }.coerceAtLeast(.1f)
        val spans=(start until end).map { i ->
            val l=letters[i]
            val g=l.glyph
            val edges=g?.inkEdges(l.pose)
            val bearing=-(edges?.left ?: 0f)*em
            val width=if(edges==null) l.advance*magnification else edges.width*em
            val skipped=if(i==start) 0 else anchor(i).offset-anchor(i-1).offset-letters[i-1].value.length
            val space=skipped>0
            val prev=letters.getOrNull(i-1)?.value?.last()
            val gap=when {
                i==start -> 0f
                space -> wordGap*(1+movement*.06f*sin(phase+(i-start)*.34f)) + min(2,skipped-1)*12f
                l.value.first() in ".,?!“" || prev=='„' -> 4.5f
                prev!=null && prev in "TVWFrof" || l.value.first() in "co" -> letterGap*.79f
                else -> letterGap
            }
            Span(i,width,bearing,if(i==start) 0f else (gap+extra+l.pose.spacing*60f)*em,space)
        }
        var y=a.y
        fun drawLine(line:List<Span>) {
            val solid=line.sumOf { it.width.toDouble() }.toFloat()
            val desired=line.sumOf { it.gap.toDouble() }.toFloat()
            // Tighten letter spacing slightly before taking away a word boundary.
            fun reserve(s:Span) = if(s.space) max(0f,s.gap-43*em)
                else if(extra==0) max(0f,s.gap-7*em) else 0f
            val reducible=line.sumOf { reserve(it).toDouble() }.toFloat()
            val squeeze=(solid+desired-available).coerceIn(0f,reducible)
            val fit=min(1f,(available-desired+squeeze)/solid.coerceAtLeast(.01f))
            val stretch=fit.coerceAtLeast(.80f)
            val length=solid*stretch+desired-squeeze
            val drift=if(c==null && !sameLine) movement*em*9f*sin(phase) else 0f
            var x=when {
                centered -> (left+right-length)/2
                alignedRight -> last.x+last.advance-length
                else -> a.x+drift
            }.coerceIn(left,max(left,right-length))
            if(fit<.80f || x+length>right+.05f) issues+=FitNote(a.x,y,printed,a.pt,0f,fit,true)
            for(s in line) {
                val l=letters[s.index]
                x+=s.gap-if(reducible>0) squeeze*reserve(s)/reducible else 0f
                inkLeft[s.index]=x
                val base=if(ruling!=null) y else y+l.pose.shift*em*(if(c==null) 100 else 45)
                val w=s.width*stretch
                letters[s.index]=l.copy(x=x+s.bearing*stretch,baseline=base,advance=w,widthFit=stretch,fitted=em)
                x+=w
            }
        }
        var line=mutableListOf<Span>()
        var width=0f
        for(s in spans) {
            if(c!=null && s.space && line.isNotEmpty()) {
                var j=s.index-start+1
                var word=s.width
                while(j<spans.size && !spans[j].space) { word+=spans[j].width+spans[j].gap; j++ }
                if((width+word+s.gap)*.91f>available) {
                    drawLine(line)
                    y+=if(ruling==null) a.pt*1.42f else ceil(em*150/ruling.stepPt)*ruling.stepPt
                    line=mutableListOf()
                    width=0f
                }
            }
            val adjusted=if(line.isEmpty()) s.copy(gap=0f) else s
            line+=adjusted
            width+=adjusted.width+adjusted.gap
        }
        drawLine(line)
        if(c!=null && table!=null) {
            val height=rows[c.table]
            val needed=if(ruling==null) y+a.pt*.48f+2 else y+em*35+2
            val growth=max(0f,needed-table.ys[c.row+1])
            height[c.row]=max(height[c.row],if(ruling==null) growth else ceil(growth/ruling.stepPt)*ruling.stepPt)
        }
    }

    var start=0
    while(start<letters.size) {
        val a=anchor(start)
        var end=start+1
        while(end<letters.size) {
            val b=anchor(end)
            val prev=anchor(end-1)
            if(cells[start]!=cells[end] || a.angle!=b.angle || abs(a.pt-b.pt)>.02f ||
                abs(a.cap-b.cap)>.01f || abs(a.y-b.y)>.25f || b.x<prev.x ||
                b.x-prev.x-prev.advance>a.pt*1.3f || source.text.getOrNull(b.offset-1)=='\n') break
            end++
        }
        if(a.angle!=0f) {
            // The rotated path uses projected coordinates for spacing and collision checks.
            while(end<letters.size && anchor(end).angle==a.angle) end++
            val fitted=fitRuns(PaperPage(letters.subList(start,end)),scale,true)
            fitted.letters.forEachIndexed { n,l -> letters[start+n]=l }
            issues+=fitted.fitNotes
        } else place(start,end)
        start=end
    }
    val adjusted=grids.mapIndexed { i,g ->
        var shift=0f
        val ys=g.ys.mapIndexed { r,y ->
            if(r>0) shift+=rows[i][r-1]
            y+shift
        }
        if(shift>0 && (ys.last()>source.height || source.anchors.any {
            it.x in g.xs.first()..g.xs.last() && it.y>g.ys.last() && it.y-it.pt<ys.last()+2
        } || grids.any { it!==g && it.ys.first() in g.ys.last()..ys.last() }))
            issues+=FitNote(g.xs.first(),g.ys.last(),g.xs.last()-g.xs.first(),12f,0f,1f,true)
        g.copy(ys=ys)
    }
    if(ruling!=null) alignRows(letters,cells,grids,source.height,ruling,issues)
    for((i,l) in letters.withIndex()) {
        val a=anchor(i)
        if(a.angle!=0f) continue
        val c=cells[i]
        val dy=if(c==null) 0f else adjusted[c.table].ys[c.row]-grids[c.table].ys[c.row]
        val y=l.baseline+dy
        val g=l.glyph
        val em=requireNotNull(l.fitted)*l.pose.height
        val pen=if(g?.centreLine==true) g.strokeThickness*.55f else 0f
        val top=y-((g?.baseline ?: 100f)+pen)*em
        val bottom=y+((g?.let { it.height-it.baseline } ?: 20f)+pen)*em
        if(top<0 || bottom>source.height || c!=null && (top<adjusted[c.table].ys[c.row]+.5f ||
            bottom>adjusted[c.table].ys[c.row+1]-.5f))
            issues+=FitNote(l.x,y,l.advance,a.pt,0f,1f,true)
        val left=inkLeft[i]
        if(ruling!=null && c==null && adjusted.any { grid ->
            left<grid.xs.last() && left+l.advance>grid.xs.first() &&
                top<grid.ys.last()+1f && bottom>grid.ys.first()-1f
        }) issues+=FitNote(l.x,y,l.advance,a.pt,0f,1f,true)
        boxes+=InkBox(left,left+l.advance,top,bottom,0,i)
        letters[i]=l.copy(baseline=y)
    }
    checkOverlaps(boxes,letters,issues)
    return page.copy(letters=letters,fitNotes=issues,source=source.copy(grids=adjusted))
}

// Quantize the whole baseline together. A descender belongs below the rule, an umlaut above it.
// Adjacent prose lines may need an extra square. A table row never borrows a neighbour's rule.
private fun alignRows(letters:MutableList<Letter>,cells:List<Cell?>,grids:List<Grid>,height:Float,
                      paper:PageBackground,issues:MutableList<FitNote>) {
    val step=paper.stepPt
    val origin=paper.firstRule(height)
    val rows=letters.indices.filter { letters[it].anchor?.angle==0f }.groupBy { i ->
        val c=cells[i]
        Triple(c?.table,c?.row,(letters[i].baseline*4).roundToInt())
    }
    val bottoms=mutableMapOf<Pair<Int?,Int?>,Float>()
    for((key,indices) in rows.entries.sortedBy { it.key.third }) {
        val first=letters[indices.first()]
        val cell=cells[indices.first()]
        val region=key.first to key.second
        val top=if(cell==null) 0f else grids[cell.table].ys[cell.row]
        var ascent=0f
        var descent=0f
        for(i in indices) {
            val l=letters[i]
            val g=l.glyph
            val em=requireNotNull(l.fitted)*l.pose.height
            val pen=if(g?.centreLine==true) g.strokeThickness*.58f else if(g?.maskPng!=null) 0f else 3.3f
            ascent=max(ascent,((g?.baseline ?: 100f)+pen)*em)
            descent=max(descent,((g?.let { it.height-it.baseline } ?: 20f)+pen)*em)
        }
        val floorY=max(top,bottoms[region] ?: 0f)+ascent+1.5f
        val earliest=ceil((floorY-origin)/step)
        val nearest=round((first.baseline-origin)/step)
        var row=max(earliest,nearest)
        if(cell!=null) {
            val bottom=grids[cell.table].ys[cell.row+1]
            val latest=floor((bottom-descent-1.5f-origin)/step)
            if(latest>=earliest) row=min(row,latest)
        }
        val baseline=origin+row*step
        if(baseline+descent>height) issues+=FitNote(first.x,first.baseline,first.advance,
            requireNotNull(first.anchor).pt,0f,1f,true)
        bottoms[region]=baseline+descent
        for(i in indices) letters[i]=letters[i].copy(baseline=baseline)
    }
}
