package com.akira.island.service

import com.akira.island.data.IslandSettings
import com.akira.island.data.safeLayout
import org.junit.Assert.*
import org.junit.Test

class IslandFourteenTest {
    @Test fun onlyOverlapIsRemovedFromConversation() {
        val a = HistoryLine(1, "A", "one")
        val b = HistoryLine(2, "B", "two")
        val c = b.copy(time = 3)
        assertEquals(listOf("A: one", "B: two", "B: two"), mergeHistory(listOf(a,b), listOf(b,c), true))
        assertEquals(listOf("one", "two"), mergeHistory(listOf(a,b), listOf(a,b), false))
        val unknown = b.copy(time = 0)
        assertEquals(listOf("two", "two"), mergeHistory(listOf(unknown), listOf(unknown), false))
    }

    @Test fun historyKeepsNewest25() {
        val all = (1..48).map { HistoryLine(it.toLong(), "", it.toString()) }
        assertEquals((24..48).map { it.toString() }, mergeHistory(all.take(25), all.takeLast(25), true))
    }

    @Test fun invalidDimensionsCannotPoisonTheNextStart() {
        val saved = IslandSettings(enabled = false, width = 129, cameraReveal = false)
        val fixed = saved.copy(height = -4, durationPercent = Int.MAX_VALUE, expandedMaxHeight = 0,
            contentScale = Int.MIN_VALUE, activeWidth = -1).safeLayout()
        assertEquals(saved.copy(durationPercent = 100), fixed)
        assertEquals(saved, saved.safeLayout())
    }

    @Test fun walletSettingsAndSignInAreNotPaymentPrompts() {
        for (window in listOf("Fido2Activity","SmartLockActivity","WebAuthnActivity","ManageCardsActivity","PaymentMethodActivity")) {
            assertFalse(PayScreenParser.isGooglePaymentCandidate("com.google.android.gms.tapandpay.$window"))
        }
        assertTrue(PayScreenParser.isGooglePaymentCandidate("com.google.android.gms.tapandpay.PaymentResultActivity"))
    }

    @Test fun amountOrWalletAloneCannotConfirmAPayment() {
        for (text in listOf("Wallet • 400 ₽", "Баланс 150 ₽", "Payment request 100 USD",
            "You will be charged 20 EUR", "Будет списано 200 ₽", "Оплата в обработке 300 ₽")) {
            assertFalse(text, confirmsPaymentNotification(text))
        }
        assertTrue(confirmsPaymentNotification("Оплата прошла 200 ₽"))
        assertTrue(confirmsPaymentNotification("Payment successful 100 EUR"))
        assertTrue(confirmsPaymentNotification("Списано 50 ₽"))
    }

    @Test fun pendingAmountsNeverConfirmPurchases() {
        listOf("Ожидание оплаты 700 ₽", "Ожидает оплаты", "Awaiting payment", "Payment requested").forEach {
            assertTrue(paymentPending(it))
            assertFalse(PayScreenParser.paid(it))
        }
    }
}
