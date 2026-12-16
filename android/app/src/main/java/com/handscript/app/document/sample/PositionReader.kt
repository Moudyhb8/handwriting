package com.handscript.app.document.sample

import com.handscript.app.document.pdf.*
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.StringWriter
import kotlin.math.*

/** Runs in PdfWorker. TextPosition.x/y already account for CropBox and page rotation. */
internal class PositionReader : PDFTextStripper() {
    private class SheetData(page: PDPage) {
        val unit=page.userUnit
        val rotated=page.rotation%180!=0
        val width=(if (rotated) page.cropBox.height else page.cropBox.width)*unit
        val height=(if (rotated) page.cropBox.width else page.cropBox.height)*unit
        val text=StringBuilder()
        val anchors=mutableListOf<Anchor>()
        fun line() { if (text.isNotEmpty() && text.last()!='\n') text.append('\n') }
    }
    private lateinit var sheets: List<SheetData>
    private val current get()=sheets[currentPageNo-1]
    private var remaining=55000

    fun extract(doc: PDDocument): TextLayout {
        sheets=doc.pages.map { SheetData(it) }
        sortByPosition=true
        writeText(doc,StringWriter())
        return TextLayout(sheets.map { TextPage(it.width,it.height,it.text.toString().trimEnd(),it.anchors) })
    }

    override fun processTextPosition(text: TextPosition) {
        val mode=graphicsState.textState.renderingMode
        if (!mode.isFill && !mode.isStroke) return
        remaining-=text.unicode.length
        require(remaining>=0)
        super.processTextPosition(text)
    }

    override fun writeWordSeparator() {
        val b=current.text
        if (b.isNotEmpty() && !b.last().isWhitespace()) b.append(' ')
    }
    override fun writeLineSeparator() { current.line() }
    override fun writeParagraphEnd() { current.line() }

    override fun writeString(text: String, positions: MutableList<TextPosition>) {
        val page=current
        val unit=page.unit
        for (pos in positions) {
            val value=TypedText.clean(pos.unicode)
            if (value.isBlank()) { writeWordSeparator(); continue }
            val matrix=pos.textMatrix
            val pt=matrix.scalingFactorY*unit
            if (pt<.01f) continue
            val angle=pos.rotation.toDouble()-Math.toDegrees(atan2(matrix.shearY,matrix.scaleX).toDouble())
            val radians=Math.toRadians(angle)
            val advance=hypot(pos.endX-matrix.translateX,pos.endY-matrix.translateY)*unit
            val x=pos.x*unit
            val y=pos.y*unit
            if (x < -advance-pt || x>page.width+advance+pt || y < -advance-pt || y>page.height+advance+pt) continue
            val cap=(pos.font.fontDescriptor?.capHeight?.div(1000f))?.takeIf { it in .4f..1.1f } ?: .72f
            val step=advance/value.codePointCount(0,value.length)
            var offset=0
            var delta=0f
            while (offset<value.length) {
                val cp=value.codePointAt(offset)
                if (!Character.isWhitespace(cp)) {
                    page.anchors+=Anchor(page.text.length,x+cos(radians).toFloat()*delta,y+sin(radians).toFloat()*delta,
                        pt,step,angle.toFloat(),cap)
                }
                page.text.appendCodePoint(cp)
                offset+=Character.charCount(cp)
                delta+=step
                require(page.text.length<=50000)
            }
        }
    }
}
