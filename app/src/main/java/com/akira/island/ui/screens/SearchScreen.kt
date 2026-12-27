package com.akira.island.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.akira.island.core.Lang
import com.akira.island.core.tr
import com.akira.island.data.CompactTrackInfo
import com.akira.island.data.PlayerStyle
import com.akira.island.data.VinylStyle
import com.akira.island.data.matchesSettingsSearch
import com.akira.island.ui.*

@Composable
fun SettingsSearchAction(open: (Screen) -> Unit) {
    IconButton(onClick = { open(Screen.SEARCH) }) {
        Icon(Icons.Rounded.Search, tr("Поиск по настройкам", "Search settings"), tint = Ui.Primary)
    }
}

private data class SearchItem(val title: String, val section: String, val screen: Screen, val words: String)

@Composable
fun SearchScreen(query: String, onQuery: (String) -> Unit, onBack: () -> Unit, open: (Screen) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    val items = remember(Lang.code) { searchCatalog() }
    val found = remember(query, items) { items.filter { matchesSettingsSearch(query, "${it.title} ${it.section} ${it.words}") } }
    Page(tr("Поиск по настройкам", "Search settings"), onBack, preview = {
        OutlinedTextField(query, { onQuery(it.take(80)) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(tr("Название или функция", "Name or feature")) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) {
                    Icon(Icons.Rounded.Close, tr("Очистить поиск", "Clear search"))
                }
            })
    }) {
        SettingsHint(tr("Нажмите на результат, чтобы открыть нужный раздел.", "Tap a result to open its settings section."))
        if (found.isEmpty()) Text(tr("Ничего не найдено", "No results"), color = Ui.Sub, modifier = Modifier.padding(12.dp))
        else Group {
            found.forEachIndexed { index, item ->
                GroupItem(posOf(index, found.size), Icons.Rounded.Search, item.title, item.section,
                    color = Tile.Indigo, onClick = { keyboard?.hide(); open(item.screen) }) { Arrow() }
            }
        }
    }
}

