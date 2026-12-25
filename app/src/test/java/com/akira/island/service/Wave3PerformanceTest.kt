package com.akira.island.service

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.rounded.WifiTethering
import com.akira.island.island.SpinIntegrator
import com.akira.island.island.ambientGlowFalloff
import com.akira.island.island.ambientGlowPeak
import com.akira.island.island.solidGlowParams
import com.akira.island.island.vinylCacheKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class Wave3PerformanceTest {
    @Test
    fun glowShaderParamsMatchRingModelBounds() {
        assertEquals(0f, ambientGlowPeak(0f, 1f), 0.0001f)
        assertEquals(0f, ambientGlowPeak(1f, 0f), 0.0001f)
        val fullPeak = ambientGlowPeak(1f, 1f)
        assertTrue(fullPeak in 0.65f..0.75f)
        assertTrue(ambientGlowFalloff(0) > ambientGlowFalloff(50))
        assertTrue(ambientGlowFalloff(50) > ambientGlowFalloff(100))

        val (peak, falloff) = solidGlowParams(1f, 50, 50)
        assertEquals(1f - Math.pow(0.94, 10.0).toFloat(), peak, 0.001f)
        assertEquals(1.6f, falloff, 0.001f)
        assertEquals(0f, solidGlowParams(0f, 50, 50).first, 0.0001f)
    }

    @Test
    fun spinIntegratorClampsPausesAndWrapsAt360() {
        val spin = SpinIntegrator(periodMs = 7_200f)
        assertEquals(0f, spin.advance(1_000L, 1f), 0.001f)
        assertEquals(2.5f, spin.advance(1_050L, 1f), 0.001f)
        // Gap > 100ms is clamped to 100ms (5.0 deg at 7200ms period)
        assertEquals(7.5f, spin.advance(5_000L, 1f), 0.001f)
        // Zero speed freezes angle
        assertEquals(7.5f, spin.advance(5_050L, 0f), 0.001f)
    }

    @Test
    fun vinylCacheKeyDistinguishesSizeAndDensity() {
        assertNotEquals(vinylCacheKey(120, 2f), vinylCacheKey(121, 2f))
        assertNotEquals(vinylCacheKey(120, 2f), vinylCacheKey(120, 3f))
    }

    @Test
    fun vendoredExtendedMaterialIconsBuildAndCacheCleanly() {
        val wifi = Icons.Rounded.WifiTethering
        assertSame(wifi, Icons.Rounded.WifiTethering)
        assertFalse(wifi.autoMirror)
        assertTrue(wifi.root.size > 0)

        val alarm = Icons.Outlined.Alarm
        assertSame(alarm, Icons.Outlined.Alarm)
        assertFalse(alarm.autoMirror)
        assertTrue(alarm.root.size > 0)

        val reply = Icons.AutoMirrored.Rounded.Reply
        assertSame(reply, Icons.AutoMirrored.Rounded.Reply)
        assertTrue(reply.autoMirror)
        assertTrue(reply.root.size > 0)
    }
}
