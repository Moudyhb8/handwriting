package com.handscript.app.document.sample

import android.content.Context
import android.content.Intent
import android.graphics.*
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import kotlinx.coroutines.*
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.*

internal data class WorksheetPhoto(
    val file: File, val turns: Int = 0, val align: Boolean = true, val brighten: Boolean = false,
    val left: Float = 0f, val right: Float = 1f, val top: Float = 0f, val bottom: Float = 1f
) : java.io.Serializable {
    fun reset() = copy(left=0f,right=1f,top=0f,bottom=1f)
    fun crop(w: Int,h: Int): Rect {
        require(left >= 0 && top >= 0 && right <= 1 && bottom <= 1 &&
            right-left >= .09f && bottom-top >= .09f)
        return Rect((left*w).roundToInt(),(top*h).roundToInt(),(right*w).roundToInt(),(bottom*h).roundToInt())
    }
}

internal data class SheetPreview(val bitmap: Bitmap,val corrected: Boolean,val weak: Boolean)

internal class WorksheetImages(
    private val context: Context,
    private val available: (File) -> Long = { android.os.StatFs(it.path).availableBytes }
) {
    companion object {
        const val MAX_PAGES = 6
        const val MAX_BYTES = 16L * 1024 * 1024
    }
    private val dir = File(context.cacheDir,"worksheets")
    /** Only app-generated inputs may be removed here. Original content URIs are never deleted. */
    fun release(source: Uri) {
        if (source.scheme!="content" || source.authority!=context.packageName+".fileprovider") return
        val path=source.pathSegments
        if (path.size!=2 || path.first()!="worksheets" || !path.last().matches(Regex("""sheet_[0-9]+[.]pdf"""))) return
        File(dir,path.last()).delete()
    }
    fun finishCamera(file: File) {
        if (file.parentFile != dir || !file.name.matches(Regex("""sheet_[0-9]+[.]jpg"""))) return
        context.revokeUriPermission(uri(file),
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
    }
    private fun reserve(bytes: Long) {
        if (available(context.cacheDir) < PDF_WORKSPACE_BYTES + bytes) throw InsufficientSpace()
    }

    fun newFile(suffix:String=".jpg"):File {
        // Check each new page, including files passed to the external camera.
        reserve(if (suffix == ".pdf") 0 else MAX_BYTES)
        check(dir.isDirectory || dir.mkdirs())
        return File.createTempFile("sheet_",suffix,dir)
    }
    fun uri(file: File): Uri = FileProvider.getUriForFile(context,context.packageName+".fileprovider",file)

    // Snapshot once. The bytes reviewed by the user cannot be replaced by a remote picker.
    suspend fun copy(uris: List<Uri>): List<WorksheetPhoto> {
        require(uris.size in 1..MAX_PAGES)
        val pending = mutableListOf<WorksheetPhoto>()
        try {
            for (source in uris) {
                require(context.isExternalDocument(source))
                val target = newFile(".image")
                pending += WorksheetPhoto(target)
                requireNotNull(context.contentResolver.openInputStream(source)).use { input ->
                    target.outputStream().use { out ->
                        val buffer = ByteArray(32768)
                        var total = 0L
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buffer)
                            if (n < 0) break
                            total += n
                            require(total <= MAX_BYTES)
                            out.write(buffer,0,n)
                        }
                    }
                }
                options(target)
            }
            return pending
        } catch (e: Exception) {
            pending.forEach { it.file.delete() }
            throw e
        }
    }

    private fun options(file: File): BitmapFactory.Options {
        require(file.parentFile == dir && file.length() in 1..MAX_BYTES)
        val op = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path,op)
        val longest = max(op.outWidth,op.outHeight)
        val shortest = min(op.outWidth,op.outHeight)
        require(shortest >= 100 && longest <= 20000 && longest <= shortest*10 &&
            op.outWidth.toLong()*op.outHeight <= 100_000_000L)
        op.inJustDecodeBounds = false
        while (longest/op.inSampleSize.coerceAtLeast(1) > 2400)
            op.inSampleSize = 2*op.inSampleSize.coerceAtLeast(1)
        return op
    }

    fun preview(page: WorksheetPhoto): SheetPreview {
        val op = options(page.file)
        val orientation = try {
            ExifInterface(page.file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION,1)
        } catch (_: java.io.IOException) { 1 }
        val raw = requireNotNull(BitmapFactory.decodeFile(page.file.path,op))
        val bitmap = try {
            val angle = when (orientation) {
                3,4 -> 180
                5,6 -> 90
                7,8 -> 270
                else -> 0
            }
            val scale = min(1f,1800f/max(raw.width,raw.height))
            val matrix = Matrix().apply {
                setRotate(angle.toFloat())
                if (orientation in listOf(2,4,5,7)) postScale(-1f,1f)
                postRotate(90f*page.turns)
                postScale(scale,scale)
            }
            val rect = RectF(0f,0f,raw.width.toFloat(),raw.height.toFloat())
            matrix.mapRect(rect)
            matrix.postTranslate(-rect.left,-rect.top)
            Bitmap.createBitmap(rect.width().roundToInt(),rect.height().roundToInt(),Bitmap.Config.ARGB_8888).also {
                it.eraseColor(Color.WHITE)
                Canvas(it).drawBitmap(raw,matrix,Paint(Paint.FILTER_BITMAP_FLAG))
            }
        } finally { raw.recycle() }
        val corrected = page.align && (NotePerspective.rectify(bitmap) or NoteAlignment.straighten(bitmap))
        if (page.brighten) liftShadows(bitmap)
        return SheetPreview(bitmap,corrected,weakEdges(bitmap))
    }

    // Estimate the light background locally. Interpolate the gain to avoid tile boundaries.
    private fun liftShadows(b: Bitmap) {
        val step = 64
        val w = b.width
        val h = b.height
        val grid = Array(h/step+2) { row ->
            FloatArray(w/step+2) { col ->
                val bins = IntArray(256)
                var count = 0
                for (y in -32..32 step 4) for (x in -32..32 step 4) {
                    bins[InkMask.light(b.getPixel((col*step+x).coerceIn(0,w-1),(row*step+y).coerceIn(0,h-1)))]++
                    count++
                }
                var level = 255
                var left = count/6
                while (level>0 && left>bins[level]) left -= bins[level--]
                (251f/max(1,level)).coerceIn(1f,1.55f)
            }
        }
        val row = IntArray(w)
        for (y in 0 until h) {
            b.getPixels(row,0,w,0,y,w,1)
            val sy = y%step/step.toFloat()
            val above = grid[y/step]
            val below = grid[y/step+1]
            for (x in row.indices) {
                val sx = x%step/step.toFloat()
                val j = x/step
                val gain = (above[j]*(1-sx)+above[j+1]*sx)*(1-sy)+(below[j]*(1-sx)+below[j+1]*sx)*sy
                val rgb = row[x]
                row[x] = Color.rgb(min(255,(Color.red(rgb)*gain).roundToInt()),
                    min(255,(Color.green(rgb)*gain).roundToInt()),min(255,(Color.blue(rgb)*gain).roundToInt()))
            }
            b.setPixels(row,0,w,0,y,w,1)
        }
    }

    private fun weakEdges(b: Bitmap): Boolean {
        var strong = 0
        val row = IntArray(b.width)
        val previous = IntArray(b.width)
        for (y in 0 until b.height) {
            b.getPixels(row,0,b.width,0,y,b.width,1)
            var last = 0
            for (x in row.indices) {
                val light = InkMask.light(row[x])
                if ((x>0 && abs(light-last)>55) || (y>0 && abs(light-previous[x])>55)) strong++
                previous[x] = light
                last = light
            }
        }
        return strong < max(24,b.width*b.height/2500)
    }

    suspend fun pdf(pages: List<WorksheetPhoto>, checkAccess: () -> Unit = {}): Uri {
        checkAccess()
        require(pages.size in 1..MAX_PAGES)
        PDFBoxResourceLoader.init(context.applicationContext)
        val file = newFile(".pdf")
        try {
            PDDocument().use { doc ->
                // Allow space for the document header, object table and page streams.
                var required = 64L * 1024
                for (source in pages) {
                    currentCoroutineContext().ensureActive()
                    checkAccess()
                    val original = preview(source).bitmap
                    val bytes = try {
                        val box = source.crop(original.width,original.height)
                        require(min(box.width(),box.height()) >= 80)
                        val cropped = Bitmap.createBitmap(original,box.left,box.top,box.width(),box.height())
                        try {
                            ByteArrayOutputStream().use {
                                check(cropped.compress(Bitmap.CompressFormat.JPEG,92,it))
                                it.toByteArray()
                            }
                        } finally { if (cropped !== original) cropped.recycle() }
                    } finally { original.recycle() }
                    currentCoroutineContext().ensureActive()
                    required += bytes.size
                    reserve(required)
                    val image = JPEGFactory.createFromByteArray(doc,bytes)
                    val scale = 842f/max(image.width,image.height)
                    val size = PDRectangle(image.width*scale,image.height*scale)
                    require(min(size.width,size.height)>=50f)
                    val page = PDPage(size)
                    doc.addPage(page)
                    PDPageContentStream(doc,page).use { it.drawImage(image,0f,0f,size.width,size.height) }
                }
                currentCoroutineContext().ensureActive()
                checkAccess()
                doc.save(file)
            }
            require(file.length() in 1..32L*1024*1024)
            currentCoroutineContext().ensureActive()
            return uri(file)
        } catch (e: Exception) {
            file.delete()
            throw e
        }
    }
}
