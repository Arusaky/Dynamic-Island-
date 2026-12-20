package com.akira.island.island

import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.IntSize
import com.akira.island.data.Elasticity
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import org.junit.Assert.*
import org.junit.Test

class LiquidExpansionTest {
    private val capsule = IntSize(125, 37)
    private val player = IntSize(369, 190)

    private fun expanding(s: IslandSettings) = TargetBasedAnimation(
        expansionSizeSpec(s, opening = true), IntSize.VectorConverter, capsule, player)

    @Test fun fruitKeepsTheOriginalSpringExceptForExcessWidth() {
        for (elasticity in Elasticity.entries) {
            val s = IslandSettings(expandStyle = ExpandStyle.FRUIT, elasticity = elasticity)
            val actual = expanding(s)
            val original = TargetBasedAnimation(spring(dampingRatio = elasticity.damping, stiffness = 223f),
                IntSize.VectorConverter, capsule, player)
            for (time in 0L..original.durationNanos step 8_333_333L) {
                val expected = original.getValueFromNanos(time)
                val size = actual.getValueFromNanos(time)
                assertEquals(expected.height, size.height)
                if (expected.width <= player.width) assertEquals(expected.width, size.width)
                else assertTrue(size.width in player.width..player.width + 10)
            }
        }
    }

    @Test fun theFiveStylesHaveDistinctTravelAndRebound() {
        fun height(style: ExpandStyle, ms: Int) = expanding(IslandSettings(expandStyle = style, elasticity = Elasticity.MEDIUM))
            .getValueFromNanos(ms * 1_000_000L).height
        val heights = listOf(ExpandStyle.SOFT, ExpandStyle.FRUIT, ExpandStyle.SPRING, ExpandStyle.HYPEROS)
            .map { height(it, 80) }
        assertTrue("Travel after 80 ms: $heights", heights.zipWithNext().all { (a, b) -> b > a + 8 })
        assertEquals(player.height, height(ExpandStyle.INSTANT, 0))
        assertTrue(height(ExpandStyle.SPRING, 160) > player.height)
        assertTrue(height(ExpandStyle.FRUIT, 160) < player.height)
        assertTrue(height(ExpandStyle.FRUIT, 260) > player.height)
        for (style in listOf(ExpandStyle.SOFT, ExpandStyle.HYPEROS)) {
            val slow = expanding(IslandSettings(expandStyle = style, durationPercent = 100))
            val medium = expanding(IslandSettings(expandStyle = style, durationPercent = 60))
            assertTrue(slow.durationNanos > medium.durationNanos)
            val samples = (0L..slow.durationNanos step 8_333_333L).map { slow.getValueFromNanos(it).height }
            assertTrue(samples.zipWithNext().all { (a, b) -> b >= a && b <= player.height })
        }
    }

    @Test fun stretchingTheShellKeepsTheForegroundProportionalAndInside() {
        for (squash in listOf(-.035f, 0f, .035f)) {
            for (w in 125..390 step 2) {
                val h = w / 2
                val scale = liquidScale(369f, 190f, w, h, squash = squash)
                assertTrue(369f * scale / (1f - squash) <= w + .01f)
                assertTrue(190f * scale / (1f + squash) <= h + .01f)
            }
        }
    }

    @Test fun aNarrowerTargetNeverClampsTheStartingWidth() {
        val wide = IntSize(369, 64)
        val narrow = IntSize(220, 244)
        val animation = TargetBasedAnimation(expansionSizeSpec(IslandSettings(), opening = true),
            IntSize.VectorConverter, wide, narrow)
        assertEquals(wide, animation.getValueFromNanos(0L))
        assertEquals(narrow, animation.getValueFromNanos(animation.durationNanos))
    }

    @Test fun highElasticityKeepsTheReboundInsideTheScreenAndSettlesOnClose() {
        val compact = IntSize(112, 36)
        val card = IntSize(371, 255)
        for (style in listOf(ExpandStyle.FRUIT, ExpandStyle.SPRING)) {
            for (speed in listOf(0, 35, 100)) {
                val s = IslandSettings(expandStyle = style, elasticity = Elasticity.HIGH, durationPercent = speed)
                val open = TargetBasedAnimation(expansionSizeSpec(s, opening = true), IntSize.VectorConverter, compact, card)
                val peak = (0L..open.durationNanos step 8_333_333L).maxOf { open.getValueFromNanos(it).width }
                assertTrue("$style at $speed%, peak width $peak", peak in 372..381)
                val close = TargetBasedAnimation(expansionSizeSpec(s, opening = false), IntSize.VectorConverter, card, compact)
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
