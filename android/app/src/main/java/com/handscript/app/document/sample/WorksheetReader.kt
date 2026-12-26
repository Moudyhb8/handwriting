package com.handscript.app.document.sample

import android.net.Uri
import com.handscript.app.ai.local.WorksheetPage
import com.handscript.app.document.pdf.TextPage
import kotlinx.coroutines.*
import kotlin.math.abs

// Read the PDF once, so a changing provider cannot substitute a different image on the second pass.
suspend fun PdfInput.worksheet(uri: Uri, progress: (Int, Int) -> Unit): List<WorksheetPage> =
    readWorksheet(uri,progress,null)

internal suspend fun PdfInput.readWorksheet(uri:Uri,progress:(Int,Int)->Unit,
    capture:((android.graphics.pdf.PdfRenderer.Page)->Unit)?):List<WorksheetPage> = open(uri) { file, pdf ->
    if(capture!=null && pdf.pageCount>6) throw com.handscript.app.ai.remote.AiRemoteException("limit_size")
    progress(0, pdf.pageCount)
    val formatted = try { positions(file, pdf.pageCount).pages }
        catch (e: java.io.IOException) { if (!ScanReader.available) throw e else emptyList() }
    var remaining = 50000
    List(pdf.pageCount) { index ->
        currentCoroutineContext().ensureActive()
        val text = formatted.getOrNull(index)?.worksheetText().orEmpty()
        if(capture!=null) pdf.openPage(index).use { capture(it) }
        var failed = false
        val image = if (!ScanReader.available) null else try {
            pdf.openPage(index).use { page ->
                val pieces = ScanReader.worksheet(page).sortedBy { it.bounds.centerY() }
                val rows = mutableListOf<MutableList<ScanLine>>()
                for (line in pieces) {
                    val last = rows.lastOrNull()?.firstOrNull()?.bounds
                    if (last == null || abs(line.bounds.centerY() - last.centerY()) > last.height() * .5f)
                        rows.add(mutableListOf())
                    rows.last().add(line)
                }
                rows.joinToString("\n") { row ->
                    valueRow(row.sortedBy { it.bounds.left }.joinToString(" ") { it.text })
                }
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { failed = true; null }
        remaining -= image?.length ?: 0
        require(remaining >= 0)
        progress(index + 1, pdf.pageCount)
        WorksheetPage(text, image, failed)
    }
}

private fun TextPage.worksheetText(): String {
    val result = StringBuilder(text)
    // Keep an elevated digit distinct from a two-digit base. Never synthesize a missing fraction bar.
    for (i in anchors.lastIndex downTo 1) {
        val prev = anchors[i-1]
        val a = anchors[i]
        if (a.angle == 0f && prev.angle == 0f && a.offset == prev.offset + 1 &&
            text[prev.offset].isLetterOrDigit() && text[a.offset].isDigit() && a.pt < prev.pt * .89f &&
            prev.y - a.y in prev.pt * .2f..prev.pt * .85f)
            result.insert(a.offset, '^')
    }
    return result.lines().joinToString("\n", transform = ::valueRow)
}

// The two readers may report a table header as either x or X. Keep every numeric cell separate.
private fun valueRow(line: String): String {
    if (!Regex("""\s*[xX](?:\s+-?\d+){2,10}\s*""").matches(line)) return line
    return line.trim().lowercase().replace(Regex("""\s+"""), "|")
}
