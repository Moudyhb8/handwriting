package com.handscript.app.document.sample

import android.graphics.*
import android.net.Uri
import android.os.Bundle
import com.handscript.app.handwriting.model.*
import kotlinx.coroutines.*
import java.io.IOException
import kotlin.math.*

class NoteLimit:IOException()

/** One tightly cropped, transparent line. All column ranges are inclusive. */
class NoteLine(val page:Int,val width:Int,val height:Int,val alpha:ByteArray,val hint:String="",val hintSource:String="") {
    private val columns=IntArray(width).also { counts ->
        for(i in alpha.indices) if(alpha[i].toInt()!=0) counts[i%width]++
    }
    fun preview():Bitmap = Bitmap.createBitmap(IntArray(alpha.size) {
        (alpha[it].toInt() shl 24) or 0x18223d
    },width,height,Bitmap.Config.ARGB_8888)

    fun crop(columns:IntRange):NoteLine? {
        val x=columns.first.coerceAtLeast(0)
        val end=columns.last.coerceAtMost(width-1)
        if(x>end) return null
        var left=end
        var right=x
        var top=height
        var bottom=-1
        for(y in 0 until height) for(i in x..end) if(alpha[y*width+i].toInt()!=0) {
            left=min(left,i); right=max(right,i); top=min(top,y); bottom=max(bottom,y)
        }
        if(bottom-top<3 || right-left<1) return null
        val w=right-left+1
        val h=bottom-top+1
        return NoteLine(page,w,h,ByteArray(w*h) { alpha[(top+it/w)*width+left+it%w] })
    }

    private fun gaps(range:IntRange):List<IntRange> {
        val spaces=mutableListOf<IntRange>()
        var start=-1
        var ink=false
        for(x in range) {
            if(columns[x]==0) {
                if(ink && start<0) start=x
            } else {
                if(start>=0) spaces+=start until x
                start=-1
                ink=true
            }
        }
        return spaces.sortedByDescending { it.last-it.first }
    }

    fun regions(range:IntRange=columns.indices,count:Int?=null):List<IntRange> {
        val gaps=gaps(range)
        val cuts=when(count) {
            null -> gaps.takeWhile { it.last-it.first+1>=height*.32f }
            else -> if(count in 1..gaps.size+1) gaps.take(count-1) else return emptyList()
        }
        val points=listOf(range.first)+cuts.map { (it.first+it.last+1)/2 }.sorted()+listOf(range.last+1)
        return points.zipWithNext { a,b -> a until b }
    }

    fun separated():List<NoteLine> {
        val n=gaps(columns.indices).size+1
        if(n !in 2..MAX_FORM_LENGTH) return emptyList()
        val pieces=regions(count=n).mapNotNull { crop(it) }
        if(pieces.size!=n || pieces.any { it.height<height*.4f || it.width>height*1.35f }) return emptyList()
        return pieces
    }

    fun isolated(text:String):List<Pair<String,NoteLine>> {
        val pieces=separated()
        if(text.length!=pieces.size) return emptyList()
        return text.indices.map { text[it].toString() to pieces[it] }
    }

    // Only cut at actual empty columns. A fully joined form must be taught as a unit.
    fun connections(text:String):List<Pair<String,NoteLine>> {
        if(text.length<3 || isolated(text).isEmpty()) return emptyList()
        val spans=regions(count=text.length)
        return buildList {
            for(part in listOf("sch","ch","ei","st")) {
                var i=text.indexOf(part)
                while(i>=0 && text!=part) {
                    crop(spans[i].first..spans[i+part.lastIndex].last)?.let { add(part to it) }
                    i=text.indexOf(part,i+1)
                }
            }
        }
    }

    fun plausibleLetter():Boolean {
        val ink=alpha.count { (it.toInt() and 255)>70 }
        return height>=8 && width>=2 && width<=height*1.6f && ink>=12 &&
            ink<width*height*.95f && regions().size==1
    }

    fun sample(label:String):Glyph {
        require(validLabel(label))
        val g=Ink(alpha,0,0,width,height,Quality.OK).glyph(label.first())
        if(label.length==1) return g.copy(source="notes",inkGrid=fingerprint())
        val (k,baseline)=sampleDimensions(label,width.toFloat(),height.toFloat())
        val w=width*k
        val h=height*k
        return g.copy(width=w,height=h,advanceWidth=w+9f,baseline=baseline,
            boundingBox=BoundingBox(0f,0f,w,h),source="notes",inkGrid=fingerprint())
    }
}

