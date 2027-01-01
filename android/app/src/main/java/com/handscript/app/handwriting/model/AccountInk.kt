package com.handscript.app.handwriting.model

import com.handscript.app.document.pdf.OpticalInk
import com.handscript.app.document.sample.CompactSheet
import java.util.Base64
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.atan
import kotlin.math.tan

/** Matches Apple's InkSnapshot v1. The wire object has no file names, bitmap data or device IDs. */
@Serializable
internal data class AccountInk(
    val version: Int, val slant: Float, val gap: Float, val space: Float,
    val forms: Map<String,List<Form>>
) {
    @Serializable data class Point(val x:Float,val y:Float,val pressure:Float)
    @Serializable data class Form(val width:Float,val height:Float,val baseline:Float,val pen:Float,
                                  val estimated:Boolean,val strokes:List<List<Point>>)

    private fun validate() {
        require(version == 1 && slant in -1f..1f && gap in 3f..16f && space in 25f..80f)
        require(forms.size in 1..512)
        var budget = 60_000
        for ((key, group) in forms) {
            val sheetLabel=key.length==1 && key.first() in CompactSheet.alphabet
            require((sheetLabel || validLabel(key)) && group.size in 1..5)
            for (g in group) {
                require(g.width in .01f..4000f && g.height in .01f..450f && g.baseline in -450f..450f)
                require(g.pen in 4f..13f && g.strokes.size in 1..128)
                for (line in g.strokes) {
                    budget -= line.size
                    require(budget >= 0 && line.isNotEmpty())
                    require(line.all { it.x in -100f..4100f && it.y in -100f..500f && it.pressure in 0f..3f })
                }
            }
        }
    }

    fun encode():String {
        validate()
        val data=Json.encodeToString(serializer(),this).encodeToByteArray()
        require(data.size <= 1_572_864)
        return Base64.getEncoder().encodeToString(data)
    }

    fun profile(id:String, title:String, revision:Long):HandwritingProfile {
        validate()
        require(UUID.fromString(id).toString()==id && title.isNotBlank() && title.length<=120 && revision>0)
        val letters=mutableMapOf<String,List<Glyph>>()
        val words=mutableMapOf<String,List<Glyph>>()
        val estimates=mutableMapOf<String,Glyph>()
        for ((label,group) in forms) {
            val ch=label.first()
            val key=Glyph.idFor(ch)
            val converted=group.mapIndexed { index, g ->
                val strokes=g.strokes.mapIndexed { n, points ->
                    Stroke(points.mapIndexed { j, v -> StrokePoint(v.x,v.y,j.toLong(),v.pressure) },n)
                }
                Glyph(key,ch.code,strokes,BoundingBox(0f,0f,g.width,g.height),g.baseline,g.width,g.height,
                    g.width+g.pen+gap,g.pen/2,g.pen/2+gap,strokeThickness=g.pen,variantId="account-$label-$index",
                    source=if (g.estimated) "trace-estimate" else "trace")
            }
            val real=converted.filter { it.origin == Origin.SAMPLE }
            if (label.length>1) {
                if (real.isNotEmpty()) words[label]=real
            } else if (real.isNotEmpty()) letters[key]=real
            else estimates[label]=converted.first()
        }
        return HandwritingProfile.create(title,id).copy(revision=revision, glyphs=letters,words=words,
            approximations=estimates,letterSpacing=gap,wordSpacing=space,
            writingAngleDegrees=Math.toDegrees(atan(slant.toDouble())).toFloat())
    }

    companion object {
        fun decode(payload:String):AccountInk {
            require(payload.length in 4..2_097_152)
            val data=Base64.getDecoder().decode(payload).decodeToString(throwOnInvalidSequence=true)
            return Json.decodeFromString(serializer(),data).also { it.validate() }
        }

        fun from(profile:HandwritingProfile):AccountInk {
            val ink=OpticalInk.prepare(profile,personal=true)
            val groups=linkedMapOf<String,List<Form>>()
            fun add(key:String, glyphs:List<Glyph>) {
                val forms=glyphs.filter { !it.isFallback && it.quality=="OK" }.take(5).map { g ->
                    require(g.maskPng==null && g.strokes.isNotEmpty())
                    Form(g.width,g.height,g.baseline,g.strokeThickness.coerceIn(4f,13f),g.origin==Origin.ESTIMATE,
                        g.strokes.map { stroke -> stroke.points.map { Point(it.x,it.y,it.pressure) } })
                }
                if (forms.isNotEmpty()) groups[key]=forms
            }
            ink.glyphs.values.forEach { group -> group.firstOrNull()?.let { add(it.char.toString(),group) } }
            ink.words.forEach { (key,group) -> add(key,group) }
            ink.joins.forEach { (key,group) -> if (key !in groups) add(key,group) }
            // The renderer also generates | and * on demand. They have no template
            // slots in either app and are never user samples in this map.
            ink.approximations.forEach { (key,g) ->
                if (key !in groups && key !in setOf("|","*") && g.strokes.isNotEmpty() && g.maskPng==null)
                    add(key,listOf(g))
            }
            return AccountInk(1,tan(Math.toRadians(ink.writingAngleDegrees.toDouble())).toFloat().coerceIn(-1f,1f),
                ink.letterSpacing.coerceIn(3f,16f), ink.wordSpacing.coerceIn(25f,80f),groups)
        }
    }
}
