package com.akira.island.island

import org.junit.Assert.*
import org.junit.Test

class FrameCadenceTest {
    @Test fun preservesRateAcrossDisplayModesWithoutFractionalDrift() {
        for (hz in listOf(60, 90, 120, 144)) for (fps in listOf(30, 60, 0)) {
            val clock = FrameCadence()
            var frames = 0
            var previous = -1
            for (i in 0 until hz * 60) {
                val t = i * 1000L / hz
                if (clock.due(t, fps)) {
                    if (previous != -1) assertTrue(i - previous <= if (fps == 0) 1 else (hz + fps - 1) / fps)
                    frames++
                    previous = i
                }
                assertTrue(clock.sleepMs(t) >= 0)
            }
            assertEquals("display=$hz target=$fps", (if (fps == 0) hz else fps) * 60, frames)
        }
    }

    @Test fun lateCallbacksDoNotSleepPastTheNextVsync() {
        for (latency in 8L..12L) {
            val clock = FrameCadence()
            var readyAt = 0L
            var count = 0
            for (i in 0 until 600) {
                val vsync = i * 1000L / 60
                if (vsync < readyAt) continue
                if (clock.due(vsync, 60)) count++
                val resumed = vsync + latency
                readyAt = resumed + clock.sleepMs(resumed)
            }
            assertEquals(600, count)
        }
    }

    @Test fun skipsStaleFramesAndSwitchesRateImmediately() {
        val clock = FrameCadence()
        assertTrue(clock.due(0, 30))
        assertTrue(clock.sleepMs(0) in 20..30)
        assertFalse(clock.due(16, 30))
        assertTrue(clock.due(90000, 30))
        assertFalse(clock.due(90001, 30))
        assertTrue(clock.due(90002, 60))
        assertTrue(clock.due(90003, 0))
        assertEquals(0L, clock.sleepMs(90003))
    }

    @Test fun minuteClockTargetsTheNextBoundaryEvenAfterWake() {
        assertEquals(60000L, untilNextMinute(120000))
        assertEquals(1L, untilNextMinute(119999))
        assertEquals(39500L, untilNextMinute(80500))
    }
}
