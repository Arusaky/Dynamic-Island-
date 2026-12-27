package com.akira.island.service

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.akira.island.core.AlarmInfo
import com.akira.island.core.IslandBus
import com.akira.island.data.SettingsRepo

/**
 * Ближайший будильник. Его знает сама система (AlarmManager.getNextAlarmClock) — уведомления «Часов»
 * для этого не нужны. Поставили новый будильник — остров показывает плашку со временем подъёма;
 * следующий по расписанию (прошлый прозвенел или отложен) — молча.
 * Будильником системы пользуются и календари, напоминалки, трекеры сна — их «будильник» человек не ставил,
 * поэтому берём только поставленные приложением-будильником («Часы», Alarmy и т. п.).
 */
class AlarmMonitor(private val context: Context) {
    private val notices = SystemEventNotices(context)
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val zoneSettled = Runnable { refresh(announce = false) }
    private val recheck = Runnable { refresh(announce = false) }

    fun onWake() {
        refresh(announce = false)
        scheduleRecheck()
    }

    private fun scheduleRecheck() {
        handler.removeCallbacks(recheck)
        handler.postDelayed(recheck, 1_500L)
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            val changed = intent.action == AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED
            refresh(announce = changed)
            // Some clocks reschedule after Android has already broadcast the time change.
            scheduleRecheck()
            if (!changed) {
                IslandBus.screenWakeRevision.value++
                handler.removeCallbacks(zoneSettled)
                handler.postDelayed(zoneSettled, 10_000L)
            }
        }
    }

    fun start() {
        ContextCompat.registerReceiver(
            context, receiver, IntentFilter(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED).apply {
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_DATE_CHANGED)
            }, ContextCompat.RECEIVER_EXPORTED,
        )
        refresh(announce = false)
    }

    fun stop() {
        handler.removeCallbacks(zoneSettled)
        handler.removeCallbacks(recheck)
        runCatching { context.unregisterReceiver(receiver) }
        IslandBus.nextAlarm.value = null
    }

    private fun refresh(announce: Boolean) {
        val info = runCatching { alarms?.nextAlarmClock }.getOrElse { return }
        val offset = SettingsRepo.current.alarmDisplayOffset
        val next = info?.takeIf { a -> a.triggerTime > System.currentTimeMillis() &&
            a.showIntent?.creatorPackage?.let { ClockApps.isAlarmApp(context, it) } == true }
            ?.let {
                AlarmInfo(displayAlarmTime(it.triggerTime, offset), it.showIntent?.creatorPackage, it.showIntent,
                    reportedAt = it.triggerTime)
            }
        val prev = IslandBus.nextAlarm.value
        if (next == null || prev?.reportedAt != next.reportedAt || prev.pkg != next.pkg) {
            IslandBus.hiddenAlarm.value = null
        }
        IslandBus.nextAlarm.value = next
        // Follow a corrected system timestamp in an already visible banner without
        // ever moving the real Android alarm or changing its PendingIntent.
        val current = IslandBus.notice.value
        if (prev != null && current?.alarm == prev && prev != next) {
            IslandBus.notice.compareAndSet(current, next?.let { current.copy(alarm = it) })
            if (next != null) return
        }
        if (!announce || next == null || prev?.reportedAt == next.reportedAt) return
        val now = System.currentTimeMillis()
        if (next.triggerAt <= now) return
        // Прошлый будильник уже прозвенел или его отложили — это не новый, а очередной по расписанию
        if (prev != null && prev.reportedAt <= now + 60_000) return
        val s = SettingsRepo.current
        if (!s.enabled || !s.evAlarmSet) return
        IslandBus.post(notices.alarm(next))
    }
}

internal fun displayAlarmTime(reportedAt: Long, correctionMinutes: Int): Long =
    reportedAt + correctionMinutes.coerceIn(-120, 120) * 60_000L
