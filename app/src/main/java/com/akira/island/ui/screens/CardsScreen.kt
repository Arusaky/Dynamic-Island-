package com.akira.island.ui.screens

import com.akira.island.ui.ChoiceDialog
import com.akira.island.data.PlayerStyle
import com.akira.island.data.CompactTrackInfo
import com.akira.island.data.VinylStyle
import com.akira.island.ui.GroupSlider
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayCircle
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
    var playerStyleDialog by rememberSaveable { mutableStateOf(false) }
    var compactInfoDialog by rememberSaveable { mutableStateOf(false) }
    var vinylDialog by rememberSaveable { mutableStateOf(false) }
    var pickMediaApps by rememberSaveable { mutableStateOf(false) }
    fun set(block: IslandSettings.() -> IslandSettings) = SettingsRepo.update(block)

    if (playerStyleDialog) ChoiceDialog(tr("Стиль плеера", "Player style"), PlayerStyle.entries, s.playerStyle, { it.title },
        { value -> set { copy(playerStyle = value) } }) { playerStyleDialog = false }
    if (compactInfoDialog) ChoiceDialog(tr("Песня в капсуле", "Song in the capsule"), CompactTrackInfo.entries, s.compactTrackInfo, { it.title },
        { value -> set { copy(compactTrackInfo = value) } }) { compactInfoDialog = false }
    if (vinylDialog) ChoiceDialog(tr("Стиль винила", "Vinyl style"), VinylStyle.entries, s.vinylStyle, { it.title },
        { value -> set { copy(vinylStyle = value) } }) { vinylDialog = false }

    Page(tr("Динамические карточки", "Dynamic cards"), onBack,
        action = { IconAction(Icons.Rounded.Lightbulb, tr("Инструкция", "Instructions"), onInstruction) }) {
        SectionHeader(tr("Музыка и звонки", "Music and calls"))
        Group {
            GroupToggle(Pos.First, Icons.Outlined.PlayCircle, tr("Управление проигрывателем", "Player controls"),
                tr("Когда играет музыка и плеер свёрнут", "When music is playing and the player is in the background"),
                s.cardMedia, color = Tile.Pink, newFeatures = if (s.cardMedia) emptySet() else setOf(NewFeature.MEDIA_FILTER),
            ) { set { copy(cardMedia = it) } }
            if (s.cardMedia) {
                GroupItem(Pos.Middle, Icons.Outlined.PlayCircle, tr("Стиль плеера", "Player style"), s.playerStyle.title,
                    color = Tile.Pink, onClick = { playerStyleDialog = true })
                GroupItem(Pos.Middle, Icons.Outlined.PlayCircle, tr("Песня в капсуле", "Song in the capsule"), s.compactTrackInfo.title,
                    color = Tile.Pink, onClick = { compactInfoDialog = true })
                if (s.compactTrackInfo != CompactTrackInfo.NONE) {
                    val minimumWidth = maxOf(120, (s.widthDp + s.activeWidth).toInt()).coerceAtMost(400)
                    GroupToggle(Pos.Middle, Icons.Outlined.PlayCircle, tr("Ограничить ширину капсулы", "Limit capsule width"),
                        tr("Дополнительная ширина для названия песни", "Limit the extra width used for track information"),
                        s.compactMediaMaxWidth > 0, color = Tile.Pink) { enabled ->
                        set { copy(compactMediaMaxWidth = if (enabled) maxOf(180, minimumWidth) else 0) }
                    }
                    if (s.compactMediaMaxWidth > 0 && minimumWidth < 400) {
                        val width = s.compactMediaMaxWidth.coerceIn(minimumWidth, 400)
                        GroupSlider(Pos.Middle, Icons.Outlined.PlayCircle, tr("Ширина капсулы с песней", "Capsule width with song"),
                            width.toFloat(), minimumWidth.toFloat()..400f, "$width dp",
                            color = Tile.Pink) { set { copy(compactMediaMaxWidth = it.toInt()) } }
                    }
                }
                GroupToggle(Pos.Middle, Icons.Outlined.PlayCircle, tr("Только выбранные плееры", "Only selected media apps"),
                    tr("Показывать музыку только из выбранных приложений", "Show playback only from selected apps"),
                    s.mediaOnlySelectedApps, color = Tile.Pink, newFeature = NewFeature.MEDIA_FILTER) { set { copy(mediaOnlySelectedApps = it) } }
                if (s.mediaOnlySelectedApps) {
                    GroupItem(Pos.Middle, Icons.Outlined.PlayCircle, tr("Приложения для плеера", "Media apps"),
                        "${s.mediaAllowedApps.size} · " + tr("Выбрать приложения", "Choose apps"),
                        color = Tile.Pink, onClick = {
                            SettingsRepo.featureDiscovery.acknowledge(NewFeature.MEDIA_FILTER)
                            pickMediaApps = true
                        })
                }
            }
            GroupToggle(Pos.Middle, Icons.Outlined.PlayCircle, tr("Виниловая обложка", "Vinyl artwork"),
                tr("Медленно вращать обложку во время воспроизведения", "Slowly rotate artwork while music is playing"),
                s.vinylArt, color = Tile.Pink) { set { copy(vinylArt = it) } }
            if (s.vinylArt) GroupItem(Pos.Middle, Icons.Outlined.PlayCircle, tr("Стиль винила", "Vinyl style"), s.vinylStyle.title,
                color = Tile.Pink, onClick = { vinylDialog = true })
            GroupToggle(Pos.Last, Icons.Rounded.Call, tr("Звонки", "Calls"),
                tr("Входящий вызов с кнопками ответа и время разговора", "Incoming calls with answer buttons, and the call time"),
                s.cardCall, color = Tile.Green) { set { copy(cardCall = it) } }
        }

        SectionHeader(tr("Таймеры и будильник", "Timers and alarm"))
        Group {
            GroupToggle(Pos.First, Icons.Rounded.HourglassEmpty, tr("Таймер и секундомер", "Timer and stopwatch"),
                tr("Таймер и секундомер «Часов» в фоне — даже если их уведомления выключены",
                    "Clock's timer and stopwatch in the background — even with its notifications off"),
                s.cardTimer, color = Tile.Orange) { set { copy(cardTimer = it) } }
            GroupToggle(Pos.Middle, Icons.Rounded.TouchApp, tr("Кнопки для «Часов»", "Clock buttons"),
                tr("Пауза и сброс в острове нажимают кнопки самих «Часов». Выключено — просто открывают «Часы»",
                    "Pause and reset in the island press Clock's own buttons. Off — they just open Clock"),
                s.clockAutoTap, color = Tile.Orange) { set { copy(clockAutoTap = it) } }
            GroupToggle(Pos.Middle, Icons.Rounded.KeyboardVoice, tr("Таймер от помощника", "Timer from assistant"),
                tr("«Поставь таймер на 5 минут» от помощника или виджета можно отдать острову",
                    "“Set a timer for 5 minutes” from an assistant or widget can go to the island"),
                s.timerFromAssistant, color = Tile.Pink) { set { copy(timerFromAssistant = it) } }
            GroupToggle(Pos.Last, Icons.Rounded.Bedtime, tr("Будильник", "Alarm"),
                tr("За 12 часов до будильника — время подъёма и циферблат сна, как на iPhone",
                    "12 hours before an alarm — the wake-up time and a sleep dial, like on iPhone"),
                s.cardAlarm, color = Tile.Indigo) { set { copy(cardAlarm = it) } }
        }

        SectionHeader(tr("Запись", "Recording"))
        GroupToggle(Pos.Single, Icons.Rounded.KeyboardVoice, tr("Диктофон и запись экрана", "Voice and screen recording"),
            tr("Звук и экран — независимо от таймеров. Управление доступно, если его предоставляет приложение записи.",
                "Audio and screen recording, independently of timers. Controls require actions from the recording app."),
            s.cardRecording, color = Tile.Pink) { set { copy(cardRecording = it) } }

        SectionHeader(tr("Система", "System"))
        Group {
            GroupToggle(Pos.First, Icons.Rounded.FlashlightOn, tr("Управление вспышкой", "Flashlight controls"),
                tr("Когда включён фонарик", "When the flashlight is on"),
                s.cardTorch, color = Tile.Yellow) { set { copy(cardTorch = it) } }
            GroupToggle(Pos.Middle, Icons.Rounded.OfflineBolt, tr("Индикатор зарядки", "Charging indicator"),
                tr("Когда устройство заряжается", "When the device is charging"),
                s.cardCharging, color = Tile.Green) { set { copy(cardCharging = it) } }
            if (s.cardCharging) {
                GroupToggle(Pos.Middle, Icons.Rounded.BatteryChargingFull, tr("Только при подключении", "Only when plugged in"),
                    tr("Короткий индикатор в капсуле при подключении питания",
                        "A brief compact indicator when power is connected"),
                    s.chargingBrief, color = Tile.Green) { set { copy(chargingBrief = it) } }
            }
            GroupToggle(Pos.Middle, Icons.Rounded.BatteryChargingFull, tr("Только процент заряда", "Battery percentage only"),
                tr("Без значка батареи в капсуле", "Hide the battery icon in the capsule"),
                s.batteryPercentOnly, color = Tile.Green) { set { copy(batteryPercentOnly = it) } }
            GroupToggle(Pos.Last, Icons.Rounded.Downloading, tr("Индикатор прогресса", "Progress indicator"),
                tr("Загрузки и отправка в Google Play, Telegram и других приложениях", "Downloads and uploads in Google Play, Telegram and other apps"),
                s.cardProgress, color = Tile.Teal) { set { copy(cardProgress = it) } }
        }

        GroupToggle(Pos.Single, Icons.Rounded.Downloading, tr("Скорость сети в пустой капсуле", "Network speed in idle capsule"),
            tr("Показывать ↓ и ↑ вместо часов и батареи, пока нет активностей",
                "Show download and upload rates instead of clock and battery while idle"),
            s.idleNetworkRate, color = Tile.Teal, newFeature = NewFeature.IDLE_NETWORK_RATE) { set { copy(idleNetworkRate = it) } }

        if (s.cardProgress) {
            GroupToggle(Pos.Single, Icons.Rounded.Downloading, tr("Общая скорость сети", "Total network speed"),
                tr("Примерные ↓ и ↑ во время загрузки; это не скорость отдельного файла", "Approximate download and upload totals during a transfer, not the speed of one file"),
                s.showNetworkRate, color = Tile.Teal) { set { copy(showNetworkRate = it) } }
            if (s.showNetworkRate) com.akira.island.island.NetworkRateExample()
        }

        SectionHeader(tr("В дороге", "On the road"))
        GroupToggle(Pos.Single, Icons.Rounded.Navigation, tr("Навигация, такси и доставка", "Navigation, taxi and delivery"),
            tr("Google и Яндекс Карты, Навигатор, 2ГИС, Яндекс Go, Uber и другие — расстояние и время в капсуле, подробности в раскрытом виде",
                "Google and Yandex Maps, Navigator, 2GIS, Yandex Go, Uber and others — distance and time in the capsule, details when expanded"),
            s.cardLive, color = Tile.Teal) { set { copy(cardLive = it) } }

        GroupToggle(Pos.Single, Icons.Rounded.AutoAwesome, tr("Показывать плашку новой активности", "Show new activity banner"),
            tr("Навигация, такси и доставка раскрываются при появлении", "Navigation, taxi and delivery expand when they first appear"),
            s.liveBanner, color = Tile.Teal) { set { copy(liveBanner = it) } }

        SectionHeader(tr("Сюрпризы", "Surprises"))
        GroupToggle(Pos.Single, Icons.Rounded.AutoAwesome, tr("Пасхалки", "Easter eggs"),
            tr("Одну особенную песню остров узнаёт и устраивает для неё маленькое шоу в такт музыке. Какую — попробуйте угадать",
                "The island recognizes one special song and puts on a little show to its beat. Which one? Try to guess"),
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
