package com.akira.island.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import com.akira.island.core.IslandBus
import com.akira.island.core.TimerState
import com.akira.island.core.IslandTimers
import com.akira.island.data.SettingsRepo
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Доводит таймер острова до звонка и звонит, пока его не выключат. Пока экран погашен, телефон
 * засыпает и обычное ожидание стоит, поэтому к концу таймера его будит будильник системы.
 */
class TimerAlarm(private val context: Context, private val scope: CoroutineScope) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val wakeIntent = PendingIntent.getBroadcast(
        context, 0, Intent(ACTION_WAKE).setPackage(context.packageName),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    private val wakeReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            IslandTimers.tick()
            // Звонок включаем сразу, пока система держит телефон проснувшимся ради этого сообщения
            if (IslandBus.timer.value?.ringing == true) startRinging()
        }
    }

    private var collectJob: Job? = null
    private var finishJob: Job? = null
    private var notificationJob: Job? = null
    private var ringtone: Ringtone? = null
    private var vibrating = false

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun start() {
        ContextCompat.registerReceiver(context, wakeReceiver, IntentFilter(ACTION_WAKE), ContextCompat.RECEIVER_NOT_EXPORTED)
        IslandTimers.tick()
        collectJob = scope.launch { IslandTimers.all.collect { onTimers(it) } }
        notificationJob = scope.launch {
            combine(IslandBus.timer, SettingsRepo.state.map { it.timerNotification && it.enabled }.distinctUntilChanged()) { t, on ->
                t.takeIf { on }
            }.distinctUntilChanged().collect { TimerNotification.show(context, it) }
        }
    }

    fun stop() {
        notificationJob?.cancel()
        TimerNotification.show(context, null)
        collectJob?.cancel()
        finishJob?.cancel()
        cancelWake()
        runCatching { context.unregisterReceiver(wakeReceiver) }
        stopRinging()
    }

    private fun onTimers(timers: List<TimerState>) {
        finishJob?.cancel()
        cancelWake()
        if (timers.any { it.ringing }) startRinging() else stopRinging()
        val running = timers.filter { !it.paused && !it.ringing }.minOfOrNull { it.endAt }
        val silence = timers.filter { it.ringing }.minOfOrNull { it.silenceAt }
        val next = listOfNotNull(running, silence).minOrNull() ?: return
        scheduleWake(next)
        finishJob = scope.launch {
            delay((next - SystemClock.elapsedRealtime()).coerceAtLeast(1L))
            IslandTimers.tick()
        }
    }

    private fun scheduleWake(endAt: Long) {
        val am = alarms ?: return
        val exact = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) false
            else {
                am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, endAt, wakeIntent)
                true
            }
        }.getOrDefault(false)
        IslandTimers.exact.value = exact
        if (!exact) runCatching {
            am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, endAt, wakeIntent)
        }
    }

    private fun cancelWake() {
        runCatching { alarms?.cancel(wakeIntent) }
    }

    private fun startRinging() {
        if (ringtone != null || vibrating) return
        val uri = RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        ringtone = runCatching {
            RingtoneManager.getRingtone(context, uri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) isLooping = true
                play()
            }
        }.getOrNull()
        vibrator?.let {
            runCatching { it.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0)) }
            vibrating = true
        }
    }

    private fun stopRinging() {
        ringtone?.let { runCatching { it.stop() } }
        ringtone = null
        if (vibrating) runCatching { vibrator?.cancel() }
        vibrating = false
    }

    private companion object {
        const val ACTION_WAKE = "com.akira.island.TIMER_WAKE"
    }
}
