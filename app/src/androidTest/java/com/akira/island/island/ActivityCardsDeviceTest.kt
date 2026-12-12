package com.akira.island.island

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.akira.island.core.*
import com.akira.island.data.*
import com.akira.island.service.NotificationIcons
import com.akira.island.ui.IslandTheme
import com.akira.island.ui.MainActivity
import com.akira.island.ui.screens.SampleCards
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ActivityCardsDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun capture(name: String) {
        val dir = java.io.File(compose.activity.getExternalFilesDir(null), "activity-previews").apply { mkdirs() }
        java.io.File(dir, "$name.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun roundedSquareRestoresCornerPixelsBeforeClipping() {
        val original = Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888)
        Canvas(original).drawCircle(48f,48f,48f, Paint().apply { color = android.graphics.Color.RED })
        val adaptive = AdaptiveIconDrawable(ColorDrawable(android.graphics.Color.RED), ColorDrawable(0))
        assertEquals(0,original.getPixel(9,9))
        for (d in listOf(adaptive, null)) {
            val result = NotificationIcons.square(original,d)
            assertEquals(android.graphics.Color.RED,result.getPixel(9,9))
            assertEquals(0,original.getPixel(9,9))
        }
    }

    @Test fun messageCardRespectsTheAppIconShapeAtBothSizes() {
        val ctx = compose.activity
        val original = checkNotNull(NotificationIcons.load(ctx, ctx.packageName))
        assertSame(original, NotificationIcons.forShape(original, "original"))
        assertSame(original, NotificationIcons.forShape(original, "circle"))
        assertNotSame(original, NotificationIcons.forShape(original, "square"))
        val msg = AppMessage("sample", ctx.packageName, "Dynamic Island", "Пример уведомления", null, original, null)
        compose.runOnUiThread {
            compose.activity.setContent {
                IslandTheme {
                    val notice = Notice("Анна", icon = Ios.chatbubble, tint = Tints.Blue,
                        style = NoticeStyle.MESSAGE, message = msg)
                    Column(Modifier.width(360.dp).background(Color(0xff17171e)).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for ((shape, label) in listOf("circle" to "Круг", "square" to "Скруглённый квадрат")) {
                            Text(label, color = Color(0xffdbcbff), fontSize = 16.sp)
                            Box(Modifier.clip(RoundedCornerShape(32.dp)).background(Color.Black)) {
                                MessageCard(notice, msg, IslandSettings(reduceEffects = true, notificationShape = shape,
                                    messageIconMode = MessageIconMode.APP), 328.dp, preview = true)
                            }
                        }
                    }
                }
            }
        }
        compose.onAllNodesWithText("Пример уведомления").assertCountEquals(2)
        capture("icon-shapes")
    }

    @Test fun compactAndExpandedExamplesAtLargeScale() {
        val scale = mutableFloatStateOf(1f)
        compose.runOnUiThread {
            compose.activity.setContent {
                IslandTheme {
                    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale.floatValue)) {
                        Column(Modifier.width(340.dp).background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 16.dp, vertical = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SampleCards(true)
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("B12", substring = true).performClick()
        for (v in listOf(1f, 1.3f, 1.5f)) {
            compose.runOnIdle { scale.floatValue = v }
            compose.onNodeWithText("DI 104", substring = true).assertIsDisplayed()
        }
        compose.onNodeWithText("B12", substring = true).performClick()
        compose.onNodeWithText("DI 104", substring = true).assertDoesNotExist()
        compose.runOnIdle { scale.floatValue = 1f }
        compose.onNodeWithText("B12", substring = true).performClick()
        compose.onNodeWithText("NTH", substring = true).performClick()
        capture("samples")
    }

    @Test fun onlyAnActivityFromTheCurrentProfileCanSupplyASourceTicket() {
        org.junit.Assume.assumeTrue(android.os.Build.VERSION.SDK_INT >= 31)
        val context = compose.activity
        val pkg = context.packageName
        val intent = android.content.Intent(context, MainActivity::class.java)
        val flags = android.app.PendingIntent.FLAG_IMMUTABLE
        val activity = android.app.PendingIntent.getActivity(context, 421, intent, flags)
        val broadcast = android.app.PendingIntent.getBroadcast(context, 422, intent, flags)
        @Suppress("DEPRECATION")
        fun status(pi: android.app.PendingIntent, visibility: Int, user: android.os.UserHandle = android.os.Process.myUserHandle()) =
            android.service.notification.StatusBarNotification(pkg, pkg, 101, "fixture", context.applicationInfo.uid,
                1, 0, android.app.Notification.Builder(context, "fixture").setVisibility(visibility)
                    .setContentIntent(pi).build(), user, 1234L)
        val public = android.app.Notification.VISIBILITY_PUBLIC
        val current = status(activity, public)
        val first = com.akira.island.service.SourceActions.ticket(current, 1)
        assertNotNull(first)
        assertNotEquals(first, com.akira.island.service.SourceActions.ticket(current, 2))
        assertNull(com.akira.island.service.SourceActions.ticket(status(broadcast, public), 1))
        assertNull(com.akira.island.service.SourceActions.ticket(status(activity,
            android.app.Notification.VISIBILITY_SECRET), 1))
        assertNull(com.akira.island.service.SourceActions.ticket(status(activity, public,
            android.os.UserHandle.getUserHandleForUid(99900000)), 1))
        activity.cancel()
        assertFalse(Controls.send(context, activity))
        broadcast.cancel()
    }

    @Test fun privateTimerNameIsHiddenAtLock() {
        val before = IslandBus.locked.value
        val t = TimerState(60000,60000,pausedLeft = 60000,name = "Private demo")
        try {
            compose.runOnUiThread {
                IslandBus.locked.value = false
                compose.activity.setContent {
                    IslandTheme {
                        Box(Modifier.background(Color.Black).padding(top = 44.dp)) {
                            ExpandedContent(Act.TimerA(t), IslandSettings(reduceEffects = true), null, BatteryInfo(65), 300.dp)
                        }
                    }
                }
            }
            compose.onNodeWithText(t.name, substring = true).assertIsDisplayed()
            compose.runOnIdle { IslandBus.locked.value = true }
            compose.onNodeWithText(t.name, substring = true).assertDoesNotExist()
        } finally { compose.runOnUiThread { IslandBus.locked.value = before } }
    }
}
