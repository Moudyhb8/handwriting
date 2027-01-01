package com.handscript.app.handwriting.render

import com.handscript.app.handwriting.model.*
import kotlin.math.*
import kotlin.random.Random

/** Relative to one em. A pose is small, stable and does not change the stored sample. */
data class Pose(val width: Float=1f, val height: Float=1f, val shift: Float=0f,
                val shear: Float=0f, val degrees: Float=0f, val spacing: Float=0f)

class NaturalWriting(profile: HandwritingProfile, level: Float) {
    // Median absolute relative width deviation, only within the same character.
    private val spread=profile.glyphs.values.asSequence().filter { it.size>=2 && it.first().char.isLetter() }
        .map { variants ->
            val mean=variants.map { it.width }.average().toFloat().coerceAtLeast(1f)
            variants.sumOf { abs(it.width/mean-1f).toDouble() }.toFloat()/variants.size
        }.sorted().toList()
    private val amount=level.coerceIn(0f,1f)
    val widthRange = if (spread.isEmpty()) .043f else spread[spread.size/2].coerceIn(.02f,.06f)
    private var lastChar=-1
    private var lastVariant=""
    private var lastPos=-2

    fun startParagraph() { lastPos=-2 }
    fun startExercise() {
        lastChar=-1
        lastVariant=""
        lastPos=-2
        recent.clear()
    }

    private val recent = mutableMapOf<Int, ArrayDeque<String>>()

    fun contour(g:Glyph, seed:Long, offset:Int):Glyph {
        if(amount<=0 || !g.centreLine || !g.char.isLetterOrDigit() || g.maskPng!=null || g.strokes.isEmpty()) return g
        val random=Random(seed xor (offset.toLong() * -7046029254386353131L))
        fun swing()=(random.nextFloat()*2f-1f)*amount
        val arch=swing(); val entry=swing(); val axis=swing(); val shoulder=swing(); val foot=swing()
        val strokes=g.strokes.map { stroke -> stroke.copy(points=stroke.points.map { p ->
            val x=(p.x/g.width.coerceAtLeast(1f)).coerceIn(0f,1f)
            val y=(p.y/g.height.coerceAtLeast(1f)).coerceIn(0f,1f)
            val waist=sin(Math.PI*y).toFloat()
            val middle=sin(Math.PI*x).toFloat()
            val bend = axis*.051f*waist + entry*.064f*(.5f-y)*middle +
                shoulder*.048f*x*x*y + foot*.053f*(2*x-1)*waist
            val lift = arch*.057f*middle*(1f-y)+shoulder*.038f*sin(2*Math.PI*x).toFloat()*waist
            p.copy(x=p.x+g.width*bend.coerceIn(-.11f,.11f),
                y=p.y+g.height*lift.coerceIn(-.09f,.09f))
        }) }
        return g.copy(strokes=strokes,variantId=g.variantId+"@"+seed.toString(36)+"."+offset)
    }

    fun select(options: List<Glyph>, key: Long, pos: Int): Glyph {
        val history=recent.getOrPut(options.first().unicode) { ArrayDeque() }
        val rng=Random(key xor (pos.toLong()*7919L))
        val alternating=history.size>=3 && history.last()==history[history.lastIndex-2]
        val repeatAllowed=options.size==2 && alternating && rng.nextBoolean() && lastPos+1!=pos
        // Always excluding the last two out of three forces an ABCABC cycle.
        val avoid=history.takeLast(if (options.size >= 4) 2 else 1)
        val candidates=if(repeatAllowed) options else options.filter { it.variantId !in avoid }.ifEmpty { options }
        var index=options.indexOf(candidates[Random(key xor pos.toLong()).nextInt(candidates.size)])
        if (amount>0 && lastPos+1==pos && options.first().unicode==lastChar && options[index].variantId==lastVariant)
            index=(index+1)%options.size
        history.addLast(options[index].variantId)
        while(history.size>3) history.removeFirst()
        lastPos=pos
        lastChar=options.first().unicode
        lastVariant=options[index].variantId
        return options[index]
    }

    private val baselineMotion=profile.stylePreferences.enableBaselineJitter
    private val spacingMotion=profile.stylePreferences.enablePositionJitter

    // Two slow, seeded components. Adjacent letters share their phase and move together.
    fun rhythm(key:Long,line:Int,word:Int,pos:Int):Pose {
        if(amount==0f) return Pose()
        val row=Random(key xor (line.toLong()*0x45d9f3bL)).nextFloat()*6.283185f
        val beat=Random(key xor (word.toLong()*-7046029254386353131L)).nextFloat()*6.283185f
        val phase=row+(pos-line)*.17f
        val hand=beat+(pos-word)*.39f
        val pace=amount*(.6f*sin(phase)+.4f*sin(hand))
        val lean=amount*(.65f*cos(phase)+.35f*cos(hand))
        return Pose(width=1f+pace*widthRange,height=1f+lean*.025f,
            shift=if(baselineMotion) pace*.020f else 0f,
            shear=lean*.04f,spacing=if(spacingMotion) pace*.022f else 0f)
    }

    fun controlled(options:com.handscript.app.data.model.WritingOptions,key:Long,line:Int,word:Int,pos:Int):Pose {
        val drift=if(options.moving) rhythm(key,line,word,pos) else Pose()
        val tilt=if(options.tilt) (Random(key xor (pos*7919L)).nextFloat()-.5f)*.125f else 0f
        val variation=if(options.rotating) amount*(Random(key xor (pos*9619L)).nextFloat()-.5f) else 0f
        return drift.copy(width=drift.width+variation*.045f,height=drift.height+variation*.035f,
            shear=drift.shear+tilt)
    }

    fun pose(ch: Char, key: Long, word: Int, pos: Int): Pose {
        if (amount==0f || !ch.isLetter() || ch in "πθ∆αβγ") return Pose()
        val r=Random(key xor (pos.toLong()*-7046029254386353131L))
        fun noise()=(r.nextFloat()-r.nextFloat())*amount
        val rhythm=(Random(key xor (word.toLong()*0x45d9f3bL)).nextFloat()-.5f)*amount
        return Pose(1f+noise()*widthRange,1f+noise()*.036f,
            noise()*.022f+rhythm*.012f,noise()*.044f+rhythm*.047f,
            noise()*1.7f+rhythm*.5f,noise()*.032f)
    }
}
