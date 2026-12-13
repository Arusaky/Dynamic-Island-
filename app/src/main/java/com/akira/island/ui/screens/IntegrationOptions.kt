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
import androidx.compose.ui.unit.dp
import com.akira.island.core.*
import com.akira.island.data.*
import com.akira.island.ui.*
import com.akira.island.island.FollowCompact
import com.akira.island.island.FollowExpanded
import com.akira.island.island.LocalIslandPreview
import com.akira.island.island.liveTint
import java.util.Locale

@Composable
internal fun IntegrationOptions(s: IslandSettings, onExamples: () -> Unit) {
    var show by remember { mutableStateOf(false) }
    val samples = tr("Посмотреть примеры", "See examples")
    var pickFlight by remember { mutableStateOf<Boolean?>(null) }
    SectionHeader(tr("Совместимость", "Compatibility"))
    Group {
        GroupToggle(Pos.First, Icons.Rounded.Downloading, tr("Дополнительные карточки Android", "Extra Android cards"),
            tr("Экспериментально. Маршрут или передача без процента, если источник сообщает только тип события.",
                "Experimental. Route or transfer without a percentage when only the event type is available."),
            s.structuredCards, color = Tile.Teal) { v -> SettingsRepo.update { copy(structuredCards = v) } }
        GroupToggle(Pos.Middle, Icons.Rounded.SwapVert, "Quick Share",
            tr("Направление и прогресс из совместимых уведомлений", "Direction and progress from supported notifications"),
            s.quickShare, color = Tile.Teal) { v -> SettingsRepo.update { copy(quickShare = v) } }
        GroupItem(Pos.Middle, Icons.Rounded.Flight, tr("Отслеживание рейса", "Track a flight"),
            s.flightNumber.ifEmpty { tr("Выбрать приложение и рейс", "Choose an app and flight") },
            color = Tile.Purple, onClick = { pickFlight = true })
        GroupItem(Pos.Middle, Icons.Rounded.SportsSoccer, tr("Спортивное табло", "Match score"),
            s.matchTeams.ifEmpty { tr("Выбрать приложение и команды", "Choose an app and teams") },
            color = Tile.Teal, onClick = { pickFlight = false })
        GroupItem(Pos.Last, Icons.Rounded.Dashboard, samples,
            tr("Только примеры, без подключения к сервисам", "Examples only, no connected services"),
            color = Tile.Purple, onClick = { show = true })
    }
    pickFlight?.let { FollowDialog(s, it) { pickFlight = null } }
    if (show) AlertDialog(onDismissRequest = { show = false }, title = { Text(samples) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(tr("Вымышленные данные. Коснитесь капсулы, чтобы увидеть подробности.",
                    "Sample data. Tap a capsule for details."))
                SampleCards(s.reduceEffects)
            }
        }, dismissButton = {
            TextButton(onClick = { show = false; onExamples() }) { Text(tr("Все примеры", "All examples")) }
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
    var stale by remember { mutableStateOf(false) }
    val updated = remember(stale, changed) { System.currentTimeMillis() - if (stale) 130000L else 0L }
    val settings = SettingsRepo.state.collectAsState().value.copy(reduceEffects = reduce)
    CompositionLocalProvider(LocalIslandPreview provides true) {
        SamplePill(Followed.Flight(flight.code, flight.gate, flight.stage,
            listOfNotNull(time, tr("Париж", "Paris")).joinToString(" · "),
            if (flight.gateChanged(original)) updated else 0L), LiveKind.FLIGHT, settings, updated)
        SamplePill(Followed.Game(score.home, score.away, score.left, score.right,
            match.event.orEmpty(), false, score.event.takeIf { changed }), LiveKind.GAME, settings, updated)
        SamplePill(Followed.Share(sending = !changed, fraction = if (changed) null else .62, complete = false),
            LiveKind.SHARE, settings, updated)
    }
    TextButton(onClick = { stale = !stale }) {
        Text(if (stale) tr("Обновить пример", "Refresh example") else tr("Показать устаревшие данные", "Show stale data"))
    }
    TextButton(onClick = { changed = !changed; stale = false }) {
        Text(if (changed) tr("Сбросить пример", "Reset example") else tr("Смена выхода и пересмотр счёта", "Gate change and score correction"))
    }
}

@Composable
private fun SamplePill(card: Followed, kind: LiveKind, s: IslandSettings, updated: Long) {
    var expanded by remember { mutableStateOf(false) }
    val source = LiveInfo("example", "", kind, "", "", "", null, null, updated, null, followed = card)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.clip(RoundedCornerShape(28.dp)).background(Color.Black)
            .clickable(onClickLabel = if (expanded) tr("Свернуть", "Collapse") else tr("Раскрыть", "Expand")) {
                expanded = !expanded
            }.animateContentSize(tween(if (s.reduceEffects) 0 else 260)),
            contentAlignment = Alignment.TopCenter) {
            if (expanded) Box(Modifier.padding(16.dp)) {
                FollowExpanded(source, card, s.reduceEffects)
            } else FollowCompact(card, s, liveTint(kind))
        }
    }
}

