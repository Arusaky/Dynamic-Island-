package com.akira.island.island

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.akira.island.core.*

internal val LocalGallery = staticCompositionLocalOf { false }
internal val LocalCycle = compositionLocalOf<List<Act>> { emptyList() }
internal val LocalQuiet = compositionLocalOf<Set<String>> { emptySet() }
internal val LocalToggleQuiet = compositionLocalOf<(String) -> Unit> { {} }

@Composable
internal fun QuietMark() {
    val label = tr("Задача свёрнута до точки", "Activity reduced to a dot")
    Box(Modifier.size(8.dp).background(Color.White, CircleShape).semantics { contentDescription = label })
}

internal fun Act.queueLabel() = when (this) {
    is Act.TimerA -> t.name.ifBlank { tr("Таймер", "Timer") }
    is Act.MediaA -> tr("Музыка", "Music")
    is Act.LiveA -> l.followed?.let { followLabel(it) } ?: l.title
    is Act.ProgressA -> p.title
    is Act.ChronoA -> c.title
    is Act.TorchA -> tr("Фонарик", "Flashlight")
    is Act.ChargingA -> tr("Зарядка", "Charging")
    is Act.StopwatchA -> tr("Секундомер", "Stopwatch")
    is Act.InboxA -> tr("Сообщения", "Messages")
    is Act.HotspotA -> tr("Точка доступа", "Hotspot")
    is Act.AlarmA -> tr("Будильник", "Alarm")
    else -> tr("Остров", "Island")
}

@Composable
internal fun MinimalGlyph(act: Act, size: Dp) {
    val glyph = when (act) {
        is Act.MediaA -> Icons.Rounded.LibraryMusic
        is Act.TimerA, is Act.StopwatchA, is Act.ChronoA -> Icons.Rounded.Timer
        is Act.LiveA -> act.l.followed?.let { followIcon(it) } ?: Icons.Rounded.Navigation
        is Act.ProgressA -> Icons.Rounded.Download
        is Act.ChargingA -> Icons.Rounded.BatteryChargingFull
        is Act.TorchA -> Icons.Rounded.FlashlightOn
        is Act.AlarmA -> Icons.Rounded.Alarm
        is Act.InboxA -> Icons.Rounded.ChatBubble
        else -> Icons.Rounded.Circle
    }
    Icon(glyph, if (IslandBus.keyguard.collectAsState().value || IslandBus.locked.collectAsState().value) tr("Активность", "Activity") else act.queueLabel(),
        Modifier.size(size), tint = Color.White)
}

@Composable
internal fun ActivityStrip(current: Act, enabled: Boolean) {
    if ((!enabled && current !is Act.TimerA) || current.urgent || IslandBus.keyguard.collectAsState().value ||
        IslandBus.locked.collectAsState().value || (LocalIslandPreview.current && !LocalGallery.current)) return
    val interactive = !LocalIslandPreview.current
    val items = LocalActivities.current.filter { enabled || it is Act.TimerA }
    val quiet = LocalQuiet.current
    val toggle = LocalToggleQuiet.current
    if (items.size < 2 && current.id !in quiet) return
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
        items.forEachIndexed { index, act ->
            key(act.id) {
                val muted = act.id in quiet
                val name = act.queueLabel().ifBlank { tr("Задача", "Activity") }
                val action = if (muted) tr("Вернуть", "Restore") else tr("Свернуть до точки", "Reduce to dot")
                if (act.id != current.id) {
                    val number = java.text.NumberFormat.getIntegerInstance().format(index + 1)
                    Text("$number · $name", modifier = Modifier.widthIn(48.dp, 150.dp)
                        .clickable(enabled = interactive) {
                            if (!IslandBus.keyguard.value && !IslandBus.locked.value && act.canExpand(com.akira.island.data.SettingsRepo.current)) Controls.expand(act.id)
                        }.padding(horizontal = 8.dp).wrapContentHeight().heightIn(min = 48.dp).padding(vertical = 12.dp),
                        fontSize = 14.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (act.canQuiet && (muted || act.id != current.id)) {
                    Box(Modifier.size(48.dp).clickable(enabled = interactive, onClickLabel = action) { toggle(act.id) }
                        .semantics { contentDescription = "$action · $name" }, contentAlignment = Alignment.Center) {
                        Icon(if (muted) Icons.Rounded.Restore else Icons.Rounded.RemoveCircleOutline, null,
                            Modifier.size(20.dp), tint = Color(0xffcdc6ff))
                    }
                }
            }
        }
    }
}

/** One compact source switch above the expanded player or recorder. */
@Composable
internal fun RecordingMediaSlot(other: Act, s: com.akira.island.data.IslandSettings) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClickLabel = other.queueLabel()) {
        if (!IslandBus.keyguard.value && !IslandBus.locked.value) Controls.expand(other.id)
    }.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        when (other) {
            is Act.ChronoA -> {
                val now = rememberWallNow(1000, other.c.pausedMs == null)
                Icon(if (other.c.pausedMs == null) Icons.Rounded.FiberManualRecord else Icons.Rounded.Pause,
                    other.c.recordingKind?.title, Modifier.size(18.dp), tint = Tints.Red)
                Text(formatDuration(other.c.elapsed(now)), color = Tints.Red, fontSize = 16.sp, style = Digits)
            }
            is Act.MediaA -> {
                Art(other.m.art, 30.dp, 6.6.dp)
                Text(other.m.title.ifBlank { other.queueLabel() }, color = Color.White, fontSize = 15.sp,
                    modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                PlayerIndicator(other.m, s, Modifier.size(24.dp, 20.dp))
                if (s.activityQueue) {
                    val toggle = LocalToggleQuiet.current
                    val muted = other.id in LocalQuiet.current
                    val action = if (muted) tr("Вернуть", "Restore") else tr("Свернуть до точки", "Reduce to dot")
                    Box(Modifier.size(48.dp).clickable(onClickLabel = action) { toggle(other.id) },
                        contentAlignment = Alignment.Center) {
                        Icon(if (muted) Icons.Rounded.Restore else Icons.Rounded.RemoveCircleOutline,
                            "$action · ${other.queueLabel()}", Modifier.size(20.dp), tint = Color(0xffcdc6ff))
                    }
                }
            }
            else -> Unit
        }
    }
}
