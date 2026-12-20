package com.akira.island.service

import org.junit.Assert.*
import org.junit.Test

class ServiceRecoveryTest {
    @Test fun rebindAttemptsRespectTheSharedThrottleAndStop() {
        assertEquals(2_000L, reconnectDelayMs(0, 60_000L))
        assertEquals(30_000L, reconnectDelayMs(1, 0L))
        assertEquals(26_000L, reconnectDelayMs(2, 4_000L))
        assertNull(reconnectDelayMs(3, 60_000L))
    }

    @Test fun delayedAccessibilityTokenHasAnotherChanceWithoutABusyLoop() {
        assertEquals(listOf(0L, 300L, 1_000L, 3_000L, 15_000L, 60_000L),
            (0..5).map(::windowRetryDelayMs))
        assertEquals(60_000L, windowRetryDelayMs(500))
    }

    @Test fun untitledPlayersKeepTheirControlsButCannotInventPausedOrStoppedSessions() {
        assertTrue(showUntitledSession(true, false, false, false))
        assertTrue(showUntitledSession(false, true, false, false))
        assertTrue(showUntitledSession(false, false, true, true))
        assertFalse(showUntitledSession(false, false, true, false))
        assertFalse(showUntitledSession(false, false, false, true))
    }

    @Test fun progressUsesPlayerTimestampsOrTheLastUnchangedSample() {
        assertEquals(800L, playbackSampleTime(1000L, 800L, 100L))
        assertEquals(100L, playbackSampleTime(1000L, 0L, 100L))
        assertEquals(100L, playbackSampleTime(2000L, null, 100L))
        assertEquals(2000L, playbackSampleTime(2000L, 0L, null))
        assertEquals(2000L, playbackSampleTime(2000L, 3000L, null))
    }

    @Test fun walletPackageDoesNotTurnEveryScreenIntoAPaymentPrompt() {
        for (window in listOf("MainActivity", "NfcResultActivity", "MirPayHistoryActivity",
                "ContactlessSettings", "SberPaySuccess", "HceErrorActivity", "NfcPasswordActivity")) {
            assertFalse(window, PayScreenParser.payWindow("ru.mirpay.$window"))
        }
        assertTrue(PayScreenParser.payWindow("bank.ui.NfcActivity"))
        assertTrue(PayScreenParser.payWindow("bank.ui.ContactlessPayment"))
    }

    @Test fun googleCredentialsEndAnActivePaymentScan() {
        for (window in listOf("PasswordManager", "PasskeyActivity", "Autofill", "CredentialPicker")) {
            val name = "com.google.android.gms.tapandpay.$window"
            assertTrue(PayScreenParser.isCredentialWindow(name))
            assertFalse(PayScreenParser.isGooglePaymentCandidate(name))
        }
        assertTrue(PayScreenParser.isGooglePaymentCandidate("com.google.android.gms.tapandpay.PaymentActivity"))
    }

    @Test fun directWalletResultRequiresAnExplicitStatusAndOneUnambiguousSum() {
        assertEquals("350 ₽", PayScreenParser.completedWalletAmount(setOf("Оплата прошла", "350 ₽")))
        for (text in listOf("Поднесите телефон", "Баланс", "Ожидает", "Payment failed")) {
            assertNull(PayScreenParser.completedWalletAmount(setOf(text, "350 ₽")))
        }
        assertNull(PayScreenParser.completedWalletAmount(setOf("Оплачено", "350 ₽", "Баланс 400 ₽")))
        assertNull(PayScreenParser.completedWalletAmount(setOf("История операций", "Оплачено", "350 ₽")))
    }
}