@Composable
private fun FollowDialog(s: IslandSettings, flight: Boolean, close: () -> Unit) {
    var app by remember { mutableStateOf(if (flight) s.flightApp else s.matchApp) }
    var input by remember { mutableStateOf(if (flight) s.flightNumber else s.matchTeams) }
    var picking by remember { mutableStateOf(false) }
    val valid = if (flight) FollowParser.code(input) else FollowParser.clubs(input)
    val choose = tr("Приложение-источник", "Source app")
    fun apply(pkg: String, selection: String) {
        SettingsRepo.update {
            if (flight) copy(flightApp = pkg, flightNumber = selection)
            else copy(matchApp = pkg, matchTeams = selection, matchStartedAt = if (pkg.isBlank()) 0 else System.currentTimeMillis())
        }
        close()
    }
    if (picking) AppPicker(choose, setOf(app).filter { it.isNotBlank() }.toSet(), { picking = false },
        { app = it.singleOrNull().orEmpty(); picking = false }, limit = 1)
    else AlertDialog(onDismissRequest = close, title = {
        Text(if (flight) tr("Ваш рейс", "Your flight") else tr("Ваш матч", "Your match"))
    }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("Только по уведомлениям выбранного приложения. Если формат не распознан, карточка не появится.",
                "Uses notifications from this app only. Unsupported formats won’t show a card."))
            OutlinedButton(onClick = { picking = true }) { Text(app.ifBlank { choose }) }
            OutlinedTextField(input, { input = it.take(16) }, singleLine = true,
                label = { Text(if (flight) tr("Номер рейса", "Flight number") else tr("Коды команд", "Team codes")) },
                placeholder = { Text(if (flight) "SU 100" else "ARS CHE") })
            Text(if (flight) tr("Пример уведомления • SU 100 · Выход B12", "Example • SU 100 · Gate B12")
                else tr("Порядок как в уведомлении • ARS 2–1 CHE · LIVE", "Use notification order • ARS 2–1 CHE · LIVE"),
                style = MaterialTheme.typography.bodyMedium)
            if ((if (flight) s.flightApp else s.matchApp).isNotBlank())
                TextButton(onClick = { apply("", "") }) { Text(tr("Прекратить отслеживание", "Stop tracking")) }
        }
    }, confirmButton = {
        TextButton(enabled = valid != null && app.isNotBlank() && s.msgAppRules[app] != AppRule.NEVER,
            onClick = { apply(app, valid.orEmpty()) }) { Text(tr("Отслеживать", "Track")) }
    }, dismissButton = { TextButton(onClick = close) { Text(tr("Отмена", "Cancel")) } })
}
