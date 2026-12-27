package com.akira.island.island

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.akira.island.core.*
import com.akira.island.data.*
import com.akira.island.service.displayAlarmTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Test

class IslandThirteenTest {
    private val charge = Act.ChargingA(BatteryInfo(62, true))
    private val timer = Act.TimerA(TimerState(1000, 1000, id = "test"))
    private val alarm = Act.AlarmA(AlarmInfo(50_000, "clock", null))

    @Test fun chargingUsesIdlePolicyForBothPulseAndSticky() {
        val s = IslandSettings(idleExpand = false)
        for (a in listOf(Act.Idle, charge, charge.copy(brief = true))) {
            assertFalse(a.canExpand(s))
            assertEquals(TapAction.NOTHING, a.singleTapAction(s))
            assertTrue(a.canExpand(s.copy(idleExpand = true)))
        }
        assertTrue(timer.canExpand(s))
    }

    @Test fun oldSettingsDefaultToPreservingMessagesAndBubblesTrackFractionalHeight() {
        val s = Json.decodeIslandSettings("""{"height":36,"fineHeight":395,"activeExtra":2,"bubbleScale":80}""")
        assertFalse(s.swipeDismissSystem)
        assertEquals(41.5f, miniDiameter(timer, s).value, .001f)
        val custom = s.copy(thirdScale = 120, cameraReveal = false, cameraRetract = true,
            tapStrength = TouchStrength.LIGHT, swipeStrength = TouchStrength.OFF, alarmDisplayOffset = 60,
            notch = true, cutoutWidth = 72)
        assertEquals(41.5f, miniDiameter(timer, custom).value, .01f)
        assertEquals(39.5f, miniDiameter(Act.Idle, custom).value, .01f)
        assertEquals(48f, miniDiameter(timer, custom.copy(fineHeight = 460)).value, .01f)
        assertEquals(49.8f, miniDiameter(timer, custom, true).value, .01f)
        assertEquals(custom, Json.decodeIslandSettings(Json.encodeToString(custom)))
        assertFalse(custom.copy(swipeDismissSystem = true).withDeviceStateFrom(s).swipeDismissSystem)
    }

    @Test fun cameraSpaceOnlyExpandsWhereNecessary() {
        val s = IslandSettings(notch = true, width = 50, height = 40, cutoutWidth = 74)
        assertEquals(74f, compactGap(s).value, .001f)
        assertTrue(idleWidth(s).value >= 74 + 64)
        assertEquals(50f, idleWidth(s.copy(notch = false)).value, .001f)
        for (p in 0..100) {
            val t = p / 100f
            assertTrue(apertureAxis(.1f, t, .15f) <= apertureAxis(.1f, t, 0f) + .0001f)
        }
        assertEquals(1f, apertureAxis(.1f, 1f, .15f), .0001f)
    }

    @Test fun cycleWrapsButNeverStealsAnAlarmOrMissingCard() {
        val items = listOf(timer, charge, alarm)
        assertEquals(charge, activityNeighbor(items, timer, -120f))
        assertEquals(alarm, activityNeighbor(items, timer, 120f))
        assertNull(activityNeighbor(items, Act.Idle, 120f))
        assertNull(activityNeighbor(items, timer.copy(t = timer.t.copy(ringing = true)), 120f))
        assertNull(activityNeighbor(listOf(timer), timer, 120f))
    }

    @Test fun barsContrastWithTheChosenFillAndStayInBounds() {
        for (v in 0..20) {
            val bg = Color(v / 20f, v / 20f, v / 20f)
            for (art in listOf(bg, Color.Blue, Color.Black, Color.Yellow, Color.White)) {
                val x = equalizerTint(art, bg).luminance()
                val y = bg.luminance()
                assertTrue((maxOf(x,y) + .05f) / (minOf(x,y) + .05f) >= 3.99f)
            }
        }
        for (i in 0..6) for (t in 0L..10000L step 23) assertTrue(musicBar(t, i) in .16f..1f)
    }

    @Test fun masterSwitchOverridesFeedbackAndDisplayOffsetIsOptIn() {
        val s = IslandSettings(tapStrength = TouchStrength.OFF, holdStrength = TouchStrength.STRONG)
        assertEquals(TouchStrength.OFF, HapticKind.TAP.strength(s))
        assertEquals(TouchStrength.STRONG, HapticKind.HOLD.strength(s))
        HapticKind.entries.forEach { assertEquals(TouchStrength.OFF, it.strength(s.copy(haptics = false))) }
        val stamp = 1_800_000_000_000L
        assertEquals(stamp, displayAlarmTime(stamp, s.alarmDisplayOffset))
        assertEquals(stamp + 3600000, displayAlarmTime(stamp, 60))
        assertEquals(stamp - 7200000, displayAlarmTime(stamp, -500))
    }
}
