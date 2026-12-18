package com.akira.island.ui.screens

import android.media.AudioManager
import android.os.SystemClock
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.akira.island.core.*
import com.akira.island.data.*
import com.akira.island.island.*
import com.akira.island.service.NotificationIcons
import com.akira.island.service.SystemEventNotices
import com.akira.island.service.ConnectionEvent
import com.akira.island.service.WeatherInfo
import com.akira.island.ui.*
import com.akira.island.update.UpdateChecker

internal enum class Example {
    MUSIC, QUEUE, THIRD, MINIMAL, GAME_MODE, ROUTE, GLOW,
    SHARE, FLIGHT, SCORE, DOWNLOAD, TAXI, DELIVERY,
    MILK, MESSAGE, SHAPE, UNREAD, CALL,
    TIMER, TIMERS, LOCK_TIMER, ALARM, STOPWATCH, SCREEN, VOICE,
    CHARGE, SOUND, HEADSET, WIFI, USB, HOTSPOT, VPN_STATE, BRIGHTNESS, DEBUGGING, LOCK, RATE, AIRPLANE, DND, PAY, UPDATE, WEATHER, VPN
}

internal class ExampleTile(val id: Example, val icon: ImageVector, val title: String, val hint: String,
    val screen: Screen)
internal class ExampleSection(val title: String, val tint: Color, val tiles: List<ExampleTile>)

