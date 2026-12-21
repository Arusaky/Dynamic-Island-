package com.akira.island.service

import android.media.session.PlaybackState
import com.akira.island.core.customTransportId
import com.akira.island.island.*
import org.junit.Assert.*
import org.junit.Test

class InteractionRegressionTest {
    @Test fun onlySeamlessFasterModesAreRequested() {
        assertEquals(120f, transitionRate(60f, floatArrayOf(90f, 120f, 144f)), 0f)
        assertEquals(0f, transitionRate(120f, floatArrayOf(60f, 90f)), 0f)
        assertEquals(0f, transitionRate(60f, floatArrayOf()), 0f)
        assertEquals(0f, transitionRate(59.94f, floatArrayOf(60f)), 0f)
    }

    @Test fun theNotchCrossFadeHasNoDarkFrameInEitherDirection() {
        for (frame in (0..1000) + (1000 downTo 0)) {
            val p = frame / 1000f
            val full = liquidInk(true, p, p, true)
            val compact = liquidInk(false, p, 1f, true)
            assertEquals(1f, full + compact, .00001f)
            assertEquals(cardInk(p), liquidInk(true, p, 1f, false), 0f)
            assertEquals(compactInk(p), liquidInk(false, p, 1f, false), 0f)
        }
    }

    @Test fun milkTouchStartsAtFinalGeometry() {
        for (i in 77..100) {
            val pose = milkPose(i / 100f, 880f, 360f, 230f, 52f, 2.5f)
            assertEquals(0f, pose.bounds.top, .01f)
            assertEquals(880f, pose.bounds.width, .01f)
            assertEquals(360f, pose.bounds.height, .01f)
        }
        assertEquals(.77f, MILK_BOUNDS_SETTLED, 0f)
    }

    @Test fun neverGuessWhichCustomPlayerCommandToSend() {
        val next = PlaybackState.ACTION_SKIP_TO_NEXT
        val ids = listOf("app.SKIP_TO_NEXT", "app.ACTION_PAUSE", "app.PREVIOUS_TRACK")
        assertEquals(ids[0], customTransportId(0, next, ids))
        assertEquals(ids[1], customTransportId(0, PlaybackState.ACTION_PAUSE, ids))
        assertEquals(ids[2], customTransportId(0, PlaybackState.ACTION_SKIP_TO_PREVIOUS, ids))
        assertNull(customTransportId(next, next, ids))
        assertNull(customTransportId(0, next, ids + "app.NEXT_TRACK"))
        assertNull(customTransportId(0, next, listOf("PLAY_NEXT_IN_QUEUE", "NEXT_EPISODE")))
        assertNull(customTransportId(PlaybackState.ACTION_PLAY_PAUSE, PlaybackState.ACTION_PAUSE, ids))
        assertNull(customTransportId(0, PlaybackState.ACTION_PLAY, ids))
    }

    @Test fun highImportanceIsOptInAndRespectsPerAppExceptions() {
        assertTrue(useSystemBannerOnly(true, 4, false))
        assertTrue(useSystemBannerOnly(true, 5, false))
        assertFalse(useSystemBannerOnly(false, 4, false))
        assertFalse(useSystemBannerOnly(true, null, false))
        assertFalse(useSystemBannerOnly(true, 4, true))
        assertFalse(useSystemBannerOnly(true, 3, false))
    }

    @Test fun nonPaymentWindowsAndIncompletePaymentsNeverConfirm() {
        for (screen in listOf("NfcCardDetails", "ContactlessEnrollment", "PinVerification", "NfcAddCardActivity", "TapAndPayOnboarding")) {
            assertFalse(PayScreenParser.payWindow("bank.ui.$screen"))
            assertFalse(PayScreenParser.isGooglePaymentCandidate("com.google.android.gms.tapandpay.ui.$screen"))
        }
        for (text in listOf("Оплата прошла, ожидает подтверждения", "Payment complete – canceled", "Paid – reversed", "Оплачено, возврат отменён")) {
            assertFalse(text, PayScreenParser.paid(text))
        }
        assertTrue(PayScreenParser.paid("Payment approved"))
        assertTrue(PayScreenParser.isGooglePaymentCandidate("com.google.android.gms.tapandpay.ui.PaymentResultActivity"))
    }

    @Test fun staleWalletHintCannotOverrideRecentSuccess() {
        assertTrue(suppressStalePaymentHint(100L, false, false))
        assertTrue(suppressStalePaymentHint(2500L, true, true))
        assertFalse(suppressStalePaymentHint(100L, false, true))
        assertFalse(suppressStalePaymentHint(2501L, true, false))
    }
}
