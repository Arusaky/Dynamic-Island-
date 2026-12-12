package com.akira.island.service

import com.akira.island.data.ExtraSettings
import com.akira.island.data.IslandSettings
import com.akira.island.island.activityGlow
import org.junit.Assert.*
import org.junit.Test

class IslandTestBuildTest {
    @Test fun temperatureUnitsAndRounding() {
        fun show(c: Double, fahrenheit: Boolean) = WeatherInfo("Town", c, 0, 0).formattedTemperature(fahrenheit)
        assertFalse(ExtraSettings().fahrenheit)
        assertEquals("-2°C", show(-1.5, false))
        assertEquals("0°C", show(-0.2, false))
        assertEquals("61°F", show(16.0, true))
        assertEquals("-40°F", show(-40.0, true))
        assertEquals("0°F", show(-18.0, true))
    }

    @Test fun optInsAndActivityPriority() {
        val s = IslandSettings()
        assertFalse(s.thirdActivity || s.stateGlow || s.unreadBadge || s.hideFromRecents)
        assertEquals(45, s.pausedPlayerSeconds)
        assertEquals(12, s.alarmLeadHours)
        assertEquals(s.torchGlowColor, activityGlow(s, true, true, true))
        assertEquals(s.downloadGlowColor, activityGlow(s, false, true, true))
        assertEquals(s.chargingGlowColor, activityGlow(s, false, false, true))
        assertNull(activityGlow(s, false, false, false))
    }

    @Test fun activePlaybackWinsOverStaleAndLoadingSessions() {
        val playing = mediaSessionPriority(true, false, false, true)
        val loading = mediaSessionPriority(false, true, false, true)
        val paused = mediaSessionPriority(false, false, true, true)
        assertTrue(playing > loading && loading > paused)
        assertTrue(paused > mediaSessionPriority(false, false, false, true))
        assertTrue(playing > mediaSessionPriority(true, false, false, false))
    }

    @Test fun walletRequiresFinalStatusAndOneUnambiguousAmount() {
        fun result(vararg lines: String) = PayScreenParser.completedWalletAmount(lines.toSet())
        assertEquals("$12.00", result("Payment approved −$12.00"))
        assertEquals("350 ₽", result("Оплата прошла", "350 ₽"))
        assertNull(result("Amount to be paid $12.00"))
        assertNull(result("Payment approved", "$12.00, balance $54.00"))
        assertNull(result("Payment approved", "Payment not approved", "$12.00"))
        assertNull(result("Hold near reader", "$12.00"))
        assertNull(result("Payment pending $12.00"))
        for (window in listOf("Password", "Credential", "Autofill", "Passkey")) {
            assertFalse(PayScreenParser.isGooglePaymentCandidate("com.google.android.gms.tapandpay." + window))
        }
    }
}