internal fun exampleSections() = with(Icons.Rounded) {
    listOf(
        ExampleSection(tr("Остров и жесты", "Island and gestures"), Tile.Purple, listOf(
            ExampleTile(Example.MUSIC, LibraryMusic, tr("Плеер", "Player"), tr("Жидкое раскрытие, пауза и текст", "Liquid expansion, pause and lyrics"), Screen.ANIM),
            ExampleTile(Example.QUEUE, Dashboard, tr("Очередь", "Queue"), tr("Смена задач и сворачивание до точки", "Switch tasks or reduce to a dot"), Screen.BEHAVIOR),
            ExampleTile(Example.THIRD, MoreHoriz, tr("Три активности", "Three activities"), tr("Плеер и два кружка", "Player with two bubbles"), Screen.BEHAVIOR),
            ExampleTile(Example.MINIMAL, ScreenRotation, tr("У камеры", "At the camera"), tr("Минимальный вид при повороте", "Minimal landscape view"), Screen.BEHAVIOR),
            ExampleTile(Example.GAME_MODE, SportsEsports, tr("Игры", "Games"), tr("Скрытие фоновой музыки", "Hide background music"), Screen.BEHAVIOR),
            ExampleTile(Example.ROUTE, Navigation, tr("Навигатор", "Navigation"), tr("Маршрут вместо плеера", "Route before music"), Screen.BEHAVIOR),
            ExampleTile(Example.GLOW, Flare, tr("Свечение", "Glow"), tr("Фонарик, загрузка и зарядка", "Flashlight, download and charging"), Screen.EFFECTS)
        )),
        ExampleSection(tr("В пути и в эфире", "Live activities"), Tile.Teal, listOf(
            ExampleTile(Example.SHARE, SwapVert, "Quick Share", tr("Отправка, приём и завершение", "Send, receive and finish"), Screen.CARDS),
            ExampleTile(Example.FLIGHT, Flight, tr("Рейс", "Flight"), tr("Посадка и смена выхода", "Boarding and gate change"), Screen.CARDS),
            ExampleTile(Example.SCORE, SportsSoccer, tr("Спортивное табло", "Match score"), tr("Гол, пересмотр и финал", "Goal, correction and final"), Screen.CARDS),
            ExampleTile(Example.DOWNLOAD, Download, tr("Загрузка", "Download"), tr("С процентом и без него", "Known or unknown progress"), Screen.CARDS),
            ExampleTile(Example.TAXI, LocalTaxi, tr("Такси", "Taxi"), tr("Время до подачи", "Pickup time"), Screen.CARDS),
            ExampleTile(Example.DELIVERY, LocalShipping, tr("Доставка", "Delivery"), tr("Курьер в пути", "Courier on the way"), Screen.CARDS)
        )),
        ExampleSection(tr("Общение", "Communication"), Tile.Blue, listOf(
            ExampleTile(Example.MILK, WaterDrop, tr("Жидкое уведомление", "Fluid Milk"), tr("Капля и быстрый ответ", "Drop and quick reply"), Screen.NOTIFICATIONS),
            ExampleTile(Example.MESSAGE, ChatBubble, tr("Сообщение", "Message"), tr("Карточка, пилюля и счётчик", "Card, pill and count"), Screen.NOTIFICATIONS),
            ExampleTile(Example.SHAPE, Apps, tr("Форма значка", "Icon shape"), tr("Круг, квадрат или оригинал", "Circle, square or original"), Screen.NOTIFICATIONS),
            ExampleTile(Example.UNREAD, MarkEmailUnread, tr("Непрочитанные", "Unread"), tr("Значки и история", "Badges and history"), Screen.NOTIFICATIONS),
            ExampleTile(Example.CALL, Call, tr("Звонок", "Call"), tr("Входящий и разговор", "Incoming and ongoing"), Screen.CARDS)
        )),
        ExampleSection(tr("Время и запись", "Time and recording"), Tile.Orange, listOf(
            ExampleTile(Example.TIMER, HourglassBottom, tr("Таймер", "Timer"), tr("Отсчёт, пауза и сигнал", "Countdown, pause and alert"), Screen.CARDS),
            ExampleTile(Example.TIMERS, Timer, tr("Мои таймеры", "My timers"), tr("Два независимых отсчёта", "Two independent timers"), Screen.CARDS),
            ExampleTile(Example.LOCK_TIMER, Lock, tr("На экране блокировки", "Lock screen"), tr("Ближайший таймер без названия", "Nearest timer without its name"), Screen.CARDS),
            ExampleTile(Example.ALARM, Alarm, tr("Будильник", "Alarm"), tr("До звонка от 1 до 24 часов", "1 to 24 hours before ringing"), Screen.CARDS),
            ExampleTile(Example.STOPWATCH, Timelapse, tr("Секундомер", "Stopwatch"), tr("Время и пауза", "Elapsed time and pause"), Screen.CARDS),
            ExampleTile(Example.SCREEN, ScreenShare, tr("Запись экрана", "Screen recording"), tr("Красная точка и время", "Red dot and time"), Screen.CARDS),
            ExampleTile(Example.VOICE, Mic, tr("Диктофон", "Recorder"), tr("Звуковая волна", "Voice waveform"), Screen.CARDS)
        )),
        ExampleSection(tr("События и панель", "Events and panel"), Tile.Green, listOf(
            ExampleTile(Example.CHARGE, Bolt, tr("Зарядка", "Charging"), tr("75%, отключение и низкий заряд", "75%, unplugged and low battery"), Screen.EVENTS),
            ExampleTile(Example.SOUND, NotificationsOff, tr("Режим звука", "Ring mode"), tr("Звонок, вибрация и тишина", "Ring, vibrate and silent"), Screen.EVENTS),
            ExampleTile(Example.HEADSET, Headphones, tr("Наушники", "Headphones"), tr("Подключение и заряд", "Connection and battery"), Screen.EVENTS),
            ExampleTile(Example.WIFI, Wifi, "Wi-Fi", tr("Подключение и отключение", "Connect and disconnect"), Screen.EVENTS),
            ExampleTile(Example.USB, Usb, "USB", tr("Подключение устройства", "Device connection"), Screen.EVENTS),
            ExampleTile(Example.HOTSPOT, WifiTethering, tr("Точка доступа", "Hotspot"), tr("Два устройства и отключение", "Two devices and disconnect"), Screen.EVENTS),
            ExampleTile(Example.VPN_STATE, Shield, "VPN", tr("Подключение и отключение", "Connect and disconnect"), Screen.EVENTS),
            ExampleTile(Example.BRIGHTNESS, BrightnessAuto, tr("Автояркость", "Auto brightness"), tr("Смена режима", "Mode change"), Screen.EVENTS),
            ExampleTile(Example.DEBUGGING, BugReport, tr("Отладка по USB", "USB debugging"), tr("Состояние подключения", "Connection status"), Screen.EVENTS),
            ExampleTile(Example.LOCK, Lock, tr("Блокировка", "Lock"), tr("Замок и разблокировка", "Lock and unlock"), Screen.EVENTS),
            ExampleTile(Example.RATE, Speed, tr("Скорость сети", "Network speed"), tr("Приём и передача", "Incoming and outgoing"), Screen.CARDS),
            ExampleTile(Example.AIRPLANE, AirplanemodeActive, tr("Режим полёта", "Airplane mode"), tr("Включение и выключение", "On and off"), Screen.EVENTS),
            ExampleTile(Example.DND, Bedtime, tr("Не беспокоить", "Do not disturb"), tr("Включение и выключение", "On and off"), Screen.EVENTS),
            ExampleTile(Example.PAY, Nfc, tr("Оплата", "Payment"), tr("Ожидание и подтверждение", "Waiting and confirmation"), Screen.EVENTS),
            ExampleTile(Example.UPDATE, SystemUpdate, tr("Обновление", "Update"), tr("Уведомление о версии", "Version notice"), Screen.ABOUT),
            ExampleTile(Example.WEATHER, WbSunny, tr("Погода", "Weather"), "°C / °F", Screen.EXTRAS),
            ExampleTile(Example.VPN, VpnKey, tr("Кнопка VPN", "VPN shortcut"), tr("Первый ярлык панели", "First panel shortcut"), Screen.EXTRAS)
        ))
    )
}

