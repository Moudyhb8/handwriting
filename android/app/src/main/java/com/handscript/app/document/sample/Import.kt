package com.handscript.app.document.sample

import android.content.Context
import com.handscript.app.document.pdf.TextLayout
import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.*
import android.util.Base64
import com.handscript.app.handwriting.model.*
import kotlinx.coroutines.*
import java.io.*
import java.text.Normalizer
import java.util.UUID
import kotlin.math.*

class ImagePage(val number: Int) : IOException()
class WrongSheet : IOException()
class InsufficientSpace : IOException()
internal const val PDF_WORKSPACE_BYTES = 48L * 1024 * 1024
class PdfAccessLost(cause:Exception): IOException(cause)

object TypedText {
    fun clean(value: String): String = Normalizer.normalize(value,Normalizer.Form.NFC)
        .replace("\r\n","\n").replace('\r','\n').replace('\u00a0',' ')
        .replace("ﬁ","fi").replace("ﬂ","fl").replace("ﬃ","ffi").replace("ﬀ","ff").replace("ﬄ","ffl")
        .replace(Regex("(?<=\\p{L})[-\\u00ad]\\h*\\n\\h*(?=\\p{Ll})"),"")
        .replace("\u00ad","").trim()
}

class PdfInput(
    private val context: Context,
    // Use space already available to this process. Do not evict other cached documents.
    private val available: (File)->Long = { StatFs(it.absolutePath).availableBytes }
) {
    suspend fun <T> open(uri: Uri, action: suspend (File,PdfRenderer) -> T): T = withContext(Dispatchers.IO) {
        try {
            readDocument(uri,action)
        } catch (failure:IOException) {
            // A concurrent write may exhaust space even after the initial check.
            val cause=failure.cause as? android.system.ErrnoException
            if (cause?.errno == android.system.OsConstants.ENOSPC)
                throw InsufficientSpace().apply { initCause(failure) }
            throw failure
        }
    }

    private suspend fun <T> readDocument(uri:Uri,action:suspend (File,PdfRenderer)->T):T {
        require(uri.scheme == "content")
        val resolver = context.contentResolver
        val type=try { resolver.getType(uri) } catch(e:SecurityException) { throw PdfAccessLost(e) }
        require(type?.lowercase() in listOf(null,"application/pdf","application/octet-stream"))
        val cache=context.cacheDir
        if (available(cache) < PDF_WORKSPACE_BYTES) throw InsufficientSpace()
        val file = File.createTempFile("hw_in_",".pdf",cache)
        return try {
            val stream=try { resolver.openInputStream(uri) }
                catch(e:SecurityException) { throw PdfAccessLost(e) }
                catch(e:FileNotFoundException) { throw PdfAccessLost(e) }
            requireNotNull(stream).use { input ->
                file.outputStream().use { out ->
                    val bytes = ByteArray(32768)
                    var size = 0
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(bytes)
                        if (n < 0) break
                        size += n
                        require(size <= 32*1024*1024)
                        out.write(bytes,0,n)
                    }
                }
            }
            val sig = ByteArray(5)
            file.inputStream().use { require(it.read(sig)==5 && sig.decodeToString()=="%PDF-") }
            ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                PdfRenderer(fd).use { renderer ->
                    require(renderer.pageCount in 1..50)
                    action(file,renderer)
                }
            }
        } finally { file.delete() }
    }

    suspend fun layered(uri: Uri, id: String, progress: (Int,Int)->Unit): Pair<TextLayout,List<String>> =
        open(uri) { file,pdf ->
            val saved=layerFile(context,id)
            val temp=File.createTempFile("layer_",".part",saved.parentFile)
            try {
                progress(0,pdf.pageCount)
                val data=PdfWorker.read(context,file,PdfWorker.LAYERS,temp)
                val layout=TextLayout.unpack(requireNotNull(data.getByteArray("layout")))
                val kinds=requireNotNull(data.getStringArrayList("pages"))
                require(layout.pages.size==pdf.pageCount && kinds.size==pdf.pageCount)
                require(temp.length() in 1..32L*1024*1024)
                currentCoroutineContext().ensureActive()
                check(!saved.exists() && temp.renameTo(saved))
                progress(pdf.pageCount,pdf.pageCount)
                layout to kinds
            } finally { temp.delete() }
        }

    internal suspend fun positions(file: File, pageCount: Int): TextLayout {
        val data = PdfWorker.read(context, file, PdfWorker.POSITIONS)
        return TextLayout.unpack(requireNotNull(data.getByteArray("layout"))).also {
            require(it.pages.size == pageCount)
        }
    }

    suspend fun positioned(uri: Uri, progress: (Int,Int)->Unit): TextLayout = open(uri) { file,pdf ->
        progress(0,pdf.pageCount)
        val layout=positions(file,pdf.pageCount)
        if (layout.pages.none { it.anchors.isNotEmpty() }) throw ImagePage(1)
        progress(pdf.pageCount,pdf.pageCount)
        layout
    }

    suspend fun text(uri: Uri, progress: (Int,Int)->Unit): String = open(uri) { file,pdf ->
        val legacy = if (Build.VERSION.SDK_INT < 35) PdfWorker.read(context,file,PdfWorker.TEXT) else null
        val out = StringBuilder()
        repeat(pdf.pageCount) { i ->
            currentCoroutineContext().ensureActive()
            pdf.openPage(i).use { page ->
                require(page.width in 50..3000 && page.height in 50..3000)
                val raw = if (Build.VERSION.SDK_INT >= 35) page.textContents.joinToString("\n") { it.text }
                    else legacy?.getString("$i").orEmpty()
                val value = TypedText.clean(raw)
                if (value.isBlank()) throw ImagePage(i+1)
                if (i > 0) out.append("\n\n")
                out.append(value)
                require(out.length <= 50000)
            }
            progress(i+1,pdf.pageCount)
        }
        out.toString()
    }

    suspend fun samples(uri: Uri, progress: (Int,Int)->Unit): List<Sample> = open(uri) { file,pdf ->
        require(pdf.pageCount <= Sheet.sets.size)
        val ink = try { PdfWorker.read(context,file,PdfWorker.INK) } catch (_: IOException) { Bundle() }
        val seen = mutableSetOf<Pair<Int,Int>>()
        val samples = mutableListOf<Sample>()
        repeat(pdf.pageCount) { i ->
            pdf.openPage(i).use { page ->
                if (min(page.width,page.height) !in 460..740 || max(page.width,page.height) !in 680..1050) throw WrongSheet()
                val small = bitmap(page.width,page.height)
                val reg = try {
                    page.render(small,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    Register.find(page.width,page.height,small.colors())
                } catch (_: IllegalArgumentException) { throw WrongSheet() } finally { small.recycle() }
                if (seen.any { it.first!=reg.version } || !seen.add(reg.version to reg.page)) throw WrongSheet()
                val paths = List(ink.getInt("$i").coerceIn(0,1200)) { ink.getFloatArray("$i/$it") ?: FloatArray(0) }
                for (cell in if (reg.version==2) CompactSheet.cells(reg.page) else Sheet.cells(reg.page)) {
                    currentCoroutineContext().ensureActive()
                    samples += sample(page,reg,cell,paths)
                }
            }
            progress(i+1,pdf.pageCount)
        }
        samples
    }

    private fun sample(page: PdfRenderer.Page, reg: Registration, cell: Cell, paths: List<FloatArray>): Sample {
        val scale = 3
        val w = cell.w*scale
        val h = cell.h*scale
        val tile = bitmap(w,h)
        val ref = bitmap(w,h)
        try {
            val src = reg.corners.flatMap { listOf(it.x,it.y) }.toFloatArray()
            val dst = Sheet.corners.flatMap { (x,y) -> listOf((x-cell.x)*3f,(y-cell.y)*3f) }.toFloatArray()
            val matrix = Matrix()
            require(matrix.setPolyToPoly(src,0,dst,0,3))
            page.render(tile,null,matrix,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            Canvas(ref).apply { scale(3f,3f); Sheet.guides(this,cell.w,cell.h) }
            val mask = InkMask.extract(w,h,tile.colors(),ref.colors(),cell.char)
            val vectors = paths.mapNotNull { original ->
                if (original.size < 2 || original.size%2 != 0) return@mapNotNull null
                val points = original.clone()
                matrix.mapPoints(points)
                if (points.indices.any { !points[it].isFinite() || points[it] !in 4f..((if (it%2==0) w else h)-4f) }) return@mapNotNull null
                Stroke(List(points.size/2) { j -> StrokePoint(points[2*j],points[2*j+1],0) })
            }
            if (vectors.any { s -> s.points.zipWithNext().any { (a,b) -> a.x != b.x || a.y != b.y } }) {
                val b = BoundingBox.fromStrokes(vectors)
                val matches = mask.quality==Quality.EMPTY || (mask.quality==Quality.OK &&
                    abs(b.minX-mask.left)<9 && abs(b.minY-mask.top)<9 &&
                    abs(b.maxX-mask.left-mask.width)<9 && abs(b.maxY-mask.top-mask.height)<9)
                if (matches && b.height>5 && b.width < 3*b.height) {
                    val glyph = com.handscript.app.handwriting.normalize.GlyphNormalizer(smoothingWindow=1)
                        .normalize(cell.char,vectors).copy(source="pdf-ink",form="path",pressureProfile=emptyList())
                    return Sample(cell.char,Quality.OK,glyph,tile.copy(Bitmap.Config.ARGB_8888,true).also { image ->
                        if (mask.quality==Quality.EMPTY) {
                            val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.BLACK; strokeWidth=4f; strokeCap=Paint.Cap.ROUND }
                            val canvas = Canvas(image)
                            vectors.forEach { stroke ->
                                stroke.points.singleOrNull()?.let { canvas.drawPoint(it.x,it.y,pen) }
                                stroke.points.zipWithNext { a,b -> canvas.drawLine(a.x,a.y,b.x,b.y,pen) }
                            }
                        }
                    })
                }
            }
            return Sample(cell.char,mask.quality,if (mask.quality==Quality.OK) mask.glyph(cell.char,reg.version) else null,
                if (mask.quality==Quality.EMPTY) null else tile.copy(Bitmap.Config.ARGB_8888,false))
        } finally { tile.recycle(); ref.recycle() }
    }
}

