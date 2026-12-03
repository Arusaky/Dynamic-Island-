package com.akira.island.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.KeyboardVoice
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.akira.island.core.tr
import com.akira.island.core.trf
import com.akira.island.island.NetworkRateExample
import com.akira.island.data.IslandSettings
import com.akira.island.data.NewFeature
import com.akira.island.data.SettingsRepo
import com.akira.island.ui.AppPicker
import com.akira.island.ui.Group
import com.akira.island.ui.GroupItem
import com.akira.island.ui.GroupToggle
import com.akira.island.ui.IconAction
import com.akira.island.ui.Page
import com.akira.island.ui.Pos
import com.akira.island.ui.SectionHeader
import com.akira.island.ui.Tile

/** «Динамические карточки»: что остров показывает, пока это идёт, — по разделам. */
@Composable
fun CardsScreen(onBack: () -> Unit, onInstruction: () -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    var pickMediaApps by rememberSaveable { mutableStateOf(false) }
    fun set(block: IslandSettings.() -> IslandSettings) = SettingsRepo.update(block)

    Page(tr("Динамические карточки", "Dynamic cards"), onBack,
        action = { IconAction(Icons.Rounded.Lightbulb, tr("Инструкция", "Instructions"), onInstruction) }) {
        SectionHeader(tr("Музыка и звонки", "Music and calls"))
        Group {
            GroupToggle(Pos.First, Icons.Outlined.PlayCircle, tr("Управление проигрывателем", "Player controls"),
                tr("Когда играет музыка и плеер свёрнут", "When music is playing and the player is in the background"),
                s.cardMedia, color = Tile.Pink, newFeatures = if (s.cardMedia) emptySet() else setOf(NewFeature.MEDIA_FILTER),
            ) { set { copy(cardMedia = it) } }
            if (s.cardMedia) {
                GroupToggle(Pos.Middle, Icons.Rounded.Apps, tr("Только выбранные плееры", "Only selected media apps"),
                    null, s.mediaOnlySelectedApps, color = Tile.Pink, newFeature = NewFeature.MEDIA_FILTER) {
                    set { copy(mediaOnlySelectedApps = it) }
                }
                if (s.mediaOnlySelectedApps) GroupItem(Pos.Middle, Icons.Rounded.Apps,
                    tr("Приложения для плеера", "Media apps"),
                    trf("Выбрано: {0}", "Selected: {0}", s.mediaAllowedApps.size), color = Tile.Pink, onClick = {
                        SettingsRepo.featureDiscovery.acknowledge(NewFeature.MEDIA_FILTER)
                        pickMediaApps = true
                    }) { Arrow() }
            }
            GroupToggle(Pos.Last, Icons.Rounded.Call, tr("Звонки", "Calls"),
                tr("Ответ на вызов и время разговора", "Answer calls and see call duration"),
                s.cardCall, color = Tile.Green) { set { copy(cardCall = it) } }
        }

        SectionHeader(tr("Таймеры и будильник", "Timers and alarm"))
        Group {
            GroupToggle(Pos.First, Icons.Rounded.HourglassEmpty, tr("Таймер и секундомер", "Timer and stopwatch"),
                tr("Показывать таймер и секундомер «Часов» в фоне", "Show the Clock timer and stopwatch in the background"),
                s.cardTimer, color = Tile.Orange) { set { copy(cardTimer = it) } }
            GroupToggle(Pos.Middle, Icons.Rounded.TouchApp, tr("Кнопки для «Часов»", "Clock buttons"),
                tr("Ставить на паузу и сбрасывать прямо из острова", "Pause and reset directly from the island"),
                s.clockAutoTap, color = Tile.Orange) { set { copy(clockAutoTap = it) } }
            GroupToggle(Pos.Middle, Icons.Rounded.KeyboardVoice, tr("Таймер от помощника", "Timer from assistant"),
                null, s.timerFromAssistant, color = Tile.Pink) { set { copy(timerFromAssistant = it) } }
            GroupToggle(Pos.Last, Icons.Rounded.Bedtime, tr("Будильник", "Alarm"),
                tr("Показывать время подъёма за 12 часов", "Show the wake-up time up to 12 hours ahead"),
                s.cardAlarm, color = Tile.Indigo) { set { copy(cardAlarm = it) } }
        }

        SectionHeader(tr("Возможности устройства", "Device features"))
        Group {
            GroupToggle(Pos.First, Icons.Rounded.FlashlightOn, tr("Управление вспышкой", "Flashlight controls"),
                null, s.cardTorch, color = Tile.Yellow) { set { copy(cardTorch = it) } }
            GroupToggle(Pos.Middle, Icons.Rounded.KeyboardVoice, tr("Диктофон и запись экрана", "Voice and screen recording"),
                tr("Кнопки доступны, если их предоставляет приложение записи", "Controls depend on the recording app"),
                s.cardRecording, color = Tile.Pink) { set { copy(cardRecording = it) } }
            GroupToggle(Pos.Middle, Icons.Rounded.OfflineBolt, tr("Индикатор зарядки", "Charging indicator"),
                null, s.cardCharging, color = Tile.Green) { set { copy(cardCharging = it) } }
            if (s.cardCharging) GroupToggle(Pos.Middle, Icons.Rounded.BatteryChargingFull, tr("Только при подключении", "Only when plugged in"),
                tr("Короткий индикатор в капсуле при подключении питания", "A brief compact indicator when power is connected"),
                s.chargingBrief, color = Tile.Green) { set { copy(chargingBrief = it) } }
            GroupToggle(Pos.Last, Icons.Rounded.BatteryChargingFull, tr("Только процент заряда", "Battery percentage only"),
                tr("Без значка батареи в капсуле", "Hide the battery icon in the capsule"),
                s.batteryPercentOnly, color = Tile.Green) { set { copy(batteryPercentOnly = it) } }
        }

        SectionHeader(tr("Загрузки и сеть", "Transfers and network"))
        Group {
            GroupToggle(Pos.First, Icons.Rounded.Downloading, tr("Индикатор прогресса", "Progress indicator"),
                tr("Загрузки и отправка файлов", "Downloads and uploads"),
                s.cardProgress, color = Tile.Teal) { set { copy(cardProgress = it) } }
            if (s.cardProgress) {
                GroupToggle(Pos.Middle, Icons.Rounded.Speed, tr("Общая скорость сети", "Total network speed"),
                    tr("Суммарная скорость во время загрузки", "Total network speed during a transfer"),
                    s.showNetworkRate, color = Tile.Teal) { set { copy(showNetworkRate = it) } }
                if (s.showNetworkRate) NetworkRateExample()
            }
            GroupToggle(Pos.Last, Icons.Rounded.Speed, tr("Скорость сети в пустой капсуле", "Network speed in idle capsule"),
                tr("Стрелки загрузки и отправки вместо часов и заряда", "Transfer rates instead of clock and battery"),
                s.idleNetworkRate, color = Tile.Teal, newFeature = NewFeature.IDLE_NETWORK_RATE) { set { copy(idleNetworkRate = it) } }
        }

        SectionHeader(tr("В дороге", "On the road"))
        Group {
            GroupToggle(if (s.cardLive) Pos.First else Pos.Single, Icons.Rounded.Navigation,
                tr("Навигация, такси и доставка", "Navigation, taxi and delivery"),
                tr("Расстояние и время в капсуле", "Distance and time in the capsule"),
                s.cardLive, color = Tile.Teal) { set { copy(cardLive = it) } }
            if (s.cardLive) GroupToggle(Pos.Last, Icons.Rounded.AutoAwesome, tr("Показывать плашку новой активности", "Show new activity banner"),
                null, s.liveBanner, color = Tile.Teal) { set { copy(liveBanner = it) } }
        }

        SectionHeader(tr("Сюрпризы", "Surprises"))
        GroupToggle(Pos.Single, Icons.Rounded.AutoAwesome, tr("Пасхалки", "Easter eggs"),
            tr("Анимация для особенной песни", "An animation for one special song"),
            s.easterEggs, color = Tile.Red) { set { copy(easterEggs = it) } }
    }
    if (pickMediaApps) AppPicker(
        tr("Приложения для плеера", "Media apps"), s.mediaAllowedApps,
        onDismiss = { pickMediaApps = false },
        onApply = { selected ->
            set { copy(mediaAllowedApps = selected) }
            pickMediaApps = false
        },
    )
}
