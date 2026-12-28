package com.akira.island.ui.screens

import com.akira.island.data.NewFeature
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
import com.akira.island.service.NotificationParser
import com.akira.island.island.FollowCompact
import com.akira.island.island.FollowExpanded
import com.akira.island.island.LocalIslandPreview
import com.akira.island.island.liveTint
import java.util.Locale

@Composable
internal fun IntegrationOptions(s: IslandSettings, onExamples: () -> Unit) {
    var show by remember { mutableStateOf(false) }
    val context = LocalContext.current
    @Composable fun sourceLabel(pkg: String): String {
        if (pkg.isBlank()) return tr("Все разрешённые приложения", "All allowed apps")
        val name = remember(context, pkg) { NotificationParser.appLabel(context, pkg) }
        return if (s.msgAppRules[pkg] == AppRule.NEVER) name + tr(" · уведомления отключены", " · notifications disabled") else name
    }
    val samples = tr("Посмотреть примеры", "See examples")
    var pickFlight by remember { mutableStateOf<Boolean?>(null) }
    SectionHeader(tr("Совместимость", "Compatibility"))
    Group {
        GroupToggle(Pos.First, Icons.Rounded.Downloading, tr("Дополнительные карточки Android", "Extra Android cards"),
            tr("Экспериментально. Маршрут или передача без процента, если источник сообщает только тип события.",
                "Experimental. Route or transfer without a percentage when only the event type is available."),
            s.structuredCards, newFeature = NewFeature.STRUCTURED_CARDS, color = Tile.Teal) { v -> SettingsRepo.update { copy(structuredCards = v) } }
        GroupToggle(Pos.Middle, Icons.Rounded.SwapVert, "Quick Share",
            tr("Направление и прогресс из совместимых уведомлений", "Direction and progress from supported notifications"),
            s.quickShare, newFeature = NewFeature.QUICK_SHARE, color = Tile.Teal) { v -> SettingsRepo.update { copy(quickShare = v) } }
        GroupToggle(Pos.Middle, Icons.Rounded.Flight, tr("Рейсы", "Flights"),
            tr("Номер рейса, статус и выход из уведомлений", "Flight number, status and gate from notifications"),
            s.autoFlights, newFeature = NewFeature.FLIGHTS, color = Tile.Purple) { v -> SettingsRepo.update { copy(autoFlights = v) } }
        if (s.autoFlights) GroupItem(Pos.Middle, Icons.Rounded.Apps, tr("Источник рейсов", "Flight source"),
            sourceLabel(s.flightApp), newFeature = NewFeature.FLIGHT_SOURCE,
            color = Tile.Purple, onClick = { pickFlight = true })
        GroupToggle(Pos.Middle, Icons.Rounded.SportsSoccer, tr("Спортивное табло", "Match score"),
            tr("Команды, счёт и ход матча из уведомлений", "Teams, score and match status from notifications"),
            s.autoScores, newFeature = NewFeature.SCORES, color = Tile.Teal) { v -> SettingsRepo.update { copy(autoScores = v) } }
        if (s.autoScores) GroupItem(Pos.Middle, Icons.Rounded.Apps, tr("Источник матчей", "Score source"),
            sourceLabel(s.matchApp), newFeature = NewFeature.SCORE_SOURCE,
            color = Tile.Teal, onClick = { pickFlight = false })
        if (s.autoScores) {
            val x by ExtrasRepo.state.collectAsState()
            val supported = s.matchApp.isBlank() || s.matchApp == com.akira.island.service.GOOGLE_SCORES
            GroupToggle(Pos.Middle, Icons.Rounded.SportsSoccer, tr("Закреплённый счёт Google", "Google pinned score"),
                if (supported && s.msgAppRules[com.akira.island.service.GOOGLE_SCORES] != AppRule.NEVER)
                    tr("Экспериментально. Без уведомления служба спецвозможностей читает видимое плавающее табло Google на разблокированном экране. Только на устройстве. Работает, если доступен текст.",
                        "Experimental. Without a notification, accessibility reads the visible Google score bubble while unlocked. On device only. Requires accessible text.")
                else tr("Выберите Google или все приложения и разрешите уведомления Google в острове.",
                    "Select Google or all apps and allow Google notifications in the island."),
                x.pinnedGoogleScore, newFeature = NewFeature.GOOGLE_SCORE, color = Tile.Teal) { v -> ExtrasRepo.update { copy(pinnedGoogleScore = v) } }
        }
        GroupItem(Pos.Last, Icons.Rounded.Dashboard, samples,
            tr("Только примеры, без подключения к сервисам", "Examples only, no connected services"),
            color = Tile.Purple, onClick = { show = true })
    }
    pickFlight?.let { flight ->
        val source = if (flight) s.flightApp else s.matchApp
        AppPicker(tr("Приложение-источник", "Source app"), setOf(source).filter { it.isNotBlank() }.toSet(),
            { pickFlight = null }, { selected ->
                val pkg = selected.singleOrNull().orEmpty()
                SettingsRepo.update { if (flight) copy(flightApp = pkg) else copy(matchApp = pkg) }
                pickFlight = null
            }, limit = 1)
    }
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
