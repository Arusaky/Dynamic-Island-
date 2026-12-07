package com.akira.island.service

import com.akira.island.island.effectiveFxFps
import com.akira.island.island.nextFxDelayMs
import org.junit.Assert.assertEquals
import org.junit.Test

class Wave5PerformanceTest {
    @Test
    fun adaptiveCompactFpsCapsCompactAt30AndKeepsFullWhenExpandedOrPreview() {
        assertEquals(30, effectiveFxFps(60, expanded = false, previewActive = false))
        assertEquals(60, effectiveFxFps(60, expanded = true, previewActive = false))
        assertEquals(60, effectiveFxFps(60, expanded = false, previewActive = true))

        assertEquals(60, effectiveFxFps(0, expanded = false, previewActive = false))
        assertEquals(0, effectiveFxFps(0, expanded = true, previewActive = false))

        assertEquals(30, effectiveFxFps(30, expanded = false, previewActive = false))
        assertEquals(30, effectiveFxFps(30, expanded = true, previewActive = false))
    }

    @Test
    fun nextFxDelayMsSleepsBetweenFramesOn120And60Hz() {
        val vsync120 = 8_333_333L
        assertEquals(25L, nextFxDelayMs(30, vsync120))
        assertEquals(8L, nextFxDelayMs(60, vsync120))
        assertEquals(0L, nextFxDelayMs(0, vsync120))

        val vsync60 = 16_666_667L
        assertEquals(17L, nextFxDelayMs(30, vsync60))
        assertEquals(0L, nextFxDelayMs(60, vsync60))
    }

    @Test
    fun contactAvatarInSampleSizeDownsamplesLargePhotos() {
        assertEquals(8, computeInSampleSize(1280, 1280, 160))
        assertEquals(2, computeInSampleSize(320, 320, 160))
        assertEquals(1, computeInSampleSize(100, 100, 160))
        assertEquals(1, computeInSampleSize(0, 0, 160))
    }
}
