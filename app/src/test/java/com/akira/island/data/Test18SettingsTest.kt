package com.akira.island.data

import com.akira.island.core.*
import com.akira.island.face.faceRetryDelay
import com.akira.island.island.*
import com.akira.island.service.backdropTransmits
import com.akira.island.service.canMeasureVoice
import org.junit.Assert.*
import org.junit.Test

class Test18SettingsTest {
    private val base = IslandSettings()
    private val music = CardLook(0xff291234, 73, 52, 0xff3492ff, 2.5f, 64)

    @Test fun plainFrostedAndLiquidCanChangeWithoutGeometryOrOpacityReset() {
        var current = base.copy(glassOpacity = 84, islandOpacity = 92, glassBlurStrength = 77)
        repeat(3) {
            for (material in listOf(IslandMaterial.FROSTED, IslandMaterial.GLASS, IslandMaterial.PLAIN)) {
                current = current.withMaterial(material)
                assertEquals(material, current.material)
                assertEquals(material != IslandMaterial.PLAIN, current.usesBackdropBlur)
                assertFalse(current.frostedGlass && current.liquidGlass)
                assertEquals(92, current.islandOpacity)
                assertEquals(84, current.glassOpacity)
                assertEquals(77, current.glassBlurStrength)
            }
        }
    }

    @Test fun cardOverrideDoesNotLeakIntoTheNextCardOrItsEdges() {
        val defaults = base.copy(expandedOutlineTopWidth = 6f, expandedOutlineWidth = 1f)
        val x = ExtraSettings(cardLooks = mapOf(CardKind.MUSIC.name to music))
        val s = defaults.withCardLook(x.cardLooks[CardKind.MUSIC.name])
        assertEquals(music.fill, s.expandedColor)
        assertEquals(73, s.islandOpacity)
        assertEquals(52, s.glassOpacity)
        assertEquals(music.edge, s.resolveOutline(true).color)
        assertEquals(List(4) { 2.5f }, s.resolveOutline(true).edges)
        assertFalse(s.resolveOutline(true).fromActivity)
        assertEquals(64, s.resolveOutline(true).opacity)
        assertSame(defaults, defaults.withCardLook(x.cardLooks[CardKind.TIMER.name]))
        assertEquals(6f, defaults.resolveOutline(true).edges.first(), 0f)
        assertEquals(base.resolveOutline(false), s.resolveOutline(false))
    }

    @Test fun blurFollowsCardDensityAndRespectsOpaqueCapsule() {
        val solid = base.copy(glassOpacity = 100).withMaterial(IslandMaterial.FROSTED)
        assertFalse(backdropTransmits(solid, false, music))
        assertTrue(backdropTransmits(solid, true, music))
        assertFalse(backdropTransmits(base.copy(liquidGlass = true), true, music.copy(density = 100)))
        assertFalse(base.withCardLook(music.copy(width = 0f)).resolveOutline(true).visible)
    }

    @Test fun cardKindIndependentOfChangingSessionId() {
        assertEquals(CardKind.CLOCK, Act.Idle.cardKind())
        assertEquals(CardKind.MESSAGE, Act.InboxA(emptyList()).cardKind())
        assertEquals(CardKind.ALARM, Act.AlarmA(AlarmInfo(999L, null, null)).cardKind())
        assertEquals(CardKind.TIMER, Act.TimerA(TimerState(1000L, 500L, id = "a")).cardKind())
        assertEquals(CardKind.TIMER, Act.TimerA(TimerState(4000L, 900L, id = "b")).cardKind())
    }

    @Test fun eventPriorityEvenWhenSeveralEventsShareOneColor() {
        val s = base.copy(downloadGlowColor = base.torchGlowColor, vpnGlow = true)
        val skip = mapOf("torch" to EventLight.OFF, "download" to EventLight.RAINBOW)
        assertEquals("download", s.glowingEvent(skip, true, true, true, true, null))
        assertEquals("charging", s.glowingEvent(skip, true, false, true, true, null))
        assertNull(s.glowingEvent(skip, true, false, false, false, null))
        assertEquals("torch", s.glowingEvent(emptyMap(), true, true, true, true, null))
    }

    @Test fun portableAppearanceDoesNotOptIntoAudio() {
        val x = ExtraSettings(cardLooks = mapOf("MUSIC" to music), followVocals = true,
            eventLights = mapOf("app" to EventLight.FLOW), vocalSensitivity = 62)
        for (personal in listOf(true, false)) {
            val encoded = SettingsBackupCodec.encode(base, x, "18", includePrivate = personal)
            val backup = (SettingsBackupCodec.decode(encoded) as BackupReadResult.Valid).backup
            assertEquals(x.copy(followVocals = false), backup.extras)
            assertTrue(backup.settings.fxEqualizer)
        }
    }

    @Test fun malformedLooksRejectedBeforeRestore() {
        val invalid = listOf(ExtraSettings(vocalSensitivity = 105), ExtraSettings(eventLights = mapOf("foo" to EventLight.STILL)),
            ExtraSettings(cardLooks = mapOf("MUSIC" to music.copy(width = -2f))),
            ExtraSettings(cardLooks = mapOf("MUSIC" to music.copy(density = 0))))
        for (x in invalid) assertTrue(SettingsBackupCodec.decode(
            SettingsBackupCodec.encode(base, x, "18")) is BackupReadResult.Invalid)
    }

    @Test fun voiceRequiresConsentAndVisiblePlayback() {
        fun allow(on: Boolean = true, visible: Boolean = true, playing: Boolean = true, locked: Boolean = false,
            call: Boolean = false, reduced: Boolean = false, consumers: Int = 1) =
            canMeasureVoice(on, visible, playing, locked, call, reduced, consumers)
        assertTrue(allow())
        assertFalse(allow(on = ExtraSettings().followVocals))
        assertFalse(allow(visible = false))
        assertFalse(allow(playing = false))
        assertFalse(allow(locked = true))
        assertFalse(allow(call = true))
        assertFalse(allow(reduced = true))
        assertFalse(allow(consumers = 0))
    }

    @Test fun disconnectedReaderBacksOffAndStops() {
        assertEquals(listOf(500L, 2_000L, 8_000L, null), (0..3).map(::faceRetryDelay))
        assertNull(faceRetryDelay(-1))
    }
}
