package com.handscript.app.document.sample

import com.handscript.app.handwriting.model.*
import kotlin.math.*

/** A small ink-density grid for direct comparison, without a classifier or external data. */
fun NoteLine.fingerprint():String {
    val ink=IntArray(24*12)
    val area=IntArray(ink.size)
    for(i in alpha.indices) {
        val cell=(i/width*12/height)*24+i%width*24/width
        ink[cell]+=alpha[i].toInt() and 255
        area[cell]++
    }
    return buildString {
        for(i in area.indices) append(('A'.code+ink[i]/max(1,area[i])/11).toChar())
    }
}

class NoteMatch(p:HandwritingProfile) {
    private val known=(p.words.toList()+p.glyphs.values.mapNotNull { samples ->
        samples.firstOrNull()?.let { it.char.toString() to samples }
    }).flatMap { (text,samples) ->
        samples.filter { it.inkGrid.length==288 }.map { text to it }
    }

    private fun closest(tile:NoteLine,letterOnly:Boolean=false):String? {
        val grid=tile.fingerprint()
        val scores=mutableMapOf<String,Float>()
        for((label,g) in known) {
            if(letterOnly && label.length!=1) continue
            val aspect=(tile.width.toFloat()/tile.height)/(g.width/g.height)
            if(aspect !in .84f..1.19f) continue
            var delta=0
            var total=0
            for(i in grid.indices) {
                delta+=abs(grid[i]-g.inkGrid[i])
                total+=(grid[i]-'A')+(g.inkGrid[i]-'A')
            }
            if(total<10) continue
            val score=delta.toFloat()/total+abs(1-aspect)*.35f
            scores[label]=min(scores[label] ?: 1f,score)
        }
        val best=scores.minByOrNull { it.value } ?: return null
        if(best.value>.25f || scores.any { it.key!=best.key && it.value<best.value+.08f }) return null
        return best.key
    }

    fun suggest(line:NoteLine):String? {
        if(known.isEmpty()) return null
        closest(line)?.let { return it }
        val regions=line.regions()
        if(regions.size !in 1..30) return null
        return regions.map { region ->
            val tile=line.crop(region) ?: return null
            closest(tile) ?: run {
                val parts=tile.separated()
                if(parts.isEmpty()) return null
                parts.joinLetters() ?: return null
            }
        }.joinToString(" ")
    }

    private fun List<NoteLine>.joinLetters():String? {
        val label=map { closest(it,true) ?: return null }.joinToString("")
        // A whole word with contradictory labels still requires manual review.
        return label.takeIf { known.none { entry -> entry.first==label } }
    }
}
