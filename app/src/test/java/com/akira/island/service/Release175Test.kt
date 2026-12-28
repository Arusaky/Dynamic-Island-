package com.akira.island.service

import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import com.akira.island.data.NewFeature
import com.akira.island.data.ExtraSettings
import com.akira.island.island.pageMotionMs
import com.akira.island.island.untilNextMinute
import com.akira.island.update.UpdateChecker
import org.junit.Assert.*
import org.junit.Test

class Release175Test {
    @Test fun allCurrentDotsReachExactlyOneTabAndOldOnesAreRetired() {
        val categories = listOf(NewFeature.cards, NewFeature.messages, NewFeature.events, NewFeature.gestures,
            NewFeature.behavior, NewFeature.extras, NewFeature.languages, NewFeature.general,
            NewFeature.placement, NewFeature.shape, NewFeature.colors, NewFeature.player,
            NewFeature.expansion, NewFeature.effects)
        assertEquals(NewFeature.entries.size, categories.sumOf { it.size })
        assertEquals(NewFeature.entries.toSet(), NewFeature.functions + NewFeature.appearance)
        assertTrue(NewFeature.functions.intersect(NewFeature.appearance).isEmpty())
        assertFalse(NewFeature.entries.any { it.name in setOf("FINE_SIZE", "WIFI_EVENT", "TURKISH", "MEDIA_FILTER") })
    }

    @Test fun parentDotsFollowConditionalRows() {
        val x = ExtraSettings()
        val s = IslandSettings(notch = false, autoScores = false, thirdActivity = true, bubble = false)
        assertFalse(NewFeature.NOTCH_CORNERS.available(s, x))
        assertTrue(NewFeature.NOTCH_CORNERS.available(s.copy(notch = true), x))
        assertFalse(NewFeature.GOOGLE_SCORE.available(s, x))
        assertTrue(NewFeature.SCORE_SOURCE.available(s.copy(autoScores = true), x))
        assertFalse(NewFeature.THIRD_SIZE.available(s, x))
        assertTrue(NewFeature.THIRD_SIZE.available(s.copy(bubble = true), x))
        assertFalse(NewFeature.VPN_ACTION.available(s, x.copy(vpnPackage = "")))
        assertTrue(NewFeature.VPN_ACTION.available(s, x.copy(vpnPackage = "sample")))
    }

    @Test fun stableIsAnUpdateForAllTwentyTestBuildsAnd174() {
        for (i in 1..20) assertTrue(UpdateChecker.isNewer("1.7.5", "1.7.5-test.$i"))
        assertTrue(UpdateChecker.isNewer("1.7.5", "1.7.4"))
        assertFalse(UpdateChecker.isNewer("1.7.5", "1.7.5"))
    }

    @Test fun idleAndSaverAvoidFastScorePolling() {
        assertTrue(scorePollMs(false, 10, false) > scorePollMs(false, 0, false))
        assertTrue(scorePollMs(false, 10, true) >= 30_000L)
        assertEquals(2_500L, scorePollMs(true, 0, false))
        assertEquals(60_000L, untilNextMinute(120_000L))
        assertEquals(1L, untilNextMinute(179_999L))
    }

    @Test fun contentMotionTracksTheSpeedSliderAndStaysBounded() {
        for (style in listOf(ExpandStyle.FRUIT, ExpandStyle.SPRING, ExpandStyle.SOFT, ExpandStyle.HYPEROS)) {
            val fast = IslandSettings(durationPercent = 0, expandStyle = style)
            val slow = fast.copy(durationPercent = 100)
            assertTrue(pageMotionMs(fast) in 120 until pageMotionMs(slow))
            assertTrue(pageMotionMs(slow) <= 380)
        }
    }
}
