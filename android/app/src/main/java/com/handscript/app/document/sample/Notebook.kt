package com.handscript.app.document.sample

import android.graphics.*
import android.net.Uri
import android.os.Bundle
import com.handscript.app.handwriting.model.*
import kotlinx.coroutines.*
import java.io.IOException
import kotlin.math.*

class NoteLimit:IOException()

internal enum class NoteIssue { CUT_STROKE, FAINT, SMALL, BLUR, WORD_GAPS }

/** One tightly cropped, transparent line. All column ranges are inclusive. */
class NoteLine(val page:Int,val width:Int,val height:Int,val alpha:ByteArray,val hint:String="",val hintSource:String="",
               val possibleSketch:Boolean=false) {
    private val columns=IntArray(width).also { counts ->
        for(i in alpha.indices) if(alpha[i].toInt()!=0) counts[i%width]++
    }

    /** A local review hint, independent of the source of the proposed text. */
    internal fun reviewIssue(range: IntRange, words: List<String>): NoteIssue? {
        fun splitsStroke(x: Int): Boolean {
            if (x !in 1 until width || columns[x-1] == 0 || columns[x] == 0) return false
            return (0 until height).any { y ->
                val i = y * width + x
                (alpha[i-1].toInt() and 255) > 70 && (alpha[i].toInt() and 255) > 70
            }
        }
        if (splitsStroke(range.first) || splitsStroke(range.last+1)) return NoteIssue.CUT_STROKE
        val selected = if (range == columns.indices) this else crop(range) ?: return NoteIssue.FAINT
        val visible = selected.alpha.count { (it.toInt() and 255) > 70 }
        if (visible < 12 || visible < selected.alpha.size * .009f) return NoteIssue.FAINT
        val flat = words.singleOrNull()?.singleOrNull() in listOf('-', '=', '≈')
        if (selected.height <= 16 && !flat && selected.width > selected.height * 2) return NoteIssue.SMALL
        if (selected.hasSoftEdges()) return NoteIssue.BLUR
        if (words.size >= 2) {
            val gaps = selected.gaps(selected.columns.indices)
            val last = gaps.getOrNull(words.size-2)?.count() ?: return NoteIssue.WORD_GAPS
            val next = gaps.getOrNull(words.size-1)?.count() ?: 0
            if (last < selected.height*.12f || last <= next*1.15f) return NoteIssue.WORD_GAPS
        }
        return null
    }

    /** Count transitions relative to local ink density so pale but sharp strokes stay usable.
     * Ignore the crop boundary, where the edge is missing by construction. */
    fun hasSoftEdges(): Boolean {
        var measured = 0
        var soft = 0
        fun measure(start: Int, step: Int, length: Int) {
            var peak = 0
            var slope = 0
            var lightest = 255
            var previous = alpha[start].toInt() and 255
            for (i in 0 until length) {
                val value = alpha[start + i * step].toInt() and 255
                peak = max(peak, value)
                lightest = min(lightest, value)
                slope = max(slope, abs(value - previous))
                previous = value
            }
            val range = peak - lightest
            if (range < 64) return
            measured++
            if (slope < range * .38f) soft++
        }
        for (x in 0 until width) measure(x, width, height)
        for (y in 0 until height) measure(y * width, 1, width)
        return measured >= 16 && soft >= measured * .7f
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

    /** Group a displaced dot with its stem only when there is one plausible
     * neighbour. Never split a continuous stroke to satisfy a proposed label. */
    private fun characterRanges(): List<IntRange> {
        data class Run(val xs: IntRange, val top: Int, val bottom: Int)
        val runs = mutableListOf<Run>()
        var start = -1
        var top = height
        var bottom = -1
        for (x in 0..width) {
            if (x < width && columns[x] != 0) {
                if (start < 0) start = x
                for (y in 0 until height) if (alpha[y*width+x].toInt()!=0) {
                    top = min(top,y)
                    bottom = max(bottom,y)
                }
            } else if (start >= 0) {
                runs += Run(start until x,top,bottom)
                start = -1
                top = height
                bottom = -1
            }
        }
        val grouped = runs.map { it.xs }.toMutableList()
        for ((i,dot) in runs.withIndex()) {
            if (dot.bottom > height*.32f || dot.bottom-dot.top+1 > height*.23f ||
                dot.xs.count() > height*.25f) continue
            val stem = listOf(i-1,i+1).singleOrNull { j ->
                val candidate = runs.getOrNull(j) ?: return@singleOrNull false
                val gap = max(dot.xs.first,candidate.xs.first) - min(dot.xs.last,candidate.xs.last) - 1
                gap <= height*.12f && candidate.top > dot.bottom &&
                    candidate.bottom-candidate.top+1 >= height*.45f
            } ?: continue
            grouped[stem] = min(grouped[stem].first,dot.xs.first)..max(grouped[stem].last,dot.xs.last)
            grouped[i] = IntRange.EMPTY
        }
        return grouped.filterNot { it.isEmpty() }
    }

    fun singleCandidates(): List<NoteLine> = if (possibleSketch) emptyList() else characterRanges().mapNotNull { range ->
        crop(range)?.takeIf { it.height >= height*.21f && it.plausibleLetter() }
    }

    /** A large uninterrupted side figure can bridge several handwriting lines.
     * Keep it available for manual review, outside automatic sample selection. */
    internal fun splitNotes(pageHeight: Int): List<NoteLine> {
        if (height < max(80,pageHeight/12)) return splitLines(pageHeight)
        val gap = gaps(columns.indices).firstOrNull()
        if (gap == null || gap.count() < height*.25f) return splitLines(pageHeight)
        val left = crop(0 until gap.first) ?: return splitLines(pageHeight)
        val right = crop(gap.last+1 until width) ?: return splitLines(pageHeight)
        fun solidHeight(row: NoteLine) = row.height >= height*.82f && row.width >= height*.45f &&
            (0 until row.height).all { y ->
                (0 until row.width).any { x -> row.alpha[y*row.width+x].toInt()!=0 }
            }
        val (figure,text) = when {
            solidHeight(left) -> left to right
            solidHeight(right) -> right to left
            else -> return splitLines(pageHeight)
        }
        val rows = text.splitLines(pageHeight)
        if (rows.size < 2 || rows.any { it.height > height*.42f || it.width < it.height*1.5f }) {
            return splitLines(pageHeight)
        }
        return rows + NoteLine(page,figure.width,figure.height,figure.alpha,possibleSketch=true)
    }

    internal fun wordRuns():List<NoteLine> {
        val spans=characterRanges()
        if(spans.size !in 2..MAX_FORM_LENGTH) return emptyList()
        return spans.map { crop(it) ?: return emptyList() }
    }

    fun separated():List<NoteLine> {
        val ranges=characterRanges()
        val n=ranges.size
        if(n !in 2..MAX_FORM_LENGTH) return emptyList()
        val pieces=ranges.mapNotNull { crop(it) }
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
        val spans=characterRanges()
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

    /** Letter proportions exclude wide radicals and horizontal operators. Use the
     * wider limits only when the user confirms a single mathematical symbol. */
    fun plausibleFor(label:String):Boolean {
        if (label.length!=1) return validLabel(label)
        if (label[0] !in MATH_SYMBOLS) return plausibleLetter()
        val flat=label[0] in "-=≈"
        if (width<2 || height<(if(flat) 4 else 8) || width>height*(if(flat) 12 else 3)) return false
        val ink=alpha.count { (it.toInt() and 255)>70 }
        return ink>=12 && (label=="-" || ink<width*height*.95f) && regions().size==1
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

// Ascenders and descenders from adjacent lines can overlap in the vertical projection.
// Assign connected strokes as units so a cut does not trim a loop or leave fragments.
internal fun NoteLine.splitLines(pageHeight: Int): List<NoteLine> {
    val distance = max(16, pageHeight / 34)
    if (height < distance * 2) return listOfNotNull(crop(0 until width))
    val density = IntArray(height)
    for (i in alpha.indices) if (alpha[i].toInt() != 0) density[i / width]++
    val radius = max(1, distance / 14)
    val weight = IntArray(height) { y ->
        (max(0, y-radius)..min(height-1, y+radius)).sumOf { density[it] }
    }
    val peaks = mutableListOf<Int>()
    for (y in weight.indices.sortedByDescending { weight[it] }) {
        if (weight[y] < max(8, width / 40) * (radius * 2 + 1)) break
        if (peaks.none { abs(it-y) < distance }) peaks += y
    }
    val cuts = peaks.sorted().zipWithNext().mapNotNull { (lo,hi) ->
        val valley = (lo+radius..hi-radius).minBy { weight[it] }
        valley.takeIf { weight[it] <= min(weight[lo],weight[hi]) * .24f }
    }
    if (cuts.isEmpty()) return listOfNotNull(crop(0 until width))
    val labels = IntArray(alpha.size) { -1 }
    val stack = IntArray(density.sum())
    val bands = IntArray(height) { y -> cuts.count { y >= it } }
    val top = IntArray(cuts.size+1) { height }
    val bottom = IntArray(cuts.size+1) { -1 }
    val counts = IntArray(cuts.size+1)
    for (start in alpha.indices) {
        if (alpha[start].toInt()==0 || labels[start]!=-1) continue
        counts.fill(0)
        var head=0
        var tail=1
        stack[0]=start
        labels[start]=-2
        while (head<tail) {
            val pos=stack[head++]
            val x=pos%width
            val y=pos/width
            counts[bands[y]]++
            for (ny in max(0,y-1)..min(height-1,y+1)) {
                for (nx in max(0,x-1)..min(width-1,x+1)) {
                    val next=ny*width+nx
                    if (labels[next]==-1 && alpha[next].toInt()!=0) {
                        stack[tail++]=next
                        labels[next]=-2
                    }
                }
            }
        }
        val band=counts.indices.maxBy { counts[it] }
        for (i in 0 until tail) {
            val pos=stack[i]
            labels[pos]=band
            top[band]=min(top[band],pos/width)
            bottom[band]=max(bottom[band],pos/width)
        }
    }
    return top.indices.mapNotNull { band ->
        val h=bottom[band]-top[band]+1
        if (h<6) return@mapNotNull null
        val data=ByteArray(h*width) { i ->
            val pos=top[band]*width+i
            if (labels[pos]==band) alpha[pos] else 0
        }
        NoteLine(page,width,h,data).crop(0 until width)
    }
}

object Notebook {
    fun lines(bitmap:Bitmap,page:Int,prepareOcr:Boolean=false,deskewed:Boolean=false):List<NoteLine> {
        val w=bitmap.width
        val h=bitmap.height
        val pixels=IntArray(w*h)
        bitmap.getPixels(pixels,0,w,0,0,w,h)
        val ink=NoteInk.extract(pixels,w,h,deskewed)
        if (prepareOcr) {
            // Reuse the private rendering buffer for on-device OCR. Keep the source PDF intact.
            for (i in ink.indices) {
                val gray=255-(ink[i].toInt() and 255)
                pixels[i]=Color.rgb(gray,gray,gray)
            }
            bitmap.setPixels(pixels,0,w,0,0,w,h)
        }
        val result=mutableListOf<NoteLine>()
        var start=-1
        var last=-1
        val bridge=max(3,h/180)
        fun finish() {
            if(start<0 || last-start<6) return
            val row=NoteLine(page,w,last-start+1,ink.copyOfRange(start*w,(last+1)*w))
            for (piece in row.splitNotes(h)) {
                if (piece.height <= h * .25f && piece.width >= 5 &&
                    piece.alpha.count { it.toInt()!=0 } > 20) result += piece
            }
        }
        for(y in 0 until h) {
            var n=0
            for(x in 0 until w) if(ink[y*w+x].toInt()!=0) n++
            if(n>=2) {
                if(start<0 || y-last-1>bridge) {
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
                        // Taps alone must not replace the underlying scan with a few dots.
                        val vectorInk=(0 until count).any { (paths.getFloatArray("$i/$it")?.size ?: 0) >= 4 }
                        if(!vectorInk) page.render(image,null,null,android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        else {
                            val canvas=Canvas(image)
                            canvas.scale(scale,scale)
                            val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth=1.6f; strokeCap=Paint.Cap.ROUND }
                            repeat(count) path@ { n ->
                                val a=paths.getFloatArray("$i/$n") ?: return@path
                                if (a.size == 2) canvas.drawPoint(a[0], a[1], pen)
                                for(k in 2 until a.size step 2) canvas.drawLine(a[k-2],a[k-1],a[k],a[k+1],pen)
                            }
                        }
                        val deskewed = !vectorInk &&
                            (NotePerspective.rectify(image) || NoteAlignment.straighten(image))
                        val found = lines(image, i+1, prepareOcr=ScanReader.available, deskewed=deskewed)
                        val labels=text.getString("$i").orEmpty().lines().map { it.trim() }.filter { it.isNotBlank() }
                        val textRows=found.filterNot { it.possibleSketch }
                        val embedded=labels.size==textRows.size
                        val hints=if(embedded) labels else if(textRows.isNotEmpty() && ScanReader.available)
                            ScanReader.suggest(image) else emptyList()
                        for((j,row) in textRows.withIndex()) {
                            val hint=if(hints.size==textRows.size) hints[j] else ""
                            rows+=NoteLine(row.page,row.width,row.height,row.alpha,hint.take(250),
                                if(hint.isBlank()) "" else if(embedded) "PDF" else "OCR")
                        }
                        rows += found.filter { it.possibleSketch }
                    } finally { image.recycle() }
                }
                progress(i+1,pdf.pageCount)
            }
            rows
        }
}
