package com.akira.island.island

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.*
import com.akira.island.core.system.*
import com.akira.island.data.IslandSettings

internal enum class IdleEditor { TIMERS, ALARM, BUTTONS }

private val fieldColor = Color.White.copy(alpha = 0.12f)
private val secondary = Color.White.copy(alpha = 0.65f)

private fun unlocked() = !IslandBus.locked.value && !IslandBus.keyguard.value

/** Only a focused field takes keyboard focus from the underlying app. Keep drafts local. */
@Composable
private fun ClockField(value: String, hint: String, tag: String, modifier: Modifier = Modifier,
    numeric: Boolean = false, change: (String) -> Unit) {
    val owner = remember { Any() }
    val current by IslandBus.clockInput.collectAsState()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val window = LocalWindowInfo.current
    var editing by remember { mutableStateOf(false) }
    val preview = LocalIslandPreview.current
    DisposableEffect(owner) { onDispose { IslandBus.clockInput.compareAndSet(owner, null) } }
    LaunchedEffect(editing, current, window.isWindowFocused) {
        if (editing && current == null) focus.clearFocus()
        if (editing && current === owner && window.isWindowFocused) keyboard?.show()
    }
    BasicTextField(value, change, modifier.clip(CircleShape).background(fieldColor)
        .onFocusChanged {
            editing = it.isFocused
            if (editing && unlocked() && !preview) IslandBus.clockInput.value = owner
            else IslandBus.clockInput.compareAndSet(owner, null)
        }.semantics { contentDescription = hint }.testTag(tag).padding(horizontal = 16.dp, vertical = 11.dp),
        enabled = !preview, singleLine = true, cursorBrush = SolidColor(Tints.Orange),
        textStyle = Digits.copy(color = Color.White, fontSize = 17.sp,
            textAlign = if (numeric) TextAlign.Center else TextAlign.Start),
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text,
            imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        decorationBox = { input ->
            Box(contentAlignment = if (numeric) Alignment.Center else Alignment.CenterStart) {
                if (value.isBlank()) Text(hint, fontSize = 15.sp, color = secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                input()
            }
        })
}

@Composable
private fun EditorHeader(title: String, cancel: () -> Unit, tag: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), color = Tints.Orange, fontSize = 18.sp)
        RoundButton(Ios.close, Modifier.testTag(tag), size = 36.dp, label = tr("Отмена", "Cancel"), onClick = cancel)
    }
}

@Composable
internal fun TimerEditor(s: IslandSettings, close: () -> Unit) {
    if (LocalIslandPreview.current) return
    var minutes by remember { mutableStateOf(s.timerMinutes.coerceIn(1, 99).toString()) }
    var name by remember { mutableStateOf("") }
    val timers by IslandTimers.all.collectAsState()
    val now = rememberNow(1000, active = timers.any { !it.ringing && !it.paused })
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).testTag("timer-editor"),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        EditorHeader(tr("Мои таймеры", "My timers"), close, "timer-back")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoundButton(Ios.remove, size = 40.dp, label = tr("Минус минута", "One minute less")) {
                minutes = ((minutes.toIntOrNull() ?: 1) - 1).coerceAtLeast(1).toString()
            }
            ClockField(minutes, tr("Минуты", "Minutes"), "timer-minutes", Modifier.weight(1f), numeric = true) {
                minutes = it.filter(Char::isDigit).take(2)
            }
            Text(tr("мин", "min"), color = secondary, fontSize = 16.sp)
            RoundButton(Ios.add, size = 40.dp, label = tr("Плюс минута", "One minute more")) {
                minutes = ((minutes.toIntOrNull() ?: 0) + 1).coerceAtMost(99).toString()
            }
        }
        ClockField(name, tr("Название", "Name"), "timer-name", Modifier.fillMaxWidth()) { name = it.take(48) }
        val count = minutes.toIntOrNull() ?: 0
        if (count in 1..99) {
            PillButton(Ios.play, tr("Запустить", "Start"), Modifier.fillMaxWidth().testTag("timer-start"),
                bg = Tints.Orange, fg = Color.Black) {
                if (unlocked() && IslandBus.serviceRunning.value) {
                    close()
                    Controls.expand(Controls.startTimer(count, name).activityId)
                }
            }
        } else Text(tr("От 1 до 99 минут", "Enter 1 to 99 minutes"), color = Tints.Orange)
        timers.forEach { timer ->
            key(timer.id) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(timer.name.ifBlank { tr("Таймер", "Timer") }, color = secondary, fontSize = 14.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (timer.ringing) tr("Время вышло", "Time’s up") else formatDuration(timer.left(now) + 999),
                            style = Digits, color = Tints.Orange, fontSize = 22.sp)
                    }
                    if (!timer.ringing) RoundButton(if (timer.paused) Ios.play else Ios.pause, size = 40.dp,
                        label = if (timer.paused) tr("Продолжить", "Resume") else tr("Пауза", "Pause"),
                        bg = Tints.Orange.copy(alpha = 0.22f), fg = Tints.Orange) {
                        if (unlocked()) {
                            if (timer.paused) Controls.resumeTimer(timer) else Controls.pauseTimer(timer)
                        }
                    }
                    RoundButton(Ios.stop, size = 40.dp, label = tr("Стоп", "Stop")) { if (unlocked()) Controls.cancelTimer(timer) }
                }
            }
        }
    }
}

