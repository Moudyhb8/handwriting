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

// The display metrics include optical width corrections for the renderer. The
// original note crop dimensions are still available in the PNG's IHDR, even
// in profiles created before this comparison was added. Never decode a bitmap.
private data class Crop(val aspect:Float,val width:Int=24,val height:Int=12)

private fun Glyph.cropDimensions():Crop {
    val fallback=Crop(width/height)
    val encoded=maskPng?.takeIf { it.length>=32 } ?: return fallback
    val header=try { java.util.Base64.getDecoder().decode(encoded.substring(0,32)) }
        catch (_:IllegalArgumentException) { return fallback }
    if(header.size!=24) return fallback
    val bytes=java.nio.ByteBuffer.wrap(header)
    if(bytes.getInt(0)!=0x89504E47.toInt() || bytes.getInt(12)!=0x49484452) return fallback
    val w=bytes.getInt(16)
    val h=bytes.getInt(20)
    return if(w>0 && h>0) Crop(w.toFloat()/h,w,h) else fallback
}

// The persisted fingerprint deposits each pixel in floor(pixel * bins / size).
// Below grid resolution some bins never receive a sample. Read the original
// bin at each destination centre instead of interpreting those holes as paper.
internal fun String.sampledGrid(width:Int,height:Int):String {
    if(width>=24 && height>=12) return this
    fun bin(index:Int,size:Int,bins:Int):Int =
        if(size>=bins) index else ((2*index+1)*size/(2*bins))*bins/size
    return String(CharArray(288) { i ->
        this[bin(i/24,height,12)*24+bin(i%24,width,24)]
    })
}

// Compare the direction of the density vectors. Four short horizontal passes
// and one vertical pass cover the same relative distance on the 24 x 12 grid.
// Only descriptors are filtered. The original pen masks stay untouched.
private class Shape(encoded:String,crop:Crop) {
    val aspect=crop.aspect
    private val grid=encoded.sampledGrid(crop.width,crop.height)
    val mass=grid.sumOf { it-'A' }
    private val unit:FloatArray
    private val aligned:FloatArray
    // Edge orientation at the shoulders, baseline and centre distinguishes
    // open bows from vertical stems even if the image has a different tilt.
    private val edges=FloatArray(3*3*4)
    init {
        var src=FloatArray(grid.length) { (grid[it]-'A').toFloat() }
        var dst=FloatArray(grid.length)
        repeat(5) { pass ->
            val stride=if(pass==0) 24 else 1
            for(i in src.indices) {
                val edge=if(stride==1) i%24 else i/24
                val last=if(stride==1) 23 else 11
                val a=if(edge==0) 0f else src[i-stride]
                val b=if(edge==last) 0f else src[i+stride]
                dst[i]=a+2f*src[i]+b
            }
            val swap=src;src=dst;dst=swap
        }
        val norm=sqrt(src.sumOf { it.toDouble()*it }).coerceAtLeast(1.0).toFloat()
        for(i in src.indices) src[i]/=norm
        unit=src
        var sx=0f; var sy=0f; var sum=0f
        for(i in src.indices) {
            val m=src[i]
            sx+=m*(i%24);sy+=m*(i/24);sum+=m
        }
        sx/=sum.coerceAtLeast(.001f);sy/=sum.coerceAtLeast(.001f)
        var xy=0f;var yy=0f
        for(i in src.indices) {
            val y=i/24-sy
            xy+=src[i]*(i%24-sx)*y
            yy+=src[i]*y*y
        }
        val skew=(xy/yy.coerceAtLeast(.001f)).coerceIn(-.44f,.44f)
        // Sample only the descriptor at a compensated angle. Preserve source strokes.
        aligned=FloatArray(src.size) { i ->
            val x=(i%24+skew*(i/24-5.5f)).coerceIn(0f,23f)
            val a=i/24*24+x.toInt()
            src[a]+(src[i/24*24+min(23,x.toInt()+1)]-src[a])*(x-x.toInt())
        }
        for(y in 0..11) for(x in 0..23) {
            val i=y*24+x
            val dx=(if(x==23) 0f else aligned[i+1])-(if(x==0) 0f else aligned[i-1])
            val dy=(if(y==11) 0f else aligned[i+24])-(if(y==0) 0f else aligned[i-24])
            val bin=((y/4)*3+x/8)*4
            edges[bin+if(dx>0) 0 else 1]+=abs(dx)
            edges[bin+if(dy>0) 2 else 3]+=abs(dy)
        }
        for(values in listOf(aligned,edges)) {
            val length=sqrt(values.sumOf { it.toDouble()*it }).toFloat().coerceAtLeast(.0001f)
            for(i in values.indices) values[i]/=length
        }
    }

