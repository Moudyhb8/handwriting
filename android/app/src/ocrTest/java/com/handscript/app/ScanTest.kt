package com.handscript.app

import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.document.sample.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ScanTest {
    @Test fun incompleteValueTableDoesNotSilentlyLoseAColumn() = runBlocking {
        val instrument = InstrumentationRegistry.getInstrumentation()
        org.junit.Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("releaseTable")=="yes")
        val context = instrument.targetContext
        val file = File(context.cacheDir, "exports/release-table.pdf")
        val uri = FileProvider.getUriForFile(context,context.packageName+".fileprovider",file)
        val input = PdfInput(context)
        val page = input.worksheet(uri) { _,_ -> }.single()
        val ex = com.handscript.app.ai.local.LocalWorksheetSolver().solve(listOf(page)).exercises
        assertEquals(page.imageText, listOf("1a","1b","2","3","4"),ex.map { it.exerciseId })
        assertTrue(ex[1].finalResult.isBlank() && ex[1].uncertainty!=null)
        val table=ex.last()
        assertTrue(page.imageText,table.uncertainty!=null)
        assertEquals(page.imageText, listOf(listOf("x","1","2","4"),listOf("y","6","10","18")),table.table)
        File(context.cacheDir,"exports/table-result.txt").writeText(page.imageText.orEmpty()+"\n"+table.toString())
    }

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
