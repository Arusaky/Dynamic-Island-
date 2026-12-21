package com.akira.island.service

import com.akira.island.core.*
import com.akira.island.data.*
import com.akira.island.island.*
import org.junit.Assert.*
import org.junit.Test

class IslandElevenTest {
    @Test fun caseMustHaveItsOwnReading() {
        assertEquals(EarbudLevels(51, 40, 80), earbudLevels("L: 51% · R 40% · Case 80%"))
        assertEquals(EarbudLevels(0, 100, null), earbudLevels("Левый 0% Правый 100%"))
        assertNull(earbudLevels("Battery 90%"))
        assertNull(earbudLevels("L 98% R 120%"))
        assertNull(earbudLevels("L 21% L 17% R 18%"))
    }

    @Test fun vpnNeedsTheCorrectExplicitAction() {
        assertTrue(vpnCommandMatches("Подключить", false))
        assertTrue(vpnCommandMatches("DISCONNECT VPN", true))
        assertFalse(vpnCommandMatches("Connect", true))
        assertFalse(vpnCommandMatches("Disconnect", false))
        assertFalse(vpnCommandMatches("Subscribe to connect", false))
        assertFalse(vpnCommandMatches("Toggle", true))
    }

    @Test fun bubbleTracksHeightAndGlowHonoursPriority() {
        val s = IslandSettings(activityQueue = true, height = 50, vpnGlow = true, glowApps = setOf("music"),
            glowPriority = listOf("app", "vpn", "download", "charging", "torch"))
        assertEquals(50f, miniDiameter(Act.Idle, s).value, 0f)
        assertEquals(s.appGlowColor, activityGlow(s, true, true, true, true, "music"))
        assertEquals(s.vpnGlowColor, activityGlow(s, true, true, true, true, "other"))
        assertEquals(s.downloadGlowColor, activityGlow(s, true, true, true))
    }

    @Test fun explicitCardsAreRecognizedButNotNegatedCommentary() {
        val game = FollowParser.detectGame("AAA 1-0 BBB · Live · Yellow card")
        assertEquals("Yellow card", game?.event)
        assertNotNull(matchAccent(game?.event))
        assertNull(matchAccent("goal disallowed"))
        assertNull(FollowParser.detectGame("AAA 1-0 BBB · Live · no red card")?.event)
    }

    @Test fun currentPreferencesSurviveBackupAndInvalidLayoutsAreRejected() {
        val s = IslandSettings(earbudApp = "example", alarmBannerSeconds = 30, glowApps = setOf("abc"), language = AppLanguage.HU)
        val x = ExtraSettings(compactWeather = true, vpnPackage = "example")
        val backup = SettingsBackupCodec.decode(SettingsBackupCodec.encode(s, x, "test.11")) as BackupReadResult.Valid
        assertEquals(s.forBackup(), backup.backup.settings)
        assertEquals(x, backup.backup.extras)
        for (invalid in listOf(s.copy(height = -4), s.copy(glowPriority = emptyList()), s.copy(contentScale = 0))) {
            assertTrue(SettingsBackupCodec.decode(SettingsBackupCodec.encode(invalid, x, "test.11")) is BackupReadResult.Invalid)
        }
    }

    @Test fun flushedSliderNeverPersistsAnOlderEdit() {
        val writes = mutableListOf<String>()
        val writer = PreferenceWriter<Int>({ it.toString() }, { writes += it })
        repeat(30) { writer.submit(it) }
        writer.flush()
        assertEquals("29", writes.last())
    }
}
