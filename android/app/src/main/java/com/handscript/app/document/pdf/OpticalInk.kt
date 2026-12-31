package com.handscript.app.document.pdf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.inkStyle
import kotlin.math.*

/** Render copies only. Never change a stored sample, its provenance or its revision. */
internal object OpticalInk {
    /** A zero with a torn outline can read as a different digit. Check for
     * enclosed paper before choosing between available samples. */
    internal fun hasCounter(ink: Ink): Boolean = counterArea(ink) >= max(4,ink.width*ink.height/20)

    private fun counterArea(ink: Ink): Int {
        val w = ink.width
        val h = ink.height
        if (w<3 || h<3 || ink.alpha.size>180000) return 0
        val outside = BooleanArray(ink.alpha.size)
        val queue = IntArray(ink.alpha.size)
        var head = 0
        var tail = 0
        fun visit(p: Int) {
            if (!outside[p] && (ink.alpha[p].toInt() and 255)<92) {
                outside[p]=true
                queue[tail++]=p
            }
        }
        for (x in 0 until w) { visit(x); visit((h-1)*w+x) }
        for (y in 0 until h) { visit(y*w); visit(y*w+w-1) }
        while (head<tail) {
            val p=queue[head++]
            if (p%w>0) visit(p-1)
            if (p%w<w-1) visit(p+1)
            if (p>=w) visit(p-w)
            if (p+w<w*h) visit(p+w)
        }
        return ink.alpha.indices.count { !outside[it] && (ink.alpha[it].toInt() and 255)<92 }
    }

    // Tiny flecks on scanned crops otherwise become full pen taps and enlarge
    // the measured bounds. Leave punctuation and possible diacritics intact.
    private fun clearSpecks(pixels: IntArray, w: Int, h: Int) {
        if (w*h !in 100..180000) return
        val seen = BooleanArray(pixels.size)
        val queue = IntArray(pixels.size)
        val minArea = (pixels.count { it ushr 24 > 12 } / 50).coerceIn(2,8)
        for (start in pixels.indices) {
            if (seen[start] || pixels[start] ushr 24 <= 12) continue
            var head = 0
            var tail = 1
            queue[0] = start
            seen[start] = true
            while (head<tail) {
                val p = queue[head++]
                val x = p%w
                val y = p/w
                for (j in max(0,y-1)..min(h-1,y+1)) for (i in max(0,x-1)..min(w-1,x+1)) {
                    val next=j*w+i
                    if (!seen[next] && pixels[next] ushr 24 > 12) {
                        seen[next]=true
                        queue[tail++]=next
                    }
                }
            }
            if (tail < minArea) for (i in 0 until tail) pixels[queue[i]]=0
        }
    }

    private data class Tile(val ink:Ink,val weight:Float,val metrics:InkMetrics,val width:Float,val trimmed:Boolean)