object Notebook {
    fun lines(bitmap:Bitmap,page:Int):List<NoteLine> {
        val w=bitmap.width
        val h=bitmap.height
        val pixels=IntArray(w*h)
        bitmap.getPixels(pixels,0,w,0,0,w,h)
        val ink=ByteArray(w*h)
        val rows=IntArray(h)
        val cols=IntArray(w)
        for(i in pixels.indices) {
            val l=InkMask.light(pixels[i])
            if(l<155) {
                ink[i]=((180-l)*2).coerceAtMost(255).toByte()
                rows[i/w]++;cols[i%w]++
            }
        }
        // Suppress long notebook rules. Short horizontal strokes are retained.
        for(i in ink.indices) if(ink[i].toInt()!=0 && (rows[i/w]>w*.78f || cols[i%w]>h*.8f)) {
            ink[i]=0
        }
        val result=mutableListOf<NoteLine>()
        var start=-1
        var last=-1
        val bridge=max(3,h/180)
        fun finish() {
            if(start<0 || last-start<6 || last-start>h*.25f) return
            val row=NoteLine(page,w,last-start+1,ink.copyOfRange(start*w,(last+1)*w))
            val trimmed=row.crop(0 until w) ?: return
            if(trimmed.width>=5 && trimmed.alpha.count { it.toInt()!=0 }>20) result+=trimmed
        }
        for(y in rows.indices) {
            var n=0
            for(x in 0 until w) if(ink[y*w+x].toInt()!=0) n++
            if(n>=2) {
                if(start<0 || y-last>bridge) {
                    finish()
                    start=y
                }
                last=y
            }
        }
        finish()
        return result
    }

    suspend fun read(context:android.content.Context,input:PdfInput,uri:Uri,progress:(Int,Int)->Unit):List<NoteLine> =
        input.open(uri) { file,pdf ->
            if(pdf.pageCount>6) throw NoteLimit()
            suspend fun load(mode:Int) = try { PdfWorker.read(context,file,mode) }
                catch(_:IOException) { Bundle() }
            val paths=load(PdfWorker.INK)
            val text=load(PdfWorker.TEXT)
            val rows=mutableListOf<NoteLine>()
            repeat(pdf.pageCount) { i ->
                currentCoroutineContext().ensureActive()
                pdf.openPage(i).use { page ->
                    require(page.width in 50..3000 && page.height in 50..3000)
                    val scale=1800f/max(page.width,page.height)
                    val image=Bitmap.createBitmap((page.width*scale).roundToInt(),(page.height*scale).roundToInt(),Bitmap.Config.ARGB_8888)
                    try {
                        image.eraseColor(Color.WHITE)
                        val count=paths.getInt("$i")
                        if(count==0) page.render(image,null,null,android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        else {
                            val canvas=Canvas(image)
                            canvas.scale(scale,scale)
                            val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth=1.6f; strokeCap=Paint.Cap.ROUND }
                            repeat(count) path@ { n ->
                                val a=paths.getFloatArray("$i/$n") ?: return@path
                                for(k in 2 until a.size step 2) canvas.drawLine(a[k-2],a[k-1],a[k],a[k+1],pen)
                            }
                        }
                        val found=lines(image,i+1)
                        val labels=text.getString("$i").orEmpty().lines().map { it.trim() }.filter { it.isNotBlank() }
                        val embedded=labels.size==found.size
                        val hints=if(embedded) labels else if(found.isNotEmpty() && ScanReader.available)
                            ScanReader.suggest(image) else emptyList()
                        for((j,row) in found.withIndex()) {
                            val hint=if(hints.size==found.size) hints[j] else ""
                            rows+=NoteLine(row.page,row.width,row.height,row.alpha,hint.take(250),
                                if(hint.isBlank()) "" else if(embedded) "PDF" else "OCR")
                        }
                    } finally { image.recycle() }
                }
                progress(i+1,pdf.pageCount)
            }
            rows
        }
}