data class Sample(val char: Char,val quality: Quality,val glyph: Glyph?,val crop: Bitmap?)
private fun bitmap(w: Int,h: Int) = Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
private fun Bitmap.colors() = IntArray(width*height).also { getPixels(it,0,width,0,0,width,height) }

fun Ink.glyph(ch: Char,version: Int=1): Glyph {
    require(quality==Quality.OK)
    val bm = bitmap(width,height)
    val rgba = IntArray(alpha.size) { ((alpha[it].toInt() and 255) shl 24) or 0x1b2426 }
    bm.setPixels(rgba,0,width,0,0,width,height)
    val encoded = ByteArrayOutputStream().use {
        check(bm.compress(Bitmap.CompressFormat.PNG,100,it))
        Base64.encodeToString(it.toByteArray(),Base64.NO_WRAP)
    }
    bm.recycle()
    val metrics=inkMetrics(ch)
    val symbol=when(ch) {
        in "-–—" -> 13f
        in "=+" -> 52f
        in "²³°" -> 51f
        '·' -> 14f
        else -> null
    }
    val h=if(symbol==null) metrics.height else min(symbol,145f*height/width)
    val w=opticalWidth(ch,width*h/height).coerceAtMost(145f)
    val base=when(ch) {
        in "-–—=+·" -> h*.5f+34f
        in "²³°" -> 104f
        else -> metrics.baseline
    }
    return Glyph(Glyph.idFor(ch),ch.code,emptyList(),BoundingBox(0f,0f,w,h),base,w,h,w+9f,4f,5f,
        variantId=UUID.randomUUID().toString(),maskPng=encoded,form="mask",source="sheet-v$version")
}

fun layerFile(context: Context,id: String): File {
    require(UUID.fromString(id).toString()==id)
    return File(File(context.filesDir,"layers").apply { mkdirs() },"$id.pdf")
}
