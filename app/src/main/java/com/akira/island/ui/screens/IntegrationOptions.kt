package com.akira.island.ui.screens

import android.text.format.DateFormat
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.*
import com.akira.island.data.*
import com.akira.island.ui.*
import java.util.Locale

@Composable
internal fun IntegrationOptions(s: IslandSettings) {
    var show by remember { mutableStateOf(false) }
    val samples = tr("Рейс и матч", "Flight and match")
    SectionHeader(tr("Совместимость", "Compatibility"))
    Group {
        GroupToggle(Pos.First, Icons.Rounded.Downloading, tr("Дополнительные карточки Android", "Extra Android cards"),
            tr("Экспериментально. Маршрут или передача без процента, если источник сообщает только тип события.",
                "Experimental. Route or transfer without a percentage when only the event type is available."),
            s.structuredCards, color = Tile.Teal) { v -> SettingsRepo.update { copy(structuredCards = v) } }
        GroupItem(Pos.Last, Icons.Rounded.Dashboard, samples,
            tr("Только примеры, без подключения к сервисам", "Examples only, no connected services"),
            color = Tile.Purple, onClick = { show = true })
    }
    if (show) AlertDialog(onDismissRequest = { show = false }, title = { Text(samples) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(tr("Вымышленные данные. Коснитесь капсулы, чтобы увидеть подробности.",
                    "Sample data. Tap a capsule for details."))
                SampleCards(s.reduceEffects)
            }
        }, confirmButton = { TextButton(onClick = { show = false }) { Text(tr("Готово", "Done")) } })
}

@Composable
internal fun SampleCards(reduce: Boolean) {
    val context = LocalContext.current
    val locale = Locale.getDefault()
    var changed by remember { mutableStateOf(false) }
    val original = FlightSnapshot("demo", "DI 104", "B12", tr("Посадка", "Boarding"),
        1811935200000L, "Europe/Paris", 1000)
    val flight = if (changed) original.copy(gate = "B18", updated = 2000) else original
    val match = MatchSnapshot("demo", "NTH", "STH", 2, 1, tr("Перерыв", "Half-time"), 1000)
    val correction = if (changed) match.copy(left = 1, updated = 2000, event = tr("Счёт уточнён", "Score corrected")) else match
    val score = selectedMatch(match.id, match, correction) ?: return
    val time = flight.departure(locale, DateFormat.getTimeFormat(context))
    val gate = tr("Выход", "Gate") + " " + flight.gate
    var stale by remember { mutableStateOf(false) }
    val now = if (stale) 130000L else 2000L
    fun freshness(updated: Long) = if (staleSample(updated, now)) tr("Данные устарели", "Out of date")
        else tr("Только что", "Just now")
    SamplePill(gate, flight.code + " · " + flight.stage, listOfNotNull(
        time, tr("Париж", "Paris"), if (flight.gateChanged(original)) tr("Выход изменён", "Gate changed") else freshness(flight.updated)
    ).joinToString(" · "), true, reduce)
    SamplePill(score.score(locale), score.event.orEmpty(), freshness(score.updated), false, reduce)
    TextButton(onClick = { stale = !stale }) {
        Text(if (stale) tr("Обновить пример", "Refresh example") else tr("Показать устаревшие данные", "Show stale data"))
    }
    TextButton(onClick = { changed = !changed; stale = false }) {
        Text(if (changed) tr("Сбросить пример", "Reset example") else tr("Смена выхода и пересмотр счёта", "Gate change and score correction"))
    }
}

@Composable
private fun SamplePill(summary: String, title: String, detail: String, flight: Boolean, reduce: Boolean) {
    var expanded by remember { mutableStateOf(false) }
    val accent = Color(if (flight) 0xff81c7ff else 0xff74e4b7)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color(0xff08090c))
        .clickable(onClickLabel = if (expanded) tr("Свернуть", "Collapse") else tr("Раскрыть", "Expand")) {
            expanded = !expanded
        }.animateContentSize(tween(if (reduce) 0 else 260)).padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 28.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (flight) Icons.Rounded.Flight else Icons.Rounded.SportsSoccer,
                if (flight) tr("Рейс", "Flight") else tr("Матч", "Match"), Modifier.size(19.dp), tint = accent)
            Spacer(Modifier.weight(1f))
            Text(summary, color = accent, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (expanded) {
            Text(title, color = Color(0xfff5f5f7), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = Color(0xffb5b5bf), fontSize = 13.sp)
        }
    }
}
