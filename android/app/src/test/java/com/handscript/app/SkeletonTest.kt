package com.handscript.app

import com.handscript.app.document.pdf.sampleSkeleton
import com.handscript.app.handwriting.model.BoundingBox
import com.handscript.app.handwriting.model.Glyph
import org.junit.Assert.*
import org.junit.Test

class SkeletonTest {
    private val sample = Glyph(Glyph.idFor('i'),'i'.code,emptyList(),BoundingBox.EMPTY,
        48f,48f,48f,54f,variantId="control")

    private fun trace(ink: (Int,Int) -> Boolean) = sampleSkeleton(
        ByteArray(48*48) { if (ink(it%48,it/48)) -1 else 0 },48,48,sample
    )

    @Test fun smallDetachedDotSurvivesThinning() {
        for (size in 1..8) {
            val paths = trace { x,y ->
                x in 20 until 20+size && y in 4 until 4+size || x in 19..24 && y in 18..44
            }
            assertEquals("dot size $size",2,paths.size)
            assertEquals(1,paths.count { stroke -> stroke.points.all { it.y < 12f } })
            assertEquals(1,paths.count { stroke -> stroke.points.all { it.y > 17f } })
        }
    }

    @Test fun loopClosesAndDoesNotCrossTheCounter() {
        val points = trace { x,y ->
            x in 6..41 && y in 4..43 && (x !in 12..35 || y !in 10..37)
        }.single().points
        assertEquals(points.first().x,points.last().x,0f)
        assertEquals(points.first().y,points.last().y,0f)
        assertTrue(points.size>90)
        assertFalse(points.any { it.x in 13f..34f && it.y in 11f..36f })
    }

    @Test fun twoDotsAtCropBoundaryStaySeparate() {
        val paths = trace { x,y -> y in 0..1 && (x in 0..1 || x in 46..47) }
        assertEquals(2,paths.size)
        assertTrue(paths.all { it.points.size == 1 })
    }

    @Test fun twoHorizontalStrokesRemainIndependent() {
        val paths = trace { x,y -> x in 3..44 && (y in 14..18 || y in 30..34) }
        assertEquals(2,paths.size)
        for (stroke in paths) {
            assertTrue(stroke.points.maxOf { it.x } - stroke.points.minOf { it.x } > 30f)
            assertEquals(1,stroke.points.map { it.y }.distinct().size)
        }
    }
}
