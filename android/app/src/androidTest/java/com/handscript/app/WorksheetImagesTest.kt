package com.handscript.app

import android.graphics.*
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.document.sample.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class WorksheetImagesTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val engine = WorksheetImages(context)
    private fun image(color:Int, ink:Boolean=false): WorksheetPhoto {
        val file=engine.newFile()
        val bitmap=Bitmap.createBitmap(800,600,Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(color)
        if(ink) Canvas(bitmap).drawText("1)  25 + 12 =",92f,255f,Paint().apply { textSize=82f })
        file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG,96,it)) }
        bitmap.recycle()
        return WorksheetPhoto(file)
    }
    private fun cleanup(uri:Uri) { context.contentResolver.delete(uri,null,null) }

    @Test fun orderCropRotationAndLocalPdfRead() = runBlocking {
        val red=image(Color.RED)
        val blue=image(Color.BLUE)
        try {
            val uri=engine.pdf(listOf(blue.copy(turns=1),red.copy(left=.5f)))
            try {
                PdfInput(context).open(uri) { _,pdf ->
                    assertEquals(2,pdf.pageCount)
                    for (i in 0..1) pdf.openPage(i).use { page ->
                        assertEquals(if(i==0) .75 else 2.0/3,page.width.toDouble()/page.height,.01)
                        val b=Bitmap.createBitmap(120,120,Bitmap.Config.ARGB_8888)
                        page.render(b,null,null,android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val pixel=b.getPixel(60,60)
                        assertTrue(if(i==0) Color.blue(pixel)>245 && Color.red(pixel)<10 else Color.red(pixel)>245 && Color.blue(pixel)<10)
                        b.recycle()
                    }
                }
            } finally { cleanup(uri) }
        } finally { red.file.delete();blue.file.delete() }
        Unit
    }

    @Test fun orientationLightAndWeakEdges() {
        val blank=image(Color.rgb(168,168,168))
        val ink=image(Color.WHITE,true)
        try {
            ExifInterface(blank.file.path).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_ROTATE_90.toString())
                saveAttributes()
            }
            val result=engine.preview(blank.copy(brighten=true))
            assertEquals(600,result.bitmap.width)
            assertEquals(800,result.bitmap.height)
            assertTrue(result.weak)
            assertTrue(Color.red(result.bitmap.getPixel(42,82))>235)
            assertFalse(engine.preview(ink).weak)
        } finally { blank.file.delete();ink.file.delete() }
    }

    @Test fun ownProviderAndUnboundedInputRejected() = runBlocking {
        val photo=image(Color.WHITE)
        try {
            assertTrue(runCatching { engine.copy(listOf(engine.uri(photo.file))) }.isFailure)
            assertTrue(runCatching { engine.copy(listOf(Uri.fromFile(photo.file))) }.isFailure)
            assertTrue(runCatching { engine.pdf(List(7) { photo }) }.isFailure)
            assertTrue(runCatching { engine.pdf(listOf(photo.copy(right=.02f))) }.isFailure)
            assertTrue(photo.file.exists())
        } finally { photo.file.delete() }
        Unit
    }

    @Test fun generatedScanFeedsExistingWorksheetAndConsent() = runBlocking {
        val photo=image(Color.WHITE,true)
        try {
            val uri=engine.pdf(listOf(photo))
            try {
                val plan=PdfInput(context).lunaInput(uri) { _,_-> }
                assertEquals(setOf(1),plan.suggested)
                assertEquals(1,plan.pages.size)
                assertTrue(plan.pages.single().image!!.startsWith("/9j/"))
                if (ScanReader.available) {
                    val text=plan.local.single().imageText.orEmpty()
                    assertTrue("Expected both operands in local OCR",text.contains("25") && text.contains("12"))
                }
            } finally { cleanup(uri) }
        } finally { photo.file.delete() }
        Unit
    }

    @Test fun lowStorageStopsBeforeCameraOrOpeningPhotoProvider() = runBlocking {
        val folder=File(context.cacheDir,"worksheets")
        val before=folder.listFiles().orEmpty().toSet()
        val engine=WorksheetImages(context) { PDF_WORKSPACE_BYTES + WorksheetImages.MAX_BYTES - 1 }
        assertThrows(InsufficientSpace::class.java) { engine.newFile() }
        try {
            engine.copy(listOf(Uri.parse("content://example.invalid/page")))
            fail("No provider should be opened")
        } catch (_: InsufficientSpace) { }
        assertEquals(before,folder.listFiles().orEmpty().toSet())
    }

    @Test fun lowStorageDuringPdfKeepsSelectedPhotoAndDiscardsIncompleteOutput() = runBlocking {
        val photo=image(Color.WHITE,true)
        try {
            val folder=photo.file.parentFile!!
            val before=folder.listFiles()!!.toSet()
            val constrained=WorksheetImages(context) { PDF_WORKSPACE_BYTES + 1024 }
            try {
                constrained.pdf(listOf(photo))
                fail("No space for the intermediate PDF")
            } catch (_: InsufficientSpace) { }
            assertEquals(before,folder.listFiles()!!.toSet())
            assertTrue(photo.file.length()>0)
        } finally { photo.file.delete() }
        Unit
    }

    @Test fun cancelAndReleaseOnlyOurWorkingCopies() = runBlocking {
        val photo=image(Color.WHITE,true)
        try {
            val folder=photo.file.parentFile!!
            val before=folder.listFiles()!!.toSet()
            val job=launch {
                cancel()
                engine.pdf(listOf(photo))
            }
            job.join()
            assertTrue(job.isCancelled)
            assertEquals(before,folder.listFiles()!!.toSet())
            val uri=engine.pdf(listOf(photo))
            engine.release(engine.uri(photo.file))
            assertTrue(photo.file.exists())
            val pdf=File(folder,uri.lastPathSegment!!)
            assertTrue(pdf.exists())
            PdfInput(context).open(uri) { _,doc -> assertEquals(1,doc.pageCount) }
            PdfInput(context).open(uri) { _,doc -> assertEquals(1,doc.pageCount) }
            engine.release(uri)
            assertFalse(pdf.exists())
            assertEquals(before,folder.listFiles()!!.toSet())
        } finally { photo.file.delete() }
        Unit
    }
}
