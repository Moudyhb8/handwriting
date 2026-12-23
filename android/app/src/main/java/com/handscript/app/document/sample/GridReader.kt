package com.handscript.app.document.sample

import com.handscript.app.document.pdf.*
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.cos.COSNumber
import com.tom_roush.pdfbox.pdfparser.PDFStreamParser
import com.tom_roush.pdfbox.pdmodel.PDPage
import kotlin.math.*

/** Only replace complete orthogonal grids with selectable cell content. */
internal object GridReader {
    data class Plan(val grids:List<Grid> = emptyList(),val omit:Set<Int> = emptySet())
    private data class Edge(val horizontal:Boolean,val at:Float,val a:Float,val b:Float,val id:Int=0)
    private data class Transform(val sx:Float,val sy:Float,val x:Float,val y:Float,val safe:Boolean=true)
    fun read(page:PDPage,text:TextPage):Plan {
        if(page.rotation!=0) return Plan()
        val u=page.userUnit
        var state=Transform(u,-u,-page.cropBox.lowerLeftX*u,page.cropBox.upperRightY*u)
        val stack=ArrayDeque<Transform>()
        val parser=PDFStreamParser(page)
        val args=mutableListOf<Float>()
        val edges=mutableListOf<Edge>()
        val path=mutableListOf<Edge>()
        var safe=true
        var x=0f
        var y=0f
        var startX=0f
        var startY=0f
        var count=0
        fun move(a:Float,b:Float) { x=a; y=b; startX=a; startY=b }
        fun line(a:Float,b:Float) {
            if(abs(y-b)<.05f && abs(a-x)>4f) path+=Edge(true,y,min(x,a),max(x,a))
            else if(abs(x-a)<.05f && abs(b-y)>4f) path+=Edge(false,x,min(y,b),max(y,b))
            else if(a!=x || b!=y) safe=false
            x=a; y=b
        }
        while(true) {
            val value=parser.parseNextToken() ?: break
            if(++count>250000 || edges.size+path.size>1500 || stack.size>1024 || args.size>4096) return Plan()
            if(value !is Operator) {
                if(value is COSNumber) args+=value.floatValue()
                continue
            }
            fun px(i:Int)=state.x+args[i]*state.sx
            fun py(i:Int)=state.y+args[i]*state.sy
            when(value.name) {
                "q" -> stack.addLast(state)
                "Q" -> state=stack.removeLastOrNull() ?: return Plan()
                "cm" -> if(args.size==6) state=Transform(state.sx*args[0],state.sy*args[3],px(4),py(5),
                    state.safe && args[1]==0f && args[2]==0f)
                "W","W*" -> state=state.copy(safe=false)
                "m" -> if(args.size==2) move(px(0),py(1)) else return Plan()
                "l" -> if(args.size==2) line(px(0),py(1)) else return Plan()
                "h" -> line(startX,startY)
                "c","v","y" -> safe=false
                "re" -> {
                    if(args.size!=4) return Plan()
                    val a=px(0); val b=py(1)
                    val r=a+args[2]*state.sx; val s=b+args[3]*state.sy
                    move(a,b); line(r,b); line(r,s); line(a,s); line(a,b)
                }
                "S","s","n","f","F","f*","B","B*","b","b*" -> {
                    if(value.name=="s") line(startX,startY)
                    if(safe && state.safe && value.name in listOf("S","s")) edges+=path.map { it.copy(id=count) }
                    path.clear()
                    safe=true
                }
            }
            args.clear()
        }
        return detect(edges,text)
    }

    private fun detect(edges:List<Edge>,text:TextPage):Plan {
        val grids=mutableListOf<Grid>()
        val omit=mutableSetOf<Int>()
        val remaining=edges.toMutableSet()
        while(remaining.isNotEmpty()) {
            val group=mutableListOf(remaining.first())
            remaining.remove(group.first())
            var i=0
            while(i<group.size) {
                val e=group[i++]
                val iter=remaining.iterator()
                while(iter.hasNext()) {
                    val f=iter.next()
                    if(e.horizontal!=f.horizontal && e.at in f.a-.35f..f.b+.35f && f.at in e.a-.35f..e.b+.35f) {
                        group+=f
                        iter.remove()
                    }
                }
            }
            if(group.size<6) continue
            val h=group.filter { it.horizontal }
            val v=group.filterNot { it.horizontal }
            val xs=v.map { it.at }.distinct().sorted()
            val ys=h.map { it.at }.distinct().sorted()
            if(xs.size !in 3..128 || ys.size !in 3..256 || xs.first()<0 || xs.last()>text.width ||
                ys.first()<0 || ys.last()>text.height || xs.zipWithNext().any { it.second-it.first<8f } ||
                ys.zipWithNext().any { it.second-it.first<8f }) continue
            fun complete(lines:List<Edge>,axis:List<Float>):Boolean = lines.groupBy { it.at }.values.all { row ->
                var end=axis.first()
                row.sortedBy { it.a }.all {
                    val match=it.a>=axis.first()-.35f && it.a<=end+.35f
                    end=max(end,it.b)
                    match
                } && abs(end-axis.last())<.35f
            }
            if(!complete(h,xs) || !complete(v,ys)) continue
            val ids=group.map { it.id }.toSet()
            if(edges.any { it.id in ids && it !in group }) continue
            val grid=Grid(xs,ys)
            val cells=text.anchors.filter { grid.contains(it.x,it.y) }
            if(cells.any { it.angle!=0f } || cells.map { a -> xs.indexOfFirst { it>a.x } }.distinct().size<2 ||
                cells.map { a -> ys.indexOfFirst { it>a.y } }.distinct().size<2) continue
            grids+=grid
            omit+=ids
            if(grids.size==64) break
        }
        return Plan(grids,omit)
    }
}
