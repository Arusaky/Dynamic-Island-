package com.akira.island.island

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings

/**
 * The expanding card has only 11 dp of space on either side. Keep the requested
 * spring speed, but spend less of the rebound on width: an oversize surface
 * would hit the screen edges, stop there for several frames and snap back.
 */
internal fun <T> liquidSpec(s: IslandSettings, opening: Boolean): FiniteAnimationSpec<T> {
    if (!opening || s.notch || s.reduceEffects ||
        (s.expandStyle != ExpandStyle.FRUIT && s.expandStyle != ExpandStyle.SPRING)) {
        return islandSpec(s, settle = !opening)
    }
    val damping = 1f - (1f - s.elasticity.damping) * if (s.expandStyle == ExpandStyle.FRUIT) .50f else .38f
    return spring(dampingRatio = damping, stiffness = animStiffness(s))
}

// Both directions use the same handoff. Fade the small labels before the
// growing card reaches them, even if a gesture reverses in the middle.
internal fun compactInk(open: Float): Float = 1f - open.phase(.09f, .232f)
internal fun cardInk(open: Float): Float = open.phase(.118f, .28f)
internal fun playerBackdropInk(open: Float): Float = open.phase(.08f, .94f)

/** A single scale keeps type and circles undistorted, even for tall cards. */
internal fun liquidScale(
    width: Float, height: Float, viewportWidth: Int, viewportHeight: Int, maxScale: Float = 1f,
): Float {
    if (width <= 0f || height <= 0f || viewportWidth <= 0 || viewportHeight <= 0) return 1f
    return minOf(maxScale, viewportWidth / width, viewportHeight / height)
}