    private fun read(g:Glyph):Tile? {
        val raw=g.maskPng ?: return null
        val bytes=Base64.decode(raw,Base64.DEFAULT)
        val image=BitmapFactory.decodeByteArray(bytes,0,bytes.size) ?: return null
        val w=image.width
        val h=image.height
        val pixels=IntArray(w*h)
        image.getPixels(pixels,0,w,0,0,w,h)
        image.recycle()
        if (g.source=="notes" && g.char in "abcdefghklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789") {
            clearSpecks(pixels,w,h)
        }
        var left=w
        var right=-1
        var top=h
        var bottom=-1
        for(i in pixels.indices) if((pixels[i] ushr 24)>12) {
            left=min(left,i%w); right=max(right,i%w)
            top=min(top,i/w); bottom=max(bottom,i/w)
        }
        if(right<left) return null
        val width=right-left+1
        val height=bottom-top+1
        val alpha=ByteArray(width*height) { (pixels[(top+it/width)*w+left+it%width] ushr 24).toByte() }
        val tile=Ink(alpha,0,0,width,height,Quality.OK)
        val ch=g.char
        var metrics=inkMetrics(ch)
        // Align the body of a dotted letter, not the top of its dots, with its peers.
        if(ch in "ijäöüÄÖÜ") {
            val cut=(height/2 downTo 1).firstOrNull { y ->
                (0 until width).none { x -> (alpha[y*width+x].toInt() and 255)>24 }
            }
            if(cut!=null) {
                val body=if(ch in "ÄÖÜ") 100f else if(ch=='j') 102f else 74f
                val full=body*height/(height-cut-1).coerceAtLeast(1)
                val size=full.coerceIn(body+14f,body+48f)
                metrics=InkMetrics(size,if(ch=='j') size-28f else size)
            }
        }
        // Estimate the pen width from alpha area and boundary length in normalized units.
        val normalizedWidth=opticalWidth(ch,g.width*width/w*metrics.height/(g.height*height/h))
        val sx=normalizedWidth/width
        val sy=metrics.height/height
        var area=0.0
        var perimeter=0.0
        for(i in alpha.indices) {
            val a=alpha[i].toInt() and 255
            val x=i%width
            area+=a
            val leftAlpha=if(x==0) 0 else alpha[i-1].toInt() and 255
            val topAlpha=if(i<width) 0 else alpha[i-width].toInt() and 255
            perimeter+=sy*(abs(a-leftAlpha)+if(x==width-1) a else 0)
            perimeter+=sx*(abs(a-topAlpha)+if(i>=alpha.size-width) a else 0)
        }
        val weight=(2*area*sx*sy/perimeter).toFloat()
        return Tile(tile,weight,metrics,normalizedWidth,w!=width || h!=height)
    }

    // One fractional edge pixel at most. Do not join opposed edges or erase a fine stroke.
    private fun balance(tile:Tile,target:Float):Ink {
        val ink=tile.ink
        val delta=target-tile.weight
        if(abs(delta)<target*.14f || ink.height<10 || ink.width<4) return ink
        val limit=if(ink.height<24 && delta<0) .45f else .72f
        val strength=(abs(delta)*ink.height/tile.metrics.height*.5f).coerceAtMost(limit)
        val w=ink.width
        fun at(i:Int)=ink.alpha[i].toInt() and 255
        return ink.copy(alpha=ByteArray(ink.alpha.size) { i ->
            val x=i%w
            val v=at(i)
            val a=if(x>0) at(i-1) else 0
            val b=if(x<w-1) at(i+1) else 0
            val c=if(i>=w) at(i-w) else 0
            val e=if(i<ink.alpha.size-w) at(i+w) else 0
            val across=min(a,b)
            val along=min(c,e)
            val next=if(delta>0) {
                if(max(across,along)>128 && v<80) v else max(v,max(max(a,b),max(c,e)))
            } else {
                if(max(a,b)<80 || max(c,e)<80) v else min(v,min(across,along))
            }
            (v+(next-v)*strength).roundToInt().toByte()
        })
    }

    // PDF viewers can display each source pixel as a square at high zoom. Reconstruct only
    // small note contours at subpixel resolution, keeping their original optical bounds.
    private fun refine(ink:Ink,personal:Boolean):Ink {
        if(ink.height>=(if(personal) 54 else 32) || ink.width>64) return ink
        val factor=if(ink.height>=32) 2 else 4
        val w=ink.width*factor
        val h=ink.height*factor
        fun alpha(x:Int,y:Int)=(ink.alpha[y*ink.width+x].toInt() and 255)/255f
        val pixels=ByteArray(w*h) { i ->
            val x=((i%w+.5f)/factor-.5f).coerceIn(0f,ink.width-1f)
            val y=((i/w+.5f)/factor-.5f).coerceIn(0f,ink.height-1f)
            val left=x.toInt()
            val right=min(left+1,ink.width-1)
            val top=y.toInt()
            val bottom=min(top+1,ink.height-1)
            val dx=x-left
            val dy=y-top
            val upper=alpha(left,top)*(1-dx)+alpha(right,top)*dx
            val lower=alpha(left,bottom)*(1-dx)+alpha(right,bottom)*dx
            val a=upper*(1-dy)+lower*dy
            // A monotone contrast curve retains partially transparent hairlines.
            (255f*a*(.25f+.75f*a*(3f-2f*a))).roundToInt().toByte()
        }
        return ink.copy(width=w,height=h,alpha=pixels)
    }

