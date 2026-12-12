package com.akira.island.service

import com.akira.island.data.ExtraSettings
import com.akira.island.data.IslandSettings
import com.akira.island.island.activityGlow
import org.junit.Assert.*
import org.junit.Test

class IslandTestBuildTest {
    @Test fun matchingStableReleaseSupersedesTestBuild() {
        val checker = com.akira.island.update.UpdateChecker
        assertTrue(checker.isNewer("1.7.5", "1.7.5-test.1"))
        assertFalse(checker.isNewer("1.7.4", "1.7.5-test.1"))
        assertFalse(checker.isNewer("1.7.5", "1.7.5"))
        assertFalse(checker.isNewer("1.7.5-test.1", "1.7.5"))
    }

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
        val ready = setOf("Hold near reader")
        val balance = ready + "Balance $54.00"
        assertNull(PayScreenParser.completedWalletAmount(balance + "Payment approved", balance))
        assertNull(PayScreenParser.completedWalletAmount(balance + "Payment approved", ready))
        assertEquals("$12.00", PayScreenParser.completedWalletAmount(balance + "Payment approved" + "$12.00", balance))
        assertNull(PayScreenParser.completedWalletAmount(ready + "Payment approved $12.00, balance $54.00", ready))
        assertEquals("$12.00", PayScreenParser.completedWalletAmount(ready + "Payment approved −$12.00", ready))
        assertNull(PayScreenParser.completedWalletAmount(setOf("Payment approved", "$12.00"), setOf("Payment approved")))
        for (window in listOf("Password", "Credential", "Autofill", "Passkey")) {
            assertFalse(PayScreenParser.isGooglePaymentCandidate("com.google.android.gms.tapandpay." + window))
        }
    }
}
