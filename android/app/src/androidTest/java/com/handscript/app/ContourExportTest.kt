package com.handscript.app

import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.ai.local.sheet
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.*
import org.junit.Assert.*
import java.io.File

class ContourExportTest {
    @Test fun replayAndShuffle() = runBlocking {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("sampleReplay")=="yes")
        val dir=File(instrumentation.targetContext.cacheDir,"sample-replay")
        fun profile()=Json { ignoreUnknownKeys=true }.decodeFromString<HandwritingProfile>(File(dir,"profile.json").readText())
        val saved=DocumentContent.fromJson(File(dir,"doc.json").readText())
        val doc=saved.copy(body=saved.solution!!.sheet(saved.seed).body)
        val paper=preparePaper(doc,profile())
        fun record(p:Paper,name:String) {
            File(dir,name+".tsv").bufferedWriter().use { out ->
                out.appendLine("page\tchar\tsample\tvariant\tsource\tkind\tx\ty\twidth\theight\tbaseline\tpen\tadvance\tshift\tsx\tsy")
                p.pages.forEachIndexed { index,page -> for(l in page.letters) {
                    val g=l.glyph ?: continue
                    val key=g.variantId.substringBefore("@")
                    out.appendLine(listOf(index,l.value.singleOrNull()?.code ?: -1,key.hashCode(),g.variantId.hashCode(),
                        g.origin,if(g.maskPng==null) "path" else "mask",l.x+g.leftBearing*p.size/100,l.baseline,
                        g.width*p.size/100,g.height*p.size/100,g.baseline*p.size/100,g.strokeThickness*p.size/100,
                        l.advance,l.pose.shift*p.size,l.pose.width,l.pose.height).joinToString("\t"))
                } }
            }
        }
        record(paper,"solution")
        val stress=doc.copy(body=listOf("n","2","0").joinToString("\n") { List(10){_->it}.joinToString(" ") }+
            "\nnn beginnend Minuten 22 00 08:28\nBeginn\tEnde\n08:28\t08:28")
        val proof=preparePaper(stress,profile())
        record(proof,"stress")
        val again=preparePaper(stress,profile())
        fun forms(p:Paper)=p.pages.flatMap { it.letters }.map { it.glyph?.strokes }
        assertEquals(forms(proof),forms(again))
        assertNotEquals(forms(proof),forms(preparePaper(stress.copy(seed=stress.seed+1),profile())))
        for(ch in listOf("n","2","0")) assertTrue(proof.pages.flatMap { it.letters }.filter { it.value==ch }
            .map { it.glyph!!.strokes }.distinct().size>=5)
        assertTrue(proof.pages.any { it.tables.isNotEmpty() })
        assertTrue(paper.pages.size==1)
        PaperPainter(proof).export(dir) { _,_-> }.copyTo(File(dir,"stress.pdf"),overwrite=true)
        Unit
    }
}
