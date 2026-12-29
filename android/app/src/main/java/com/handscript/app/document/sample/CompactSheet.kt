package com.handscript.app.document.sample

import android.graphics.*
import com.handscript.app.handwriting.model.Coverage
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

/** Slot IDs, independent of PDF page order. V1 templates remain readable in Sheet. */
enum class Workbook(val pages: List<Int>, val filename: String) {
    QUICK(listOf(0),"Handwriting-Start"),
    FULL(listOf(0,1),"Handwriting-Komplett"),
    MATH(listOf(2),"Handwriting-Mathe");

    fun exportName(german: Boolean): String = if (german) filename else when (this) {
        QUICK -> "Handwriting-Start"
        FULL -> "Handwriting-Complete"
        MATH -> "Handwriting-Math"
    }
}

object CompactSheet {
    const val LOWER="abcdefghijklmnopqrstuvwxyzäöüß"
    const val UPPER="ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÜ"
    const val NUMBERS="0123456789"
    const val OPERATORS="()[]+-=×÷/√²³π±·"
    const val MORE="{}<>≤≥≠≈∞∑∫∆^∂θ°αβγ"
    const val PUNCT=".,:;!?"
    const val OTHER="–—'’„“”\"%&@#€$"
    val sets=listOf(LOWER+"ss"+NUMBERS+PUNCT+OPERATORS,UPPER+OTHER+MORE,NUMBERS+OPERATORS+MORE+"%")
    val alphabet=sets.joinToString("").toList().distinct().joinToString("")
    val codes=listOf(0xD53,0xD6C,0xD95)
    fun cells(index: Int): List<Cell> {
        val cols=if(index==2) 6 else 8
        val step=528/cols
        return sets[index].mapIndexed { i,ch ->
            Cell(ch,37+(i%cols)*step,122+(i/cols)*76,step-7,54)
        }
    }

    // Retain original slot coordinates and page codes so annotated exports still scan offline.
    fun missingFor(book: Workbook, real: Set<Char>): Set<Char> {
        val available = book.pages.joinToString("") { sets[it] }
        val coverage = Coverage(real)
        val frequent = if (book == Workbook.MATH) coverage.suggestedMath() else
            coverage.suggestedLetters() + NUMBERS + PUNCT + UPPER
        return (frequent + available).asSequence()
            .filter { it in available && it !in real }
            .distinct().take(24).toCollection(linkedSetOf())
    }

    fun pagesFor(book:Workbook, included:Set<Char>?):List<Int> =
        book.pages.filter { index -> included==null || sets[index].any { it in included } }

    fun write(out: OutputStream, book: Workbook, included:Set<Char>?=null, overlay: (Canvas,Int)->Unit={ _,_-> }) {
        val pdf=PdfDocument()
        try {
            val pages=pagesFor(book,included)
            require(pages.isNotEmpty())
            pages.forEachIndexed { pos,index ->
                val page=pdf.startPage(PdfDocument.PageInfo.Builder(595,842,pos+1).create())
                try {
                    draw(page.canvas,index,included)
                    overlay(page.canvas,index)
                } finally { pdf.finishPage(page) }
            }
            pdf.writeTo(out)
        } finally { pdf.close() }
    }

    fun draw(c: Canvas,index: Int,included:Set<Char>?=null) {
        c.drawColor(Color.WHITE)
        val ink=0xff171933.toInt()
        val blue=0xff4056d6.toInt()
        val grey=0xff535f78.toInt()
        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply {color=ink}
        Sheet.corners.forEach { (x,y) -> c.drawRect(x-7f,y-7f,x+7f,y+7f,p) }
        for (i in 0..11) if (codes[index] and (1 shl i)!=0)
            c.drawRect(233f+i*11,21f,240f+i*11,28f,p)
        fun text(s: String,x: Int,y: Int,size: Float,color: Int=ink,bold: Boolean=false) {
            p.textSize=size
            p.color=color
            p.typeface=if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            c.drawText(s,x.toFloat(),y.toFloat(),p)
        }
        val german=com.handscript.app.i18n.AppLanguage.german
        val titles=if(german) listOf("Meine Schrift","Großbuchstaben & Extras","Mathematik")
            else listOf("My handwriting","Capital letters & extras","Mathematics")
        text(titles[index],37,62,21f,ink,true)
        text("HANDWRITING    /    V2",449,60,10f,blue,true)
        text(if(german) "Schreibe mit dunkler Tinte. Lass frei, was du nicht brauchst."
            else "Use dark ink. Leave any fields you don't need blank.",37,86,10f,grey)
        cells(index).forEachIndexed { i,cell ->
            val (ch,x,y,w,h)=cell
            if(included!=null && (ch !in included || sets[index].indexOf(ch)!=i)) return@forEachIndexed
            text("$ch",x+2,y-5,15f,blue,true)
            if (index==0 && (i==30 || i==31)) text("Var.",x+19,y-5,8f,grey)
            c.save()
            c.translate(x.toFloat(),y.toFloat())
            Sheet.guides(c,w,h)
            c.restore()
        }
        if(included!=null) return
        val example=if(index==2) "√(9) + 2² = 7" else if(german) "so sieht es aus" else "this is my writing"
        text((if(german) "Probe    " else "Sample    ")+example,37,730,12f,blue,true)
        c.save()
        c.translate(37f,741f)
        Sheet.guides(c,521,47)
        c.restore()
        text(if(german) "Eckmarken frei lassen" else "Keep corner marks clear",37,813,9f,grey)
        text("A4     /     0${index+1}",485,813,10f,blue,true)
    }
}
