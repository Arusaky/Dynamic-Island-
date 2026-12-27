package com.akira.island.core

import android.media.session.PlaybackState
import java.util.Locale

/** Some Media3 clients only expose a custom transport action. Never match a display label
 * or a substring such as "play_radio", "next_episode" or "play_next_in_queue". */
internal fun customTransportId(actions: Long, requested: Long, ids: List<String>): String? {
    val playback = requested == PlaybackState.ACTION_PLAY || requested == PlaybackState.ACTION_PAUSE
    if (actions and requested != 0L || playback && actions and PlaybackState.ACTION_PLAY_PAUSE != 0L) return null
    return ids.singleOrNull { id ->
        val name = id.substringAfterLast('.').uppercase(Locale.ROOT).removePrefix("ACTION_").removePrefix("COMMAND_")
        when (requested) {
            PlaybackState.ACTION_PLAY -> name == "PLAY" || name == "PLAY_PAUSE"
            PlaybackState.ACTION_PAUSE -> name == "PAUSE" || name == "PLAY_PAUSE"
            PlaybackState.ACTION_SKIP_TO_NEXT -> name == "SEEK_TO_NEXT_MEDIA_ITEM" || name == "SKIP_TO_NEXT" || name == "NEXT_TRACK" || name == "NEXT"
            PlaybackState.ACTION_SKIP_TO_PREVIOUS -> name == "SEEK_TO_PREVIOUS_MEDIA_ITEM" || name == "SKIP_TO_PREVIOUS" || name == "PREVIOUS_TRACK" || name == "PREVIOUS" || name == "PREV"
            else -> false
        }
    }
}

internal fun playbackInMotion(state: Int?) = state == PlaybackState.STATE_PLAYING ||
    state == PlaybackState.STATE_FAST_FORWARDING || state == PlaybackState.STATE_REWINDING

internal fun canSeekTrack(advertised: Boolean, compatibility: Boolean, durationMs: Long) =
    advertised || compatibility && durationMs > 0
