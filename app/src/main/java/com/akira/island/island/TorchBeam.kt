package com.akira.island.island

import kotlin.math.roundToInt

/** The system controls LED power. Android has no public beam-focus control. */
internal data class TorchBeam(val spread: Float, val power: Float) {
    fun level(max: Int): Int = (power * max).roundToInt().coerceIn(1, max)

    /** Deltas are fractions of the card. Do not send a spurious brightness step during a lateral swipe. */
    fun drag(dx: Float, dy: Float, max: Int): TorchBeam {
        val x = if (kotlin.math.abs(dx) < kotlin.math.abs(dy) * .32f) 0f else dx
        val y = if (kotlin.math.abs(dy) < kotlin.math.abs(dx) * .32f) 0f else dy
        return TorchBeam(
            (spread + x / .62f).coerceIn(0f, 1f),
            (power - y / .55f).coerceIn(1f / max, 1f),
        )
    }

    // Measured in the 246 × 326 drawing space, relative to the emitter.
    val throwRadius get() = 145f - spread * 29f
    val litRadius get() = 15f + (throwRadius - 15f) * power
    val halfAngle get() = 4f + 40f * spread
}
