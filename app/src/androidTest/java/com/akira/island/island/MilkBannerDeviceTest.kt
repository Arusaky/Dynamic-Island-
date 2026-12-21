package com.akira.island.island

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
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

    @Test fun firstTapWorksBeforeTheTextFadeEnds() {
        val ctx = compose.activity
        val m = AppMessage("chat", "fixture", "Sample", "Early tap", null, null, null)
        val n = Notice("A", icon = Ios.load(ctx, com.akira.island.R.drawable.ios_chatbubble_ellipses),
            tint = Tints.Blue, style = NoticeStyle.MESSAGE, message = m)
        var area = Rect.Zero
        val previous = IslandBus.notice.value
        val oldDetail = IslandBus.messageDetail.value
        val oldHold = IslandBus.noticeHold.value
        val current = mutableStateOf<Notice?>(null)
        try {
            compose.runOnUiThread {
                ctx.setContent {
                    IslandTheme {
                        MilkBanner(current.value, IslandSettings(messageStyle = MessageStyle.MILK,
                            tapAction = TapAction.EXPAND), Rect.Zero, { area = it })
                    }
                }
            }
            compose.waitForIdle()
            compose.mainClock.autoAdvance = false
            compose.runOnUiThread {
                IslandBus.notice.value = n
                IslandBus.messageDetail.value = false
                current.value = n
            }
            // Let the Android layout callback run between Compose frames. One big
            // jump can defer initial layout until after the simulated touch.
            fun advance() {
                compose.mainClock.advanceTimeBy(32)
                compose.waitForIdle()
            }
            repeat(9) { advance() }
            compose.runOnUiThread { assertTrue(area.isEmpty) }
            repeat(10) { advance() } // 608 ms, before the 640 ms text fade finishes.
            compose.runOnUiThread { assertFalse(area.isEmpty) }
            compose.onNodeWithText("Early tap").performTouchInput { click() }
            compose.mainClock.advanceTimeBy(32)
            compose.runOnUiThread { assertTrue(IslandBus.messageDetail.value) }
        } finally {
            compose.mainClock.autoAdvance = true
            compose.runOnUiThread {
                IslandBus.notice.value = previous
                IslandBus.messageDetail.value = oldDetail
                IslandBus.noticeHold.value = oldHold
            }
        }
    }

    @Test fun galleryCanReplaySwapAndDismissWithoutTouchingTheRealNotice() {
        val before = IslandBus.notice.value
        compose.runOnUiThread {
            compose.activity.setContent {
                IslandTheme { com.akira.island.ui.screens.TestsScreen({}, { fail("Unexpected navigation") }) }
            }
        }
        compose.onNodeWithTag("example-MILK").performScrollTo().performClick()
        val surface = compose.onNodeWithTag("example-surface")
        surface.performScrollTo().performTouchInput { click() }
        compose.onNodeWithText(tr("Следующее", "Next")).performScrollTo().performClick()
        val dismiss = compose.onNodeWithText(tr("Скрыть", "Dismiss"))
        dismiss.performScrollTo().performClick()
        dismiss.assertIsNotEnabled()
        compose.onNodeWithText(tr("Повторить", "Replay")).performScrollTo().performClick()
        dismiss.assertIsEnabled()
        compose.onNodeWithTag("close-example").performClick()
        compose.runOnIdle { assertEquals(before, IslandBus.notice.value) }
    }

    @Test fun touchCannotOpenTheNextDeliveryAndSwipeStillClosesTheCurrentOne() {
        val ctx = compose.activity
        val m = AppMessage("conversation", "fixture", "Sample", "Tap me", null, null, null)
        val n = Notice("A", icon = Ios.load(ctx, com.akira.island.R.drawable.ios_chatbubble_ellipses),
            tint = Tints.Blue, style = NoticeStyle.MESSAGE, message = m)
        val replacement = n.copy(deliveryId = n.deliveryId + 1)
        val previous = IslandBus.notice.value
        val detail = IslandBus.messageDetail.value
        try {
            compose.runOnUiThread {
                IslandBus.notice.value = n
                IslandBus.messageDetail.value = false
                ctx.setContent {
                    IslandTheme {
                        MilkBanner(n, IslandSettings(messageStyle = MessageStyle.MILK, tapAction = TapAction.EXPAND),
                            Rect.Zero, {})
                    }
                }
            }
            compose.waitForIdle()
            val card = compose.onNodeWithText("Tap me")
            card.performTouchInput { down(center) }
            // Same Android key, text and visible id. The service has updated
            // its delivery before the overlay has received its next frame.
            compose.runOnUiThread { IslandBus.notice.value = replacement }
            card.performTouchInput { up() }
            compose.runOnIdle {
                assertFalse(IslandBus.messageDetail.value)
                assertEquals(replacement, IslandBus.notice.value)
                IslandBus.notice.value = n
            }
            card.performTouchInput { click() }
            compose.runOnIdle {
                assertTrue(IslandBus.messageDetail.value)
                IslandBus.messageDetail.value = false
            }
            card.performTouchInput { swipeUp(startY = height * .95f, endY = height * .05f) }
            compose.runOnIdle { assertNull(IslandBus.notice.value) }
        } finally {
            compose.runOnUiThread {
                IslandBus.notice.value = previous
                IslandBus.messageDetail.value = detail
            }
        }
    }

    @Test fun doubleTapAndHoldWorkIndependentlyOfSingleTap() {
        val ctx = compose.activity
        val message = AppMessage("gestures", "fixture", "Sample", "Open history", null, null, null)
        val n = Notice("A", icon = Ios.load(ctx, com.akira.island.R.drawable.ios_chatbubble_ellipses),
            tint = Tints.Blue, style = NoticeStyle.MESSAGE, message = message)
        val previous = IslandBus.notice.value
        val detail = IslandBus.messageDetail.value
        val settings = IslandSettings(messageStyle = MessageStyle.MILK, reduceEffects = true,
            tapAction = TapAction.NOTHING, doubleTapAction = TapAction.EXPAND, longPressAction = TapAction.EXPAND)
        try {
            compose.runOnUiThread {
                IslandBus.notice.value = n
                IslandBus.messageDetail.value = false
                ctx.setContent { IslandTheme { MilkBanner(n, settings, Rect.Zero, {}) } }
            }
            val body = compose.onNodeWithText("Open history", useUnmergedTree = true)
            body.performTouchInput { doubleClick() }
            compose.runOnIdle {
                assertTrue(IslandBus.messageDetail.value)
                IslandBus.messageDetail.value = false
            }
            body.performTouchInput { longClick() }
            compose.runOnIdle { assertTrue(IslandBus.messageDetail.value) }
        } finally {
            compose.runOnUiThread {
                IslandBus.notice.value = previous
                IslandBus.messageDetail.value = detail
            }
        }
    }

    @Test fun fluidWidthAndScaleAffectActualBounds() {
        val ctx = compose.activity
        val message = AppMessage("size", "fixture", "Sample", "One", null, null, null)
        val n = Notice("A", icon = Ios.load(ctx, com.akira.island.R.drawable.ios_chatbubble_ellipses),
            tint = Tints.Blue, style = NoticeStyle.MESSAGE, message = message)
        val state = mutableStateOf(IslandSettings(messageStyle = MessageStyle.MILK, reduceEffects = true,
            expandedWidthPercent = 100, contentScale = 100, msgActions = false))
        compose.runOnUiThread {
            ctx.setContent { IslandTheme { MilkBanner(n, state.value, Rect.Zero, {}, preview = true) } }
        }
        fun bounds() = compose.onNodeWithTag("milk-banner", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val normal = bounds()
        compose.runOnIdle { state.value = state.value.copy(expandedWidthPercent = 60) }
        val narrow = bounds()
        assertTrue(narrow.width < normal.width)
        compose.runOnIdle { state.value = state.value.copy(contentScale = 130) }
        val larger = bounds()
        assertEquals(narrow.width, larger.width, 1f)
        assertTrue(larger.height > narrow.height)
    }

    @Test fun narrowBannerKeepsSenderAndMessageReadableWhenExpanded() {
        val ctx = compose.activity
        val message = AppMessage("narrow", "fixture", "Sample", "Open the full conversation",
            null, null, null, history = listOf("Earlier", "Open the full conversation"))
        val n = Notice("Alex", icon = Ios.load(ctx, com.akira.island.R.drawable.ios_chatbubble_ellipses),
            tint = Tints.Blue, style = NoticeStyle.MESSAGE, message = message)
        val previous = IslandBus.notice.value
        val detail = IslandBus.messageDetail.value
        val settings = IslandSettings(messageStyle = MessageStyle.MILK, reduceEffects = true,
            expandedWidthPercent = 60, contentScale = 130, expandedMaxHeight = 280)
        try {
            compose.runOnUiThread {
                IslandBus.notice.value = n
                IslandBus.messageDetail.value = true
                ctx.setContent {
                    IslandTheme { Box(Modifier.width(320.dp)) { MilkBanner(n, settings, Rect.Zero, {}) } }
                }
            }
            val title = compose.onNodeWithText("Alex", useUnmergedTree = true)
                .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val body = compose.onNodeWithText(message.text, useUnmergedTree = true)
                .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue(title.width > 0 && title.bottom <= body.top)
            assertTrue("The icon must not take space from the body", body.left < title.left)
        } finally {
            compose.runOnUiThread {
                IslandBus.notice.value = previous
                IslandBus.messageDetail.value = detail
            }
        }
    }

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
            show("e", "Fast")
            advance(90)
            show("f", "Last")
            advance(1100)
            compose.onNodeWithText("Last").assertIsDisplayed()
            compose.onNodeWithText("Fast").assertDoesNotExist()
            compose.onNodeWithText("Interrupted").assertDoesNotExist()
            show("g", "Closing")
            advance(310)
            compose.runOnUiThread { current.value = null }
            repeat(4) { advance(16) }
            compose.runOnUiThread { assertTrue(area.isEmpty) }
            if (index % 2 == 0) {
                show("h", "Reopened")
                advance(120)
                compose.runOnUiThread { assertTrue(area.isEmpty) }
                advance(1200)
                compose.onNodeWithText("Reopened").assertIsDisplayed()
                compose.runOnUiThread { current.value = null }
                // Allow recomposition and the first animation frame, as above.
                // The hit area must disappear before the visual exit completes.
                repeat(4) { advance(16) }
                compose.runOnUiThread { assertTrue(area.isEmpty) }
            }
            advance(400)
            compose.onNodeWithText("Last").assertDoesNotExist()
            compose.onNodeWithText("Closing").assertDoesNotExist()
            compose.onNodeWithText("Reopened").assertDoesNotExist()
        }
    }
}
