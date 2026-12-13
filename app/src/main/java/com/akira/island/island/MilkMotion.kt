package com.akira.island.island

internal fun Float.phase(a: Float, b: Float): Float {
    val u = ((this - a) / (b - a)).coerceIn(0f, 1f)
    return u * u * (3 - 2 * u)
}

internal data class MilkPose(val width: Float, val height: Float, val drop: Float, val neck: Float,
    val avatar: Float, val title: Float, val body: Float)

internal fun milkPose(t: Float, attached: Boolean): MilkPose {
    val seed = t.phase(0f, .20f)
    val stretch = t.phase(.16f, .42f)
    val grow = t.phase(.38f, .80f)
    val w = seed * (.11f + .89f * grow)
    val h = seed * (.12f + .17f * stretch + .71f * t.phase(.42f, .84f))
    return MilkPose(w, h, stretch, seed * if (attached) 1f else 1f - t.phase(.19f, .39f),
        t.phase(.60f, .82f), t.phase(.66f, .88f), t.phase(.72f, .94f))
}

// Clamp relative to one centre so float rounding can never invert the limits on a tiny drop.
internal fun neckTarget(aim: Float, x: Float, width: Float, margin: Float): Float {
    val reach = (width / 2 - margin).coerceAtLeast(0f)
    return aim.coerceIn(x - reach, x + reach)
}
