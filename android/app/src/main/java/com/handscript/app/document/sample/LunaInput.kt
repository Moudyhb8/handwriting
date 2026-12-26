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
        val text=page.text.trim()
        if(text.isBlank() || visual.containsMatchIn(text) || page.imageProblem ||
            (page.imageText?.length ?: 0)>text.length+50) suggested+=i+1
        CloudPage(i+1,text,images[i])
    }
    return WorksheetUpload(data,pages,suggested)
}

// A bounded set of word shapes, never the full notes PDF. Keep the original alpha masks locally.
fun noteCrops(lines:List<NoteLine>,start:Int):List<CropUpload> {
    val result=mutableListOf<CropUpload>()
    for(line in lines.drop(start)) {
        for(range in line.regions()) {
            val part=line.crop(range) ?: continue
            if(part.height<8 || part.width>part.height*16) continue
            val preview=part.preview()
            val image=try { jpeg(part.width+16,part.height+16,600) { canvas ->
                canvas.drawBitmap(preview,null,Rect(6,6,canvas.width-6,canvas.height-6),Paint(Paint.FILTER_BITMAP_FLAG))
            } } finally { preview.recycle() }
            result+=CropUpload(part,CloudCrop(result.size+1,image))
            if(result.size==32) return result
        }
    }
    return result
}
