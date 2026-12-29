package com.handscript.app.document.sample

import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.util.Base64
import com.handscript.app.ai.local.WorksheetPage
import com.handscript.app.ai.remote.*
import java.io.ByteArrayOutputStream
import kotlin.math.*

data class WorksheetUpload(val pages:List<CloudPage>,val local:List<WorksheetPage>,val suggested:Set<Int>)
data class CropUpload(val part:NoteLine,val crop:CloudCrop)

private fun jpeg(w:Int,h:Int,limit:Int,draw:(Canvas)->Unit):String {
    val scale=min(1f,limit.toFloat()/max(w,h))
    val bitmap=Bitmap.createBitmap(max(1,(w*scale).roundToInt()),max(1,(h*scale).roundToInt()),Bitmap.Config.ARGB_8888)
    return try {
        bitmap.eraseColor(Color.WHITE)
        draw(Canvas(bitmap))
        val out=ByteArrayOutputStream()
        check(bitmap.compress(Bitmap.CompressFormat.JPEG,85,out))
        Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP)
    } finally { bitmap.recycle() }
}

private fun pageImage(page:PdfRenderer.Page):String {
    require(page.width in 50..3000 && page.height in 50..3000)
    val ratio=1500f/max(page.width,page.height)
    val bitmap=Bitmap.createBitmap(max(1,(page.width*ratio).roundToInt()),max(1,(page.height*ratio).roundToInt()),Bitmap.Config.ARGB_8888)
    try {
        bitmap.eraseColor(Color.WHITE)
        page.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        val out=ByteArrayOutputStream()
        for(quality in listOf(82,65,48)) {
            out.reset()
            check(bitmap.compress(Bitmap.CompressFormat.JPEG,quality,out))
            if(out.size()<=500000) return Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP)
        }
        throw AiRemoteException("limit_size")
    } finally { bitmap.recycle() }
}

suspend fun PdfInput.lunaInput(uri:Uri,progress:(Int,Int)->Unit):WorksheetUpload {
    val images=mutableListOf<String>()
    val pages=readWorksheet(uri,progress) { page -> images+=pageImage(page) }
    val visual=Regex("""(?i)diagram|abbildung|skizze|figure|graph|chart|picture|tabelle|table|[√∫∑^²³÷|]|[a-z]\s*=|\d\s*=\s*[a-z]|[0-9]\s*/\s*[0-9]""")
    val suggested=mutableSetOf<Int>()
    val data=pages.mapIndexed { i,page ->
        val text=numberBareParts(page.text.trim())
        if(text.isBlank() || visual.containsMatchIn(text) || page.imageProblem ||
            (page.imageText?.length ?: 0)>text.length+50) suggested+=i+1
        CloudPage(i+1,text,images[i])
    }
    return WorksheetUpload(data,pages,suggested)
}

// A bounded set of word shapes, never the full notes PDF. Keep the original alpha masks locally.
fun noteCrops(lines:List<NoteLine>,start:Int):List<CropUpload> {
    return sampleCandidates(lines.drop(start)).mapIndexed { index, part ->
        val preview = part.preview()
        val image = try {
            jpeg(part.width + 16, part.height + 16, 600) { canvas ->
                val target = Rect(6, 6, canvas.width - 6, canvas.height - 6)
                canvas.drawBitmap(preview, null, target, Paint(Paint.FILTER_BITMAP_FLAG))
            }
        } finally {
            preview.recycle()
        }
        CropUpload(part, CloudCrop(index + 1, image))
    }
}

// Offer both single symbols and words from each page, even when the first page
// alone fills the upload limit. Keep nearby samples together for visual review.
internal fun sampleCandidates(lines: List<NoteLine>): List<NoteLine> {
    val pages = lines.filterNot { it.possibleSketch }.groupBy { it.page }.values.map { rows ->
        val candidates = rows.flatMap { row ->
            row.regions().mapNotNull { range ->
                row.crop(range)?.takeIf { it.height >= 8 && it.width <= it.height * 16 }
            }
        }
        val (symbols, words) = candidates.partition { it.plausibleLetter() }
        val ordered = buildList {
            for (i in 0 until maxOf(symbols.size, words.size)) {
                symbols.getOrNull(i)?.let { add(it) }
                words.getOrNull(i)?.let { add(it) }
            }
        }
        ordered.iterator()
    }
    val result = mutableListOf<NoteLine>()
    while (result.size < 32 && pages.any { it.hasNext() }) {
        for (page in pages) {
            if (page.hasNext()) result.add(page.next())
            if (result.size == 32) break
        }
    }
    return result.sortedBy { it.page }
}

// The server expects both a parent exercise number and a part. Give a standalone
// sequence a single transport number, then match the original labels locally.
internal fun numberBareParts(text: String): String {
    val numbered = Regex("""(?im)^\s*(?:(?:Aufgabe|Exercise|Task)\s+\d+|\d+[a-z]?[.)](?:\s|$))""")
    if (numbered.containsMatchIn(text)) return text
    val part = Regex("""(?m)^([ \t]*)([a-z])\)(?=\s|$)""")
    val labels = part.findAll(text).map { it.groupValues[2].first() }.toList()
    if (labels.size < 2 || labels.withIndex().any { (i, label) -> label != 'a' + i }) return text
    return part.replace(text) { it.groupValues[1] + "1" + it.groupValues[2] + ")" }
}
