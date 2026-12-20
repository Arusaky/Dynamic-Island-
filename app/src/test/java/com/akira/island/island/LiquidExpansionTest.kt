package com.akira.island.island

import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.ui.unit.IntSize
import com.akira.island.data.Elasticity
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import org.junit.Assert.*
import org.junit.Test

class LiquidExpansionTest {
    @Test fun highElasticityKeepsTheReboundInsideTheScreenAndSettlesOnClose() {
        val compact = IntSize(112, 36)
        val card = IntSize(371, 255)
        for (style in listOf(ExpandStyle.FRUIT, ExpandStyle.SPRING)) {
            for (speed in listOf(0, 35, 100)) {
                val s = IslandSettings(expandStyle = style, elasticity = Elasticity.HIGH, durationPercent = speed)
                val open = TargetBasedAnimation(liquidSpec(s, opening = true), IntSize.VectorConverter, compact, card)
                val peak = (0L..open.durationNanos step 8_333_333L).maxOf { open.getValueFromNanos(it).width }
                assertTrue("$style at $speed%, peak width $peak", peak in 372..381)
                val close = TargetBasedAnimation(liquidSpec(s, opening = false), IntSize.VectorConverter, card, compact)
                for (time in 0L..close.durationNanos step 8_333_333L) {
                    val size = close.getValueFromNanos(time)
                    assertTrue(size.width >= compact.width && size.height >= compact.height)
                }
            }
        }
    }

    @Test fun handoffHasNoBlankFrameOrTwoStrongLabelsInEitherDirection() {
        for (step in -100..1100) {
            val p = step / 1000f
            val small = compactInk(p)
            val large = cardInk(p)
            assertTrue("Background only at $p", small + large > .60f)
            assertTrue("Doubled foreground at $p", minOf(small, large) < .40f)
            if (p >= .28f) assertEquals(1f, large, 0f)
            if (p >= .24f) assertEquals(0f, small, 0f)
            if (p <= 0f) assertEquals(0f, playerBackdropInk(p), 0f)
            if (p >= 1f) assertEquals(1f, playerBackdropInk(p), 0f)
        }
    }

    @Test fun compactContentOnlyGrowsWhenBothDimensionsFit() {
        assertEquals(1.08f, liquidScale(100f, 30f, 130, 45, 1.08f), .001f)
        assertEquals(1.02f, liquidScale(100f, 30f, 102, 45, 1.08f), .001f)
        assertEquals(1f, liquidScale(100f, 30f, 130, 30, 1.08f), .001f)
        assertEquals(.5f, liquidScale(100f, 30f, 130, 15, 1.08f), .001f)
    }
}
