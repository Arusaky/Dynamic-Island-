package com.akira.island.island

import androidx.compose.ui.geometry.Rect
import kotlin.math.hypot

internal fun Float.phase(a: Float, b: Float): Float {
    val u = ((this - a) / (b - a)).coerceIn(0f, 1f)
    return u * u * (3 - 2 * u)
}

// The same playhead runs backwards on dismissal. The bead travels independently
// of line count, then stretches across the landing point and settles vertically.
internal const val MILK_ENTER_MS = 640
internal const val MILK_BOUNDS_SETTLED = .77f
internal const val MILK_EXIT_MS = 360
internal const val MILK_SWAP_MS = 680
internal const val MILK_IMPACT = .35f

internal fun milkIcon(t: Float) = t.phase(.58f, .79f)
internal fun milkHeading(t: Float) = t.phase(.65f, .91f)
internal fun milkBody(t: Float) = t.phase(.73f, 1f)

// Keep exactly the ink that was visible at a reversal. In particular, closing
// a half-formed drop must never reveal the message that was just withdrawn.
internal data class MilkInkMotion(val closing: Boolean = false, val from: Float = 0f) {
    fun at(t: Float) = if (closing) minOf(from, t.phase(.40f, .58f)) else maxOf(from, t)
    fun towardExit(exit: Boolean, t: Float) =
        if (exit == closing) this else MilkInkMotion(exit, at(t))
}

internal data class MilkPose(val bounds: Rect, val neck: Float, val icon: Float, val heading: Float, val body: Float)

internal fun milkPose(t: Float, width: Float, height: Float, origin: Float, gap: Float, unit: Float): MilkPose {
    val target = Rect(0f, 0f, width, height)
    if (t >= 1f) return MilkPose(target, 0f, 1f, 1f, 1f)
    val d = minOf(25f * unit, width, height) * t.phase(0f, .16f)
    val fall = t.phase(.06f, .44f)
    val spread = t.phase(.35f, .72f)
    val lift = t.phase(.41f, MILK_BOUNDS_SETTLED)
    val w = d + (width - d) * spread
    val stretch = t.phase(.14f, .31f) - t.phase(.31f, .43f)
    val flatten = t.phase(.35f, .42f) - t.phase(.42f, .54f)
    val h = d * (1f + .27f * stretch - .32f * flatten) * (1f - lift) + height * lift
    val x = origin + (width / 2 - origin) * spread
    val y = -gap + (minOf(40f * unit, height * .5f) + gap) * fall
    val top = (y - h / 2) * (1f - lift)
    return MilkPose(Rect(x - w / 2, top, x + w / 2, top + h),
        t.phase(0f, .10f) * (1f - t.phase(.11f, .24f)),
        milkIcon(t), milkHeading(t), milkBody(t))
}

internal data class MilkImpact(val drop: Float, val neck: Float, val bead: Float,
    val wave: Float, val reveal: Float)

internal fun milkImpact(t: Float): MilkImpact = MilkImpact(
    drop = t.phase(.04f, .39f),
    neck = t.phase(0f, .12f) * (1f - t.phase(.15f, .32f)),
    bead = t.phase(0f, .18f) * (1f - t.phase(.28f, .42f)),
    wave = (t.phase(.23f, .35f) - t.phase(.35f, .51f)) -
        .82f * (t.phase(.35f, .52f) - t.phase(.52f, .75f)) +
        .17f * (t.phase(.62f, .75f) - t.phase(.75f, .95f)),
    reveal = t.phase(MILK_IMPACT, .96f),
)

// Clamp relative to one centre so float rounding can never invert the limits on a tiny drop.
internal fun neckTarget(aim: Float, x: Float, width: Float, margin: Float): Float {
    val reach = (width / 2 - margin).coerceAtLeast(0f)
    return aim.coerceIn(x - reach, x + reach)
}

internal const val MILK_CORNER_DP = 30f
internal fun milkImpactX(origin: Float, width: Float, unit: Float) =
    neckTarget(origin, width * .5f, width, (MILK_CORNER_DP + 6f) * unit)

// The leading edge moves faster along the rim than down the card. Text masks
// and reflected light use this same ellipse, including on off-centre cutouts.
internal const val MILK_ASPECT = .60f
internal const val MILK_CLEAR = .68f
internal const val MILK_CREST = .85f

internal fun milkWaveRadius(t: Float, width: Float, height: Float, x: Float): Float {
    val end = hypot(maxOf(x, width - x), height / MILK_ASPECT)
    val travel = ((t - MILK_IMPACT) / (.96f - MILK_IMPACT)).coerceIn(0f, 1f)
    return end * travel * (.70f + .30f * travel) / MILK_CLEAR
}
