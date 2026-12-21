package com.akira.island.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.akira.island.data.AppLanguage
import com.akira.island.data.IslandSettings
import com.akira.island.data.SettingsRepo
import com.akira.island.update.UpdateChecker
import kotlin.math.abs
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** Issue #101: going back from a settings subpage must keep the previous page's scroll position. */
@RunWith(AndroidJUnit4::class)
class SettingsScrollRestorationDeviceTest {
    private val compose = createAndroidComposeRule<MainActivity>()

    private val seed = object : ExternalResource() {
        override fun before() {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.runOnMainSync {
                SettingsRepo.init(instrumentation.targetContext)
                SettingsRepo.update { IslandSettings(language = AppLanguage.EN, reduceEffects = true) }
                SettingsRepo.finishSetup(UpdateChecker.currentVersion(instrumentation.targetContext))
            }
        }
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(seed).around(compose)

    @Test
    fun backFromSecondaryPageRestoresTheScrollPosition() {
        compose.waitUntil(timeoutMillis = 60_000) {
            compose.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
        }
        compose.waitForIdle()
        compose.onNodeWithText("Features").performClick()
        compose.waitForIdle()

        val row = compose.onNode(hasText("Extra controls") and hasClickAction())
        // Bring the row above the floating tab bar before tapping it.
        compose.onNodeWithText("Reset all settings").performScrollTo()
        compose.waitForIdle()
        val beforeTop = row.fetchSemanticsNode().boundsInRoot.top
        row.performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Back").assertIsDisplayed().performClick()

        compose.waitUntil(timeoutMillis = 5_000) {
            val top = runCatching { row.fetchSemanticsNode().boundsInRoot.top }.getOrNull()
            top != null && abs(top - beforeTop) < 1f
        }
    }
}
