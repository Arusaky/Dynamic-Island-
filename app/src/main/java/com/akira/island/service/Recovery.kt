package com.akira.island.service

internal const val REBIND_INTERVAL_MS = 30_000L

internal fun reconnectDelayMs(attempt: Int, elapsedSinceRequest: Long): Long? {
    if (attempt !in 0..2) return null
    return maxOf(2_000L, REBIND_INTERVAL_MS - elapsedSinceRequest.coerceAtLeast(0L))
}

internal fun windowRetryDelayMs(attempt: Int): Long = when (attempt) {
    0 -> 0L
    1 -> 300L
    2 -> 1_000L
    3 -> 3_000L
    4 -> 15_000L
    else -> 60_000L
}

/** Opt in only to seamless rates of the current display mode. Zero returns control to Android. */
internal fun transitionRate(current: Float, alternatives: FloatArray): Float {
    val fastest = alternatives.filter { it > 60.5f && it <= 120.5f }.maxOrNull() ?: return 0f
    return fastest.takeIf { current.isFinite() && current > 0f && it > current + .5f } ?: 0f
}
