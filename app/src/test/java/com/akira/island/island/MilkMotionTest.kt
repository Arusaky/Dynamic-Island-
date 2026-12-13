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
                assertTrue(p.avatar >= p.title && p.title >= p.body)
                last = p
            }
            assertEquals(1f, last.width, .0001f)
            assertEquals(1f, last.height, .0001f)
            assertEquals(if (attached) 1f else 0f, last.neck)
            assertEquals(1f, last.body)
        }
    }

    @Test fun dropDetachesBeforeTheTextAndOnlyInFreeMode() {
        assertTrue(milkPose(.17f, false).neck > 0)
        assertEquals(0f, milkPose(.42f, false).neck)
        assertEquals(1f, milkPose(.42f, true).neck)
        assertEquals(0f, milkPose(.58f, true).avatar)
        assertEquals(0f, milkPose(.7f, false).body)
    }
}