@Composable
fun TestsScreen(onBack: () -> Unit, open: (Screen) -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    var languageDialog by rememberSaveable { mutableStateOf(false) }
    val groups = remember(s.language, Lang.code) { exampleSections() }
    var selected by rememberSaveable { mutableStateOf<Example?>(null) }
    val haptic = rememberHaptic()
    Page(tr("Примеры", "Examples"), onBack, subtitle = tr(
        "Выберите карточку и попробуйте разные состояния. Данные в примерах вымышленные.",
        "Pick a card and try different states. Examples use sample data.")) {
        groups.forEach { group ->
            SectionHeader(group.title)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val count = if (LocalDensity.current.fontScale > 1.25f) 1 else if (maxWidth >= 540.dp) 3 else if (maxWidth >= 320.dp) 2 else 1
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    group.tiles.chunked(count).forEach { row ->
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { item ->
                                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp))
                                    .background(Ui.Card).testTag("example-${item.id}").clickable {
                                        haptic()
                                        selected = item.id
                                    }.padding(14.dp)) {
                                    ItemIcon(item.icon, group.tint)
                                    Spacer(Modifier.height(8.dp))
                                    Text(item.title, color = Ui.Text, style = MaterialTheme.typography.titleMedium)
                                    Text(item.hint, color = Ui.Sub, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            repeat(count - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        SectionHeader(tr("Другие возможности", "More options"))
        Group {
            GroupItem(Pos.First, Icons.Rounded.VisibilityOff, tr("Скрыть из недавних", "Hide from recents"),
                tr("Убрать окно настроек из списка приложений", "Hide the settings window from recent apps"), onClick = { open(Screen.BEHAVIOR) })
            GroupItem(Pos.Middle, Icons.Rounded.SelectAll, tr("Выбор приложений", "Select apps"),
                tr("Выбрать сразу все результаты поиска", "Select all search results together"), onClick = { open(Screen.NOTIF_APPS) })
            GroupItem(Pos.Middle, Icons.Rounded.TouchApp, tr("Нажатие на уведомление", "Notification tap"),
                s.tapAction.title, onClick = { open(Screen.GESTURES) })
            GroupItem(Pos.Middle, Icons.Rounded.LibraryMusic, tr("Текст песен", "Lyrics"),
                tr("Скрывать, если текст не найден", "Hide when lyrics are unavailable"), onClick = { open(Screen.LYRICS) })
            GroupItem(Pos.Middle, Icons.Rounded.PlayCircle, tr("Управление плеером", "Player controls"),
                tr("Скрытие на паузе и последняя команда", "Pause timeout and last command"), onClick = { open(Screen.CARDS) })
            GroupItem(Pos.Last, Icons.Rounded.Translate, tr("Язык приложения", "App language"),
                tr("В том числе венгерский", "Including Hungarian"), onClick = { languageDialog = true })
        }
    }
    if (languageDialog) ChoiceDialog(tr("Язык приложения", "App language"), AppLanguage.entries,
        s.language, { it.title }, { v -> SettingsRepo.update { copy(language = v) } }) { languageDialog = false }
    selected?.let { id ->
        val tile = groups.flatMap { it.tiles }.first { it.id == id }
        ExampleDialog(tile, s, { selected = null }) { selected = null; open(it) }
    }
}

internal fun Example.states(): List<String> {
    val pause = tr("Пауза", "Pause")
    val active = tr("Идёт", "Running")
    val hide = tr("Скрыть", "Hide")
    return when (this) {
        Example.MUSIC -> listOf(tr("Музыка", "Music"), pause, tr("После паузы", "After timeout"), tr("Нет текста", "No lyrics"), hide)
        Example.QUEUE -> listOf(tr("Музыка", "Music"), tr("Таймер", "Timer"), tr("До точки", "Dot"), tr("Возврат", "Return"))
        Example.THIRD -> listOf(tr("Три", "Three"), tr("Две", "Two"))
        Example.MINIMAL -> listOf(tr("Минимум", "Minimal"), tr("Обычный", "Normal"))
        Example.GAME_MODE -> listOf(tr("До игры", "Before"), tr("В игре", "In game"))
        Example.ROUTE -> listOf(tr("Направо", "Right"), tr("Налево", "Left"), tr("Музыка", "Music"))
        Example.GLOW -> listOf(tr("Фонарик", "Flashlight"), tr("Загрузка", "Download"), tr("Зарядка", "Charging"))
        Example.SHARE -> listOf(tr("Отправка", "Sending"), tr("Приём", "Receiving"), tr("Готово", "Done"))
        Example.FLIGHT -> listOf("B12", "B18", tr("Устарело", "Stale"))
        Example.SCORE -> listOf("1–1", "2–1", tr("Пересмотр", "Correction"), tr("Финал", "Final"))
        Example.DOWNLOAD -> listOf("32%", "86%", tr("Без процента", "Unknown"))
        Example.TAXI -> listOf(tr("4 мин", "4 min"), tr("1 мин", "1 min"), tr("На месте", "Arrived"))
        Example.DELIVERY -> listOf(tr("В пути", "En route"), tr("У двери", "At door"))
        Example.MILK -> listOf(tr("Из острова", "Attached"), tr("От края", "Detached"))
        Example.MESSAGE -> listOf(MessageStyle.CARD.title, MessageStyle.PILL.title, MessageStyle.ICON.title)
        Example.SHAPE -> listOf(tr("Круг", "Circle"), tr("Квадрат", "Square"), tr("Оригинал", "Original"))
        Example.UNREAD -> listOf("3", "7")
        Example.CALL -> listOf(tr("Входящий", "Incoming"), tr("Разговор", "Ongoing"))
        Example.TIMER, Example.LOCK_TIMER -> listOf(active, pause, tr("Сигнал", "Alert"))
        Example.TIMERS -> listOf(tr("Чай", "Tea"), tr("Паста", "Pasta"))
        Example.ALARM -> listOf(1, 12, 24).map { "$it " + tr("ч", "h") }
        Example.STOPWATCH, Example.SCREEN, Example.VOICE -> listOf(active, pause)
        Example.CHARGE -> listOf("75%", tr("Отключено", "Unplugged"), "5%")
        Example.SOUND -> listOf(tr("Без звука", "Silent"), tr("Вибрация", "Vibrate"), tr("Звонок", "Ring"))
        Example.HEADSET -> listOf("85%", "25%", tr("Отключены", "Disconnected"))
        Example.LOCK -> listOf(tr("Замок", "Locked"), tr("Разблокировка", "Unlocked"))
        Example.RATE -> listOf(tr("Скорость сети", "Network speed"))
        Example.HOTSPOT, Example.VPN_STATE, Example.BRIGHTNESS, Example.DEBUGGING,
        Example.WIFI, Example.USB, Example.AIRPLANE, Example.DND, Example.VPN -> listOf(tr("Вкл", "On"), tr("Выкл", "Off"))
        Example.PAY -> listOf(tr("Ожидание", "Waiting"), tr("Оплачено", "Paid"))
        Example.UPDATE -> listOf(tr("Доступно", "Available"), tr("Обновлено", "Updated"))
        Example.WEATHER -> listOf("°C", "°F")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExampleDialog(tile: ExampleTile, s: IslandSettings, close: () -> Unit, open: (Screen) -> Unit) {
    val id = tile.id
    val choices = id.states()
    var step by rememberSaveable(id) { mutableIntStateOf(0) }
    var replay by remember { mutableIntStateOf(0) }
    var expanded by rememberSaveable(id) { mutableStateOf(id == Example.TIMERS || id == Example.QUEUE) }
    val expandable = when (id) {
        Example.TIMER -> step != 2
        Example.CALL -> step == 1
        Example.GLOW -> step == 0
        Example.MUSIC -> step != 2
        Example.QUEUE -> step != 2
        Example.FLIGHT, Example.SHARE, Example.SCORE, Example.DOWNLOAD, Example.TAXI, Example.DELIVERY,
        Example.ROUTE, Example.TIMERS, Example.ALARM, Example.STOPWATCH, Example.SCREEN, Example.VOICE,
        Example.UNREAD -> true
        else -> false
    }
    val milk = if (id == Example.MILK) {
        val scope = rememberCoroutineScope()
        val instant = s.reduceEffects || s.expandStyle == ExpandStyle.INSTANT
        remember(step, replay, instant) { MilkDemo(if (instant) null else MilkTouch(scope)) }
    } else null
    val action = if (milk != null) tr("Следующее", "Next") else if (!expandable) tr("Повторить", "Replay") else if (expanded) tr("Свернуть", "Collapse") else tr("Раскрыть", "Expand")
    val toggle = { if (milk != null) milk.next() else if (expandable) expanded = !expanded else replay += 1 }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.widthIn(max = 540.dp).fillMaxWidth().padding(8.dp).background(Ui.Bg, RoundedCornerShape(24.dp))
            .verticalScroll(rememberScrollState()).padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tile.title, Modifier.weight(1f), color = Ui.Text, style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = close, modifier = Modifier.testTag("close-example")) { Icon(Icons.Rounded.Close, tr("Закрыть", "Close"), tint = Ui.Sub) }
            }
            // Keep the drop source stationary as the reply button appears or disappears.
            val minHeight = if (milk == null) 132.dp else
                (100f + 84f * LocalDensity.current.fontScale + (if (step == 0) s.heightDp else 0f)).dp
            Box(Modifier.fillMaxWidth().heightIn(min = minHeight).background(Ui.Primary.copy(alpha = .09f))
                .padding(vertical = 18.dp), contentAlignment = if (milk == null) Alignment.Center else Alignment.TopCenter) {
                key(replay) {
                    CompositionLocalProvider(LocalMilkDemo provides milk) {
                        ExampleSurface(id, step, expanded && expandable, s)
                    }
                }
                // A separate hit target keeps all sample buttons isolated from real phone actions.
                val contact = if (milk == null) Modifier else {
                    val origin = remember { mutableStateOf(Offset.Zero) }
                    Modifier.onGloballyPositioned { origin.value = it.positionInWindow() }
                        .observeMilkTouch(milk.touch, milk.visible, milk.index.toLong()) { milk.banner.translate(-origin.value) }
                }
                Box(Modifier.matchParentSize().testTag("example-surface").then(contact)
                    .clickable(interactionSource = null, indication = if (milk == null) LocalIndication.current else null,
                        onClickLabel = action, onClick = toggle))
            }
            FlowRow(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                choices.forEachIndexed { index, label ->
                    FilterChip(step == index, modifier = Modifier.testTag("example-state-$index"), onClick = {
                        if (step == index) replay++
                        step = index
                        if (id == Example.QUEUE) expanded = index != 2
                        if (id == Example.FLIGHT || id == Example.SCORE || id == Example.SHARE) expanded = true
                        if (id == Example.MUSIC) expanded = index != 2
                    }, label = { Text(label) })
                }
            }
            val caption = when (id) {
                Example.MUSIC -> tr("Плеер скрывается через ${s.pausedPlayerSeconds} с на паузе. Здесь время можно пропустить.",
                    "The paused player hides after ${s.pausedPlayerSeconds} s. Skip ahead with the buttons.")
                Example.LOCK_TIMER -> tr("Схема системного уведомления. Оформление зависит от Android.", "Notification illustration. Android controls its appearance.")
                Example.THIRD -> tr("Второй кружок виден, если хватает места.", "The second bubble appears when space permits.")
                Example.GLOW -> if (s.reduceEffects) tr("При сокращении эффектов свечение отключено.", "Reduce effects disables glow.") else tile.hint
                Example.VPN -> tr("Макет панели. В острове первым будет значок выбранного VPN-клиента.", "Sample panel. Your chosen VPN app appears first in the island.")
                Example.MILK -> tr("Нажмите на пример несколько раз, чтобы увидеть серию уведомлений.",
                    "Tap the preview several times to see a burst of notifications.")
                Example.MESSAGE -> tr("Действие на телефоне — ", "Your tap action — ") + s.tapAction.title
                else -> tile.hint
            }
            Text(caption, Modifier.fillMaxWidth().padding(horizontal = 18.dp), color = Ui.Sub, style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { open(tile.screen) }) { Text(tr("Настройки", "Settings")) }
                Button(onClick = toggle) { Text(action) }
            }
            if (milk != null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { replay++ }) { Text(tr("Повторить", "Replay")) }
                    TextButton(onClick = milk::dismiss, enabled = milk.visible) { Text(tr("Скрыть", "Dismiss")) }
                }
            }
            if (expandable) TextButton(onClick = { replay++; expanded = false }) { Text(tr("Повторить", "Replay")) }
            val running by IslandBus.serviceRunning.collectAsState()
            if (running && id in liveExamples && step == (if (id == Example.PAY) 1 else 0)) {
                val context = LocalContext.current
                TextButton(onClick = { showLiveExample(context, id); close() }) {
                    Text(if (id == Example.TIMER) tr("Запустить таймер на 1 минуту", "Start a real one-minute timer")
                        else tr("Показать в острове", "Show in island"))
                }
            }
        }
    }
}

