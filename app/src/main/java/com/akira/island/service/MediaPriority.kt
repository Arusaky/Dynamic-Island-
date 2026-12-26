package com.akira.island.service

import com.akira.island.core.MediaInfo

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

/** Android reports -1 while a session cannot supply a position. Its timestamp
 * does not describe a seek to zero. Only carry a clock within the same recording. */
internal fun playbackAnchor(
    now: Long, position: Long?, timestamp: Long?, previous: MediaInfo?,
    playing: Boolean, loading: Boolean, speed: Float,
): Pair<Long, Long> {
    val unchanged = previous?.takeIf { it.playing == playing && it.loading == loading && it.speed == speed }
    if (position == null || position < 0L) {
        if (previous?.hasPlaybackPosition != true) return -1L to now
        if (unchanged != null) return unchanged.positionMs to unchanged.positionTime
        return previous.positionAt(now) to now
    }
    return position to playbackSampleTime(now, timestamp, unchanged?.takeIf { it.positionMs == position }?.positionTime)
}
