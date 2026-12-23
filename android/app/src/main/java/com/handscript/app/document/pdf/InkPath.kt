package com.handscript.app.document.pdf

import android.graphics.Path
import com.handscript.app.handwriting.model.Stroke
import kotlin.math.*

/** A solid ribbon. Only its local radius changes, never the opacity of a whole glyph. */
internal fun inkPath(stroke:Stroke,width:Float):Path {
    val p=stroke.points
    val path=Path()
    if(p.size<2) {
        p.firstOrNull()?.let { path.addCircle(it.x,it.y,width/2,Path.Direction.CW) }
        return path
    }
    val ends=Path()
    val right=FloatArray(2*p.size)
    for((i,b) in p.withIndex()) {
        val a=p[max(0,i-1)]
        val c=p[min(p.lastIndex,i+1)]
        val dx=c.x-a.x
        val dy=c.y-a.y
        val length=hypot(dx,dy).coerceAtLeast(.001f)
        val bend=abs((b.x-a.x)*(c.y-b.y)-(b.y-a.y)*(c.x-b.x))/
            (hypot(b.x-a.x,b.y-a.y)*hypot(c.x-b.x,c.y-b.y)).coerceAtLeast(.001f)
        val t=i.toFloat()/p.lastIndex
        val factor=b.pressure.coerceIn(.9f,1.1f)+.065f*bend+.045f*sin(7f*t)-.105f*exp(-min(t,1-t)*12f)
        val radius=width*.5f*factor.coerceIn(.82f,1.16f)
        val x=dy/length*radius
        val y=-dx/length*radius
        if(i==0) path.moveTo(b.x+x,b.y+y) else path.lineTo(b.x+x,b.y+y)
        right[i*2]=b.x-x
        right[i*2+1]=b.y-y
        if(i==0 || i==p.lastIndex) ends.addCircle(b.x,b.y,radius,Path.Direction.CW)
    }
    for(i in p.indices.reversed()) path.lineTo(right[i*2],right[i*2+1])
    path.close()
    path.addPath(ends)
    return path
}
