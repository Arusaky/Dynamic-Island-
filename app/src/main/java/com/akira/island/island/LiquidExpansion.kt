package com.akira.island.island

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec
import androidx.compose.ui.unit.IntSize
import com.akira.island.data.Elasticity
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings

/** Keep the original spring on the way up and through the vertical rebound.
 * Only resist excess width after the card reaches the display margins. */
internal fun expansionSizeSpec(s: IslandSettings, opening: Boolean): FiniteAnimationSpec<IntSize> {
    val motion = islandSpec<IntSize>(s, settle = !opening)
    if (!opening || s.notch || s.reduceEffects || s.elasticity == Elasticity.NONE ||
        (s.expandStyle != ExpandStyle.FRUIT && s.expandStyle != ExpandStyle.SPRING)) return motion
    return WidthLimitedSpring(motion)
}

private data class WidthLimitedSpring(val motion: FiniteAnimationSpec<IntSize>) : FiniteAnimationSpec<IntSize> {
    override fun <V : AnimationVector> vectorize(
        converter: TwoWayConverter<IntSize, V>,
    ): VectorizedFiniteAnimationSpec<V> {
        val base = motion.vectorize(converter)
        return object : VectorizedFiniteAnimationSpec<V> by base {
            // Compress only the overshoot, smoothly approaching 2.5% extra width.
            // Its derivative also scales the horizontal velocity on a reversal.
            private fun sample(time: Long, from: V, to: V, velocity: V, speed: Boolean): V {
                val pos = base.getValueFromNanos(time, from, to, velocity)
                val value = if (speed) base.getVelocityFromNanos(time, from, to, velocity) else pos
                if (from !is AnimationVector2D || to !is AnimationVector2D || pos !is AnimationVector2D ||
                    value !is AnimationVector2D || from.v1 >= to.v1 || pos.v1 <= to.v1) return value
                val excess = pos.v1 - to.v1
                val k = 1f / (1f + excess / (.025f * to.v1))
                val x = if (speed) value.v1 * k * k else to.v1 + excess * k
                @Suppress("UNCHECKED_CAST") // The converter produced a 2D value above.
                return AnimationVector2D(x, value.v2) as V
            }

            override fun getValueFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V) =
                sample(playTimeNanos, initialValue, targetValue, initialVelocity, false)

            override fun getVelocityFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V) =
                sample(playTimeNanos, initialValue, targetValue, initialVelocity, true)
        }
    }
}

// Both directions use the same handoff. Fade the small labels before the
// growing card reaches them, even if a gesture reverses in the middle.
// A notch has no rebound. Use one complementary fade so neither layout blinks
// out while the height is changing, even when the spring reverses mid-flight.
internal fun liquidInk(card: Boolean, open: Float, presence: Float, notch: Boolean): Float {
    val progress = if (notch) open.phase(.10f, .27f) else cardInk(open)
    return if (card) progress else minOf(if (notch) 1f - progress else compactInk(open), presence.coerceIn(0f, 1f))
}

internal fun compactInk(open: Float): Float = 1f - open.phase(.09f, .232f)
internal fun cardInk(open: Float): Float = open.phase(.118f, .28f)
internal fun playerBackdropInk(open: Float): Float = open.phase(.08f, .94f)

/** A single scale keeps type and circles undistorted, even for tall cards. */
internal fun liquidScale(
    width: Float, height: Float, viewportWidth: Int, viewportHeight: Int, maxScale: Float = 1f,
    squash: Float = 0f,
): Float {
    if (width <= 0f || height <= 0f || viewportWidth <= 0 || viewportHeight <= 0) return 1f
    return minOf(maxScale, viewportWidth * (1f - squash) / width, viewportHeight * (1f + squash) / height)
}
