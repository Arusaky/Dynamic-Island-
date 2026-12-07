package com.akira.island.service

import com.akira.island.core.Turn
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer

class Wave1PerformanceTest {
    @Test
    fun packRgbaBufferRespectsRowStrideAndFeedsTurnClassifier() {
        val w = 16
        val h = 16
        val pixelStride = 4
        val rowStride = w * pixelStride + 12
        val buf = ByteBuffer.allocate(rowStride * h)
        val expected = IntArray(w * h)
        for (y in 0 until h) {
            val rowBase = y * rowStride
            for (x in 0 until w) {
                val isInk = (y < h / 2 && x in 2..6) || (y >= h / 2 && x in 6..10)
                val r = if (isInk) 0x20 else 0xF0
                val g = if (isInk) 0xA0 else 0xF0
                val b = if (isInk) 0xFF else 0xF0
                val a = 0xFF
                val idx = rowBase + x * pixelStride
                buf.put(idx, r.toByte())
                buf.put(idx + 1, g.toByte())
                buf.put(idx + 2, b.toByte())
                buf.put(idx + 3, a.toByte())
                expected[y * w + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        val argb = packRgbaBufferToArgb(buf, w, h, rowStride, pixelStride)
        assertArrayEquals(expected, argb)
        assertEquals(Turn.LEFT, TurnClassifier.classify(argb, w, h))
    }

    @Test
    fun deduplicatorSuppressesRepeatsAcrossBurst() {
        val dedup = MessageDeduplicator(limit = 32)
        val id1 = MessageIdentity("Alice", "Hello", "Alice", 10_000L, 1)
        assertTrue(dedup.shouldShow("k1", "com.chat", id1, dedupe = true, now = 1_000L))
        assertFalse(dedup.shouldShow("k1", "com.chat", id1, dedupe = true, now = 2_000L))
        assertFalse(dedup.shouldShow("k2", "com.chat", id1, dedupe = true, now = 5_000L))
        assertTrue(dedup.shouldShow("k3", "com.chat", id1, dedupe = true, now = 126_000L))
    }
}
