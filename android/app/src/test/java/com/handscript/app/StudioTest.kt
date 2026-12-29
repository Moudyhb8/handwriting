package com.handscript.app

import com.handscript.app.document.sample.*
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class StudioTest {
    private val engine=HandwritingEngine()
    private val empty=HandwritingProfile.create("synthetic")

    @Test fun onlyConfirmedInkCountsAndCanSuggestLabels() {
        val mask = NoteLine(1,24,24,ByteArray(24*24) {
            if (it%24 in 1..5 || it/24 in 18..23) -1 else 0
        })
        val real = Glyph(Glyph.idFor('a'),'a'.code,emptyList(),BoundingBox.EMPTY,
            70f,60f,60f,68f,variantId="sample",maskPng="test",inkGrid=mask.fingerprint())
        val estimated = real.copy(source="style-estimate")
        for (invalid in listOf(estimated,real.copy(isFallback=true),real.copy(quality="UNCLEAR"))) {
            val imported = empty.withGlyph(invalid)
            assertTrue(imported.coverage().real.isEmpty())
            assertNull(NoteMatch(imported).suggest(mask))
        }
        val draft = empty.flagUncertain("a").copy(approximations=mapOf("a" to estimated))
        assertEquals(Origin.ESTIMATE,draft.approximations["a"].origin)
        assertEquals(Origin.FALLBACK,draft.approximations["z"].origin)
        assertEquals(listOf('a','z'),draft.missingCharacters("a z".toList()))
        assertNull(NoteMatch(draft).suggest(mask))
        val confirmed = draft.addSamples(listOf(real)).flagUncertain("a")
        assertEquals(setOf('a'),confirmed.coverage().real)
        assertEquals(listOf('z'),confirmed.missingCharacters("a z".toList()))
        assertTrue(confirmed.uncertainCharacters.isEmpty() && confirmed.approximations.isEmpty())
        assertEquals("a",NoteMatch(confirmed).suggest(mask))
    }

    @Test fun repeatedImportIsIdempotent() {
        val samples=List(8) { i -> Glyph("U+0061",97,emptyList(),BoundingBox.EMPTY,70f,60f,70f,68f,
            variantId="v$i",maskPng="test$i") }
        val p=empty.addSamples(samples.take(1))
        assertEquals(p,p.addSamples(listOf(samples.first().copy(variantId="again"))))
        assertEquals(5,p.addSamples(samples).variantsFor('a').size)
    }

    @Test fun replayedPathsDoNotCrowdOutRealVariants() {
        val points = listOf(StrokePoint(0f,0f,0), StrokePoint(2f,4f,10), StrokePoint(5f,1f,20))
        val first = writtenForm("a", listOf(Stroke(points)))
        val stroke = first.strokes.single()
        val replay = first.copy(variantId="again", strokes=listOf(Stroke(
            stroke.points.map { it.copy(timestampMs=it.timestampMs+500) }, strokeIndex=2)))
        val changed = replay.copy(variantId="changed", strokes=listOf(Stroke(
            stroke.points.mapIndexed { i, point -> if (i==1) point.copy(x=point.x+.5f) else point })))
        for ((label, part) in listOf("a" to false, "an" to true, "also" to false)) {
            val recorded = empty.learn(label, first, part)
            assertSame(recorded, recorded.learn(label, replay, part))
            assertNotEquals(recorded, recorded.learn(label, changed, part))
        }
        val pressure = replay.copy(strokes=listOf(Stroke(stroke.points.map { it.copy(pressure=.85f) })))
        assertEquals(2,empty.addSamples(listOf(first,pressure)).variantsFor('a').size)
    }

    @Test fun proposedSamplesMeetBothThresholdsWithoutRepeatedCharacters() {
        for (samples in listOf("", "a", "1234567890", "0123456=", "012345+=", "abcdefghi", "0123456789+ä")) {
            val coverage = Coverage(samples.toSet())
            val letters = coverage.suggestedLetters().take(coverage.missingLetterCount)
            val math = coverage.suggestedMath().take(coverage.missingMathCount)
            assertTrue((letters + math).none { it in coverage.real })
            assertEquals(math.length,math.toSet().size)
            assertTrue(Coverage((samples+letters).toSet()).text)
            assertTrue(Coverage((samples+math).toSet()).math)
            assertTrue(CompactSheet.missingFor(Workbook.FULL,coverage.real).containsAll(letters.toList()))
            assertTrue(CompactSheet.missingFor(Workbook.MATH,coverage.real).containsAll(math.toList()))
        }
        val digits = Coverage("0123456789".toSet())
        assertEquals(2,digits.missingMathCount)
        assertFalse(Coverage("012345+=".toSet()).fits(requiresLetters=true))
    }

    @Test fun flatPenStrokeFits() {
        val n=com.handscript.app.handwriting.normalize.GlyphNormalizer()
        val g=n.normalize('-',listOf(Stroke(listOf(StrokePoint(0f,20f,0),StrokePoint(350f,20f,1)))))
        assertTrue(g.advanceWidth in 50f..110f)
        assertTrue(g.baseline>25)
    }

    @Test fun idsAreStable() {
        assertEquals("agimä?",Sheet.sets.first())
        assertEquals(6,Sheet.sets.size)
        assertEquals(Sheet.alphabet.length,Sheet.alphabet.toSet().size)
        for (c in "ÄÖÜäöüßABZaz09!?") assertTrue(c in Sheet.alphabet)
        Sheet.sets.indices.forEach { index ->
            assertTrue(Sheet.cells(index).all { it.x+it.w<Sheet.WIDTH && it.y+it.h<Sheet.HEIGHT })
        }
    }

    @Test fun croppedQuarterTurns() {
        for (turn in 0..3) {
            val w=if(turn%2==0) 585 else 832
            val h=if(turn%2==0) 832 else 585
            val bitmap=IntArray(w*h){-1}
            fun rotate(x: Int,y: Int): Pair<Int,Int> = when(turn) {
                0 -> x-5 to y-5
                1 -> 836-y to x-5
                2 -> 589-x to 836-y
                else -> y-5 to 589-x
            }
            fun block(x: Int,y: Int,r: Int) {
                for (j in y-r until y+r) for (i in x-r until x+r) {
                    val (u,v)=rotate(i,j)
                    bitmap[v*w+u]=0
                }
            }
            Sheet.corners.forEach { (x,y) -> block(x,y,7) }
            for (i in 0..11) if (Sheet.code(3) and (1 shl i)!=0) block(236+i*11,24,4)
            val registration=Register.find(w,h,bitmap)
            assertEquals(3,registration.page)
            val point=registration.map(150f,210f)
            val expected=rotate(150,210)
            assertEquals(expected.first.toFloat(),point.x,1.1f)
            assertEquals(expected.second.toFloat(),point.y,1.1f)
        }
    }
    @Test(expected=IllegalArgumentException::class) fun rejectUnmarked() {
        Register.find(595,842,IntArray(595*842){-1})
    }

    @Test fun separatedInkAndReference() {
        val blank=IntArray(10000){ -1 }
        for (i in 0..99) blank[6700+i]=0
        val copy=blank.clone()
        fun mask(ch: Char) = InkMask.extract(100,100,copy,blank,ch)
        assertEquals(Quality.EMPTY,mask('i').quality)
        fun square(x: Int,y: Int,size: Int) {
            for (dy in 0 until size) for (dx in 0 until size) copy[(y+dy)*100+x+dx]=0
        }
        square(40,40,25)
        square(40,14,5)
        assertEquals(51,mask('i').height)
        square(55,14,5)
        assertEquals(Quality.OK,mask('ä').quality)
        assertEquals(255,mask('ä').alpha[15].toInt() and 255)
        square(1,1,7)
        assertEquals(Quality.EDGE,mask('ä').quality)
    }

    @Test fun ambiguousFields() {
        val copy=IntArray(10000) { if (it/100 in 20..50 && (it%100 in 20..35 || it%100 in 60..75)) 0 else -1 }
        assertEquals(Quality.UNCLEAR,InkMask.extract(100,100,copy,IntArray(10000){-1},'a').quality)
    }

    @Test fun unicodeAndLists() {
        assertEquals("Äpfel\n\n1. flink\n2. finden",TypedText.clean("A\u0308p-\r\nfel\r\n\r\n1. ﬂink\n2. ﬁnden"))
        assertEquals(listOf("ä","🌻","ß"),engine.layout(DocumentContent(body="a\u0308🌻ß"),empty).missing.toList())
    }

    @Test fun stableParagraph() {
        val base=Glyph("U+0061",97,emptyList(),BoundingBox.EMPTY,70f,60f,70f,68f,variantId="one")
        val profile=empty.withGlyph(base).withGlyph(base.copy(variantId="two"))
        fun ids(body: String,seed: Long) = engine.layout(DocumentContent(body=body,seed=seed),profile)
            .pages.last().letters.takeLast(16).map { it.glyph!!.variantId }
        val text="a".repeat(16)
        assertEquals(ids(text,8),ids("aa\n$text",8))
        assertNotEquals(ids(text,8),ids(text,22))
    }

    @Test fun cardsFollowReadingOrder() {
        val pages=engine.layout(DocumentContent(body="1\n\n2\n\n3\n\n4\n\n5",studyCards=true),empty).pages
        assertEquals(2,pages.size)
        val a=pages[0].letters
        assertEquals(4,a.size)
        assertTrue(a[1].x>a[0].x && a[2].baseline>a[0].baseline)
        assertEquals("5",pages[1].letters.first().value)
    }

    @Test fun layoutGolden() {
        val d=DocumentContent(body="ch ei ll st\n\nÄ",sizePt=16f,marginMm=25.4f)
        val letters=engine.layout(d,empty).pages.single().letters
        assertEquals("cheillstÄ",letters.joinToString("") { it.value })
        assertEquals(listOf(7200,8288,10064,11152,12928,14016,15792,16880,7200),
            letters.map { (it.x*100).roundToInt() })
        assertEquals(140.8f,letters.last().baseline,.01f)
    }

    @Test fun pagesAndWordWrap() {
        val d=DocumentContent(body=("Handwriting ".repeat(1200)),sizePt=24f)
        val paper=engine.layout(d,empty)
        assertTrue(paper.pages.size>10)
        for (page in paper.pages) {
            assertEquals(0,page.letters.size%11)
            assertTrue(page.letters.all { it.x+it.advance<545 && it.baseline<792 })
        }
    }
}