private fun searchCatalog(): List<SearchItem> {
    val appearance = tr("Оформление", "Appearance")
    val diagnostics = tr("Диагностика", "Diagnostics")
    val features = tr("Функции", "Features")
    return listOf(
        SearchItem(tr("Ширина выреза V / U", "V / U cutout width"), appearance, Screen.SIZE, "камера чёлка челка капля notch camera"),
        SearchItem(tr("Положение и размер", "Position and size"), appearance, Screen.SIZE, "камера вырез капля отступ сверху смещение notch camera ширина высота top offset position width height"),
        SearchItem(tr("Размер и форма", "Size and shape"), appearance, Screen.LOOK, "радиус скругление углы карточка текст icons radius rounded corners card scale"),
        SearchItem(tr("Цвет и рамка", "Color and border"), appearance, Screen.COLORS, "заливка контур стороны прозрачность тень градиент fill outline opacity shadow gradient"),
        SearchItem(tr("Стиль плеера", "Player style"), appearance, Screen.PLAYER_LOOK,
            PlayerStyle.entries.joinToString(" ") { it.title }),
        SearchItem(tr("Обложка", "Artwork"), appearance, Screen.PLAYER_LOOK,
            VinylStyle.entries.joinToString(" ") { it.title }),
        SearchItem(tr("Песня в капсуле", "Song in the capsule"), appearance, Screen.PLAYER_CAPSULE,
            (CompactTrackInfo.entries.map { it.title } + listOf(
                tr("Ограничить ширину капсулы", "Limit capsule width"),
                tr("Ширина капсулы с песней", "Capsule width with song"),
            )).joinToString(" ")),
        SearchItem(tr("Градиент плеера", "Player gradient"), appearance, Screen.PLAYER_LOOK, "обложка фон блик музыка touch artwork player background"),
        SearchItem(tr("Цвет текста", "Text color"), appearance, Screen.COLORS, "цвет шрифт текст капсула карточка сводка font text color capsule card brief"),
        SearchItem("Follow Vocals", appearance, Screen.EFFECTS, "живой эквалайзер вокал голос спектр live equalizer voice audio"),
        SearchItem(tr("Индикатор GPS", "GPS indicator"), appearance, Screen.ANIM, "геолокация местоположение спутники gps location gnss"),
        SearchItem(tr("Карточки по отдельности", "Individual cards"), appearance, Screen.COLORS, "оформление цвет рамка карточки card style"),
        SearchItem(tr("Свечение событий", "Activity glow"), appearance, Screen.EFFECTS, "радуга переливы градиент rainbow glow"),
        SearchItem("Liquid Glass", appearance, Screen.COLORS, "стекло плотность блики прозрачность glass reflections density material"),
        SearchItem(tr("Шрифт острова", "Island font"), appearance, Screen.FONT, "системный жирный начертание текст font bold typeface text"),
        SearchItem(tr("Раскрытие острова", "Island expansion"), appearance, Screen.ANIM, "жидкое анимация пружина упругость скорость liquid expansion animation spring motion speed elasticity HyperOS"),
        SearchItem(tr("Карточки под строкой состояния", "Cards below the status bar"), appearance, Screen.ANIM, "положение статус бар размещение placement wide card"),
        SearchItem(tr("Эффекты", "Effects"), appearance, Screen.EFFECTS, "эквалайзер кадры батарея свечение blur fps frame rate battery glow equalizer"),
        SearchItem(tr("Динамические карточки", "Dynamic cards"), features, Screen.CARDS, "музыка плеер звонок таймер диктофон music player call timer recorder navigation навигация"),
        SearchItem(tr("Поправка времени на острове", "Island alarm offset"), features, Screen.CARDS, "будильник часы время смещение alarm clock hyperos"),
        SearchItem(tr("Приложения для плеера", "Media apps"), features, Screen.CARDS, "фильтр музыка плеер выбранные apps filter playback"),
        SearchItem(tr("Скорость сети в пустой капсуле", "Network speed in idle capsule"), features, Screen.CARDS, "скорость интернета трафик загрузка network speed traffic bandwidth"),
        SearchItem(tr("Уведомления", "Notifications"), features, Screen.NOTIFICATIONS, "сообщения ответ длительность повторы message reply duration repeat WhatsApp Telegram"),
        SearchItem(tr("Положение значка", "Icon position"), features, Screen.NOTIFICATIONS, "аватар камера по центру справа слева avatar camera center right left"),
        SearchItem(tr("Компактный счётчик", "Compact count"), features, Screen.NOTIFICATIONS, "число уведомлений значок compact notification count icon"),
        SearchItem(tr("Тихие уведомления", "Silent notifications"), features, Screen.NOTIFICATIONS, "Snapchat Instagram messages уведомления нет не приходят minimized silent"),
        SearchItem(tr("Приложения", "Apps"), features, Screen.NOTIF_APPS, "уведомления всегда никогда исключения applications notifications always never"),
        SearchItem(diagnostics, tr("О приложении", "About"), Screen.DIAGNOSTICS, "плеер последняя команда навигация оплата уведомления player last command navigation payment"),
        SearchItem(tr("Закреплённый счёт Google", "Google pinned score"), features, Screen.CARDS, "матч спорт футбол плавающее табло счёт match score football"),
        SearchItem(tr("Рейсы и матчи", "Flights and scores"), features, Screen.CARDS, "рейс выход табло матч спорт flight gate match score"),
        SearchItem(tr("Почему не показано", "Why it didn't show"), diagnostics, Screen.NOTIF_DIAG, "диагностика журнал сообщения пропуски notification diagnosis missing"),
        SearchItem("Face ID · Shizuku", features, Screen.EVENTS, "автоподключение только лицо разблокировка reconnect face unlock"),
        SearchItem(tr("События", "Events"), features, Screen.EVENTS, "батарея зарядка wifi bluetooth наушники кейс VPN USB отладка hotspot headphones case battery charging debugging"),
        SearchItem(tr("Сколько показывать плашку", "Banner duration"), tr("События → Другое", "Events → Other"),
            Screen.EVENTS, "после установки будильника будильник поставлен авто время alarm set timeout auto"),
        SearchItem(tr("Скрывать значок через", "Hide alarm icon after"), tr("Динамические карточки → Будильник", "Dynamic cards → Alarm"),
            Screen.CARDS, "значок будильника скрыть убрать кружок alarm icon bubble"),
        SearchItem(tr("Раскрывать новые активности", "Expand new activities"), tr("Поведение → Раскрытый остров", "Behavior → Expanded island"),
            Screen.BEHAVIOR, "автораскрытие плеер загрузки поездки карточки auto expand player downloads live activities"),
        SearchItem(tr("Кружки по обе стороны", "Circles on both sides"), tr("Поведение → Раскрытый остров", "Behavior → Expanded island"),
            Screen.BEHAVIOR, "три третья активность слева справа bubbles split third activity"),
        SearchItem(tr("Раскрывать сообщения сразу", "Expand messages on arrival"), tr("Уведомления → Как показывать", "Notifications → How to show"),
            Screen.NOTIFICATIONS, "автораскрытие переписка уведомления auto expand chat"),
        SearchItem(tr("Пустой остров по нажатию", "Tapping the empty island"), tr("Поведение", "Behavior"),
            Screen.BEHAVIOR, "настроить кнопки порядок действий фонарик камера скриншот quick actions edit buttons order"),
        SearchItem(tr("Показ событий", "Event display"), features, Screen.EVENTS, "длительность задержка duration delay timeout"),
        SearchItem(tr("Совместимость плеера", "Player compatibility"), features, Screen.BEHAVIOR, "музыка пауза перемотка кнопки youtube music media keys seek"),
        SearchItem(tr("Поведение", "Behavior"), features, Screen.BEHAVIOR, "скрывать AOD блокировка расписание источник игры альбомная landscape games lockscreen schedule visibility source"),
        SearchItem(tr("Когда нет активностей", "When no activities are active"), features, Screen.BEHAVIOR, "пустая капсула часы заряд idle empty capsule clock battery"),
        SearchItem(tr("Резервная копия", "Backup & restore"), features, Screen.BACKUP, "копия импорт экспорт восстановление backup restore import export json"),
        SearchItem(tr("Мои таймеры", "My timers"), features, Screen.BEHAVIOR, "пустой остров кнопки таймеры быстрые действия idle island buttons timers quick actions"),
        SearchItem(tr("Автоскрытие пустого острова", "Auto-hide the idle island"), features, Screen.BEHAVIOR, "таймер скрывать камера ожидание timer idle hide timeout camera"),
        SearchItem(tr("Появление из камеры", "Reveal from camera"), features, Screen.BEHAVIOR, "анимация скрывать раскрытие animation hide"),
        SearchItem(tr("Скрытие в камеру", "Retract into camera"), features, Screen.BEHAVIOR, "анимация скрывать автоскрытие animation hide"),
        SearchItem(tr("Размер третьего кружка", "Third bubble size"), features, Screen.BEHAVIOR, "активность пузырь масштаб scale activity"),
        SearchItem(tr("Вторая активность рядом", "Second activity alongside"), features, Screen.BEHAVIOR, "сторона пузырь слева справа bubble side left right"),
        SearchItem(tr("Скрывать при записи экрана", "Hide while recording the screen"), features, Screen.BEHAVIOR, "запись экрана screen recording capture hide"),
        SearchItem(tr("Удалить уведомление", "Dismiss notification"), features, Screen.GESTURES, "удаление жест долгое нажатие dismiss delete notification long press"),
        SearchItem(tr("Жесты", "Gestures"), features, Screen.GESTURES, "нажатие свайп двойное вибрация gesture swipe tap double haptics"),
        SearchItem(tr("Свайп вверх удаляет уведомление", "Swipe up to dismiss from Android"), features, Screen.GESTURES, "шторка скрыть сохранить notification shade hide"),
        SearchItem(tr("Сила виброотклика", "Haptic strength"), features, Screen.GESTURES, "вибрация жесты виброотдача vibration gestures"),
        SearchItem(tr("Горизонтальный свайп", "Horizontal swipe"), features, Screen.GESTURES, "листать карточки треки активности tracks cards activities"),
        SearchItem(tr("Прокрутить наверх", "Scroll to top"), features, Screen.GESTURES, "прокрутка начало страницы список gesture scroll page list top"),
        SearchItem(tr("Текст песен", "Lyrics"), appearance, Screen.PLAYER_LOOK, "Spotify синхронизация задержка lyrics synchronization offset"),
        SearchItem(tr("Системные плашки", "System banners"), features, Screen.BANNERS, "дубли уведомлений heads up duplicate notifications"),
        SearchItem(tr("Дополнительная панель", "Extra controls"), features, Screen.EXTRAS, "ярлыки контакты погода шаги часы громкость яркость weather steps clock shortcuts contacts volume brightness"),
        SearchItem(tr("Сводка", "Brief"), features, Screen.EXTRAS, "часы дата шаги погода страницы clock date steps weather pages"),
        SearchItem(tr("Значок приложения", "App icon"), tr("О приложении", "About"), Screen.LAUNCHER, "скрыть значок рабочий стол лаунчер плитка hide icon home screen launcher tile"),
        SearchItem(tr("Разрешения", "Permissions"), features, Screen.PERMISSIONS, "доступ специальные возможности запрещено accessibility restricted settings permission"),
        SearchItem(tr("Не выгружать остров", "Keep the island running"), features, Screen.KEEPALIVE, "фон перезапуск остановка батарея background restart crash battery"),
        SearchItem(tr("Банки", "Banks"), features, Screen.BANKS, "банк не открывается bank blocked accessibility"),
        SearchItem(tr("Диагностика оплаты", "Payment diagnostics"), diagnostics, Screen.PAYDIAG, "NFC оплата перевод Т-Банк Belkart payment transfer"),
    )
}
