package com.akira.island.island

import androidx.compose.ui.graphics.Color
import com.akira.island.core.LyricLine
import com.akira.island.core.Lyrics
import com.akira.island.core.MediaInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EqualizerTimingTest {
    @Test fun unknownPlayerPositionNeverCountsAsATimedCue() {
        val media = MediaInfo("track", "test.player", "Title", "Artist", null, null, Color.White,
            8_000, -1, 1_000, 1f, playing = true, canSeek = false)
        assertFalse(media.hasPlaybackPosition)
        assertTrue(media.copy(positionMs = 0).hasPlaybackPosition)
    }

    @Test fun pulseFollowsUnevenBeatPositionsAndSeeksBackToPreviousBeat() {
        val timing = EqualizerTiming.fromBeats(listOf(460L, 920L, 1_530L))
        assertEquals(0f, timing.pulseAt(0), 0f)
        assertTrue(timing.pulseAt(442) in 0.1f..0.9f)
        assertEquals(1f, timing.pulseAt(460), 0f)
        assertTrue(timing.pulseAt(545) in 0.1f..0.9f)
        assertEquals(0f, timing.pulseAt(1_275), 0f)
        assertEquals(1f, timing.pulseAt(1_530), 0f)
        assertEquals(1f, timing.pulseAt(920), 0f)
    }

    @Test fun lyricPulsesUseOnlyTheSelectedTracksTimedNonemptyLines() {
        val lyrics = Lyrics("track", listOf(LyricLine(1_500, "Verse"), LyricLine(2_100, ""), LyricLine(9_000, "Tail")))
        val timing = requireNotNull(EqualizerTiming.fromLyrics(lyrics, "track", 8_000))
        assertEquals(1f, timing.pulseAt(1_500), 0f)
        assertEquals(0f, timing.pulseAt(2_100), 0f)
        assertEquals(0f, timing.pulseAt(9_000), 0f)
        assertNull(EqualizerTiming.fromLyrics(lyrics, "other track", 8_000))
        assertNull(EqualizerTiming.fromLyrics(lyrics.copy(synced = false), "track", 8_000))
    }
}
