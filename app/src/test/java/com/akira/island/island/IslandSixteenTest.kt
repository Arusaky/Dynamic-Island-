package com.akira.island.island

import com.akira.island.core.*
import com.akira.island.data.*
import com.akira.island.data.QuickAction.*
import com.akira.island.service.usbBatteryPercent
import org.junit.Assert.*
import org.junit.Test

class IslandSixteenTest {
    @Test fun reorderKeepsTimerAtItsOwnPositionAndDoesNotMutateDraft() {
        val old = listOf(TIMER, LOCK, MY_TIMERS, CAMERA)
        val moved = old.moveButton(LOCK, -1)
        assertEquals(listOf(listOf(LOCK), listOf(TIMER), listOf(MY_TIMERS, CAMERA)), quickActionRows(moved))
        assertEquals(TIMER, old.first())
        assertEquals(old, old.moveButton(TIMER, -1))
        assertEquals(old, old.moveButton(CAMERA, 1))
        assertEquals(old, old.moveButton(DND, 1))
        assertTrue(quickActionRows(emptyList()).isEmpty())
        assertEquals(listOf(listOf(CAMERA, LOCK), listOf(MY_TIMERS)), quickActionRows(listOf(CAMERA, LOCK, MY_TIMERS)))
    }

    @Test fun hiddenAlarmIsBoundToSourceAndOriginalTimestamp() {
        val alarm = AlarmInfo(5000, "clock", null, reportedAt = 3000)
        val manual = HiddenAlarm(3000, "clock")
        val timed = manual.copy(timeoutSeconds = 15)
        assertTrue(manual.matches(alarm.copy(triggerAt = 4000), 0))
        assertTrue(timed.matches(alarm, 15))
        assertFalse(timed.matches(alarm, 0))
        assertFalse(timed.matches(alarm, 20))
        assertFalse(manual.matches(alarm.copy(pkg = "other"), 0))
        assertFalse(manual.matches(alarm.copy(reportedAt = 5000), 0))
    }

    @Test fun onlyAnActualMatchingArrivalCanExpand() {
        val download = Act.ProgressA(ProgressInfo("a", "pkg", "file", null, 2, 10, false, 42, instance = 9))
        val track = MediaInfo("track", "pkg", "title", "", null, null, androidx.compose.ui.graphics.Color.White,
            5000, 100, 1, 1f, true, true, instance = 10)
        assertTrue(download.matchesArrival(9))
        assertFalse(download.matchesArrival(10))
        assertFalse(Act.Idle.matchesArrival(0))
        assertTrue(Act.MediaA(track).matchesArrival(10))
        assertFalse(Act.MediaA(track.copy(playing = false)).matchesArrival(10))
        assertFalse(Act.MediaA(track.copy(instance = 0)).matchesArrival(0))
    }

    @Test fun countOnlyReplacesTextInTightLayouts() {
        assertTrue(preferMessageCount(MessageStyle.CARD, 290f, 90f, 1f))
        assertTrue(preferMessageCount(MessageStyle.PILL, 360f, 90f, 1.5f))
        assertFalse(preferMessageCount(MessageStyle.PILL, 360f, 90f, 1f))
        assertFalse(preferMessageCount(MessageStyle.MILK, 200f, 100f, 2f))
        assertFalse(preferMessageCount(MessageStyle.ICON, 200f, 100f, 2f))
    }

    @Test fun unavailableBatteryIsNotMisrepresentedAsEmpty() {
        assertNull(usbBatteryPercent(false, 0f))
        for (invalid in listOf(Float.NaN, -1f, 1.5f, Float.POSITIVE_INFINITY)) assertNull(usbBatteryPercent(true, invalid))
        assertEquals(0, usbBatteryPercent(true, 0f))
        assertEquals(53, usbBatteryPercent(true, .528f))
        assertEquals(100, usbBatteryPercent(true, 1f))
    }

    @Test fun backupPreservesOrderAndNewPreferencesButOldBackupsStayOptIn() {
        val old = (SettingsBackupCodec.decode("""{"format":1,"settings":{}}""") as BackupReadResult.Valid).backup.extras
        assertFalse(old.autoExpandActivities || old.autoExpandMessages || old.oppositeBubbles)
        assertEquals(0, old.alarmIconSeconds)
        val s = IslandSettings(quickActions = listOf(CAMERA, TIMER, MY_TIMERS))
        val extras = old.copy(autoExpandActivities = true, autoExpandMessages = true,
            oppositeBubbles = true, alarmIconSeconds = 25)
        fun decode(x: ExtraSettings) = SettingsBackupCodec.decode(SettingsBackupCodec.encode(s, x, "test"))
        val loaded = (decode(extras) as BackupReadResult.Valid).backup
        assertEquals(s.quickActions, loaded.settings.quickActions)
        assertEquals(extras, loaded.extras)
        for (bad in listOf(-1, 301)) assertTrue(decode(extras.copy(alarmIconSeconds = bad)) is BackupReadResult.Invalid)
    }
}
