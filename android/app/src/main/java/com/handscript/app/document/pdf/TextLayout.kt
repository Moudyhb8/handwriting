package com.handscript.app.document.pdf

import java.io.*
import java.util.Base64
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream

/** Coordinates in physical points, measured from the displayed crop's top left. */
data class Anchor(val offset: Int, val x: Float, val y: Float, val pt: Float,
                  val advance: Float, val angle: Float, val cap: Float)

data class TextPage(val width: Float, val height: Float, val text: String, val anchors: List<Anchor>)

class TextLayout(val pages: List<TextPage>) {
    val body = pages.joinToString("\n\n") { it.text }
    init {
        require(pages.size in 1..50 && body.length<=50000)
        for (page in pages) {
            require(page.width in 50f..3000f && page.height in 50f..3000f)
            var last=-1
            for (a in page.anchors) {
                require(a.offset>last && a.offset in page.text.indices && !page.text[a.offset].isLowSurrogate())
                require(a.x in -6000f..6000f && a.y in -6000f..6000f && a.pt in .01f..3000f)
                require(a.advance in 0f..6000f && a.angle in -540f..540f && a.cap in .4f..1.1f)
                last=a.offset
            }
        }
    }

    // One bounded binary payload travels across Binder and survives URI expiry in the document JSON.
    fun pack(): ByteArray {
        val bytes=ByteArrayOutputStream()
        DataOutputStream(DeflaterOutputStream(bytes)).use { out ->
            out.writeInt(1)
            out.writeInt(pages.size)
            for (p in pages) {
                out.writeFloat(p.width)
                out.writeFloat(p.height)
                val text=p.text.toByteArray()
                out.writeInt(text.size)
                out.write(text)
                out.writeInt(p.anchors.size)
                for (a in p.anchors) {
                    out.writeInt(a.offset)
                    out.writeFloat(a.x)
                    out.writeFloat(a.y)
                    out.writeFloat(a.pt)
                    out.writeFloat(a.advance)
                    out.writeFloat(a.angle)
                    out.writeFloat(a.cap)
                }
            }
        }
        require(bytes.size()<=MAX_BYTES)
        return bytes.toByteArray()
    }

    companion object {
        const val MAX_BYTES=550000
        fun fromSaved(encoded: String): TextLayout {
            require(encoded.length<=MAX_BYTES*4/3+4)
            return unpack(Base64.getDecoder().decode(encoded))
        }

        fun unpack(bytes: ByteArray): TextLayout {
            require(bytes.size<=MAX_BYTES)
            return DataInputStream(InflaterInputStream(bytes.inputStream())).use { input ->
                require(input.readInt()==1)
                var remaining=50000
                val count=input.readInt().also { require(it in 1..50) }
                val result=TextLayout(List(count) {
                    val w=input.readFloat()
                    val h=input.readFloat()
                    val n=input.readInt().also { require(it in 0..remaining*4) }
                    val text=ByteArray(n).also { input.readFully(it) }.decodeToString(throwOnInvalidSequence=true)
                    remaining-=text.length
                    require(remaining>=0)
                    val num=input.readInt().also { require(it in 0..text.length) }
                    val anchors=List(num) {
                        Anchor(input.readInt(),input.readFloat(),input.readFloat(),input.readFloat(),
                            input.readFloat(),input.readFloat(),input.readFloat())
                    }
                    TextPage(w,h,text,anchors)
                })
                require(input.read()==-1)
                result
            }
        }
    }
}
