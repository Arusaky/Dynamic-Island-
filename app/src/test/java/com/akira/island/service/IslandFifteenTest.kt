package com.akira.island.service

import android.media.session.PlaybackState
import androidx.compose.ui.graphics.Color
import com.akira.island.core.MediaInfo
import com.akira.island.core.customTransportId
import com.akira.island.island.alarmSweep
import java.time.Instant
import java.util.TimeZone
import org.junit.Assert.*
import org.junit.Test

class IslandFifteenTest {
    @Test fun panelSwapNeedsTwoConsecutiveMissesButOpensImmediately() {
        val shade = ShadeVisibility()
        assertFalse(shade.sample(false, false))
        assertTrue(shade.sample(false, true))
        assertTrue(shade.sample(true, false))
        assertTrue(shade.confirmingClose)
        assertTrue(shade.sample(true, true))
        assertFalse(shade.confirmingClose)
        assertTrue(shade.sample(true, false))
        assertFalse(shade.sample(true, false))
        assertFalse(shade.confirmingClose)
        assertTrue(shade.sample(false, true))
    }

    private val player = MediaInfo("track", "app", "title", "", null, null, Color.White,
        180_000L, 24_000L, 2_000L, 1.5f, true, true)

    @Test fun unknownPositionNeverResetsLyricsOrLeaksAcrossSongs() {
        assertEquals(24_000L to 2_000L, playbackAnchor(4_000L, -1L, 3_900L, player, true, false, 1.5f))
        assertEquals(27_000L to 4_000L, playbackAnchor(4_000L, -1L, 3_900L, player, false, false, 1.5f))
        assertEquals(-1L to 4_000L, playbackAnchor(4_000L, -1L, 100L, null, true, false, 1f))
        assertEquals(0L, player.copy(positionMs = -1L).positionAt(33_000L))
        assertEquals(24_000L, player.positionAt(1_940L))
        // An actual seek to zero must beat extrapolation.
        assertEquals(0L to 3_900L, playbackAnchor(4_000L, 0L, 3_900L, player, true, false, 1.5f))
        assertEquals(0L to 4_000L, playbackAnchor(4_000L, 0L, 5_000L, null, true, false, 1f))
    }

    @Test fun explicitTrackCommandsRequireOneUnambiguousTarget() {
        val next = PlaybackState.ACTION_SKIP_TO_NEXT
        val prev = PlaybackState.ACTION_SKIP_TO_PREVIOUS
        assertEquals("player.ACTION_NEXT", customTransportId(0L, next, listOf("player.ACTION_NEXT")))
        assertEquals("PREV", customTransportId(0L, prev, listOf("PREV", "NEXT")))
        assertNull(customTransportId(0L, prev, listOf("PREV", "PREVIOUS")))
        assertNull(customTransportId(0L, next, listOf("PLAY_NEXT", "NEXT_EPISODE")))
        assertNull(customTransportId(next, next, listOf("NEXT")))
    }

    @Test fun delayedChildCanReplaceItsSummaryEvenWhenTextAndTimeMatch() {
        val dedup = MessageDeduplicator()
        val message = MessageIdentity("Chat", "Hi", "Anna", 500L, 1)
        assertTrue(dedup.shouldShow("group", "app", message, true, 0L))
        dedup.retireSummary("group", "app")
        assertTrue(dedup.shouldShow("child", "app", message, true, 600L))
        assertFalse(dedup.shouldShow("child", "app", message, true, 700L))
        assertFalse(dedup.shouldShow("duplicate", "app", message, true, 800L))
    }

    @Test fun alarmHandFollowsLocalClockInBothDirectionsAcrossDst() {
        fun ms(iso: String) = Instant.parse(iso).toEpochMilli()
        val zone = TimeZone.getTimeZone("Europe/Berlin")
        // Midnight to 08:00 local time, seven or nine actual hours.
        val spring = ms("2026-03-28T23:00:00Z")
        val fall = ms("2026-10-24T22:00:00Z")
        assertEquals(120f, alarmSweep(spring, spring + 7 * 3600000, zone), .001f)
        assertEquals(120f, alarmSweep(fall, fall + 9 * 3600000, zone), .001f)
        assertEquals(105f, alarmSweep(spring, spring + 7 * 3600000, TimeZone.getTimeZone("UTC")), .001f)
        assertEquals(0f, alarmSweep(spring, spring - 1, zone), .001f)
    }
}
