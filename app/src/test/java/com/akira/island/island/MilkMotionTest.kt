package com.akira.island.island

import org.junit.Assert.*
import org.junit.Test

class MilkMotionTest {
    @Test fun subPixelNeckNeverInvertsItsClampRange() {
        for (i in 0..1000) {
            val w = 1008 * milkPose(i / 1000f, true).width
            for (aim in listOf(-500f, 0f, 504f, 1900f)) {
                assertEquals(504f, neckTarget(aim, 504f, w, w / 2))
                assertTrue(neckTarget(aim, 504f, w, 24f) in (504f - w / 2)..(504f + w / 2))
            }
        }
    }

    @Test fun bothAnchorsGrowFromZeroAndSettleAtFullSize() {
        for (attached in listOf(true, false)) {
            var last = milkPose(0f, attached)
            assertEquals(0f, last.width)
            for (step in 1..120) {
                val p = milkPose(step / 120f, attached)
                assertTrue(p.height >= last.height && p.width >= last.width)
                assertTrue(p.foreground >= last.foreground)
                last = p
            }
            assertEquals(1f, last.width, .0001f)
            assertEquals(1f, last.height, .0001f)
            assertEquals(if (attached) 1f else 0f, last.neck)
            assertEquals(1f, last.foreground)
        }
    }

    @Test fun dropDetachesBeforeTheTextAndOnlyInFreeMode() {
        assertTrue(milkPose(.17f, false).neck > 0)
        assertEquals(0f, milkPose(.42f, false).neck)
        assertEquals(1f, milkPose(.42f, true).neck)
        for (attached in listOf(false, true)) {
            for (step in 39..80) {
                val pose = milkPose(step / 100f, attached)
                assertTrue(pose.foreground > 0f)
                assertEquals((pose.width - .11f) / .89f, pose.foreground, .0001f)
            }
        }
    }

    @Test fun playerFitsThroughoutExpansionAndReversal() {
        for (hz in listOf(60, 120)) {
            val steps = hz / 2
            var previous = 0f
            for (frame in 0..2 * steps) {
                val i = minOf(frame, 2 * steps - frame)
                val w = 132 + 228 * i / steps
                val h = 36 + 204 * i / steps
                val scale = liquidScale(360f, 240f, w, h)
                assertTrue(if (frame <= steps) scale > previous else scale < previous)
                assertTrue(360 * scale <= w + .001f && 240 * scale <= h + .001f)
                assertEquals(1f, liquidScale(132f, 36f, w, h))
                previous = scale
            }
            assertEquals(.15f, previous, .0001f)
        }
        assertEquals(1f, liquidScale(360f, 240f, 395, 270))
        assertEquals(.5f, liquidScale(360f, 240f, 180, 190))
    }
}
