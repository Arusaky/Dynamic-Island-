package com.akira.island.service

import android.media.session.PlaybackState
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.TweenSpec
import com.akira.island.core.*
import com.akira.island.data.*
import com.akira.island.island.islandSpec
import com.akira.island.island.notchShoulder
import org.junit.Assert.*
import org.junit.Test

class IslandTwentyTest {
    @Test fun shouldersUseFineHeightAndRespectManualLimits() {
        val s = IslandSettings(notch = true, height = 37, fineHeight = 395)
        assertEquals(39.5f * .27f, s.notchShoulder().value, .001f)
        assertEquals(12f, s.copy(notchTopRadius = 12).notchShoulder().value, 0f)
        assertEquals(19.75f, s.copy(notchTopRadius = 30).notchShoulder().value, 0f)
        assertEquals(0f, s.copy(notch = false).notchShoulder().value, 0f)
    }

    @Test fun notchFruitHasNoOvershootAndRespectsInstant() {
        val s = IslandSettings(notch = true, expandStyle = ExpandStyle.FRUIT, reduceEffects = false)
        val spec = islandSpec<Float>(s) as TweenSpec
        val samples = (0..100).map { spec.easing.transform(it / 100f) }
        assertTrue(samples.zipWithNext().all { (a, b) -> b >= a && b <= 1f })
        assertTrue((islandSpec<Float>(s, true) as TweenSpec).durationMillis < spec.durationMillis)
        assertTrue(islandSpec<Float>(s.copy(expandStyle = ExpandStyle.INSTANT)) is SnapSpec)
    }

    @Test fun shadeHandlesQuickPanelAndRejectsOtherWindows() {
        assertTrue(ShadeDetection.isPanel("com.android.systemui:id/expanded_qs_scroll_view", ""))
        assertTrue(ShadeDetection.isPanel("", "com.android.systemui.qs.SecQSPanel"))
        assertFalse(ShadeDetection.isPanel("status_bar", "com.android.systemui.statusbar.StatusBarWindowView"))
        val state = ShadeVisibility()
        assertTrue(state.sample(false, true))
        assertTrue(state.sample(true, false))
        assertTrue(state.sample(true, true))
        assertTrue(state.sample(true, false))
        assertFalse(state.sample(true, false))
    }

    @Test fun sessionCommandsNeverFireTwiceWhenThePlayerAcceptsTheKey() {
        var calls = 0
        dispatchMediaCommand(false, { calls += 100 }, { calls++; true })
        assertEquals(1, calls)
        dispatchMediaCommand(false, { calls += 100 }, { calls++; false })
        assertEquals(102, calls)
        assertTrue(canSeekTrack(false, true, 123_000))
        assertFalse(canSeekTrack(false, true, 0))
        assertFalse(canSeekTrack(false, false, 123_000))
    }

    @Test fun media3NamesAreExactAndMustBeUnambiguous() {
        val action = PlaybackState.ACTION_SKIP_TO_NEXT
        val id = "player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM"
        assertEquals(id, customTransportId(0, action, listOf(id)))
        assertNull(customTransportId(0, action, listOf(id, "NEXT")))
        assertNull(customTransportId(0, action, listOf(id + "_AND_PLAY")))
        assertNull(customTransportId(action, action, listOf(id)))
        assertTrue(playbackInMotion(PlaybackState.STATE_REWINDING))
        assertFalse(playbackInMotion(PlaybackState.STATE_PAUSED))
    }

    @Test fun scoreRequiresOptInVisibleScreenAllowedSourceAndNoMatchingNotification() {
        val s = IslandSettings(autoScores = true, matchApp = GOOGLE_SCORES)
        assertTrue(canReadScore(s, true, true, false))
        assertFalse(canReadScore(s, false, true, false))
        assertFalse(canReadScore(s, true, false, false))
        assertFalse(canReadScore(s, true, true, true))
        assertFalse(canReadScore(s.copy(matchApp = "other"), true, true, false))
        assertFalse(canReadScore(s.copy(autoScores = false), true, true, false))
        assertFalse(canReadScore(s.copy(msgAppRules = mapOf(GOOGLE_SCORES to AppRule.NEVER)), true, true, false))
    }

    @Test fun scoreRecognizesSplitRowsAndCompactFixtures() {
        val game = Followed.Game("ARS", "CHE", 2, 1, "63′", false)
        assertEquals(game, GoogleScore.parse(listOf("ARS", "2", "CHE", "1", "63′"), false))
        assertEquals(game, GoogleScore.parse(listOf("ARS 2–1 CHE · 63′"), false))
        assertEquals("Локомотив", GoogleScore.parse(listOf("Закреплённый счёт", "Локомотив", "2", "Динамо", "0"), false)?.home)
    }

    @Test fun ambiguousOrUnlabelledDataIsNotAScore() {
        assertNull(GoogleScore.parse(listOf("ARS 2-1 CHE"), false))
        assertNull(GoogleScore.parse(listOf("ALARM 12:31 UTC", "LIVE"), false))
        assertNull(GoogleScore.parse(listOf("ARS 2-1 CHE", "12′", "MUN 4-2 PSG"), true))
        assertNull(GoogleScore.parse(listOf("ARS 2-1 CHE", "12′", "HT"), true))
        assertNull(GoogleScore.parse(listOf("Phone", "123", "Number", "321"), false))
    }

    @Test fun backupKeepsPlayerPreferenceButNeverGrantsScoreAccess() {
        listOf(false, true).forEach { include ->
            val raw = SettingsBackupCodec.encode(IslandSettings(preferMediaKeys = true),
                ExtraSettings(pinnedGoogleScore = true), "test.20", includePrivate = include)
            val restored = (SettingsBackupCodec.decode(raw) as BackupReadResult.Valid).backup
            assertTrue(restored.settings.preferMediaKeys)
            assertFalse(restored.extras.pinnedGoogleScore)
        }
    }
}
