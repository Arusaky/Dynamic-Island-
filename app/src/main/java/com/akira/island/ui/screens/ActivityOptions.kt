package com.akira.island.ui.screens

import com.akira.island.data.NewFeature
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import com.akira.island.core.tr
import com.akira.island.data.*
import com.akira.island.ui.*

@Composable
internal fun ActivityOptions(s: IslandSettings) {
    var picker by remember { mutableStateOf<ContextPicker?>(null) }
    val game = tr("Игры", "Games")
    val map = tr("Навигация", "Navigation")
    SectionHeader(tr("Активности", "Activities"))
    Group {
        GroupToggle(Pos.First, Icons.Rounded.Dashboard, tr("Как на iPhone · очередь", "iPhone style · queue"),
            tr("Возврат после звонка или сигнала. В раскрытии можно выбрать задачу или свернуть её до точки.",
                "Return after a call or alarm. Expand to select a task or reduce it to a dot."),
            s.activityQueue, newFeature = NewFeature.ACTIVITY_QUEUE, color = Tile.Purple) { SettingsRepo.update { copy(activityQueue = it) } }
        GroupToggle(Pos.Middle, Icons.Rounded.TouchApp, tr("Жесты как на iPhone", "iPhone gestures"),
            tr("Удерживайте активность, чтобы открыть приложение. Касание раскрывает остров.",
                "Hold an activity to open its app. Tap to expand the island."),
            s.phoneGestures, newFeature = NewFeature.PHONE_GESTURES, color = Tile.Blue) { SettingsRepo.update { copy(phoneGestures = it) } }
        GroupToggle(Pos.Middle, Icons.Rounded.ScreenRotation, tr("Минимум у камеры", "Minimal at camera"),
            tr("В альбомном режиме «У камеры» оставлять только значок", "Just a glyph in landscape At the camera mode"),
            s.minimalCamera, newFeature = NewFeature.MINIMAL, color = Tile.Indigo) { SettingsRepo.update { copy(minimalCamera = it) } }
        GroupItem(Pos.Middle, Icons.Rounded.Apps, game,
            tr("Скрывать фоновые события и плеер", "Hide background events and player") + " · " + s.gameApps.size,
            color = Tile.Purple, newFeature = NewFeature.GAME_PROFILE, onClick = { picker = ContextPicker.GAME })
        GroupItem(Pos.Last, Icons.Rounded.Apps, map,
            tr("Маршрут в центре, без баннеров", "Route first, no banners") + " · " + s.mapApps.size,
            color = Tile.Blue, newFeature = NewFeature.MAP_PROFILE, onClick = { picker = ContextPicker.MAP })
    }
    picker?.let {
        val games = it == ContextPicker.GAME
        AppPicker(if (games) game else map, if (games) s.gameApps else s.mapApps, { picker = null }, { apps ->
            SettingsRepo.update {
                if (games) copy(gameApps = apps, mapApps = mapApps - apps)
                else copy(mapApps = apps, gameApps = gameApps - apps)
            }
            picker = null
        })
    }
}

private enum class ContextPicker { GAME, MAP }
