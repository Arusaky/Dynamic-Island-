package com.akira.island.service

import androidx.compose.ui.graphics.Color
import com.akira.island.core.MediaInfo
import com.akira.island.island.binarySearchFitHalfSp
import com.akira.island.island.computeCompactRowMetrics
import com.akira.island.island.shouldEmitFxFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Wave2PerformanceTest {
    @Test
    fun fxFrameCadenceAdaptsTo120And60HzWithoutDoubleWakeups() {
        val vsync120 = 8_333_333L
        assertTrue(shouldEmitFxFrame(0L, 0L, fps = 0, vsyncNanos = vsync120))
        assertTrue(shouldEmitFxFrame(100_000_000L, 0L, fps = 60, vsyncNanos = vsync120))
        assertFalse(shouldEmitFxFrame(108_333_333L, 100_000_000L, fps = 60, vsyncNanos = vsync120))
        assertTrue(shouldEmitFxFrame(116_666_666L, 100_000_000L, fps = 60, vsyncNanos = vsync120))

        assertFalse(shouldEmitFxFrame(108_333_333L, 100_000_000L, fps = 30, vsyncNanos = vsync120))
        assertFalse(shouldEmitFxFrame(124_999_999L, 100_000_000L, fps = 30, vsyncNanos = vsync120))
        assertTrue(shouldEmitFxFrame(133_333_332L, 100_000_000L, fps = 30, vsyncNanos = vsync120))

        val vsync60 = 16_666_667L
        assertTrue(shouldEmitFxFrame(116_666_667L, 100_000_000L, fps = 60, vsyncNanos = vsync60))
    }

    @Test
    fun mediaUpdateDeduplicates1HzTicksWithinHalfSecondAndPublishesSeeks() {
        val base = MediaInfo(
            key = "k1", pkg = "com.music", title = "Song", artist = "Artist", album = null,
            art = null, accent = Color.White, durationMs = 120_000L, positionMs = 10_000L,
            positionTime = 1_000L, speed = 1f, playing = true, canSeek = true,
        )
        val tick1s = base.copy(positionMs = 11_050L, positionTime = 2_000L)
        assertFalse(shouldPublishMediaUpdate(base, tick1s, now = 2_000L))

        val seekForward = base.copy(positionMs = 15_000L, positionTime = 2_000L)
        assertTrue(shouldPublishMediaUpdate(base, seekForward, now = 2_000L))

        val paused = base.copy(playing = false)
        assertTrue(shouldPublishMediaUpdate(base, paused, now = 2_000L))
        assertTrue(shouldPublishMediaUpdate(paused, paused.copy(positionMs = 10_200L), now = 2_000L))
    }

    @Test
    fun touchWindowThrottleAppliesImmediateTransitionAndDefersInFlightUpdates() {
        assertEquals(0L, touchUpdateDelayMs(nowMs = 1_000L, lastApplyMs = 0L, usableChanged = false))
        assertEquals(0L, touchUpdateDelayMs(nowMs = 1_020L, lastApplyMs = 1_000L, usableChanged = true))
        assertEquals(66L, touchUpdateDelayMs(nowMs = 1_030L, lastApplyMs = 1_000L, usableChanged = false))
        assertEquals(0L, touchUpdateDelayMs(nowMs = 1_096L, lastApplyMs = 1_000L, usableChanged = false))
    }

    @Test
    fun fitTextBinarySearchMatchesExactHalfSpWithFastPath() {
        var calls = 0
        val maxFit = binarySearchFitHalfSp(12f, 28f) { calls++; true }
        assertEquals(28f, maxFit, 0.001f)
        assertEquals(1, calls)

        calls = 0
        val boundary = binarySearchFitHalfSp(12f, 28f) { sz -> calls++; sz <= 19.5f }
        assertEquals(19.5f, boundary, 0.001f)
        assertTrue(calls <= 7)

        val clamped = binarySearchFitHalfSp(12f, 28f) { false }
        assertEquals(12f, clamped, 0.001f)
    }

    @Test
    fun compactRowMetricsScalesDownTo70PercentBeforeExpanding() {
        val fits = computeCompactRowMetrics(40, 40, baseW = 144, pad = 10, gap = 34, maxW = 400, shrink = true, restrictWidth = false)
        assertEquals(144, fits.width)
        assertEquals(1f, fits.scale, 0.001f)

        val shrinks = computeCompactRowMetrics(50, 40, baseW = 144, pad = 10, gap = 34, maxW = 400, shrink = true, restrictWidth = false)
        assertEquals(0.9f, shrinks.scale, 0.001f)
        assertEquals(144, shrinks.width)

        val expands = computeCompactRowMetrics(100, 40, baseW = 144, pad = 10, gap = 34, maxW = 400, shrink = true, restrictWidth = false)
        assertEquals(0.7f, expands.scale, 0.001f)
        assertEquals(194, expands.width)

        val capped = computeCompactRowMetrics(100, 40, baseW = 144, pad = 10, gap = 34, maxW = 170, shrink = true, restrictWidth = true)
        assertEquals(170, capped.width)
    }
}
