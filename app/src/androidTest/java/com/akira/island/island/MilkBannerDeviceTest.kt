package com.akira.island.island

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.akira.island.core.*
import com.akira.island.data.*
import com.akira.island.ui.IslandTheme
import com.akira.island.ui.MainActivity
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class MilkBannerDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun failedReplyKeepsTheDraftAboveTheError() {
        val ctx = compose.activity
        val pkg = ctx.packageName
        val flags = if (android.os.Build.VERSION.SDK_INT >= 31) android.app.PendingIntent.FLAG_MUTABLE else 0
        val pi = android.app.PendingIntent.getBroadcast(ctx, 42155, android.content.Intent(ctx, MainActivity::class.java), flags)
        val reply = MsgAction("Test", pi, listOf(android.app.RemoteInput.Builder("text").build()))
        val m = AppMessage("test-reply", pkg, "Sample", "Message", null, null, null, actions = listOf(reply))
        val n = Notice("A", icon = Ios.load(ctx, com.akira.island.R.drawable.ios_chatbubble_ellipses),
            tint = Tints.Blue, style = NoticeStyle.MESSAGE, message = m)
        val initial = IslandBus.notice.value
        try {
            compose.runOnUiThread {
                IslandBus.notice.value = n
                ctx.setContent {
                    IslandTheme {
                        val density = androidx.compose.ui.platform.LocalDensity.current
                        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides
                            androidx.compose.ui.unit.Density(density.density, 1.5f)) {
                            MilkBanner(n, IslandSettings(messageStyle = MessageStyle.MILK, reduceEffects = true),
                                Rect.Zero, {})
                        }
                    }
                }
            }
            compose.onNodeWithText(tr("Ответить", "Reply")).performClick()
            compose.onNode(hasSetTextAction()).performTextInput("draft")
            pi.cancel()
            compose.onNode(hasSetTextAction()).performImeAction()
            val field = compose.onNode(hasSetTextAction()).assertTextContains("draft").fetchSemanticsNode()
            val error = compose.onNodeWithText(tr("Не удалось отправить. Попробуйте ещё раз.", "Couldn’t send. Try again."), useUnmergedTree = true)
                .assertIsDisplayed().fetchSemanticsNode()
            assertTrue(field.boundsInRoot.bottom <= error.boundsInRoot.top)
        } finally {
            pi.cancel()
            compose.runOnUiThread {
                IslandBus.removeMessage(m.key)
                IslandBus.notice.value = initial
            }
        }
    }

    @Test fun freeAndAttachedCanBeInterruptedWithoutAnOldHitbox() {
        val icon = Ios.load(compose.activity, com.akira.island.R.drawable.ios_chatbubble_ellipses)
        val current = mutableStateOf<Notice?>(null)
        val anchor = mutableStateOf(Rect.Zero)
        var area = Rect.Zero
        val s = IslandSettings(messageStyle = MessageStyle.MILK, reduceEffects = false)
        compose.runOnUiThread {
            compose.activity.setContent {
                IslandTheme {
                    Box(Modifier.fillMaxSize()) {
                        MilkBanner(current.value, s, anchor.value, { area = it })
                    }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        fun advance(ms: Long) {
            compose.mainClock.advanceTimeBy(ms)
            compose.waitForIdle()
        }
        fun show(key: String, text: String) {
            compose.runOnUiThread {
                val m = AppMessage(key, "fixture", "Sample", text, null, null, null)
                current.value = Notice(key, icon = icon, tint = Tints.Blue, style = NoticeStyle.MESSAGE, message = m)
            }
        }
        repeat(10) { index ->
            compose.runOnUiThread { anchor.value = if (index % 2 == 0) Rect.Zero else Rect(100f, 20f, 350f, 96f) }
            show("a", "One")
            advance(180)
            compose.runOnUiThread { assertTrue(area.isEmpty) }
            show("b", "Two")
            advance(70)
            show("c", "Three")
            advance(1000)
            compose.onNodeWithText("Three").assertIsDisplayed()
            compose.onNodeWithText("One").assertDoesNotExist()
            compose.onNodeWithText("Two").assertDoesNotExist()
            compose.runOnUiThread { assertFalse(area.isEmpty) }
            show("c", "Updated")
            repeat(4) { advance(16) }
            // Even a new message in the same conversation waits for droplet impact.
            compose.runOnUiThread { assertTrue(area.isEmpty) }
            advance(MILK_SWAP_MS.toLong() + 50)
            compose.onNodeWithText("Updated").assertIsDisplayed()
            compose.onNodeWithText("Three").assertDoesNotExist()
            compose.runOnUiThread { assertFalse(area.isEmpty) }
            show("d", "Interrupted")
            advance(320)
            compose.runOnUiThread { current.value = null }
            repeat(4) { advance(16) }
            compose.runOnUiThread { assertTrue(area.isEmpty) }
            advance(400)
            compose.onNodeWithText("Updated").assertDoesNotExist()
            compose.onNodeWithText("Interrupted").assertDoesNotExist()
        }
    }
}
