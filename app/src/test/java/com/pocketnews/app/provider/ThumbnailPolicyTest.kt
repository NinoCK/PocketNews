package com.pocketnews.app.provider

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailPolicyTest {

    private fun assertWithinCap(g: ThumbnailGeometry) {
        assertTrue("short side ${g.width}x${g.height}", minOf(g.width, g.height) <= 256)
        assertTrue("long side ${g.width}x${g.height}", maxOf(g.width, g.height) <= 512)
        assertTrue("aspect ${g.width}x${g.height}", maxOf(g.width, g.height) <= 2 * minOf(g.width, g.height) + 1)
    }

    @Test fun landscapeIsScaledToTheShortSide() {
        val g = thumbnailGeometry(1600, 900)
        assertEquals(ThumbnailGeometry(0, 0, 1600, 900, 455, 256), g)
        assertWithinCap(g)
    }

    @Test fun portraitIsScaledToTheShortSide() {
        val g = thumbnailGeometry(600, 800)
        assertEquals(ThumbnailGeometry(0, 0, 600, 800, 256, 341), g)
        assertWithinCap(g)
    }

    @Test fun panoramaIsCentreCroppedToTwoToOne() {
        val g = thumbnailGeometry(3000, 500)
        assertEquals(ThumbnailGeometry(1000, 0, 1000, 500, 512, 256), g)
        assertWithinCap(g)
    }

    @Test fun tallImageIsCentreCroppedToOneToTwo() {
        val g = thumbnailGeometry(300, 1500)
        assertEquals(ThumbnailGeometry(0, 450, 300, 600, 256, 512), g)
        assertWithinCap(g)
    }

    @Test fun smallImagesAreNotEnlarged() {
        assertEquals(ThumbnailGeometry(0, 0, 120, 80, 120, 80), thumbnailGeometry(120, 80))
        // Still cropped to 2:1, still not enlarged.
        assertEquals(ThumbnailGeometry(50, 0, 100, 50, 100, 50), thumbnailGeometry(200, 50))
        assertEquals(ThumbnailGeometry(0, 0, 1, 1, 1, 1), thumbnailGeometry(1, 1))
    }

    @Test fun squareAndExactlyTwoToOne() {
        assertEquals(ThumbnailGeometry(0, 0, 1024, 1024, 256, 256), thumbnailGeometry(1024, 1024))
        assertEquals(ThumbnailGeometry(0, 0, 1024, 512, 512, 256), thumbnailGeometry(1024, 512))
    }

    @Test fun manySizesStayWithinTheCap() {
        for (w in listOf(1, 7, 255, 256, 257, 511, 512, 513, 1000, 4096, 9999)) {
            for (h in listOf(1, 3, 100, 256, 300, 700, 2048, 8000)) {
                val g = thumbnailGeometry(w, h)
                assertTrue(g.cropX >= 0 && g.cropY >= 0)
                assertTrue(g.cropX + g.cropWidth <= w && g.cropY + g.cropHeight <= h)
                assertTrue(g.width <= g.cropWidth && g.height <= g.cropHeight)
                assertTrue(maxOf(g.width, g.height) <= 512)
                assertTrue(minOf(g.width, g.height) <= 256)
            }
        }
    }

    @Test fun failuresAreRememberedForFifteenMinutes() {
        var now = 1_000_000L
        val memory = FailureMemory(clock = { now })
        assertFalse(memory.hasFailed("a"))
        memory.markFailed("a")
        assertTrue(memory.hasFailed("a"))
        assertFalse(memory.hasFailed("b"))
        now += 15 * 60 * 1000L - 1
        assertTrue(memory.hasFailed("a"))
        now += 1
        assertFalse(memory.hasFailed("a"))
        assertEquals(0, memory.size)
    }

    @Test fun aFailureCanBeForgotten() {
        val memory = FailureMemory(clock = { 0L })
        memory.markFailed("a")
        memory.forget("a")
        assertFalse(memory.hasFailed("a"))
    }

    @Test fun failureMemoryIsBounded() {
        var now = 0L
        val memory = FailureMemory(retryAfterMs = 100, maxEntries = 3, clock = { now })
        memory.markFailed("a")
        now = 10
        memory.markFailed("b")
        now = 20
        memory.markFailed("c")
        now = 30
        memory.markFailed("d") // full: the oldest ("a") goes
        assertEquals(3, memory.size)
        assertFalse(memory.hasFailed("a"))
        assertTrue(memory.hasFailed("b") && memory.hasFailed("c") && memory.hasFailed("d"))
        now = 125
        memory.markFailed("e") // full again: the expired ones ("b", "c") go first
        assertTrue(memory.hasFailed("d") && memory.hasFailed("e"))
        assertEquals(2, memory.size)
    }
}
