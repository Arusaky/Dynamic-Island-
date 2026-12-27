package com.akira.island.island

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.akira.island.core.AlarmInfo
import com.akira.island.core.BatteryInfo
import com.akira.island.core.IslandBus
import com.akira.island.core.TimerState
import com.akira.island.data.BubbleSide
import com.akira.island.data.ContactShortcut
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import com.akira.island.face.FacePhase
import com.akira.island.face.FaceUnlockCard
import com.akira.island.ui.MainActivity
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class VisualRefinementDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun secondActivityKeepsTheCameraCenteredOnBothSides() {
        val settings = mutableStateOf(IslandSettings(reduceEffects = true, expandStyle = ExpandStyle.INSTANT))
        val battery = BatteryInfo(75, true)
        val timer = Act.TimerA(TimerState(300_000, 0, pausedLeft = 192_000))
        var body = Rect.Zero
        var bubble = Rect.Zero
        compose.runOnUiThread {
            compose.activity.setContent {
                IslandTheme {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        val slot = remember { mutableStateOf(43.dp) }
                        IslandRow(slot, settings.value, Act.ChargingA(battery), false, null, battery, true, timer, false,
                            onBodyBounds = { body = it }, onBubbleBounds = { bubble = it })
                    }
                }
            }
        }
        val screen = compose.onRoot().fetchSemanticsNode().boundsInWindow
        val density = compose.activity.resources.displayMetrics.density
        for (side in BubbleSide.entries) {
            compose.runOnIdle { settings.value = settings.value.copy(bubbleSide = side) }
            compose.runOnIdle {
                val gap = if (side == BubbleSide.LEFT) body.left - bubble.right else bubble.left - body.right
                assertEquals(6 * density, gap, 2f)
                assertEquals(screen.center.x, body.center.x, 2f)
                assertEquals(150 * density, body.width, 2f)
                assertEquals(37 * density, bubble.height, 1f)
                assertEquals(body.height, bubble.height, 1f)
                assertEquals(body.center.y, bubble.center.y, 1f)
            }
        }
    }

    @Test fun bothCircleSamplersMatchVisibleBoundsAndDisposeIndependently() {
        val a = Act.ChargingA(BatteryInfo(62, true))
        val b = Act.TimerA(TimerState(60000, android.os.SystemClock.elapsedRealtime() + 60000, id = "timer"))
        val c = Act.AlarmA(AlarmInfo(System.currentTimeMillis() + 3600000, null, null))
        val settings = mutableStateOf(IslandSettings(bubble = true, thirdActivity = true, liquidGlass = true,
            width = 50, height = 36, thirdScale = 130, expandStyle = ExpandStyle.INSTANT))
        var second: (() -> Rect)? = null
        var third: (() -> Rect)? = null
        var touch = Rect.Zero
        compose.runOnUiThread { compose.activity.setContent { IslandTheme {
            val s = settings.value
            CompositionLocalProvider(LocalActivities provides listOf(a, b, c)) {
                IslandRow(rememberUpdatedState(miniDiameter(a, s) + 6.dp), s, a, false, null, BatteryInfo(), true, b, false,
                    {}, { touch = it }, onCircleSampler = { extra, read -> if (extra) third = read else second = read })
            }
        } } }
        fun checkCircles(left: Boolean) {
            compose.waitForIdle()
            compose.runOnIdle {
                val two = requireNotNull(second).invoke()
                val three = requireNotNull(third).invoke()
                assertFalse(two.isEmpty)
                assertFalse(three.isEmpty)
                assertEquals(two.height, two.width, 1f)
                assertEquals(three.height, three.width, 1f)
                assertEquals(two.center.y, three.center.y, 1f)
                assertEquals(compactCapsuleHeight(a, settings.value).value * compose.activity.resources.displayMetrics.density, two.height, 1f)
                assertEquals(two.height * 1.3f, three.height, 2f)
                assertTrue(if (left) three.right < two.left else two.right < three.left)
                assertEquals(touch.left, minOf(two.left, three.left), 1f)
                assertEquals(touch.right, maxOf(two.right, three.right), 1f)
            }
        }
        checkCircles(false)
        compose.runOnIdle { settings.value = settings.value.copy(bubbleSide = BubbleSide.LEFT) }
        checkCircles(true)
        compose.runOnIdle { settings.value = settings.value.copy(thirdActivity = false) }
        compose.runOnIdle {
            assertNull(third)
            assertNotNull(second)
            settings.value = settings.value.copy(liquidGlass = false, frostedGlass = false)
        }
        compose.runOnIdle { assertNull(second) }
    }

    @Test fun pinnedRowIsInsideTheSummaryWithoutAnExtraPopup() {
        val settings=com.akira.island.data.SettingsRepo.current
        val extras=com.akira.island.data.ExtrasRepo.state.value
        val expanded=IslandBus.expanded.value
        val locked=IslandBus.locked.value
        val notice=IslandBus.notice.value
        val bounds=java.util.concurrent.atomic.AtomicReference(androidx.compose.ui.geometry.Rect.Zero)
        try {
            compose.runOnUiThread {
                com.akira.island.data.SettingsRepo.update { com.akira.island.data.IslandSettings(
                    language=com.akira.island.data.AppLanguage.EN,reduceEffects=true,autoUpdateCheck=false,
                    cardCharging=false,cardMedia=false,cardAlarm=false,cardLive=false,cardCall=false,
                    cardProgress=false,historyMinutes=0) }
                com.akira.island.data.ExtrasRepo.update { com.akira.island.data.ExtraSettings(
                    apps=listOf("com.akira.island"),contacts=listOf(ContactShortcut("Example contact","content://com.android.contacts/contacts/991"))) }
                IslandBus.locked.value=false;IslandBus.expanded.value=true;IslandBus.notice.value=null
                compose.activity.setContent { Box(Modifier.fillMaxSize().background(Color(0xFF293344))) {
                    IslandOverlay(onBodyBounds={bounds.set(it)})
                } }
            }
            compose.onNodeWithTag("shortcut-row").assertIsDisplayed()
            compose.onNodeWithTag("app:com.akira.island").assertIsDisplayed()
            compose.onNodeWithTag("contact:content://com.android.contacts/contacts/991").assertIsDisplayed()
            compose.onNodeWithContentDescription("Open summary").assertDoesNotExist()
            val image=compose.onRoot().captureToImage().asAndroidBitmap()
            File(compose.activity.getExternalFilesDir(null),"pinned-row-summary.png").outputStream().use {
                image.compress(Bitmap.CompressFormat.PNG,100,it)
            }
            val row=compose.onNodeWithTag("shortcut-row").fetchSemanticsNode().boundsInRoot
            assertTrue(row.height <= 60*compose.activity.resources.displayMetrics.density)
            val timer=compose.onNodeWithText("Timer").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("Shortcuts stay above the existing action buttons",row.bottom<=timer.top)
            assertTrue(IslandBus.expanded.value)
        } finally { compose.runOnUiThread {
            com.akira.island.data.SettingsRepo.update{settings};com.akira.island.data.ExtrasRepo.update{extras}
            IslandBus.expanded.value=expanded;IslandBus.locked.value=locked;IslandBus.notice.value=notice
        } }
    }

    @Test fun transferFieldsAppearImmediatelyWithoutInventingAnInitialZero() {
        compose.runOnUiThread { compose.activity.setContent {
            Box(Modifier.width(240.dp).background(Color.Black)) {
                TransferRateLines(null,null,waitingForNetwork=true)
            }
        } }
        compose.onNodeWithTag("network-incoming").assertTextEquals("↓ —")
        compose.onNodeWithTag("network-outgoing").assertTextEquals("↑ —")
    }

    @Test fun faceCardPreviewNeverChangesRealAuthenticationState() {
        val saved=com.akira.island.face.FaceUnlockState.phase.value
        val notice=IslandBus.notice.value
        compose.runOnUiThread { compose.activity.setContent {
            Column(Modifier.fillMaxWidth().background(Color(0xFF293344)).padding(12.dp),
                verticalArrangement=Arrangement.spacedBy(12.dp)) {
                FaceUnlockCard(FacePhase.SCANNING,true)
                FaceUnlockCard(FacePhase.SUCCESS,true)
                FaceUnlockCard(FacePhase.FAILURE,true)
            }
        } }
        compose.onAllNodesWithText("Face ID").assertCountEquals(3)
        val screenshot=compose.onRoot().captureToImage().asAndroidBitmap()
        File(compose.activity.getExternalFilesDir(null),"face-cards-refined.png").outputStream().use {
            screenshot.compress(Bitmap.CompressFormat.PNG,100,it)
        }
        assertEquals(saved,com.akira.island.face.FaceUnlockState.phase.value)
        assertEquals(notice,IslandBus.notice.value)
    }
}