@Composable
private fun ExampleSurface(id: Example, step: Int, expanded: Boolean, current: IslandSettings) {
    val saved = remember(current) { current.copy(minimalCamera = false) }
    val context = LocalContext.current
    val now = remember { System.currentTimeMillis() }
    val elapsed = remember { SystemClock.elapsedRealtime() }
    val icon = remember(context) { NotificationIcons.load(context, context.packageName) }
    val events = remember(context) { SystemEventNotices(context) }
    val app = tr("Остров", "Island")
    val media = remember { Act.MediaA(MediaInfo("gallery", "", "Night Drive", "Alex · Demo", null,
        previewTrackArtwork, Tints.Lavender, 180000, 72000, elapsed, 1f, true, true, artworkSecondaryAccent = Color(0xfff18a9b))) }
    val tea = Act.TimerA(TimerState(180000, elapsed + 112000, id = "tea", name = tr("Чай", "Tea")))
    val pasta = Act.TimerA(TimerState(540000, elapsed + 422000, id = "pasta", name = tr("Паста", "Pasta")))
    val charging = Act.ChargingA(BatteryInfo(75, true), elapsed)
    val settings = when (id) {
        Example.MUSIC -> saved.copy(liquidExpand = true, lyricsEnabled = true, lyricsHideNotFound = step == 4)
        Example.QUEUE, Example.TIMERS -> saved.copy(activityQueue = true)
        Example.THIRD -> saved.copy(bubble = true, thirdActivity = step == 0, preferMusic = true)
        Example.MINIMAL -> saved.copy(minimalCamera = step == 0, landscape = LandscapeMode.CAMERA)
        Example.LOCK -> saved.copy(evLock = true, idleClockBattery = true)
        Example.GLOW -> saved.copy(stateGlow = true)
        Example.MILK -> saved.copy(messageStyle = MessageStyle.MILK, hideIdle = step == 1, msgActions = true)
        Example.MESSAGE -> saved.copy(messageStyle = listOf(MessageStyle.CARD, MessageStyle.PILL, MessageStyle.ICON)[step])
        Example.SHAPE -> saved.copy(messageStyle = MessageStyle.CARD, messageIconMode = MessageIconMode.APP,
            notificationShape = listOf("circle", "square", "original")[step])
        else -> saved
    }
    val tasks = when (id) {
        Example.TIMERS -> listOf(tea, pasta)
        Example.QUEUE -> listOf(media, tea)
        else -> emptyList()
    }
    val quiet = if (id == Example.QUEUE && step == 2) setOf(media.id) else emptySet()
    val lyrics = if (id == Example.MUSIC && step < 2) Lyrics("gallery", listOf(
        LyricLine(0, tr("За окнами город", "City lights outside")), LyricLine(72000, tr("Дорога под звёздами", "A road beneath the stars")),
        LyricLine(79000, tr("И ночь впереди", "The night ahead")))) else null
    CompositionLocalProvider(LocalGallery provides true, LocalIslandPreview provides true, LocalActivities provides tasks, LocalQuiet provides quiet) {
        when (id) {
            Example.RATE -> Box(Modifier.padding(12.dp)) { NetworkRateExample() }
            Example.WEATHER -> {
                val city = tr("Париж", "Paris")
                Box(Modifier.padding(horizontal = 12.dp).background(Color.Black, RoundedCornerShape(26.dp)).padding(16.dp)) {
                    PanelWeather(settings, ExtraSettings(weatherEnabled = true, weatherCity = city, fahrenheit = step == 1),
                        now, WeatherInfo(city, 20.0, 0, now, true))
                }
            }
            Example.VPN -> Row(Modifier.background(Color.Black, RoundedCornerShape(28.dp)).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (step == 0) Icon(Icons.Rounded.VpnKey, "VPN", Modifier.size(36.dp), tint = Tints.Green)
                Icon(Icons.Rounded.Timer, null, Modifier.size(36.dp), tint = Tints.Orange)
                Icon(Icons.Rounded.FlashlightOn, null, Modifier.size(36.dp), tint = Tints.Yellow)
            }
            Example.LOCK_TIMER -> Row(Modifier.background(Ui.Card, RoundedCornerShape(22.dp)).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Timer, null, tint = Ui.Primary)
                Text(listOf(tr("Таймер", "Timer"), tr("Таймер на паузе", "Timer paused"), tr("Время вышло", "Time’s up"))[step], color = Ui.Text)
                if (step == 0) Text("1:52", color = Ui.Sub)
            }
            Example.MILK -> key(step) { AppearancePreview(settings, false, PreviewScene.MESSAGE, notificationStyle = true) }
            Example.THIRD -> AppearancePreview(settings, false, PreviewScene.MUSIC, twoActivities = true)
            else -> {
                val act = remember(id, step, context) {
                    fun live(kind: LiveKind, title: String, text: String = "", data: Followed? = null,
                        distance: String? = null, turn: Turn? = null) = Act.LiveA(LiveInfo("gallery", "", kind, title, text, "",
                        null, null, if (id == Example.FLIGHT && step == 2) now - 130000 else now, null,
                        distance = distance, turn = turn, followed = data))
                    fun download() = Act.ProgressA(ProgressInfo("demo", "", "Island.zip", null,
                        if (step == 0) 32 else 86, 100, id == Example.DOWNLOAD && step == 2, now))
                    fun notice(n: Notice) = Act.NoticeA(n)
                    when (id) {
                        Example.MUSIC -> when (step) {
                            1 -> media.copy(m = media.m.copy(playing = false))
                            2 -> Act.Idle
                            else -> media
                        }
                        Example.QUEUE -> if (step == 1) tea else media
                        Example.MINIMAL -> media
                        Example.GAME_MODE -> if (step == 0) media else Act.Idle
                        Example.ROUTE -> if (step == 2) media else live(LiveKind.NAV, tr("300 м", "300 m"),
                            if (step == 0) tr("Поверните направо", "Turn right") else tr("Поверните налево", "Turn left"),
                            distance = tr("300 м", "300 m"), turn = if (step == 0) Turn.RIGHT else Turn.LEFT)
                        Example.GLOW -> when (step) {
                            0 -> Act.TorchA(TorchState(true))
                            1 -> download()
                            else -> charging
                        }
                        Example.SHARE -> live(LiveKind.SHARE, "Quick Share", data = Followed.Share(step == 0,
                            listOf(.62, null, 1.0)[step], step == 2))
                        Example.FLIGHT -> live(LiveKind.FLIGHT, "DI 104", data = Followed.Flight("DI 104",
                            if (step == 0) "B12" else "B18", tr("Посадка", "Boarding"), tr("18:40 · Париж", "18:40 · Paris"),
                            if (step == 1) System.currentTimeMillis() else 0L))
                        Example.SCORE -> live(LiveKind.GAME, "NTH – STH", data = Followed.Game("NTH", "STH",
                            if (step == 1) 2 else 1, 1, if (step == 3) tr("Матч окончен", "Full time") else "67′", step == 3,
                            when (step) { 1 -> tr("Гол", "Goal"); 2 -> tr("Счёт уточнён", "Score corrected"); else -> null }))
                        Example.DOWNLOAD -> download()
                        Example.TAXI -> live(LiveKind.RIDE, tr("Такси", "Taxi"), id.states()[step], distance = id.states()[step])
                        Example.DELIVERY -> live(LiveKind.DELIVERY, tr("Доставка", "Delivery"), id.states()[step], distance = id.states()[step])
                        Example.MESSAGE, Example.SHAPE -> notice(Notice(tr("Анна", "Anna"), icon = Ios.load(context, com.akira.island.R.drawable.ios_chatbubble_ellipses), tint = Tints.Blue,
                            style = NoticeStyle.MESSAGE, message = AppMessage("example", "", app, tr("Уже в пути!", "On my way!"), null, icon, null, history = listOf(tr("Привет", "Hello"), tr("Уже в пути!", "On my way!")))))
                        Example.UNREAD -> {
                            val items = List(if (step == 0) 3 else 7) { i -> InboxItem("item$i", "", app,
                                tr("Сообщение", "Message") + " ${i+1}", tr("Уже в пути!", "On my way!"), null, icon, null, now - i * 60000L, false) }
                            Act.InboxA(items, items)
                        }
                        Example.CALL -> Act.CallA(CallInfo("test", "", tr("Анна", "Anna"), null, step == 0, now - 42000L, now, null, null, null, null))
                        Example.TIMER -> Act.TimerA(TimerState(60000, elapsed + 60000, if (step == 1) 35000L else null, step == 2, "sample"))
                        Example.TIMERS -> if (step == 0) tea else pasta
                        Example.ALARM -> Act.AlarmA(AlarmInfo(now + listOf(1,12,24)[step] * 3600000L, null, null))
                        Example.STOPWATCH -> Act.StopwatchA(StopwatchState(if (step == 0) elapsed else null, 42500L))
                        Example.SCREEN, Example.VOICE -> Act.ChronoA(ChronoInfo("example", "", app, null, now - 8000, false, now,
                            pausedMs = if (step == 1) 8000 else null, recordingKind = if (id == Example.SCREEN) RecordingKind.SCREEN else RecordingKind.VOICE))
                        Example.CHARGE -> when (step) {
                            0 -> charging
                            1 -> notice(events.unplugged(75))
                            else -> notice(events.lowBattery(5))
                        }
                        Example.SOUND -> notice(requireNotNull(events.ringer(listOf(AudioManager.RINGER_MODE_SILENT,
                            AudioManager.RINGER_MODE_VIBRATE, AudioManager.RINGER_MODE_NORMAL)[step])))
                        Example.HEADSET -> notice(events.headset(step != 2, "AirPods", if (step == 0) 85 else 25))
                        Example.LOCK -> if (step == 0) Act.Idle else notice(events.unlocked())
                        Example.HOTSPOT -> if (step == 0) Act.HotspotA(com.akira.island.service.HotspotStatus(true, 2))
                            else notice(ConnectionEvent.HOTSPOT.notice(false))
                        Example.VPN_STATE -> notice(ConnectionEvent.VPN.notice(step == 0))
                        Example.DEBUGGING -> notice(ConnectionEvent.USB_DEBUG.notice(step == 0))
                        Example.BRIGHTNESS -> notice(events.brightness(step == 0))
                        Example.USB -> notice(events.usb(step == 0))
                        Example.WIFI -> notice(events.wifi(step == 0))
                        Example.AIRPLANE -> notice(events.airplane(step == 0))
                        Example.DND -> notice(events.doNotDisturb(step == 0))
                        Example.PAY -> if (step == 0) Act.PayA(PayReady("", icon)) else notice(events.paid(tr("1 250 ₽", "$12.50"), app, icon))
                        Example.UPDATE -> notice(Notice(if (step == 0) tr("Доступно обновление", "Update available") else tr("Обновлено", "Updated"),
                            icon = Ios.load(context, com.akira.island.R.drawable.ios_download), tint = Tints.Lavender, caption = UpdateChecker.currentVersion(context),
                            update = if (step == 0) com.akira.island.update.Release(UpdateChecker.currentVersion(context), "", UpdateChecker.DEMO_APK, "", 0L) else null,
                            style = NoticeStyle.UPDATE, appIcon = icon))
                        else -> error("Dedicated sample surface")
                    }
                }
                AppearancePreview(settings, expanded, PreviewScene.IDLE, event = act, previewKeyguard = id == Example.LOCK && step == 0, expandableEvent = true, sampleLyrics = lyrics)
            }
        }
    }
}