    fun distance(other:Shape):Float {
        val ratio=aspect/other.aspect
        if(ratio !in .6f..(1f/.6f) || mass<5 || other.mass<5) return Float.POSITIVE_INFINITY
        var dot=0f
        for(i in unit.indices) dot+=unit[i]*other.unit[i]
        // A small symmetric penalty keeps different proportions and pen
        // coverage relevant without requiring equal ink intensity.
        var straight=0f
        for(i in aligned.indices) straight+=aligned[i]*other.aligned[i]
        var direction=0f
        for(i in edges.indices) direction+=edges[i]*other.edges[i]
        return .82f*(1f-dot)+.18f*(1f-straight)+.06f*(1f-direction)+
            .15f*abs(ln(ratio))+.045f*abs(ln(mass.toFloat()/other.mass))
    }
}

class NoteMatch(p:HandwritingProfile) {
    private val known=(p.words.toList()+p.joins.toList()+p.glyphs.values.mapNotNull { samples ->
        samples.firstOrNull()?.let { it.char.toString() to samples }
    }).flatMap { (text,samples) ->
        samples.filter { it.usableSample && it.inkGrid.length==288 && it.inkGrid.all { c -> c in 'A'..'X' } }
            .map { Triple(text,it,Shape(it.inkGrid,it.cropDimensions())) }
    }
    // The renderer normalizes the same bitmap differently for a short letter and
    // an ascender. Resolve conflicting labels before that aspect filter can
    // artificially turn a tie into a confident match.
    private val disputed = known.groupBy { it.second.inkGrid }
        .filterValues { entries -> entries.any { it.first != entries.first().first } }.keys

    private data class Candidate(val label:String,val score:Float,val reference:Shape,val conflict:Boolean,val support:Int=1)

    private fun rank(tile:NoteLine,letterOnly:Boolean=false):List<Candidate> {
        val shape=Shape(tile.fingerprint(),Crop(tile.width.toFloat()/tile.height,tile.width,tile.height))
        val scores=mutableMapOf<String,Candidate>()
        for((label,g,reference) in known) {
            if(letterOnly && label.length!=1) continue
            val score=shape.distance(reference)
            if(!score.isFinite()) continue
            val previous=scores[label]
            val support=(previous?.support ?: 0)+if(score<.19f && g.inkGrid !in disputed) 1 else 0
            scores[label]=if(previous!=null && score>=previous.score) previous.copy(support=support)
                else Candidate(label,score,reference,g.inkGrid in disputed,support)
        }
        return scores.values.sortedBy { it.score }
    }

    internal fun direct(tile:NoteLine) = closest(rank(tile))
    internal fun topThree(tile:NoteLine) = rank(tile).take(3).map { it.label }

    private fun closest(ranked:List<Candidate>):String? {
        val best=ranked.firstOrNull() ?: return null
        val repeated=best.support>=2
        if(best.conflict || best.score>(if(repeated) .166f else .15f)) return null
        val other=ranked.getOrNull(1)
        if(other!=null) {
            // O and 0, upper/lower case pairs and similar digits deserve a wider margin.
            val mixed=best.label.equals(other.label,ignoreCase=true) ||
                best.label.first().isDigit()!=other.label.first().isDigit()
            if(mixed && (best.score>.12f || other.score-best.score<.10f)) return null
            if(other.score-best.score<(if(repeated) .043f else .05f)) return null
        }
        // Also compare in reverse: a reference close to a DIFFERENT saved
        // character is a poor witness for this sample, even with a clear winner.
        if(known.any { (label,_,shape) ->
                label!=best.label && best.reference.distance(shape)<best.score+(if(repeated) .04f else .055f)
            }) return null
        return best.label
    }

    /** An ambiguous match always requires manual review. Never insert one silently. */
    internal fun choices(line:NoteLine):List<String> {
        if(known.isEmpty()) return emptyList()
        val ranked=rank(line)
        val clear=recognize(line,ranked)
        if(clear!=null) return listOf(clear)
        // A second or third plausible shape helps manual review, even when
        // the nearest neighbour is too distant for a single recommendation.
        if(ranked.size<2 || ranked[0].score>.33f || ranked[1].score>.44f) return emptyList()
        val options=ranked.take(3).filterIndexed { i,c ->
            i<2 || c.score<.42f && c.score-ranked[1].score<.09f && !c.conflict && c.label.length==1
        }
        if(options.any { it.conflict || it.label.length!=1 }) return emptyList()
        return options.map { it.label }
    }

    fun suggest(line:NoteLine):String? = if(known.isEmpty()) null else recognize(line,rank(line))

    private fun recognize(line:NoteLine, ranked:List<Candidate>):String? {
        closest(ranked)?.let { return it }
        if(ranked.firstOrNull()?.conflict==true) return null
        val regions=line.regions()
        if(regions.size !in 1..30) return null
        return regions.map { region ->
            val tile=line.crop(region) ?: return null
            val same=tile.width==line.width && tile.height==line.height
            val match=if(same) null else closest(rank(tile))
            match ?: run {
                val parts=tile.separated()
                if(parts.size<2) return null
                parts.joinLetters() ?: return null
            }
        }.joinToString(" ")
    }

    private fun List<NoteLine>.joinLetters():String? {
        val label=map { closest(rank(it,true)) ?: return null }.joinToString("")
        // A whole word with contradictory labels still requires manual review.
        return label.takeIf { known.none { entry -> entry.first==label } }
    }
}
