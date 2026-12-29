package com.handscript.app.handwriting.model

import java.io.InputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Portable, bounded centre lines. Coordinates are in hundredths of cap height. */
@Serializable
private data class TraceForm(val label:String, val sample:Int, val estimated:Boolean,
    val word:String, val index:Int, val baseline:Float, val strokes:List<List<Float>>)

@Serializable
private data class TraceFile(val format:String, val name:String, val pen:Float,
    val slant:Float, val gap:Float, val space:Float, val forms:List<TraceForm>)

val Glyph.traced get()=source=="trace" || source=="trace-estimate"
val Glyph.centreLine get()=traced || source=="style-estimate" || form=="scan-centerline"

object TraceProfile {
    fun read(input:InputStream):HandwritingProfile {
        val bytes=java.io.ByteArrayOutputStream()
        val block=ByteArray(8192)
        while(true) {
            val n=input.read(block)
            if(n<0) break
            require(bytes.size()+n<=1_048_576)
            bytes.write(block,0,n)
        }
        val data=Json.decodeFromString(TraceFile.serializer(),bytes.toByteArray().decodeToString(throwOnInvalidSequence=true))
        require(data.format=="handwriting/1" && data.name.isNotBlank() && data.name.length<=60 &&
            data.name.none { it.isISOControl() } && data.forms.size in 1..512)
        require(data.pen in 4f..13f && data.slant in -35f..35f && data.gap in 3f..16f && data.space in 25f..80f)
        // Never accept a file path, profile ID, revision or opaque image from a portable file.
        var p=HandwritingProfile.create(data.name).copy(strokeThickness=data.pen,
            writingAngleDegrees=data.slant,letterSpacing=data.gap,wordSpacing=data.space)
        var budget=30000
        for((i,form) in data.forms.withIndex()) {
            val label=form.label
            require(validLabel(label) && form.word.length<=64 && form.index in form.word.indices &&
                form.word.startsWith(label,form.index) && form.baseline in -30f..150f)
            require(form.strokes.size in 1..32 && form.sample>=0 && (form.estimated || form.sample>0))
            // A tap is one (x, y, pressure) triple. Keep dots next to a real
            // stroke without allowing a sequence of isolated taps as a letter.
            require(form.strokes.any { it.size >= 6 })
            val strokes=form.strokes.mapIndexed { n,values ->
                require(values.size in 3..1800 && values.size%3==0)
                budget-=values.size/3
                require(budget>=0)
                Stroke(values.chunked(3).mapIndexed { j,(x,y,pressure) ->
                    require(x in -20f..2400f && y in -60f..180f && pressure in .6f..1.4f)
                    StrokePoint(x,y,j.toLong(),pressure)
                },n)
            }
            val b=BoundingBox.fromStrokes(strokes)
            require(b.width in 0f..(135f*label.length) && b.height in 1f..165f)
            val ch=label.first()
            val width=b.width.coerceAtLeast(.5f)
            val g=Glyph(Glyph.idFor(ch),ch.code,strokes.map { it.transformed(1f,1f,-b.minX,-b.minY) },
                BoundingBox(0f,0f,width,b.height),form.baseline-b.minY,width,b.height,
                width+data.pen+data.gap,data.pen/2,data.pen/2+data.gap,
                strokeThickness=data.pen,variantId="trace-${form.sample}-$i",
                source=if(form.estimated) "trace-estimate" else "trace").inWord(form.word,form.index)
            if(form.estimated) {
                require(label.length==1 && !p.hasCharacter(ch) && label !in p.approximations)
                p=p.copy(approximations=p.approximations+(label to g))
            } else {
                require(label !in p.approximations)
                require((if(label.length>1) p.joins[label].orEmpty() else p.variantsFor(ch)).size<5)
                p=p.learn(label,g,part=label.length>1)
            }
        }
        require(p.glyphs.isNotEmpty())
        return p
    }
}
