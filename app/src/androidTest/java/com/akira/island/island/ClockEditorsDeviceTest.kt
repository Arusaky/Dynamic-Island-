package com.akira.island.island

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.akira.island.core.*
import com.akira.island.data.IslandSettings
import com.akira.island.data.QuickAction
import com.akira.island.data.SettingsRepo
import com.akira.island.ui.IslandTheme
import com.akira.island.ui.MainActivity
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ClockEditorsDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun editButtonsFromEmptyMenuSavesOnlyOnConfirmationAndRespectsLock() {
        val original = SettingsRepo.current.quickActions
        val locked = IslandBus.locked.value
        val keyguard = IslandBus.keyguard.value
        val preview = mutableStateOf(false)
        try {
            compose.runOnUiThread {
                IslandBus.locked.value = false
                IslandBus.keyguard.value = false
                SettingsRepo.update { copy(quickActions = emptyList()) }
                compose.activity.setContent {
                    IslandTheme {
                        val settings by SettingsRepo.state.collectAsState()
                        CompositionLocalProvider(LocalIslandPreview provides preview.value) {
                            ExpandedContent(Act.Idle, settings, null, BatteryInfo(), 320.dp)
                        }
                    }
                }
            }
            val edit = compose.onNodeWithTag("edit-quick-actions")
            fun press(tag: String) {
                val button = compose.onNodeWithTag(tag)
                if (!button.isDisplayed()) button.performScrollTo()
                button.assertIsDisplayed().performClick()
            }
            press("edit-quick-actions")
            press("toggle-CAMERA")
            compose.onNodeWithTag("cancel-buttons").performClick()
            compose.runOnIdle { assertTrue(SettingsRepo.current.quickActions.isEmpty()) }
            press("edit-quick-actions")
            press("toggle-TIMER")
            press("toggle-MY_TIMERS")
            press("up-MY_TIMERS")
            compose.onNodeWithTag("save-buttons").performClick()
            compose.onNodeWithTag("open-timers").assertExists()
            val expected = listOf(QuickAction.MY_TIMERS, QuickAction.TIMER)
            compose.runOnIdle { assertEquals(expected, SettingsRepo.current.quickActions) }
            press("edit-quick-actions")
            press("toggle-MY_TIMERS")
            compose.runOnIdle { IslandBus.keyguard.value = true }
            compose.onNodeWithTag("quick-editor").assertDoesNotExist()
            edit.assertDoesNotExist()
            compose.runOnIdle { IslandBus.keyguard.value = false }
            edit.assertExists()
            compose.runOnIdle { preview.value = true }
            edit.assertDoesNotExist()
            compose.runOnIdle { assertEquals(expected, SettingsRepo.current.quickActions) }
        } finally {
            compose.runOnUiThread {
                SettingsRepo.update { copy(quickActions = original) }
                IslandBus.locked.value = locked
                IslandBus.keyguard.value = keyguard
            }
        }
    }

    @Test fun idleMenuDropsDraftOnLockAndNeverStartsATimerOnCancel() {
        val timers = IslandTimers.all.value
        val locked = IslandBus.locked.value
        try {
            compose.runOnUiThread {
                IslandBus.locked.value = false
                compose.activity.setContent {
                    IslandTheme {
                        ExpandedContent(Act.Idle, IslandSettings(quickActions = listOf(QuickAction.MY_TIMERS)),
                            null, BatteryInfo(), 330.dp)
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

    @Test fun timerShortcutsAreIndependentAndPreviewDoesNotStartEditing() {
        val actions = mutableStateOf(listOf(QuickAction.TIMER))
        val preview = mutableStateOf(false)
        val locked = IslandBus.locked.value
        val keyguard = IslandBus.keyguard.value
        val timers = IslandTimers.all.value
        try {
            compose.runOnUiThread {
                IslandBus.locked.value = false
                IslandBus.keyguard.value = false
                compose.activity.setContent {
                    IslandTheme {
                        CompositionLocalProvider(LocalIslandPreview provides preview.value) {
                            ExpandedContent(Act.Idle, IslandSettings(quickActions = actions.value),
                                null, BatteryInfo(), 330.dp)
                        }
                    }
                }
            }
            val manager = compose.onNodeWithTag("open-timers")
            val quick = compose.onNodeWithText(QuickAction.TIMER.short)
            quick.assertIsDisplayed()
            manager.assertDoesNotExist()
            compose.runOnIdle { actions.value = listOf(QuickAction.MY_TIMERS) }
            quick.assertDoesNotExist()
            manager.assertIsDisplayed().performClick()
            compose.onNodeWithTag("timer-editor").assertIsDisplayed()
            compose.runOnIdle { actions.value = emptyList() }
            compose.onNodeWithTag("timer-editor").assertDoesNotExist()
            manager.assertDoesNotExist()
            quick.assertDoesNotExist()
            compose.runOnIdle { actions.value = listOf(QuickAction.TIMER, QuickAction.MY_TIMERS) }
            quick.assertIsDisplayed()
            manager.assertIsDisplayed()
            compose.runOnIdle { IslandBus.keyguard.value = true }
            manager.assertDoesNotExist()
            compose.runOnIdle { IslandBus.keyguard.value = false; preview.value = true }
            manager.assertIsDisplayed().assertIsNotEnabled()
            compose.runOnIdle { assertEquals(timers, IslandTimers.all.value) }
        } finally {
            compose.runOnUiThread {
                IslandBus.locked.value = locked
                IslandBus.keyguard.value = keyguard
            }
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