@Composable
internal fun AlarmEditor(close: () -> Unit) {
    val context = LocalContext.current
    var failure by remember { mutableStateOf<String?>(null) }
    SystemAlarmEditor(close, { request ->
        if (unlocked()) {
            when (openAlarmCreation(context, request, tr("Выберите «Часы»", "Choose Clock"))) {
                AlarmCreationDispatch.OPENED_CLOCK -> {
                    close()
                    Controls.collapse()
                }
                AlarmCreationDispatch.UNAVAILABLE -> failure = tr("Приложение «Часы» не найдено.", "No Clock app is available.")
                AlarmCreationDispatch.FAILED -> failure = tr("Не удалось открыть «Часы». Попробуйте ещё раз.", "Could not open Clock. Please try again.")
            }
        }
    }, error = failure)
}

@Composable
private fun TimePart(value: Int, limit: Int, hint: String, modifier: Modifier, change: (Int) -> Unit) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(hint, fontSize = 12.sp, color = secondary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            RoundButton(Ios.remove, size = 34.dp, label = "− $hint") { change((value + limit - 1) % limit) }
            Text(value.toString().padStart(2, '0'), Modifier.weight(1f), style = Digits,
                color = Color.White, fontSize = 24.sp, textAlign = TextAlign.Center, maxLines = 1)
            RoundButton(Ios.add, size = 34.dp, label = "+ $hint") { change((value + 1) % limit) }
        }
    }
}

@Composable
internal fun SystemAlarmEditor(onDismiss: () -> Unit, onConfirm: (AlarmCreationRequest) -> Unit,
    error: String? = null, initialHour: Int = 7, initialMinute: Int = 0) {
    if (LocalIslandPreview.current) return
    var hour by remember { mutableIntStateOf(initialHour) }
    var minute by remember { mutableIntStateOf(initialMinute) }
    var days by remember { mutableStateOf(emptySet<AlarmWeekday>()) }
    var label by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().testTag("system-alarm-draft").verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        EditorHeader(tr("Новый будильник", "New alarm"), onDismiss, "alarm-cancel")
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val hours = tr("Часы", "Hours")
            val minutes = tr("Минуты", "Minutes")
            if (maxWidth < 248.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)) {
                Column {
                    TimePart(hour, 24, hours, Modifier.fillMaxWidth()) { hour = it }
                    TimePart(minute, 60, minutes, Modifier.fillMaxWidth()) { minute = it }
                }
            } else Row(verticalAlignment = Alignment.CenterVertically) {
                TimePart(hour, 24, hours, Modifier.weight(1f)) { hour = it }
                Text(":", Modifier.padding(horizontal = 6.dp), color = secondary, fontSize = 22.sp)
                TimePart(minute, 60, minutes, Modifier.weight(1f)) { minute = it }
            }
        }
        Text(if (days.isEmpty()) tr("Один раз", "Once") else tr("Повторять по дням", "Repeat on selected days"),
            fontSize = 14.sp, color = secondary)
        val short = listOf(tr("Пн", "Mo"), tr("Вт", "Tu"), tr("Ср", "We"), tr("Чт", "Th"), tr("Пт", "Fr"), tr("Сб", "Sa"), tr("Вс", "Su"))
        val full = listOf(tr("Понедельник", "Monday"), tr("Вторник", "Tuesday"), tr("Среда", "Wednesday"),
            tr("Четверг", "Thursday"), tr("Пятница", "Friday"), tr("Суббота", "Saturday"), tr("Воскресенье", "Sunday"))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            AlarmWeekday.entries.forEachIndexed { index, day ->
                val active = day in days
                Box(Modifier.weight(1f).height(38.dp).clip(CircleShape).background(if (active) Tints.Orange else fieldColor)
                    .testTag("alarm-day-$index").semantics { contentDescription = full[index]; selected = active }
                    .clickable { days = if (active) days - day else days + day }, contentAlignment = Alignment.Center) {
                    Text(short[index], fontSize = 13.sp, maxLines = 1, color = if (active) Color.Black else Color.White)
                }
            }
        }
        ClockField(label, tr("Подпись", "Label"), "alarm-label", Modifier.fillMaxWidth()) { label = it.take(80) }
        Text(error ?: tr("Подтвердите будильник в «Часах».", "Confirm the alarm in Clock."),
            color = if (error == null) secondary else Tints.Red, fontSize = 14.sp,
            modifier = if (error != null) Modifier.testTag("alarm-error") else Modifier)
        PillButton(Ios.alarm, tr("Продолжить", "Continue"), Modifier.fillMaxWidth().testTag("alarm-open-clock"),
            bg = Tints.Orange, fg = Color.Black) {
            onConfirm(AlarmCreationRequest(hour, minute, days, label))
        }
    }
}
