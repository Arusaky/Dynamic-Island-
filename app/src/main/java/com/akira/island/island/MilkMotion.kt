package com.akira.island.island

import androidx.compose.ui.geometry.Rect

internal fun Float.phase(a: Float, b: Float): Float {
    val u = ((this - a) / (b - a)).coerceIn(0f, 1f)
    return u * u * (3 - 2 * u)
}

// The same playhead runs backwards on dismissal. The bead travels independently
// of line count, then stretches across the landing point and settles vertically.
internal const val MILK_ENTER_MS = 640
internal const val MILK_EXIT_MS = 360
internal const val MILK_SWAP_MS = 480
internal const val MILK_IMPACT = .42f

internal fun milkIcon(t: Float) = t.phase(.58f, .79f)
internal fun milkHeading(t: Float) = t.phase(.65f, .91f)
internal fun milkBody(t: Float) = t.phase(.73f, 1f)

internal data class MilkPose(val bounds: Rect, val neck: Float, val icon: Float, val heading: Float, val body: Float)

internal fun milkPose(t: Float, width: Float, height: Float, origin: Float, gap: Float, unit: Float): MilkPose {
    val target = Rect(0f, 0f, width, height)
    if (t >= 1f) return MilkPose(target, 0f, 1f, 1f, 1f)
    val d = minOf(25f * unit, width, height) * t.phase(0f, .16f)
    val fall = t.phase(.06f, .44f)
    val spread = t.phase(.35f, .72f)
    val lift = t.phase(.41f, .77f)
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
    drop = t.phase(.06f, .51f),
    neck = t.phase(0f, .16f) * (1f - t.phase(.19f, .39f)),
    bead = t.phase(0f, .23f) * (1f - t.phase(.39f, .54f)),
    wave = (t.phase(.28f, .44f) - t.phase(.44f, .60f)) -
        .72f * (t.phase(.44f, .59f) - t.phase(.59f, .84f)),
    reveal = t.phase(MILK_IMPACT, .97f),
)

// Clamp relative to one centre so float rounding can never invert the limits on a tiny drop.
internal fun neckTarget(aim: Float, x: Float, width: Float, margin: Float): Float {
    val reach = (width / 2 - margin).coerceAtLeast(0f)
    return aim.coerceIn(x - reach, x + reach)
}
