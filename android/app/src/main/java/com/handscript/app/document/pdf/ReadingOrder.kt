package com.handscript.app.document.pdf

import kotlin.math.abs

fun TextLayout.readingText(kinds:List<String>):String =
    pages.mapIndexedNotNull { i,page ->
        if(kinds.isNotEmpty() && kinds.getOrNull(i) !in listOf("mixed","text")) null
        else page.readingText().takeIf { it.isNotBlank() }
    }.joinToString("\n\n")

/** Preserve PDF anchors for placement. Reorder only repeated, well separated prose columns. */
fun TextPage.readingText():String {
    if(anchors.isEmpty() || anchors.any { abs(it.angle)>.1f }) return text
    var offset=0
    var cursor=0
    data class Row(val raw:String,val cut:Int,val edge:Float)
    val rows=text.split('\n').map { raw ->
        val start=offset
        offset+=raw.length+1
        val first=cursor
        while(cursor<anchors.size && anchors[cursor].offset<offset) cursor++
        var cut=0
        var edge=0f
        for(i in first+1 until cursor) {
            val a=anchors[i-1]
            val b=anchors[i]
            val gap=b.x-a.x-a.advance
            if(b.x in width*.38f..width*.7f && gap>maxOf(width*.05f,b.pt*1.6f) &&
                abs(a.y-b.y)<b.pt*.4f) {
                if(cut!=0) { cut=0; break }
                cut=b.offset-start
                edge=b.x
            }
        }
        Row(raw,cut,edge)
    }
    val output=mutableListOf<String>()
    var i=0
    while(i<rows.size) {
        val first=rows[i]
        var end=i
        while(end<rows.size && rows[end].cut>0 && abs(rows[end].edge-first.edge)<width*.04f) end++
        val block=rows.subList(i,end)
        if(block.size>=3 && block.count { row ->
            row.raw.take(row.cut).count { it.isLetter() }>=8 &&
                row.raw.drop(row.cut).count { it.isLetter() }>=8
        }*2>block.size) {
            output+=block.map { it.raw.take(it.cut).trimEnd() }
            output+=block.map { it.raw.drop(it.cut).trimStart() }
            i=end
        } else { output+=first.raw; i++ }
    }
    return output.joinToString("\n")
}
