package com.akira.island.island

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.TorchState
import com.akira.island.core.tr
import com.akira.island.data.IslandSettings
import com.akira.island.ui.IslandTheme
import com.akira.island.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TorchCardDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun focusAndPreviewDoNotSendPowerCommands() {
        val saved = IslandBus.torch.value
        val level = Controls.torchLevel
        val off = Controls.torchOff
        val requests = mutableListOf<Int>()
        val preview = mutableStateOf(false)
        val torch = TorchState(true, "sample", 5, 5)
        try {
            compose.runOnUiThread {
                IslandBus.torch.value = torch
                Controls.torchLevel = { requests.add(it) }
                Controls.torchOff = { requests.add(0) }
                compose.activity.setContent {
                    IslandTheme {
                        CompositionLocalProvider(LocalIslandPreview provides preview.value) {
                            Box(Modifier.testTag("torch-card-host")) {
                                TorchCard(torch, IslandSettings(reduceEffects = true))
                            }
                        }
                    }
                }
            }
            val card = compose.onNodeWithContentDescription(tr("Фонарик", "Flashlight"))
            card.performTouchInput { swipeLeft() }
            compose.runOnIdle { assertTrue(requests.isEmpty()) }
            card.performTouchInput { swipeDown() }
            compose.runOnIdle {
                assertTrue(requests.all { it in 1..4 })
                assertEquals(1, requests.last())
                requests.clear()
            }
            card.performTouchInput { click() }
            compose.runOnIdle {
                assertEquals(listOf(0), requests)
                requests.clear()
                preview.value = true
            }
            compose.onNodeWithTag("torch-card-host").performTouchInput {
                swipeDown()
                click()
            }
            compose.runOnIdle { assertTrue(requests.isEmpty()) }
        } finally {
            compose.runOnUiThread {
                Controls.torchLevel = level
                Controls.torchOff = off
                IslandBus.torch.value = saved
            }
        }
    }
}
