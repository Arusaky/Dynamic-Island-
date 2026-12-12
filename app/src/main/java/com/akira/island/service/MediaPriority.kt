package com.akira.island.service

/** Prefer usable metadata within the same transport state. */
internal fun mediaSessionPriority(playing: Boolean, loading: Boolean, paused: Boolean, track: Boolean): Int =
    when {
        playing && track -> 6
        playing -> 5
        loading && track -> 4
        loading -> 3
        paused && track -> 2
        track -> 1
        else -> 0
    }
