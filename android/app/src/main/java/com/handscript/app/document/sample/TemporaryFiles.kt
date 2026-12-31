package com.handscript.app.document.sample

import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * withContext can discard a finished result on cancellation while returning to the UI.
 * The worker owns partially written files. This helper owns the completed copy until
 * the UI accepts it (including the case where a system picker cannot be launched).
 */
internal suspend fun <T : Any> deliverTemporary(
    create: suspend () -> T, discard: (T) -> Unit, accept: (T) -> Unit
) {
    var pending: T? = null
    try {
        val result = withContext(Dispatchers.IO) { create().also { pending = it } }
        accept(result)
        pending = null
    } finally {
        pending?.let(discard)
    }
}

private val snapshotName = Regex("""hw_in_[0-9]+[.]pdf""")
private val worksheetName = Regex("""sheet_[0-9]+[.](jpg|image|pdf)""")
private val exportName = Regex("""(sheet|paper)_[0-9]+[.](pdf|part)""")

/** Call once before opening documents. Never walk other caches or user-selected locations. */
internal fun clearAbandonedFiles(cache: File, now: Long = System.currentTimeMillis()) {
    val cutoff = now - 86_400_000L
    fun clean(directory: File, pattern: Regex, stale: (File) -> Boolean) {
        directory.listFiles()?.forEach {
            if (pattern.matches(it.name) && it.isFile && stale(it)) it.delete()
        }
    }
    clean(cache, snapshotName) { true }
    clean(File(cache,"worksheets"), worksheetName) { it.lastModified() < cutoff }
    clean(File(cache,"exports"), exportName) { it.extension == "part" || it.lastModified() < cutoff }
}
