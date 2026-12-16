package com.handscript.app.document.sample

import android.graphics.*
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

data class Cell(val char: Char, val x: Int, val y: Int, val w: Int, val h: Int) {
    val baseline get() = h * .72f
}

/** All geometry is in points, origin at the displayed top left. */
object Sheet {
    const val WIDTH = 595
    const val HEIGHT = 842
    const val START = "agimä?"
    const val SENTENCE = "Mag Mia Äpfel?"
    const val VERSION = 1
    val alphabet = START + ("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789ÄÖÜäöüß.,:;!?-–—'’„“”\"()[]/+=%&@#€$"
        .filterNot { it in START })
    val sets = listOf(START) + alphabet.drop(6).chunked(30) + "eennaaiirrssttuullhh"
    val corners = listOf(24 to 24, 571 to 24, 571 to 818, 24 to 818)
    fun code(index: Int) = 0xA00 or (VERSION shl 5) or index
    fun cells(index: Int): List<Cell> {
        val cols = if (index == 0) 3 else 5
        val row = if (index == 0) 206 else 103
        val col = 525 / cols
        return sets[index].mapIndexed { i, c ->
            Cell(c, 40 + (i % cols) * col, 132 + (i / cols) * row, col - 10, row - 28)
        }
    }

    fun write(out: OutputStream, overlay: (Canvas, Int) -> Unit = { _, _ -> }) {
        val pdf = PdfDocument()
        try {
            sets.indices.forEach { index ->
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, index + 1).create())
                try {
                    draw(page.canvas, index)
                    overlay(page.canvas, index)
                } finally { pdf.finishPage(page) }
            }
            pdf.writeTo(out)
        } finally { pdf.close() }
    }

    fun draw(c: Canvas, index: Int) {
        c.drawColor(Color.WHITE)
        val ink = 0xff1b2426.toInt()
        val accent = 0xff006a62.toInt()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
        corners.forEach { (x,y) -> c.drawRect(x-7f,y-7f,x+7f,y+7f,p) }
        for (i in 0..11) if (code(index) and (1 shl i) != 0)
            c.drawRect(233f+i*11,21f,240f+i*11,28f,p)
        fun text(s: String, x: Int, y: Int, size: Float, color: Int = ink) {
            p.style = Paint.Style.FILL
            p.textSize = size
            p.color = color
            c.drawText(s,x.toFloat(),y.toFloat(),p)
        }
        text("HANDWRITING   /   0${index+1}",40,60,15f,accent)
        text(when(index) {
            0 -> "Start · First six"
            sets.lastIndex -> "Varianten · Optional"
            else -> "Alphabet   /   ${index}"
        },393,60,13f)
        text("Dunkel schreiben. Ränder und Marken frei lassen.   /   Use dark ink. Keep borders and marks clear.",40,87,10f)
        cells(index).forEach { cell ->
            val (ch,x,y,w,h) = cell
            text(ch.toString(),x+2,y-6,16f,accent)
            text("U+%04X".format(ch.code),x+27,y-7,8f,0xff627373.toInt())
            c.save()
            c.translate(x.toFloat(),y.toFloat())
            guides(c,w,h)
            c.restore()
        }
        if (index == 0) {
            text("Probe   /   Sample",40,590,12f,accent)
            text(SENTENCE,40,623,20f)
            c.save()
            c.translate(40f,642f)
            guides(c,515,95)
            c.restore()
        }
        text("HW  ·  V$VERSION     /     A4     /     ${index+1} — ${sets.size}",40,798,10f,accent)
        text("Nur deine eigene Schrift   /   Your own writing only",323,798,10f)
    }

    fun guides(canvas: Canvas, w: Int, h: Int) {
        val p = Paint().apply { color = 0xffcedddb.toInt(); strokeWidth = .65f; style = Paint.Style.STROKE }
        canvas.drawRect(0f,0f,w.toFloat(),h.toFloat(),p)
        canvas.drawLine(1f,h*.39f,w-1f,h*.39f,p)
        p.color = 0xffa8c9c4.toInt()
        canvas.drawLine(1f,h*.72f,w-1f,h*.72f,p)
    }
}
