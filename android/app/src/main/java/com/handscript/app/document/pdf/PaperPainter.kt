package com.handscript.app.document.pdf

import android.graphics.*
import android.content.Context
import com.handscript.app.document.sample.LetterDrafts
import com.handscript.app.document.sample.PdfWorker
import com.handscript.app.document.sample.layerFile
import android.graphics.pdf.PdfDocument
import android.util.Base64
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*
import kotlinx.coroutines.*
import java.io.File
import kotlin.math.*
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle

fun preparePaper(doc: DocumentContent,profile: HandwritingProfile): Paper {
    val font = Paint(Paint.ANTI_ALIAS_FLAG)
    val printable = when {
        doc.renderVersion >= 4 -> {
            val current = LetterDrafts.withPersonalMarks(profile).withHandEstimates()
            OpticalInk.prepare(current, personal = true, inkflow = doc.writing.inkflow)
        }
        doc.originalLayout != null && !doc.newPaper && doc.renderVersion >= 2 ->
            OpticalInk.prepare(profile, personal = doc.renderVersion >= 3)
        else -> profile
    }
    val ready=printable.readyForRender()
    return HandwritingEngine().layout(doc,if(doc.solution!=null && doc.newPaper) ready.forSolution() else ready) { text,size ->
        font.textSize = size*1.14f
        font.measureText(text)
    }
}

/**
 * Output width in hundredths of the capital height. Keep fine nibs intact and
 * compress broad ones only at draw time, after spacing and line breaks are set.
 */
internal fun finePenWidth(nominal: Float): Float =
    if (nominal <= 4f) nominal else (4f + .32f * (nominal - 4f)).coerceAtMost(6.4f)

