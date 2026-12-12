package com.akira.island.core

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal enum class TimerCommand { PAUSE, RESUME, STOP, ACK }

internal fun List<TimerState>.orderedTimers() = sortedWith(
    compareBy<TimerState> { !it.ringing }.thenBy { it.paused }.thenBy { it.pausedLeft ?: it.endAt })

internal fun List<TimerState>.advanceTimers(now: Long) = mapNotNull { t ->
    when {
        t.ringing -> t.takeIf { now < it.silenceAt }
        t.paused || now < t.endAt -> t
        else -> t.copy(ringing = true, pausedLeft = 0, silenceAt = now + 60_000)
    }
}.orderedTimers()

internal fun List<TimerState>.command(id: String, cmd: TimerCommand, now: Long) =
    advanceTimers(now).mapNotNull { t ->
        if (t.id != id || t.ringing && cmd != TimerCommand.ACK) t
        else when (cmd) {
            TimerCommand.STOP -> null
            TimerCommand.ACK -> t.takeUnless { it.ringing }
            TimerCommand.PAUSE -> if (t.paused) t else t.copy(pausedLeft = t.left(now))
            TimerCommand.RESUME -> if (!t.paused) t else t.copy(endAt = now + t.left(now), pausedLeft = null)
        }
    }.orderedTimers()

internal fun restoreTimers(saved: List<TimerState>, oldBoot: Int, boot: Int, now: Long, legacy: TimerState?) =
    (listOfNotNull(legacy) + saved.filter {
        it.id.isNotBlank() && it.totalMs in 1..86_400_000 && !it.ringing &&
            (if (it.paused) it.left(now) in 1..it.totalMs
            else boot >= 0 && boot == oldBoot && it.endAt > now && it.left(now) <= it.totalMs)
    }).distinctBy { it.id }.orderedTimers()

/** One writer. The legacy timer flow is the nearest-deadline projection used by wake/volume policy. */
internal object IslandTimers {
    private val timers = MutableStateFlow<List<TimerState>>(emptyList())
    val all = timers.asStateFlow()
    val exact = MutableStateFlow(true)
    private var persist: (List<TimerState>) -> Unit = {}

    @Synchronized fun init(context: Context) {
        val prefs = context.getSharedPreferences("local_timers", Context.MODE_PRIVATE)
        val boot = runCatching { Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT) }.getOrDefault(-1)
        val saved = runCatching {
            Json.decodeFromString<List<TimerState>>(prefs.getString("list", null) ?: "[]")
        }.getOrDefault(emptyList())
        persist = { list -> prefs.edit().putString("list", Json.encodeToString(list)).putInt("boot", boot).apply() }
        val restored = restoreTimers(saved, prefs.getInt("boot", -1), boot, SystemClock.elapsedRealtime(), IslandBus.timer.value)
        if (restored != saved) persist(restored)
        publish(restored)
    }

    private fun publish(list: List<TimerState>) {
        if (list == timers.value) return
        persist(list)
        IslandBus.timer.value = list.firstOrNull()
        timers.value = list
    }

    @Synchronized fun start(total: Long, name: String): TimerState {
        val now = SystemClock.elapsedRealtime()
        val ms = total.coerceIn(1000L, 86_400_000L)
        val t = TimerState(ms, now + ms, name = name.trim().take(48))
        publish((timers.value.advanceTimers(now) + t).orderedTimers())
        return t
    }

    @Synchronized fun act(id: String, cmd: TimerCommand) =
        publish(timers.value.command(id, cmd, SystemClock.elapsedRealtime()))

    @Synchronized fun tick() = publish(timers.value.advanceTimers(SystemClock.elapsedRealtime()))
}
