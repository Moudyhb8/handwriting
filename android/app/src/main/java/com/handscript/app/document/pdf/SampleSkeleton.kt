package com.handscript.app.document.pdf

import com.handscript.app.handwriting.model.*
import kotlin.math.*

/** Zhang-Suen thinning on a padded grid. Trace every graph edge, including closed components. */
internal fun sampleSkeleton(alpha: ByteArray, width: Int, height: Int, glyph: Glyph): List<Stroke> {
    if (width < 2 || height < 2 || width * height > 180000) return emptyList()
    val stride = width + 2
    val pixels = BooleanArray(stride * (height + 2))
    for (i in alpha.indices) pixels[stride * (1 + i / width) + i % width + 1] = (alpha[i].toInt() and 255) >= 92
    val ring = intArrayOf(-stride,1-stride,1,stride+1,stride,stride-1,-1,-stride-1)
    do {
        var changed = false
        for (pass in 0..1) {
            val remove = mutableListOf<Int>()
            for (p in pixels.indices) if (pixels[p]) {
                var count = 0
                var starts = 0
                for (i in ring.indices) if (pixels[p+ring[i]]) {
                    count++
                    if (!pixels[p+ring[(i+7)%8]]) starts++
                }
                if (count !in 2..6 || starts != 1) continue
                val n=pixels[p-stride]; val e=pixels[p+1]; val s=pixels[p+stride]; val w=pixels[p-1]
                if (if(pass==0) !(n && e && s || e && s && w) else !(n && e && w || n && s && w)) remove += p
            }
            // All four pixels of an isolated 2x2 dot can be selected in the
            // same pass. Keep one point without changing the thinning of a
            // connected corner or of a stroke ending in a square.
            remove.removeAll { p ->
                pixels[p+1] && pixels[p+stride] && pixels[p+stride+1] &&
                    !pixels[p-1] && !pixels[p+2] && !pixels[p+stride-1] && !pixels[p+stride+2] &&
                    (-1..2).none { dx -> pixels[p-stride+dx] || pixels[p+2*stride+dx] }
            }
            remove.forEach { pixels[it]=false }
            changed = changed || remove.isNotEmpty()
        }
    } while (changed)
    val nodes = pixels.indices.filter { pixels[it] }
    val edges = nodes.associateWith { p -> ring.indices.filter { i ->
        pixels[p+ring[i]] && (i%2==0 || !pixels[p+ring[i-1]] && !pixels[p+ring[(i+1)%8]])
    }.map { p+ring[it] } }
    val visited = hashSetOf<Long>()
    val strokes = mutableListOf<Stroke>()
    fun key(a:Int,b:Int) = (min(a,b).toLong() shl 32) or max(a,b).toLong()
    fun emit(path:List<Int>) {
        val points=path.mapIndexed { i,p ->
            StrokePoint((p%stride-.5f)*glyph.width/width,(p/stride-.5f)*glyph.height/height,i.toLong())
        }
        // Average along the line, preserving endpoints and disconnected dots.
        val smooth=points.mapIndexed { i,b ->
            if(i==0 || i==points.lastIndex) b else b.copy(x=(points[i-1].x+2*b.x+points[i+1].x)/4,
                y=(points[i-1].y+2*b.y+points[i+1].y)/4)
        }
        strokes += Stroke(smooth,strokes.size)
    }
    for (p in nodes.sortedBy { edges.getValue(it).size==2 }) {
        val links=edges.getValue(p)
        if(links.isEmpty()) emit(listOf(p))
        for(first in links) {
            if(!visited.add(key(p,first))) continue
            val path=mutableListOf(p,first)
            while(true) {
                val last=path.last()
                val options=edges.getValue(last)
                if(options.size!=2) break
                val next=options.first { it!=path[path.lastIndex-1] }
                if(!visited.add(key(last,next))) break
                path+=next
            }
            emit(path)
        }
    }
    return strokes
}
