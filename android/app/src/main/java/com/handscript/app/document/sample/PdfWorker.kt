package com.handscript.app.document.sample

import android.app.Service
import android.content.*
import android.os.*
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.cos.*
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.*
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** No app permissions or profile directory in this process. Only a read-only descriptor crosses in. */
class PdfWorker : Service() {
    private val worker = HandlerThread("pdf").apply { start() }
    override fun onBind(intent: Intent): IBinder = Messenger(Handler(worker.looper) { msg ->
        val result = runCatching {
            PDFBoxResourceLoader.init(applicationContext)
            @Suppress("DEPRECATION")
            val fd = requireNotNull(msg.data.getParcelable<ParcelFileDescriptor>("file"))
            ParcelFileDescriptor.AutoCloseInputStream(fd).use { stream ->
                PDDocument.load(stream).use { doc ->
                    require(!doc.isEncrypted && doc.numberOfPages in 1..50)
                    val output = Bundle()
                    if (msg.what==POSITIONS) {
                        output.putByteArray("layout",PositionReader().extract(doc).pack())
                    } else {
                        var remaining = 55000
                        for ((i,page) in doc.pages.withIndex()) {
                            if (msg.what == TEXT) {
                                val value = PDFTextStripper().apply {
                                    startPage = i+1
                                    endPage = i+1
                                    sortByPosition = true
                                }.getText(doc)
                                remaining -= value.length
                                require(remaining >= 0)
                                output.putString("$i",value)
                            } else {
                                // InkList uses bottom-left user space. Convert to displayed crop coordinates.
                                val box = page.cropBox
                                var count = 0
                                for (annotation in page.annotations) {
                                    if (annotation.subtype != "Ink") continue
                                    val paths = annotation.cosObject.getDictionaryObject(COSName.getPDFName("InkList")) as? COSArray ?: continue
                                    for (path in paths) {
                                        val points = (path as? COSArray)?.toFloatArray() ?: continue
                                        if (points.size < 4 || points.size%2 != 0) continue
                                        remaining -= points.size
                                        require(remaining >= 0 && count < 1200)
                                        for (j in points.indices step 2) {
                                            val x = points[j]-box.lowerLeftX
                                            val y = box.upperRightY-points[j+1]
                                            val (u,v) = when (page.rotation) {
                                                90 -> box.height-y to x
                                                180 -> box.width-x to box.height-y
                                                270 -> y to box.width-x
                                                else -> x to y
                                            }
                                            points[j] = u
                                            points[j+1] = v
                                        }
                                        output.putFloatArray("$i/${count++}",points)
                                    }
                                }
                                output.putInt("$i",count)
                            }
                        }
                    }
                    output
                }
            }
        }
        runCatching { msg.replyTo.send(Message.obtain().apply {
            what = if (result.isSuccess) 1 else 0
            data = result.getOrNull() ?: Bundle()
        }) }
        true
    }).binder

    override fun onDestroy() {
        worker.quitSafely()
        super.onDestroy()
    }

    companion object {
        const val TEXT = 1
        const val INK = 2
        const val POSITIONS = 3
        suspend fun read(context: Context, file: File, mode: Int): Bundle = withContext(Dispatchers.Main) {
            var bound = false
            lateinit var connection: ServiceConnection
            try {
                withTimeoutOrNull(20000) {
                    suspendCancellableCoroutine<Bundle> { cont ->
                        fun fail() { if (cont.isActive) cont.resumeWithException(IOException("PDF")) }
                        connection = object : ServiceConnection {
                            override fun onServiceDisconnected(name: ComponentName) = fail()
                            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                                runCatching {
                                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                                        Messenger(binder).send(Message.obtain().apply {
                                            what = mode
                                            data = Bundle().apply { putParcelable("file",fd) }
                                            replyTo = Messenger(Handler(Looper.getMainLooper()) {
                                                if (it.what != 1) fail() else if (cont.isActive) cont.resume(it.data)
                                                true
                                            })
                                        })
                                    }
                                }.onFailure { fail() }
                            }
                        }
                        bound = context.bindService(Intent(context,PdfWorker::class.java),connection,Context.BIND_AUTO_CREATE)
                        if (!bound) fail()
                    }
                } ?: throw IOException("PDF timeout")
            } finally { if (bound) context.unbindService(connection) }
        }
    }
}
