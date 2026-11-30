package com.akira.island.island

import com.akira.island.core.Lyrics

/** A short pulse around each timestamp, evaluated at the player's current position. */
internal class EqualizerTiming private constructor(private val markers: List<Long>, private val decayMs: Long) {
    fun pulseAt(positionMs: Long): Float {
        val index = markers.binarySearch(positionMs)
        if (index >= 0) return 1f
        val next = -index - 1
        val attack = markers.getOrNull(next)?.let { envelope(it - positionMs, 48) } ?: 0f
        val decay = markers.getOrNull(next - 1)?.let { envelope(positionMs - it, decayMs) } ?: 0f
        return maxOf(attack, decay)
    }

    private fun envelope(distanceMs: Long, lengthMs: Long): Float {
        val t = (1f - distanceMs.toFloat() / lengthMs).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    companion object {
        fun fromBeats(beats: List<Long>): EqualizerTiming = EqualizerTiming(beats, 210)

        fun fromLyrics(lyrics: Lyrics?, trackKey: String, durationMs: Long): EqualizerTiming? {
            if (lyrics == null || !lyrics.synced || lyrics.key != trackKey) return null
            val markers = lyrics.lines.asSequence()
                .filter { it.text.isNotBlank() && it.timeMs >= 0 && (durationMs <= 0 || it.timeMs < durationMs) }
                .map { it.timeMs }.distinct().sorted().toList()
            return markers.takeIf { it.isNotEmpty() }?.let { EqualizerTiming(it, 460) }
        }
    }
}
