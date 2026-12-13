package com.akira.island.island

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.akira.island.core.IslandBus
import com.akira.island.core.IslandTimers
import com.akira.island.data.SettingsRepo
import com.akira.island.ui.IslandTheme
import com.akira.island.ui.MainActivity
import com.akira.island.ui.screens.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ExamplesDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun allCardsOpenAndSwitchStatesWithoutPostingOrChangingSettings() {
        compose.runOnUiThread {
            compose.activity.setContent {
                IslandTheme {
                    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.35f)) {
                        TestsScreen({}, { fail("Unexpected settings navigation") })
                    }
                }
            }
        }
        compose.waitForIdle()
        val settings = SettingsRepo.current
        val timers = IslandTimers.all.value
        val notification = IslandBus.notice.value
        val payments = IslandBus.payReady.value
        for (example in Example.entries) {
            compose.onNodeWithTag("example-$example").performScrollTo().performClick()
            for (step in example.states().indices) {
                compose.onNodeWithTag("example-state-$step").performScrollTo().performClick()
                compose.onNodeWithTag("example-surface").performScrollTo().performClick()
            }
            compose.onNodeWithTag("close-example").performScrollTo().performClick()
        }
        compose.runOnIdle {
            assertEquals(settings, SettingsRepo.current)
            assertEquals(timers, IslandTimers.all.value)
            assertEquals(notification, IslandBus.notice.value)
            assertEquals(payments, IslandBus.payReady.value)
        }
    }
}