class PaperPainter(private val paper: Paper, private val context: Context?=null) {
    private val cache = mutableMapOf<String,Bitmap>()
    private val ink = paper.inkArgb
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        color=ink
        strokeCap=Paint.Cap.ROUND
        strokeJoin=Paint.Join.ROUND
    }
    private fun drawMask(c: Canvas,glyph: Glyph,box: RectF) {
        val bm = cache.getOrPut(glyph.variantId) {
            val bytes = Base64.decode(glyph.maskPng,Base64.DEFAULT)
            requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size))
        }
        if(ink!=0xff1b2426.toInt()) paint.colorFilter=PorterDuffColorFilter(ink,PorterDuff.Mode.SRC_IN)
        c.drawBitmap(bm,null,box,paint)
        paint.colorFilter=null
    }

    private fun stroke(c: Canvas,s: Stroke,width: Float) {
        paint.strokeWidth=width
        paint.style=Paint.Style.STROKE
        if (s.points.size==1) c.drawPoint(s.points[0].x,s.points[0].y,paint)
        else c.drawPath(s.toAndroidPath(),paint)
        paint.style=Paint.Style.FILL
    }

    private val nibs=mutableMapOf<String,List<Path>>()
    private fun drawGlyph(c: Canvas,glyph: Glyph) {
        if (glyph.maskPng != null) {
            drawMask(c, glyph, RectF(0f, 0f, glyph.width, glyph.height))
            return
        }
        val width = finePenWidth(if (glyph.centreLine) glyph.strokeThickness else 5.6f)
        if (!paper.inkflow) glyph.strokes.forEach { stroke(c, it, width) }
        else if ('@' in glyph.variantId) glyph.strokes.forEach { c.drawPath(inkPath(it, width), paint) }
        else nibs.getOrPut(glyph.variantId) { glyph.strokes.map { inkPath(it, width) } }
            .forEach { c.drawPath(it, paint) }
    }

    // Physical dimensions independent of font size and PDF units. Center the grid on the page.
    private fun stationery(c:Canvas,index:Int) {
        val pattern=paper.originalBackground
        if(pattern==PageBackground.BLANK || paper.pages[index].letters.isEmpty()) return
        val cfg=paper.dimensions(index)
        val width=cfg.pageWidthPt
        val height=cfg.pageHeightPt
        val step=pattern.stepPt
        val x0=width/2 % step
        val y0=pattern.firstRule(height)
        val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color=if(pattern==PageBackground.DOTTED) 0xff9cb7d4.toInt() else 0xffbcd3ec.toInt()
            strokeWidth=if(pattern==PageBackground.LINED) .55f else .38f
        }
        c.drawColor(0xfffcfdff.toInt())
        for(row in 0..floor((height-y0)/step).toInt()) {
            val y=y0+row*step
            if(pattern==PageBackground.DOTTED) {
                var x=x0
                while(x<width) { c.drawCircle(x,y,.76f,pen); x+=step }
            } else c.drawLine(0f,y,width,y,pen)
        }
        if(pattern==PageBackground.SQUARED) {
            var x=x0
            while(x<width) { c.drawLine(x,0f,x,height,pen); x+=step }
        }
    }

    fun draw(c: Canvas,index: Int,background: Bitmap?=null) {
        val page = paper.pages[index]
        val cfg = paper.dimensions(index)
        val m = cfg.marginTopPt
        val xEnd = cfg.pageWidthPt-m
        val yEnd = cfg.pageHeightPt-m
        if (paper.layerId==null || background!=null) {
            c.drawColor(if (page.source!=null) Color.WHITE else 0xfffffefa.toInt())
            stationery(c,index)
            if(background!=null) c.drawBitmap(background,null,RectF(0f,0f,cfg.pageWidthPt,cfg.pageHeightPt),paint)
        }
        paint.color = 0xffccdcdf.toInt()
        paint.strokeWidth = .48f
        val step = if (cfg.background==PageBackground.LINED) paper.pitch else paper.pitch/2
        if (paper.cards && page.formula==null) {
            val x=cfg.pageWidthPt/2
            val y=cfg.pageHeightPt/2
            paint.color=0xff879c98.toInt()
            c.drawLine(m,y,xEnd,y,paint)
            c.drawLine(x,m,x,yEnd,paint)
            if (cfg.background==PageBackground.LINED) {
                paint.color=0xffccdcdf.toInt()
                for (row in 0..1) {
                    var baseline=(if (row==0) m else y+m/2)+paper.size
                    while (baseline<if(row==0) y-m/2 else yEnd) {
                        c.drawLine(m,baseline,x-m/2,baseline,paint)
                        c.drawLine(x+m/2,baseline,xEnd,baseline,paint)
                        baseline+=paper.pitch
                    }
                }
            }
        }
        if (cfg.background != PageBackground.BLANK && !(paper.cards && cfg.background==PageBackground.LINED && page.formula==null)) {
            var y = m + paper.size
            while (y-step>=m) y-=step
            while (y<=yEnd) {
                if (cfg.background==PageBackground.DOTTED) {
                    var x=m
                    while (x<=xEnd) { c.drawCircle(x,y,.75f,paint); x+=step }
                } else c.drawLine(m,y,xEnd,y,paint)
                y+=step
            }
            if (cfg.background==PageBackground.SQUARED) {
                var x=m
                while (x<=xEnd) { c.drawLine(x,m,x,yEnd,paint); x+=step }
            }
        }
        paint.color=ink
        for(grid in page.tables) {
            paint.color=0xfffffefa.toInt()
            c.drawRect(grid.xs.first(),grid.ys.first(),grid.xs.last(),grid.ys.last(),paint)
        }
        paint.color=ink
        (page.source?.grids.orEmpty()+page.tables).forEachIndexed { gridIndex,grid ->
            paint.style=Paint.Style.STROKE
            paint.strokeWidth=.52f
            fun rule(vertical:Boolean,at:Float,lo:Float,hi:Float) {
                val path=Path()
                val phase=(paper.seed%65536)*.001f+index+gridIndex+at
                val steps=ceil((hi-lo)/6f).toInt().coerceAtLeast(2)
                for(i in 0..steps) {
                    val t=i.toFloat()/steps
                    val p=lo+(hi-lo)*t
                    val q=at+sin(t*3.141593f)*(.38f*sin(phase+p*.047f)+.13f*sin(phase+p*.17f))
                    val x=if(vertical) q else p
                    val y=if(vertical) p else q
                    if(i==0) path.moveTo(x,y) else path.lineTo(x,y)
                }
                c.drawPath(path,paint)
            }
            grid.xs.forEach { rule(true,it,grid.ys.first(),grid.ys.last()) }
            grid.ys.forEach { rule(false,it,grid.xs.first(),grid.xs.last()) }
            paint.style=Paint.Style.FILL
        }
        if (paper.numbered) {
            val label="${index+1} / ${paper.pages.size}"
            val size=9f
            var cursor=xEnd
            for (ch in label.reversed()) {
                if (ch==' ') { cursor-=size*.35f; continue }
                val glyph=paper.profile.variantsFor(ch).firstOrNull()
                    ?: paper.profile.approximations[ch.toString()]
                    ?: paper.profile.estimate(ch)
                val scale=size/100f
                cursor-=glyph.advanceWidth*scale
                c.save()
                c.translate(cursor+glyph.leftBearing*scale,cfg.pageHeightPt-m*.45f)
                c.scale(scale,scale)
                c.translate(0f,-glyph.baseline)
                drawGlyph(c,glyph)
                c.restore()
            }
        }
        paint.textSize=paper.size*1.14f
        for (letter in page.letters) {
            val glyph=letter.glyph
            val fixed=letter.anchor
            if (fixed!=null) {
                c.save()
                if (letter.fitted!=null) c.translate(letter.x,letter.baseline)
                else c.translate(fixed.x,fixed.y)
                c.rotate(fixed.angle)
                if (glyph==null) {
                    val estimated=letter.value.singleOrNull()?.let { paper.profile.estimate(it) }
                    if (estimated!=null) {
                        val height=letter.fitted ?: (fixed.pt*fixed.cap/100f)
                        val width=height*letter.pose.width*letter.widthFit
                        val fit=if(letter.fitted!=null) width else if(fixed.advance>0f) min(width,fixed.advance/estimated.advanceWidth.coerceAtLeast(1f)) else width
                        c.skew(letter.pose.shear,0f)
                        c.scale(fit,height*letter.pose.height)
                        c.translate(if(letter.fitted!=null) 0f else estimated.leftBearing,-estimated.baseline)
                        drawGlyph(c,estimated)
                    }
                } else {
                    val height=letter.fitted ?: (fixed.pt*fixed.cap/100f)
                    val width=height*letter.pose.width*letter.widthFit
                    // Use the source advance as the available width. Leave room for the pen.
                    val fit=if(letter.fitted!=null) width else if(fixed.advance>0f) min(width,fixed.advance/glyph.advanceWidth.coerceAtLeast(1f)) else width
                    c.skew(letter.pose.shear,0f)
                    c.scale(fit,height*letter.pose.height)
                    c.translate(if(letter.fitted!=null) 0f else glyph.leftBearing,-glyph.baseline)
                    drawGlyph(c,glyph)
                }
                c.restore()
                continue
            }
            if (glyph==null) {
                val estimated=letter.value.singleOrNull()?.let { paper.profile.estimate(it) } ?: continue
                val scale = paper.size/100f
                c.save()
                c.translate(letter.x+estimated.leftBearing*scale,letter.baseline)
                c.scale(scale,scale)
                c.translate(0f,-estimated.baseline)
                drawGlyph(c,estimated)
                c.restore()
                continue
            }
            val scale = paper.size/100f
            c.save()
            val pose=letter.pose
            c.translate(letter.x+glyph.leftBearing*scale,letter.baseline+pose.shift*paper.size)
            c.rotate(pose.degrees)
            c.skew(pose.shear,0f)
            c.scale(scale*pose.width,scale*pose.height)
            c.translate(0f,-glyph.baseline)
            drawGlyph(c,glyph)
            c.restore()
        }
        page.formula?.let { math ->
            val formulaPen = finePenWidth(5.5f) * paper.size / 100f
            math.glyphs.forEach { g ->
                val glyph = paper.profile.variantsFor(g.unicode.toChar()).find { it.variantId==g.variantId }
                val b = g.bounds
                when {
                    glyph?.maskPng != null -> drawMask(c,glyph,RectF(b.minX,b.minY,b.maxX,b.maxY))
                    g.isFallback -> {
                        val estimated=paper.profile.estimate(g.unicode.toChar())
                        c.save()
                        c.translate(g.x,g.y)
                        c.scale(g.scale,g.scale)
                        c.translate(0f,-estimated.baseline)
                        drawGlyph(c,estimated)
                        c.restore()
                    }
                    paper.solutionSheet && glyph?.centreLine==true -> g.strokes.forEach {
                        stroke(c,it,finePenWidth(glyph.strokeThickness)*g.scale)
                    }
                    else -> g.strokes.forEach { stroke(c,it,formulaPen) }
                }
            }
            math.structuralStrokes.forEach { stroke(c,it,formulaPen) }
        }
    }

    suspend fun export(directory: File,progress: (Int,Int)->Unit): File {
        require(paper.pages.none { p -> p.fitNotes.any { it.overflow } })
        directory.mkdirs()
        val tmp = File.createTempFile("paper_",".part",directory)
        val pdf = PdfDocument()
        try {
            var fractional=false
            for (index in paper.pages.indices) {
                currentCoroutineContext().ensureActive()
                val config=paper.dimensions(index)
                val fixed=paper.pages[index].source!=null
                fun points(size: Float)=if (fixed) ceil(size).toInt() else size.roundToInt()
                val w=points(config.pageWidthPt)
                val h=points(config.pageHeightPt)
                if (fixed && (w.toFloat()!=config.pageWidthPt || h.toFloat()!=config.pageHeightPt)) fractional=true
                val info = PdfDocument.PageInfo.Builder(w,h,index+1).create()
                val page = pdf.startPage(info)
                try { draw(page.canvas,index) } finally { pdf.finishPage(page) }
                progress(index+1,paper.pages.size)
            }
            currentCoroutineContext().ensureActive()
            // The private transfer PDF holds ink first, then optional underlays in identical page order.
            if(paper.layerId!=null && paper.originalBackground!=PageBackground.BLANK) {
                for(index in paper.pages.indices) {
                    currentCoroutineContext().ensureActive()
                    val cfg=paper.dimensions(index)
                    val info=PdfDocument.PageInfo.Builder(ceil(cfg.pageWidthPt).toInt(),
                        ceil(cfg.pageHeightPt).toInt(),paper.pages.size+index+1).create()
                    val underlay=pdf.startPage(info)
                    try { stationery(underlay.canvas,index) } finally { pdf.finishPage(underlay) }
                }
            }
            tmp.outputStream().use { pdf.writeTo(it) }
            currentCoroutineContext().ensureActive()
            val output = File(directory,tmp.nameWithoutExtension+".pdf")
            if (paper.layerId!=null) {
                val ctx=requireNotNull(context)
                try {
                    PdfWorker.read(ctx,layerFile(ctx,paper.layerId),PdfWorker.COMBINE,output,tmp)
                    currentCoroutineContext().ensureActive()
                    check(output.length()>0)
                } catch (e: Exception) { output.delete(); throw e }
            } else if (fractional) {
                // Android accepts integer points only. Trim the generated pages from the bottom
                // and right, keeping the top-left origin and all original drawing coordinates.
                try {
                    PDDocument.load(tmp).use { generated ->
                        for ((index,page) in generated.pages.withIndex()) {
                            currentCoroutineContext().ensureActive()
                            val cfg=paper.dimensions(index)
                            val bottom=page.mediaBox.height-cfg.pageHeightPt
                            val box=PDRectangle(0f,bottom,cfg.pageWidthPt,cfg.pageHeightPt)
                            page.mediaBox=box
                            page.cropBox=box
                        }
                        generated.save(output)
                    }
                    currentCoroutineContext().ensureActive()
                } catch (e: Exception) { output.delete(); throw e }
            } else check(tmp.renameTo(output))
            return output
        } finally { pdf.close(); tmp.delete() }
    }
}
