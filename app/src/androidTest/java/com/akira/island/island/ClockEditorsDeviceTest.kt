package com.akira.island.island

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.akira.island.core.*
import com.akira.island.data.IslandSettings
import com.akira.island.ui.IslandTheme
import com.akira.island.ui.MainActivity
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ClockEditorsDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun idleMenuDropsDraftOnLockAndNeverStartsATimerOnCancel() {
        val timers = IslandTimers.all.value
        val locked = IslandBus.locked.value
        try {
            compose.runOnUiThread {
                IslandBus.locked.value = false
                compose.activity.setContent {
                    IslandTheme {
                        ExpandedContent(Act.Idle, IslandSettings(), null, BatteryInfo(), 330.dp)
                    }
                }
            }
            compose.onNodeWithTag("open-timers").assertIsDisplayed().performClick()
            compose.onNodeWithTag("timer-name").performTextInput("Coffee")
            compose.onNodeWithTag("timer-minutes").performTextReplacement("0")
            compose.onNodeWithTag("timer-start").assertDoesNotExist()
            compose.onNodeWithTag("timer-minutes").performTextReplacement("8")
            compose.onNodeWithTag("timer-start").assertExists()
            compose.onNodeWithTag("timer-back").performClick()
            compose.onNodeWithTag("open-timers").assertIsDisplayed().performClick()
            compose.onNodeWithText("Coffee").assertDoesNotExist()
            compose.onNodeWithTag("timer-name").performTextInput("Private")
            compose.runOnIdle { IslandBus.locked.value = true }
            compose.onNodeWithTag("timer-editor").assertDoesNotExist()
            compose.onNodeWithTag("open-timers").assertDoesNotExist()
            compose.runOnIdle {
                assertNull(IslandBus.clockInput.value)
                assertEquals(timers, IslandTimers.all.value)
            }
        } finally {
            compose.runOnUiThread { IslandBus.locked.value = locked }
        }
    }

    @Test fun onlyRealUnlockedTimerCardsExposeTheManager() {
        val preview = mutableStateOf(false)
        val timer = TimerState(60000, 0, pausedLeft = 60000, name = "Pasta")
        compose.runOnUiThread {
            compose.activity.setContent {
                IslandTheme {
                    CompositionLocalProvider(LocalIslandPreview provides preview.value) {
                        ExpandedContent(Act.TimerA(timer), IslandSettings(), null, BatteryInfo(), 300.dp)
                    }
                }
            }
        }
        compose.onNodeWithTag("timer-manage").performClick()
        compose.onNodeWithTag("timer-editor").assertIsDisplayed()
        compose.runOnIdle { preview.value = true }
        compose.onNodeWithTag("timer-editor").assertDoesNotExist()
        compose.onNodeWithTag("timer-manage").assertDoesNotExist()
    }
}
