package com.akira.island.ui.screens

import android.app.AlarmManager
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.akira.island.core.*
import com.akira.island.data.*
import com.akira.island.service.TimerNotification
import com.akira.island.ui.*

@Composable
internal fun LocalTimerOptions(s: IslandSettings) {
    val context = LocalContext.current
    val timers by IslandTimers.all.collectAsState()
    val on by IslandBus.serviceRunning.collectAsState()
    var open by remember { mutableStateOf(false) }
    val notifications = TimerNotification.available(context)
    val request = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted -> SettingsRepo.update { copy(timerNotification = granted) } }
    Group {
        GroupItem(Pos.First, Icons.Rounded.Timer, tr("Мои таймеры", "My timers"),
            tr("Создать и управлять", "Create and manage") + " · " + timers.size,
            color = Tile.Time, onClick = { open = true })
        GroupToggle(Pos.Last, Icons.Rounded.Notifications, tr("Таймер на экране блокировки", "Lock screen timer"),
            if (notifications) tr("Только ближайший, без названия. Видимость задаёт Android.",
                "Next timer only, without the name. Android controls visibility.")
            else tr("Уведомления недоступны. Сигнал работает отдельно.", "Notifications unavailable. Alarms work independently."),
            s.timerNotification, color = Tile.Time) { v ->
            if (v && Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(
                    android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                request.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            } else SettingsRepo.update { copy(timerNotification = v) }
        }
    }
    if (!open) return
    var name by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf(s.timerMinutes.toString()) }
    val exact by IslandTimers.exact.collectAsState()
    val allowed = Build.VERSION.SDK_INT < 31 || runCatching {
        context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
    }.getOrDefault(false)
    AlertDialog(onDismissRequest = { open = false }, title = { Text(tr("Мои таймеры", "My timers")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (!on) tr("Сначала включите остров", "Turn on the island first")
                    else tr("Для сигнала служба острова должна работать.", "Keep the island service running for alerts."))
                if (!exact || !allowed) Text(tr("Нет точного сигнала. В режиме сна возможна задержка.",
                    "Exact alarms unavailable. Alerts may be delayed during sleep."))
                timers.forEach { timer ->
                    key(timer.id) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(timer.name.ifBlank { tr("Таймер", "Timer") }, Modifier.weight(1f), maxLines = 2,
                                overflow = TextOverflow.Ellipsis)
                            if (!timer.ringing) IconButton(onClick = {
                                if (timer.paused) Controls.resumeTimer(timer) else Controls.pauseTimer(timer)
                            }) {
                                Icon(if (timer.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    if (timer.paused) tr("Продолжить", "Resume") else tr("Пауза", "Pause"))
                            }
                            IconButton(onClick = { Controls.cancelTimer(timer) }) {
                                Icon(Icons.Rounded.Stop, if (timer.ringing) tr("Подтвердить", "Acknowledge") else tr("Стоп", "Stop"))
                            }
                        }
                    }
                }
                OutlinedTextField(name, { name = it.take(48) }, singleLine = true, label = { Text(tr("Название", "Name")) })
                OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(2) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), label = { Text(tr("Минуты", "Minutes")) })
            }
        },
        confirmButton = {
            TextButton(enabled = on && (minutes.toIntOrNull() ?: 0) in 1..99, onClick = {
                if (open && IslandBus.serviceRunning.value) {
                    open = false
                    Controls.startTimer(minutes.toInt(), name)
                }
            }) { Text(tr("Запустить", "Start")) }
        },
        dismissButton = { TextButton(onClick = { open = false }) { Text(tr("Готово", "Done")) } })
}
