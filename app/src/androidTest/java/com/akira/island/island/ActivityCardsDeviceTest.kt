package com.akira.island.island

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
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

    @Test fun compactAndExpandedExamplesAtLargeScale() {
        val scale = mutableFloatStateOf(1f)
        compose.runOnUiThread {
            compose.activity.setContent {
                IslandTheme {
                    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale.floatValue)) {
                        Column(Modifier.width(310.dp).background(Color.White).padding(top = 52.dp)) {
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
