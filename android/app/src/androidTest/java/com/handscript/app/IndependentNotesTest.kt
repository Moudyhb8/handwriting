package com.handscript.app

import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*
import java.io.File
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class IndependentNotesTest {
    @Test fun joinedMiddleKeepsTrueOffsets() {
        // The narrow stems have a true white gap either side of one joined unit.
        val w=82
        val tile=NoteLine(1,w,30,ByteArray(w*30) { i ->
            val x=i%w;val y=i/w
            if (x in 0..3 && y>3 || x in 78..81 && y>3 || x in 4..6 && y>24 || x in 75..77 && y>24 || x in 10..14 || x in 67..71 ||
                (x in 10..71 && y in 23..27)) -1 else 0
        })
        val p=HandwritingProfile.create("Segments")
        val bar=tile.crop(0..6)!!
        assertTrue(tile.reviewedLetters("illi",NoteMatch(p)).isEmpty())
        val known=NoteMatch(p.learn("l",bar.sample("l")))
        val found=tile.reviewedLetters("lool",known)
        assertEquals(listOf(0,3),found.map { it.offset })
        assertTrue(found.all { it.label=="l" && it.tile.width==7 })
        assertTrue(tile.reviewedLetters("boob",known).isEmpty())
    }

    @Test fun unsampledBinsDifferFromRealWhiteSpace() {
        val tile=NoteLine(1,3,5,ByteArray(15) { if(it%3==1) 0 else -1 })
        val raw=tile.fingerprint()
        assertEquals(10,raw.count { it=='X' })
        val full=raw.sampledGrid(3,5)
        assertEquals(("XXXXXXXXAAAAAAAAXXXXXXXX").repeat(12),full)
        assertEquals(raw,raw.sampledGrid(24,12))
        val larger=NoteLine(1,12,20,ByteArray(240) { if(it%12 in 4..7) 0 else -1 })
        assertEquals(full,larger.fingerprint().sampledGrid(12,20))
        val match=NoteMatch(HandwritingProfile.create("Grid").learn("u",tile.sample("u")))
        assertEquals("u",match.direct(larger))
    }

    @Test fun splitPages() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("recognition")=="local")
        val dir=InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val items=File(dir,"split-notes.tsv").readLines().map { row ->
            val (source,label,w,h,encoded)=row.split('\t')
            val tile=NoteLine(1,w.toInt(),h.toInt(),java.util.Base64.getDecoder().decode(encoded))
            Triple(source,label,requireNotNull(tile.crop(0 until tile.width)))
        }
        val train=items.filter { it.first=="H023" }
        val check=items.filter { it.first in setOf("H096","H024","H025") }
        assertEquals(1,check.map { it.first }.distinct().size)
        assertTrue(train.isNotEmpty() && check.isNotEmpty() && train.size+check.size==items.size)
        val start=System.nanoTime()
        var profile=HandwritingProfile.create("Separate pages")
        for ((_,label,tile) in train) profile=profile.learn(label,tile.sample(label))
        val match=NoteMatch(profile)
        val ready=System.nanoTime()
        val known=train.map { it.second }.toSet()
        val labels=check.map { it.second }.toSet()
        val report=StringBuilder("label,available,top1,top3,choices,shown,correct,wrong,unknown\n")
        for ((_,label,tile) in check) {
            assertFalse(train.any { it.third.fingerprint()==tile.fingerprint() })
            val rank=match.topThree(tile)
            val shown=match.choices(tile)
            val first=match.suggest(tile)
            assertEquals(first,shown.singleOrNull())
            report.appendLine(listOf(label,label in known,rank.firstOrNull()==label,label in rank,shown.size,
                label in shown,first==label,first!=null && first!=label,first==null).joinToString(","))
        }
        val stop=System.nanoTime()
        File(dir,"split-report.csv").writeText(report.toString())
        File(dir,"split-time.txt").writeText("profile_us=${(ready-start)/1000} rank_us=${(stop-ready)/1000} " +
            "profile_labels=${profile.glyphs.size} evaluation_labels=${labels.size} " +
            "shared_labels=${known.intersect(labels).size} reviewed=${check.size}\n")
    }
}
