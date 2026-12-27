package com.akira.island.core

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.ui.graphics.Color
import com.akira.island.data.IslandSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class BannerDurationTest {
    private val alarm = Notice("Clock", icon = Icons.Rounded.Alarm, tint = Color.White,
        alarm = AlarmInfo(20_000, "clock", null), style = NoticeStyle.ALARM, extraMs = 2_000)
    private val defaults = IslandSettings()

    @Test fun autoUsesEventTimeAndExtraButNeverTheStartDelay() {
        assertEquals(4_500L, alarm.displayDurationMs(defaults))
        assertEquals(5_000L, alarm.displayDurationMs(defaults.copy(noticeDurationMs = 3_000, noticeDelayMs = 900)))
    }

    @Test fun alarmOverrideAffectsOnlyTheConfirmation() {
        val settings = defaults.copy(alarmBannerSeconds = 10)
        assertEquals(10_000L, alarm.displayDurationMs(settings))
        assertEquals(5_000L, alarm.displayDurationMs(settings.copy(alarmBannerSeconds = 1)))
        assertEquals(60_000L, alarm.displayDurationMs(settings.copy(alarmBannerSeconds = 90)))
        val event = alarm.copy(alarm = null, style = NoticeStyle.WIDE, extraMs = 0)
        assertEquals(2_500L, event.displayDurationMs(settings))
        assertEquals(3_000L, event.copy(style = NoticeStyle.MESSAGE).displayDurationMs(settings.copy(messageSeconds = 3)))
    }
}
