package com.handscript.app.document.sample

import com.handscript.app.document.pdf.TextLayout
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.cos.*
import com.tom_roush.pdfbox.multipdf.LayerUtility
import com.tom_roush.pdfbox.multipdf.PDFCloneUtility
import com.tom_roush.pdfbox.pdfparser.PDFStreamParser
import com.tom_roush.pdfbox.pdfwriter.ContentStreamWriter
import com.tom_roush.pdfbox.pdmodel.*
import com.tom_roush.pdfbox.pdmodel.common.PDStream
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.util.Matrix
import java.io.*

/** Both transformations run in the isolated process. Never modify a shared resource in place. */
internal object PageLayers {
    private val shows=setOf("Tj","TJ","'","\"")

    private fun rewrite(page: PDPage, sink: OutputStream,omit:Set<Int>): String {
        val parser=PDFStreamParser(page)
        val writer=ContentStreamWriter(sink)
        val operands=ArrayList<Any>()
        var images=false
        var shown=false
        var count=0
        var clip=false
        // Android PdfDocument starts each page with a vertical flip and a clip to
        // the media box. This clip adds no restriction to the visible page.
        val box=page.mediaBox
        var androidPagePrefix=box.lowerLeftX==0f && box.lowerLeftY==0f
        var prefixStep=0
        fun operandsEqual(vararg expected:Float):Boolean = operands.size==expected.size &&
            expected.indices.all { (operands[it] as? COSNumber)?.floatValue()==expected[it] }
        val clips=ArrayDeque<Boolean>()
        while (true) {
            val value=parser.parseNextToken() ?: break
            require(++count<1000000)
            if (value !is Operator) {
                require(operands.size<4096)
                operands.add(value)
                continue
            }
            if (androidPagePrefix) {
                androidPagePrefix=when (prefixStep++) {
                    0 -> value.name=="cm" && operandsEqual(1f,0f,0f,-1f,0f,box.height)
                    1 -> value.name=="q" && operands.isEmpty()
                    2 -> value.name=="re" && operandsEqual(0f,0f,box.width,box.height)
                    3 -> value.name in setOf("W","W*") && operands.isEmpty()
                    4 -> {
                        if (value.name=="n" && operands.isEmpty()) clip=false
                        false
                    }
                    else -> false
                }
            }
            when(val op=value.name) {
                "Do" -> {
                    val name=operands.singleOrNull() as? COSName ?: return "unknown"
                    val x=page.resources?.getXObject(name) ?: return "unknown"
                    if (x is PDFormXObject) return "form"
                    images=true
                }
                "BI" -> return "inline"
                "S","s","f","F","f*","B","B*","b","b*","sh" -> images=true
                "Tr" -> if ((operands.firstOrNull() as? COSNumber)?.intValue() !in 0..2) return "clip"
                "q" -> { require(clips.size<4096); clips.addLast(clip) }
                "Q" -> clip=clips.removeLastOrNull() ?: return "unknown"
                "W","W*" -> clip=true
                "BDC","DP" -> {
                    val prop=operands.lastOrNull()
                    if (prop is COSName || (prop is COSDictionary &&
                        (prop.containsKey("ActualText") || prop.containsKey("Alt")))) return "tag"
                }
                in shows -> {
                    // Removal is all-or-nothing on a page. No later show depends on text advance.
                    // Preserve quote operators' spacing and line moves with an empty string.
                    if (clip) return "clip"
                    shown=true
                    if (op=="'" || op=="\"") {
                        require(operands.isNotEmpty())
                        operands[operands.lastIndex]=COSString("")
                        operands.add(value)
                        writer.writeTokens(operands)
                    }
                    operands.clear()
                    continue
                }
            }
            // End the path without painting it. Other graphics and their state survive.
            operands.add(if(count in omit) Operator.getOperator("n") else value)
            writer.writeTokens(operands)
            operands.clear()
        }
        if (clips.isNotEmpty() || operands.isNotEmpty()) return "unknown"
        return when {
            !shown -> "unknown"
            images -> "mixed"
            else -> "text"
        }
    }

    fun prepare(src: PDDocument, layout: TextLayout, issues: Map<Int,String>, target: OutputStream): Pair<ArrayList<String>,TextLayout> {
        val pages=layout.pages.toMutableList()
        val statuses=arrayListOf<String>()
        PDDocument().use { dest ->
            val clone=PDFCloneUtility(dest)
            for ((i,page) in src.pages.withIndex()) {
                // Refuse interactive pages rather than silently dropping a visible widget.
                require(page.annotations.all { it.subtype=="Link" && it.appearance==null })
                val copy=PDPage(page.mediaBox)
                copy.cropBox=page.cropBox
                copy.rotation=page.rotation
                copy.userUnit=page.userUnit
                page.resources?.let { copy.resources=PDResources(clone.cloneForNewDocument(it.cosObject) as COSDictionary) }
                page.cosObject.getDictionaryObject(COSName.GROUP)?.let {
                    copy.cosObject.setItem(COSName.GROUP,clone.cloneForNewDocument(it))
                }
                val plan=if(i in issues || pages[i].anchors.isEmpty()) GridReader.Plan()
                    else GridReader.read(page,pages[i])
                val clean=PDStream(dest)
                val code=issues[i] ?: if(layout.pages[i].anchors.isEmpty()) "image" else
                    clean.createOutputStream(COSName.FLATE_DECODE).use { rewrite(page,it,plan.omit) }
                val stream=if (code=="mixed" || code=="text") clean else
                    page.contents.use { PDStream(dest,it,COSName.FLATE_DECODE) }
                if(code=="mixed" && plan.grids.isNotEmpty()) pages[i]=pages[i].copy(grids=plan.grids)
                copy.setContents(stream)
                dest.addPage(copy)
                statuses.add(code)
            }
            dest.save(target)
        }
        return statuses to TextLayout(pages)
    }

    fun combine(base: PDDocument, ink: PDDocument, target: OutputStream) {
        val hasPaper=ink.numberOfPages==2*base.numberOfPages
        require(hasPaper || base.numberOfPages==ink.numberOfPages)
        val layers=LayerUtility(base)
        for ((i,page) in base.pages.withIndex()) {
            val overlay=ink.getPage(i)
            val b=page.cropBox
            val s=1f/page.userUnit
            val h=if(page.rotation%180==0) b.height else b.width
            val trim=overlay.mediaBox.height*s-h
            require(kotlin.math.abs(trim)<s+.01f)
            val transform=when(page.rotation) {
                90 -> Matrix(0f,s,-s,0f,b.upperRightX+trim,b.lowerLeftY)
                180 -> Matrix(-s,0f,0f,-s,b.upperRightX,b.upperRightY+trim)
                270 -> Matrix(0f,-s,s,0f,b.lowerLeftX-trim,b.upperRightY)
                else -> Matrix(s,0f,0f,s,b.lowerLeftX,b.lowerLeftY-trim)
            }
            if(hasPaper) {
                val sheet=layers.importPageAsForm(ink,base.numberOfPages+i)
                PDPageContentStream(base,page,PDPageContentStream.AppendMode.PREPEND,true).use {
                    it.saveGraphicsState()
                    it.transform(transform)
                    it.drawForm(sheet)
                    it.restoreGraphicsState()
                }
            }
            val form=layers.importPageAsForm(ink,i)
            PDPageContentStream(base,page,PDPageContentStream.AppendMode.APPEND,true,true).use {
                it.transform(transform)
                it.drawForm(form)
            }
        }
        base.save(target)
    }
}
