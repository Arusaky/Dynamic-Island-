package com.akira.island.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class PrAdditionSettingsCompatibilityTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test fun oldPreferencesDoNotOptIntoNewActionsOrChangeExistingChoices() {
        val restored = json.decodeFromString<IslandSettings>("""{"language":"FR","width":146,"batteryPercentOnly":true,"quickActions":["TIMER","STOPWATCH"],"glassBlurStrength":85,"textColorEnabled":true,"textColor":4281554286}""")
        assertFalse(restored.showAlarmCreator)
        assertFalse(restored.adaptiveChargeEta)
        assertFalse(restored.keepExpandedOnOutsideTouch)
        assertEquals(146, restored.width)
        assertEquals(AppLanguage.FR, restored.language)
        assertTrue(restored.batteryPercentOnly)
        assertEquals(listOf(QuickAction.TIMER, QuickAction.STOPWATCH), restored.quickActions)
        assertEquals(85, restored.glassBlurStrength)
        assertEquals(4281554286L, restored.textColor)
    }

    @Test fun optInsAndCustomColorsPersistWithoutReplacingOtherSettings() {
        val before = IslandSettings(language = AppLanguage.ID, width = 142, quickActions = listOf(QuickAction.TIMER),
            liquidGlass = true, glassBlurStrength = 72, batteryPercentOnly = true,
            showAlarmCreator = true, adaptiveChargeEta = true, keepExpandedOnOutsideTouch = true,
            textColorEnabled = true, textColor = 0xFF3596D8L, showPlayerBattery = true, trackRhythmEqualizer = true)
        assertEquals(before, json.decodeFromString<IslandSettings>(json.encodeToString(before)))
    }

    @Test fun previousAudioSettingDoesNotEnableOnlineRhythmLookup() {
        val restored = json.decodeFromString<IslandSettings>("""{"audioReactiveEqualizer":true,"fxEqualizer":true}""")
        assertTrue(restored.fxEqualizer)
        assertFalse(restored.trackRhythmEqualizer)
    }
    @Test fun previousGlassAndPlayerPreferencesKeepTheirBehavior() {
        val existing = json.decodeFromString<IslandSettings>("""{"liquidGlass":true,"vinylArt":true,"lyricsEnabled":true}""")
        assertEquals(IslandMaterial.GLASS, existing.material)
        assertEquals(PlayerStyle.IOS, existing.playerStyle)
        assertEquals(VinylStyle.CLASSIC, existing.vinylStyle)
        assertEquals(CompactTrackInfo.NONE, existing.compactTrackInfo)
        assertFalse(existing.lyricsScroll)
        assertFalse(existing.expandBelowStatusBar)
        assertFalse(existing.bubbleGestures)
        val matte = existing.withMaterial(IslandMaterial.FROSTED)
        assertTrue(matte.usesBackdropBlur)
        assertFalse(matte.liquidGlass)
        assertEquals(matte, json.decodeFromString<IslandSettings>(json.encodeToString(matte)))
        assertFalse(matte.withMaterial(IslandMaterial.PLAIN).usesBackdropBlur)
    }

    @Test fun resizingAroundCenterDoesNotDriftAcrossFineSteps() {
        val settings = IslandSettings(keepSizeCenter = true, fineOffsetY = 100, fineHeight = 300)
        val resized = (301..320).fold(settings) { value, height -> value.withCalibrationHeight(height) }
        assertEquals(90, resized.fineOffsetY)
        assertEquals(0, resized.sizeCenterRemainder)
        assertEquals(100, resized.withCalibrationHeight(300).fineOffsetY)
    }

    @Test fun centeringKeepsNotchAndClampsTheTop() {
        val settings = IslandSettings(keepSizeCenter = true, fineOffsetY = -95, fineHeight = 300)
        assertEquals(-100, settings.withCalibrationHeight(800).fineOffsetY)
        assertEquals(-95, settings.copy(notch = true).withCalibrationHeight(800).fineOffsetY)
    }
}
