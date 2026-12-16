package com.handscript.app

import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.document.sample.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ScanTest {
    @Test fun germanEnglishImageOnly() = runBlocking {
        val instrument = InstrumentationRegistry.getInstrumentation()
        val context = instrument.targetContext
        val file = File(context.cacheDir, "exports/ocr.pdf")
        file.parentFile!!.mkdirs()
        instrument.context.assets.open("ocr.pdf").use { src -> file.outputStream().use { src.copyTo(it) } }
        val uri = FileProvider.getUriForFile(context, context.packageName+".fileprovider", file)
        val p = ScanReader.read(PdfInput(context), uri) { _,_ -> }.single()
        val text = p.lines.joinToString(" ") { it.text }
        assertTrue(text, "Wasser ist klar" in text && "water is clear" in text)
        for ((key,base) in listOf("Wasser" to 90, "water" to 165)) {
            val rect = p.lines.first { key in it.text }.bounds
            assertEquals(32f, rect.left, 6f)
            assertEquals(base.toFloat(), rect.bottom, 8f)
            assertTrue(rect.width()>100 && rect.height()>10)
        }
    }
}
