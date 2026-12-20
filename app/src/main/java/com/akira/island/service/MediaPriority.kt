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

internal fun showUntitledSession(playing: Boolean, loading: Boolean, paused: Boolean, wasVisible: Boolean) =
    playing || loading || (paused && wasVisible)

// A notification refresh is not a new playhead sample. Preserve the clock for untimestamped players.
internal fun playbackSampleTime(now: Long, reported: Long?, unchangedSampleTime: Long?): Long =
    reported?.takeIf { it in 1..now } ?: unchangedSampleTime?.takeIf { it in 1..now } ?: now
