package com.akira.island.island

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TorchBeamTest {
    @Test fun narrowingTheBeamExtendsItsReachWithoutChangingTheLedLevel() {
        val wide = TorchBeam(1f, 0.6f)
        val narrow = wide.drag(-.8f, .015f, 100)
        assertEquals(0f, narrow.spread)
        assertEquals(wide.level(100), narrow.level(100))
        assertTrue(narrow.halfAngle < wide.halfAngle)
        assertTrue(narrow.litRadius > wide.litRadius)
        assertEquals(wide, narrow.drag(.8f, -.01f, 100))
    }

    @Test fun brightnessRespectsPhysicalLimitsWithoutChangingFocusOrTurningOff() {
        for (limit in listOf(1, 2, 5, 100)) {
            val brightest = TorchBeam(.45f, 1f)
            val dimmest = brightest.drag(-.08f, .72f, limit)
            assertEquals(1, dimmest.level(limit))
            assertEquals(.45f, dimmest.spread)
            assertEquals(brightest, dimmest.drag(.02f, -.9f, limit))
        }
    }

    @Test fun diagonalSwipeAdjustsBothDimensions() {
        val beam = TorchBeam(.2f, .2f).drag(.31f, -.275f, 10)
        assertEquals(.7f, beam.spread, .001f)
        assertEquals(7, beam.level(10))
    }

    @Test fun aSingleLevelDeviceStillSupportsTheVisualFocusGesture() {
        val focused = TorchBeam(1f, 1f).drag(-.75f, .4f, 1)
        assertEquals(TorchBeam(0f, 1f), focused)
    }

    @Test fun gaugeAndSunStayInsideTheCardAtBothExtremesAndThroughTheFade() {
        for (width in 0..100) {
            var previous = 0f
            for (power in 0..100) {
                val beam = TorchBeam(width * .01f, power * .01f)
                assertTrue(beam.litRadius in previous..beam.throwRadius)
                val right = kotlin.math.sin(Math.toRadians(beam.halfAngle.toDouble())) * beam.litRadius
                assertTrue(right + 29 - 15 * beam.spread + 11 < 123)
                previous = beam.litRadius
            }
        }
    }
}
