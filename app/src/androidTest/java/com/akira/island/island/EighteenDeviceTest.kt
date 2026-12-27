package com.akira.island.island

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.akira.island.core.BatteryInfo
import com.akira.island.data.*
import com.akira.island.ui.IslandTheme
import com.akira.island.ui.MainActivity
import com.akira.island.ui.screens.ColorsScreen
import com.akira.island.ui.screens.EffectsScreen
import org.junit.*
import org.junit.Assert.*

class EighteenDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private lateinit var original: IslandSettings
    private lateinit var extras: ExtraSettings

    @Before fun seed() {
        compose.runOnUiThread {
            original = SettingsRepo.current
            extras = ExtrasRepo.state.value
            SettingsRepo.update { IslandSettings(language = AppLanguage.RU, reduceEffects = true) }
            ExtrasRepo.update { ExtraSettings() }
        }
    }

    @After fun restore() {
        compose.runOnUiThread {
            SettingsRepo.update { original }
            ExtrasRepo.update { extras }
        }
    }

    private fun content(block: @Composable () -> Unit) {
        compose.runOnUiThread { compose.activity.setContent { IslandTheme { block() } } }
        compose.waitForIdle()
    }

    @Test fun stationaryPillUpdatesSurfaceAndSamplerWithoutAnotherLayoutOrTouch() {
        val style = mutableStateOf(SettingsRepo.current.withMaterial(IslandMaterial.PLAIN))
        var bounds = Rect.Zero
        var sample: (() -> Unit)? = null
        var shape: BackdropGeometry? = null
        content {
            Box(Modifier.fillMaxSize().background(Color(0xff50649a)), contentAlignment = Alignment.Center) {
                IslandBody(Act.Idle, false, style.value, null, BatteryInfo(), false, { bounds = it },
                    onBackdropShape = { shape = it }, onBackdropSampler = { sample = it })
            }
        }
        val initial = bounds
        assertFalse(initial.isEmpty)
        fun pixel(): Int {
            val root = compose.onRoot()
            val origin = root.fetchSemanticsNode().boundsInWindow.topLeft
            val point = bounds.center - origin
            return root.captureToImage().asAndroidBitmap().getPixel(point.x.toInt(), point.y.toInt())
        }
        assertNull(sample)
        val plain = pixel()
        val pixels = mutableSetOf(plain)
        for (next in listOf(IslandMaterial.FROSTED, IslandMaterial.GLASS, IslandMaterial.PLAIN)) {
            compose.runOnIdle {
                shape = null
                style.value = style.value.withMaterial(next)
            }
            compose.runOnIdle {
                assertEquals(initial, bounds)
                if (next == IslandMaterial.PLAIN) {
                    assertNull(sample)
                    assertNull(shape)
                } else {
                    assertNotNull(sample)
                    assertEquals(initial, shape?.area)
                    assertTrue(shape?.usable == true)
                }
            }
            val color = pixel()
            if (next == IslandMaterial.PLAIN) assertEquals(plain, color) else assertTrue(pixels.add(color))
        }
    }

    @Test fun gpsIndicatorFollowsSatelliteActivityEvenWithOtherSensorsOff() {
        val active = mutableStateOf(false)
        val visible = mutableStateOf(true)
        var center = androidx.compose.ui.geometry.Offset.Zero
        content {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                SensorStatus(left = false, gap = 32, visible = visible.value, sensors = false, gps = active.value) {
                    Rect(center, 20f)
                }
            }
        }
        val root = compose.onRoot()
        center = root.fetchSemanticsNode().boundsInRoot.center
        val x = (center.x + 12 * compose.activity.resources.displayMetrics.density).toInt()
        fun pixel() = root.captureToImage().asAndroidBitmap().getPixel(x, center.y.toInt())
        assertEquals(android.graphics.Color.BLACK, pixel())
        compose.runOnIdle { active.value = true }
        assertEquals(0xff409cff.toInt(), pixel())
        compose.runOnIdle { visible.value = false }
        assertEquals(android.graphics.Color.BLACK, pixel())
        compose.runOnIdle { visible.value = true; active.value = false }
        assertEquals(android.graphics.Color.BLACK, pixel())
    }

    private fun tap(text: String) {
        compose.onNode(hasText(text) and hasClickAction()).performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun choose(text: String) {
        compose.onNode(hasText(text) and hasAnyAncestor(isDialog())).performScrollTo().performClick()
        compose.waitForIdle()
    }

    @Test fun materialPickerAndCustomTimerResetKeepOtherCardsUntouched() {
        content { ColorsScreen {} }
        for (mode in listOf(IslandMaterial.GLASS, IslandMaterial.FROSTED, IslandMaterial.PLAIN)) {
            tap("Материал острова")
            choose(mode.title)
            assertEquals(mode, SettingsRepo.current.material)
        }
        tap("Карточки по отдельности")
        choose("Таймер")
        tap("Свой вид карточки")
        assertEquals(setOf("TIMER"), ExtrasRepo.state.value.cardLooks.keys)
        compose.onNodeWithText("Толщина рамки").assertExists()
        tap("Свой вид карточки")
        assertTrue(ExtrasRepo.state.value.cardLooks.isEmpty())
    }

    @Test fun liveEqualizerStillAvailableAndEventLightOnlyAppliesToSelectedEvent() {
        content { EffectsScreen {} }
        compose.onNodeWithText("Follow Vocals").assertExists()
        compose.onNodeWithText("Ритм трека из каталога").assertDoesNotExist()
        val enabled = SettingsRepo.current.fxEqualizer
        tap("Живой эквалайзер")
        assertEquals(!enabled, SettingsRepo.current.fxEqualizer)
        assertFalse(ExtrasRepo.state.value.followVocals)
        tap("Свечение событий")
        tap("Фонарик")
        choose("Радуга")
        assertEquals(mapOf("torch" to EventLight.RAINBOW), ExtrasRepo.state.value.eventLights)
    }
}