    // Scans carry no measured pen order. Vary only the fractional edge coverage locally.
    private fun flow(ink:Ink):Ink {
        val w=ink.width
        val h=ink.height
        if(w<3 || h<5) return ink
        fun alpha(i:Int)=ink.alpha[i].toInt() and 255
        return ink.copy(alpha=ByteArray(w*h) { i ->
            val x=i%w
            val y=i/w
            val a=alpha(i)
            if(x==0 || y==0 || x==w-1 || y==h-1) ink.alpha[i] else {
                val side=min(alpha(i-1),alpha(i+1))
                val vertical=min(alpha(i-w),alpha(i+w))
                val high=max(max(alpha(i-1),alpha(i+1)),max(alpha(i-w),alpha(i+w)))
                val delta=.19f*sin((x*5f+y*8f)/h)+.08f*cos((y*4f-x*11f)/h)
                val target=when {
                    delta>0 && max(side,vertical)<110 -> high
                    delta<0 && max(side,vertical)>128 -> min(side,vertical)
                    else -> a
                }
                (a+abs(delta)*(target-a)).roundToInt().toByte()
            }
        })
    }

    fun prepare(profile:HandwritingProfile,personal:Boolean=false,inkflow:Boolean=false):HandwritingProfile {
        val tiles=mutableMapOf<String,Tile>()
        val all=profile.glyphs.values.flatten()+profile.approximations.values
        for(g in all) if(g.char.isLetterOrDigit() || g.char in ".,:;„“”") {
            if(g.char in CompactSheet.MORE || g.char in CompactSheet.OPERATORS) continue
            read(g)?.let { tiles[g.variantId]=it }
        }
        val weights=all.filter { it.usableSample && it.char.isLetterOrDigit() }
            .mapNotNull { tiles[it.variantId]?.weight }.sorted()
        val skeletons=mutableMapOf<String,List<Stroke>>()
        // Measure cross sections normal to the skeleton in final cap-height units.
        val diameters=all.filter { personal && it.usableSample && it.char.isLetterOrDigit() }.mapNotNull { g ->
            val t=tiles[g.variantId] ?: return@mapNotNull null
            val sized=g.copy(width=t.width,height=t.metrics.height)
            val strokes=sampleSkeleton(t.ink.alpha,t.ink.width,t.ink.height,sized)
            skeletons[g.variantId]=strokes
            val widths=mutableListOf<Float>()
            for(stroke in strokes) {
                val pts=stroke.points
                for(i in 3 until pts.size-3 step 3) {
                    val dx=pts[i+2].x-pts[i-2].x
                    val dy=pts[i+2].y-pts[i-2].y
                    val length=hypot(dx,dy)
                    if(length<1f) continue
                    fun radius(sign:Int):Float {
                        var r=0f
                        while(r<16f) {
                            val x=floor((pts[i].x+sign*r*dy/length)*t.ink.width/sized.width).toInt()
                            val y=floor((pts[i].y-sign*r*dx/length)*t.ink.height/sized.height).toInt()
                            if(x !in 0 until t.ink.width || y !in 0 until t.ink.height ||
                                (t.ink.alpha[y*t.ink.width+x].toInt() and 255)<128) break
                            r+=.4f
                        }
                        return r
                    }
                    val a=radius(-1); val b=radius(1)
                    if(min(a,b)>1f && max(a,b)<min(a,b)*2.5f) widths+=a+b
                }
            }
            widths.sorted().let { it.getOrNull(it.size/2) }
        }.sorted()
        val target=(diameters.getOrNull(diameters.size/2) ?: weights.getOrNull(weights.size/2) ?: 7f).coerceIn(5f,11f)
        // Only compare like-sized notebook crops. Printed guide cells and draft outlines
        // have unrelated coordinate systems and must not affect these proportions.
        val notes=all.filter { it.usableSample && it.source=="notes" }
        fun medianHeight(chars:String):Float? {
            val heights=notes.filter { it.char in chars }.mapNotNull { tiles[it.variantId]?.ink?.height }.sorted()
            return if(heights.size<3) null else heights[heights.size/2].toFloat()
        }
        val body=medianHeight("acemnorsuvwxz")
        val tall=medianHeight("bdfhkl")
        val xHeight=if(body!=null && tall!=null && body/tall in .42f.. .93f)
            (100f*body/tall).coerceIn(61f,79f) else 74f
        // Estimate the lean from the isolated upper stems of notebook ascenders.
        val stems = notes.filter { it.char in "bdhlt" }.mapNotNull { glyph ->
            val ink = tiles[glyph.variantId]?.ink ?: return@mapNotNull null
            val centers = (ink.height / 8 until ink.height / 2).mapNotNull { row ->
                var mass = 0.0
                var moment = 0.0
                for (col in 0 until ink.width) {
                    val alpha = ink.alpha[row * ink.width + col].toInt() and 255
                    mass += alpha
                    moment += alpha * col
                }
                if (mass > 0) row to moment / mass else null
            }
            if (centers.size < 4) return@mapNotNull null
            val mid = centers.map { it.first }.average()
            val slope = -centers.sumOf { (row, x) -> (row - mid) * x } /
                centers.sumOf { (row, _) -> (row - mid) * (row - mid) }
            slope.toFloat().coerceIn(-.5f, .5f)
        }.sorted()
        val storedSlant = profile.inkStyle().slant
        val lean = if (stems.size >= 3) stems[stems.size / 2] else null
        fun adjusted(g:Glyph):Glyph {
            if (personal && g.centreLine && g.origin == Origin.ESTIMATE && g.maskPng == null && weights.isNotEmpty()) {
                val pen = g.copy(strokeThickness = target)
                if (lean == null || !g.char.isLetter() || g.source != "style-estimate") return pen
                val delta = lean - storedSlant
                val tilted = g.strokes.map { stroke -> stroke.copy(points = stroke.points.map {
                    it.copy(x = it.x + (g.baseline - it.y) * delta)
                }) }
                val box = BoundingBox.fromStrokes(tilted)
                return pen.copy(strokes = tilted.map { it.transformed(1f, 1f, -box.minX, 0f) },
                    width = box.width, advanceWidth = box.width + g.leftBearing + g.rightBearing,
                    boundingBox = BoundingBox(0f, box.minY, box.width, box.maxY))
            }
            if(g.centreLine) return g // Already normalized, including dots, punctuation and descenders.
            if(g.maskPng==null && g.strokes.isNotEmpty() && (g.char.isLetterOrDigit() || g.char in ".,:;„“”")
                && g.char !in CompactSheet.MORE && g.char !in CompactSheet.OPERATORS) {
                val box=BoundingBox.fromStrokes(g.strokes)
                if(box.height<1f) return g
                val m=inkMetrics(g.char)
                val sy=(m.height-5.6f)/box.height
                val w=opticalWidth(g.char,box.width*sy)
                val sx=w/box.width.coerceAtLeast(1f)
                return g.copy(strokes=g.strokes.map { it.transformed(sx,sy,-box.minX*sx,-box.minY*sy) },
                    width=w,height=m.height-5.6f,baseline=m.baseline-2.8f,
                    boundingBox=BoundingBox(0f,0f,w,m.height-5.6f),advanceWidth=w+g.leftBearing+g.rightBearing)
            }
            val t=tiles[g.variantId] ?: return g
            val correct=inkflow || !personal || t.weight<target*.5f || t.weight>target*2.15f
            val balanced=if(correct && g.char.isLetterOrDigit()) balance(t,target) else t.ink
            val refined=if(g.source=="notes") refine(balanced,personal) else balanced
            val ink=if(inkflow) flow(refined) else refined
            val encoded=if(ink===t.ink && !t.trimmed) g.maskPng else ink.glyph(g.char).maskPng
            if(personal) {
                val lower=g.char in "acemnorsuvwxz"
                val below=g.char in "gpqy"
                val variation=if(lower && g.source=="notes" && body!=null)
                    (1f+(t.ink.height/body-1f)*.22f).coerceIn(.94f,1.06f) else 1f
                val m=when {
                    lower -> InkMetrics(xHeight*variation)
                    g.char=='i' -> InkMetrics(t.metrics.height.coerceIn(xHeight+20f,xHeight+39f))
                    below -> InkMetrics(xHeight+28f,xHeight)
                    g.char in "äöü" -> InkMetrics(t.metrics.height*xHeight/74f)
                    else -> t.metrics
                }
                val w=when {
                    g.source!="notes" -> t.width*m.height/t.metrics.height
                    else -> {
                        val raw=m.height*ink.width/ink.height
                        val typical=opticalWidth(g.char,raw)
                        raw.coerceIn(typical*.88f,typical*1.08f)
                    }
                }
                val left=FloatArray(8) { w }
                val right=FloatArray(8) { w }
                for(i in ink.alpha.indices) if((ink.alpha[i].toInt() and 255)>96) {
                    val band=((m.baseline-i/ink.width*m.height/ink.height)/12.5f).toInt()
                    if(band !in left.indices) continue
                    val col=i%ink.width
                    left[band]=min(left[band],col*w/ink.width)
                    right[band]=min(right[band],(ink.width-col-1)*w/ink.width)
                }
                return g.copy(maskPng=encoded,width=w,height=m.height,baseline=m.baseline,
                    advanceWidth=w+g.leftBearing+g.rightBearing,leftContour=left.toList(),rightContour=right.toList(),
                    boundingBox=BoundingBox(0f,0f,w,m.height))
            }
            return g.copy(maskPng=encoded,width=t.width,height=t.metrics.height,baseline=t.metrics.baseline,
                advanceWidth=t.width+g.leftBearing+g.rightBearing,
                boundingBox=BoundingBox(0f,0f,t.width,t.metrics.height))
        }
        fun centerline(g:Glyph):Glyph {
            val adjusted=adjusted(g)
            if (!personal || g.maskPng==null) return adjusted
            val tile=tiles[g.variantId] ?: read(g) ?: return adjusted
            val strokes=skeletons[g.variantId]?.map { it.transformed(adjusted.width/tile.width,
                adjusted.height/tile.metrics.height,0f,0f) } ?: sampleSkeleton(tile.ink.alpha,tile.ink.width,tile.ink.height,adjusted)
            if(strokes.isEmpty()) return adjusted
            return adjusted.copy(maskPng=null, strokes=strokes, form="scan-centerline", strokeThickness=target)
        }
        fun sequence(g:Glyph):Glyph {
            if(personal && g.maskPng!=null) {
                val ink=read(g)?.ink ?: return g
                val lines=sampleSkeleton(ink.alpha,ink.width,ink.height,g)
                if(lines.isNotEmpty()) return g.copy(maskPng=null,strokes=lines,form="scan-centerline",strokeThickness=target)
            }
            if(!inkflow || g.maskPng==null) return g
            val tile=read(g) ?: return g
            return g.copy(maskPng=flow(tile.ink).glyph(g.char).maskPng)
        }
        return profile.copy(words=profile.words.mapValues { it.value.map(::sequence) },
            joins=profile.joins.mapValues { it.value.map(::sequence) },glyphs=profile.glyphs.mapValues { (_,group) ->
            // Reject extreme weight variants only when there is a sound alternative.
            val sane=group.filter { g -> tiles[g.variantId]?.let { if(personal) it.weight in target*.35f..target*2.55f else it.weight in target*.48f..target*1.9f } ?: true }
            val usable=sane.ifEmpty { group }
            val preferred=if(personal && usable.size>1 && usable.first().char=='e') {
                // A tiny clogged eye disappears after the centre line acquires pen width.
                usable.filter { g -> tiles[g.variantId]?.ink?.let { ink ->
                    counterArea(ink)>=max(5,ink.width*ink.height/36)
                } != false }.ifEmpty { usable }
            } else if (personal && usable.size>1 && usable.first().char=='0') {
                usable.filter { g -> tiles[g.variantId]?.ink?.let(::hasCounter) != false }.ifEmpty { usable }
            } else usable
            preferred.map(::centerline)
        },approximations=profile.approximations.mapValues { centerline(it.value) })
    }
}
