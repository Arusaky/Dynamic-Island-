package com.akira.island.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import androidx.compose.ui.graphics.asAndroidBitmap
import android.graphics.Bitmap
import java.io.File
import com.akira.island.core.IslandBus
import com.akira.island.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsExperienceTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val seed = object : ExternalResource() {
        override fun before() {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.runOnMainSync {
                SettingsRepo.init(instrumentation.targetContext)
                SettingsRepo.update { IslandSettings(language = AppLanguage.RU, reduceEffects = true) }
                SettingsRepo.finishSetup(com.akira.island.update.UpdateChecker.currentVersion(instrumentation.targetContext))
            }
        }
    }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(seed).around(compose)
    private fun screenshot(name: String) {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "settings-previews").apply { mkdirs() }
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Before fun reset() {
        // Activity launch can finish before its first Compose frame on software emulators.
        compose.waitUntil(timeoutMillis = 60_000) {
            compose.onAllNodes(isRoot()).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
        }
        compose.runOnUiThread {
            SettingsRepo.update { IslandSettings(language = AppLanguage.RU, reduceEffects = true, lastSeenVersion = com.akira.island.update.UpdateChecker.currentVersion(InstrumentationRegistry.getInstrumentation().targetContext)) }
            IslandBus.noticeHold.value = false
        }
        compose.waitForIdle()
        if (compose.onAllNodesWithText("Понятно").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithText("Понятно").performClick()
            compose.waitForIdle()
        }
    }
    @After fun cleanup() { compose.runOnUiThread { IslandBus.noticeHold.value = false } }

    private fun openColors() {
        compose.onAllNodesWithText("Оформление").onLast().performClick()
        compose.onNodeWithText("Цвет и рамка").performScrollTo().performClick()
    }

    @Test fun borderChoicesAreExclusiveAndPreviewStaysVisible() {
        openColors()
        compose.onNodeWithText("Своя рамка").performScrollTo().performClick()
        compose.onNodeWithText("По сторонам").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(BorderWidths.EDGES, SettingsRepo.current.borderWidths(false)) }
        screenshot("capsule-border-edges")
        compose.onNodeWithTag("appearance-preview").assertIsDisplayed()
        compose.onNodeWithText("Одинаковая толщина").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(BorderWidths.UNIFORM, SettingsRepo.current.borderWidths(false)) }
        compose.onNodeWithText("Без рамки").performScrollTo().performClick()
        compose.runOnIdle { assertFalse(SettingsRepo.current.resolveOutline(false).visible) }
    }

    @Test fun previewDoesNotReleaseOrHoldRealNotifications() {
        openColors()
        compose.runOnIdle { IslandBus.noticeHold.value = true }
        compose.onNodeWithText("Карточка").performClick()
        compose.onNodeWithText("Сообщение").performClick()
        compose.onNodeWithTag("appearance-preview").assertIsDisplayed()
        compose.onNodeWithContentDescription("Назад").assertIsDisplayed()
        compose.onNodeWithText("Цвет и рамка").assertIsDisplayed()
        compose.runOnIdle { assertTrue(IslandBus.noticeHold.value) }
        compose.onNodeWithTag("appearance-preview").assertHasNoClickAction()
        compose.onAllNodes(hasAnyAncestor(hasTestTag("appearance-preview")) and hasClickAction()).assertCountEquals(0)
        screenshot("expanded-message")
        compose.onNodeWithText("Тень").performScrollTo()
        compose.onNodeWithTag("appearance-preview").assertIsDisplayed()
        compose.runOnIdle { assertTrue(IslandBus.noticeHold.value) }
    }

    @Test fun systemEventsHaveOneHomeAndHardwareReadings() {
        compose.onNodeWithText("Функции").performClick()
        compose.onNodeWithText("Поведение").performScrollTo().performClick()
        compose.onNodeWithText("VPN").assertDoesNotExist()
        compose.onNodeWithContentDescription("Назад").performClick()
        compose.onNodeWithText("События").performScrollTo().performClick()
        compose.onNode(hasText("VPN") and hasClickAction()).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Подключения").assertExists()
        screenshot("events-connections")
        compose.onNodeWithText("Отладка USB и Wi-Fi").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Для разработчиков").assertExists()
        screenshot("events-debugging")
    }

    @Test fun playerAppearanceHasOneHomeAndUpdatesExistingSettings() {
        compose.onNodeWithText("Функции").performClick()
        compose.onNodeWithText("Динамические карточки").performScrollTo().performClick()
        compose.onNodeWithText("Управление проигрывателем").assertIsDisplayed()
        compose.onNodeWithText("Стиль плеера").assertDoesNotExist()
        compose.onNodeWithText("Виниловая обложка").assertDoesNotExist()
        screenshot("dynamic-cards")
        compose.onNodeWithContentDescription("Назад").performClick()

        compose.onAllNodesWithText("Оформление").onLast().performClick()
        compose.onNodeWithText("Плеер").performScrollTo().performClick()
        compose.onNodeWithText("Стиль плеера").performScrollTo().performClick()
        compose.onNodeWithText("Волны").performClick()
        compose.onNodeWithText("Обложка").performScrollTo().performClick()
        compose.onNodeWithText("Виниловая пластинка").performClick()
        compose.runOnIdle {
            assertEquals(PlayerStyle.WAVES, SettingsRepo.current.playerStyle)
            assertTrue(SettingsRepo.current.vinylArt)
            assertEquals(VinylStyle.RECORD, SettingsRepo.current.vinylStyle)
        }
        screenshot("player-appearance")
        compose.onNodeWithText("Капсула").performClick()
        compose.onNodeWithText("Песня в капсуле").performScrollTo().performClick()
        compose.onNodeWithText("Название и исполнитель").performClick()
        compose.runOnIdle { assertEquals(CompactTrackInfo.TITLE_ARTIST, SettingsRepo.current.compactTrackInfo) }
    }

    @Test fun searchOpensTheCapsulePlayerSettings() {
        compose.onAllNodesWithText("Оформление").onLast().performClick()
        compose.onNodeWithContentDescription("Поиск по настройкам").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Песня в капсуле")
        compose.onNode(hasText("Песня в капсуле") and hasClickAction() and !hasSetTextAction()).performScrollTo().performClick()
        compose.onNodeWithText("Стиль плеера").assertDoesNotExist()
        compose.onNodeWithText("Песня в капсуле").assertIsDisplayed()
    }

    @Test fun cardPlacementIsInExpansionAndGlowDetailsStartCollapsed() {
        compose.runOnIdle { SettingsRepo.update { copy(fxGlow = true, expandBelowStatusBar = false) } }
        compose.onAllNodesWithText("Оформление").onLast().performClick()
        compose.onNodeWithText("Эффекты", substring = false).performScrollTo().performClick()
        compose.onNodeWithText("Карточки под строкой состояния").assertDoesNotExist()
        compose.onNodeWithText("Мягкость").assertDoesNotExist()
        compose.onNodeWithText("Дополнительные параметры").performScrollTo().performClick()
        compose.onNodeWithText("Мягкость").performScrollTo().assertIsDisplayed()
        screenshot("glow-controls")
        compose.onNodeWithContentDescription("Назад").performClick()

        compose.onNodeWithText("Раскрытие острова").performScrollTo().performClick()
        compose.onNodeWithText("Карточки под строкой состояния").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(SettingsRepo.current.expandBelowStatusBar) }
    }
}
