package com.akira.island.ui.screens

import com.akira.island.data.NewFeature
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.akira.island.core.tr
import com.akira.island.data.BriefClockStyle
import com.akira.island.data.ContactShortcut
import com.akira.island.data.ExtrasRepo
import com.akira.island.service.WeatherCity
import com.akira.island.service.WeatherRepo
import com.akira.island.ui.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ExtrasScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val s by ExtrasRepo.state.collectAsState()
    val scope = rememberCoroutineScope()
    var pickVpn by remember { mutableStateOf(false) }
    var pickApps by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var cities by remember { mutableStateOf<List<WeatherCity>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var clockStyle by remember { mutableStateOf(false) }
    val stepPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        ExtrasRepo.update { copy(steps = granted) }
    }
    val contact = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri != null && uri.scheme == "content" && uri.authority == "com.android.contacts") {
            val name = runCatching {
                context.contentResolver.query(uri, arrayOf("display_name"), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull() ?: tr("Контакт", "Contact")
            ExtrasRepo.update { copy(contacts = (contacts.filter { it.uri != uri.toString() } + ContactShortcut(name, uri.toString())).takeLast(6)) }
        }
    }
    Page(tr("Дополнительная панель", "Extra controls"), onBack) {
        GroupToggle(Pos.Single, Icons.Rounded.Dashboard, tr("Сводка", "Brief"),
            tr("Часы, шаги и погода на трёх страницах раскрытого пустого острова", "Clock, steps and weather on three pages of the expanded idle island"),
            s.briefEnabled, newFeature = NewFeature.BRIEF_GESTURES, color = Tile.Purple) { ExtrasRepo.update { copy(briefEnabled = it) } }
        if (s.briefEnabled) {
            GroupItem(Pos.Single, Icons.Rounded.Schedule, tr("Стиль часов", "Clock style"), s.briefClockStyle.title,
                color = Tile.Purple, onClick = { clockStyle = true })
            SettingsHint(tr("Листайте сводку вверх и вниз. Нажмите на часы, чтобы сменить их вид. Для шагов включите шагомер, для погоды выберите город. Шаги, погода и ярлыки скрыты до разблокировки.",
                "Swipe up or down through Brief. Tap the clock to change its style. Enable the step counter and select a city for weather. Steps, weather and shortcuts are hidden until unlocked."))
        }
        GroupToggle(Pos.Single, Icons.Rounded.Tune, tr("Элементы управления", "Controls"),
            tr("Громкость, яркость и журнал звонков в раскрытом пустом острове", "Volume, brightness and call history in the expanded idle island"), s.controls, color = Tile.Indigo) {
            ExtrasRepo.update { copy(controls = it) }
        }
        if (!s.briefEnabled) GroupToggle(Pos.Single, Icons.Rounded.Schedule, tr("Аналоговые часы", "Analog clock"),
            tr("Циферблат в раскрытом пустом острове", "Clock face in the expanded idle island"), s.analogClock, color = Tile.Purple) { ExtrasRepo.update { copy(analogClock = it) } }
        GroupToggle(Pos.Single, Icons.Rounded.DirectionsWalk, tr("Шагомер", "Step counter"),
            tr("Шаги за день с момента включения; нужен датчик шагов", "Daily steps since enabling; requires a step sensor"), s.steps, color = Tile.Green) { enabled ->
            val sensor = context.getSystemService(android.hardware.SensorManager::class.java)?.getDefaultSensor(android.hardware.Sensor.TYPE_STEP_COUNTER)
            if (enabled && sensor == null) error = tr("На устройстве нет датчика шагов", "This device has no step sensor")
            else if (enabled && android.os.Build.VERSION.SDK_INT >= 29) stepPermission.launch(android.Manifest.permission.ACTIVITY_RECOGNITION)
            else ExtrasRepo.update { copy(steps = enabled) }
        }
        SectionHeader(tr("Быстрый доступ", "Shortcuts"))
        Group {
            GroupItem(Pos.First, Icons.Rounded.Apps, tr("Выбрать приложения", "Choose apps"), tr("До шести приложений", "Up to six apps"),
                color = Tile.Purple, onClick = { pickApps = true })
            s.apps.forEach { pkg ->
                val visual = com.akira.island.island.rememberAppShortcut(pkg)
                SelectedShortcutRow(visual.label, visual.icon, null) { ExtrasRepo.update { copy(apps = this.apps - pkg) } }
            }
            GroupItem(Pos.Middle, Icons.Rounded.Apps, tr("Кнопка VPN", "VPN shortcut"),
                if (s.vpnPackage.isBlank()) tr("Открыть выбранное приложение", "Open a chosen app")
                else com.akira.island.island.rememberAppShortcut(s.vpnPackage).label,
                color = Tile.Teal, newFeature = NewFeature.VPN_SHORTCUT, onClick = { pickVpn = true })
            if (s.vpnPackage.isNotBlank()) GroupToggle(Pos.Middle, Icons.Rounded.VpnKey,
                tr("Управлять VPN", "Control VPN"),
                tr("Использовать кнопку из уведомления VPN. Если её нет, откроется приложение.",
                    "Use the VPN notification action when available, otherwise open its app."), s.vpnAction, newFeature = NewFeature.VPN_ACTION, color = Tile.Teal) {
                ExtrasRepo.update { copy(vpnAction = it) }
            }
            GroupItem(Pos.Middle, Icons.Rounded.PersonAdd, tr("Добавить контакт", "Add contact"), tr("Открывает карточку контакта; до шести", "Opens the contact card; up to six"), color = Tile.Green, onClick = { runCatching { contact.launch(null) }.onFailure { error = tr("Не удалось открыть контакты", "Could not open contacts") } })
            s.contacts.forEach { c ->
                SelectedShortcutRow(c.name, null, c.name) { ExtrasRepo.update { copy(contacts = contacts - c) } }
            }
            GroupItem(Pos.Last, Icons.Rounded.Info, tr("Ваши ярлыки", "Your shortcuts"),
                tr("Приложения и контакты доступны после раскрытия пустого острова. Контакты скрыты на экране блокировки.", "Apps and contacts appear in the expanded idle island. Contacts are hidden on the lock screen."))
        }
        SectionHeader(tr("Погода", "Weather"))
        GroupToggle(Pos.Single, Icons.Rounded.Cloud, tr("Температура в °F", "Temperature in °F"),
            if (s.fahrenheit) "°F" else "°C", s.fahrenheit, newFeature = NewFeature.FAHRENHEIT, color = Tile.Teal) {
            ExtrasRepo.update { copy(fahrenheit = it) }
        }
        GroupToggle(Pos.Single, Icons.Rounded.Cloud, if (s.briefEnabled) tr("Погода в сводке", "Weather in Brief") else tr("Погода в меню острова", "Weather in the island menu"),
            s.weatherCity.ifBlank { tr("Сначала выберите город", "Choose a city first") }, s.weatherEnabled, color = Tile.Teal) {
            ExtrasRepo.update { copy(weatherEnabled = it && weatherCity.isNotBlank()) }
        }
        if (s.weatherEnabled) GroupToggle(Pos.Single, Icons.Rounded.Cloud,
            tr("Температура в капсуле", "Temperature in the capsule"),
            tr("Когда остров свободен. Скорость сети имеет приоритет.", "When idle. Network speed takes priority."),
            s.compactWeather, newFeature = NewFeature.COMPACT_WEATHER, color = Tile.Teal) { ExtrasRepo.update { copy(compactWeather = it) } }
        OutlinedTextField(query, { query = it.take(100) }, label = { Text(tr("Город", "City")) }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
        TextButton(enabled = !busy && query.trim().length >= 2, onClick = {
            scope.launch {
                busy = true; error = null
                try {
                    cities = WeatherRepo.cities(query)
                    if (cities.isEmpty()) error = tr("Город не найден", "City not found")
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { error = tr("Не удалось найти город. Проверьте подключение.", "City search failed. Check your connection.") }
                finally { busy = false }
            }
        }) { Text(if (busy) tr("Поиск…", "Searching…") else tr("Найти город", "Find city")) }
        error?.let { Text(it, color = Ui.Sub) }
        cities.forEach { city ->
            TextButton(onClick = {
                ExtrasRepo.update { copy(weatherCity = city.name, latitude = city.latitude, longitude = city.longitude, weatherEnabled = true) }
                cities = emptyList()
            }) { Text(city.name) }
        }
        Text(tr("Прогноз Open-Meteo (CC BY 4.0). Выбранный город и координаты отправляются Open-Meteo. Обновление раз в 15 минут при включённом экране; геолокация не запрашивается.",
            "Forecast by Open-Meteo (CC BY 4.0). Your selected city and coordinates are sent to Open-Meteo. Refreshes every 15 minutes while the screen is on; no location permission is requested."), color = Ui.Sub, modifier = Modifier.padding(vertical = 12.dp))
    }
    if (clockStyle) ChoiceDialog(tr("Стиль часов", "Clock style"), BriefClockStyle.entries.toList(), s.briefClockStyle,
        { it.title }, { style -> ExtrasRepo.update { copy(briefClockStyle = style) } }) { clockStyle = false }
    if (pickVpn) AppPicker(
        tr("Приложение VPN", "VPN app"), setOf(s.vpnPackage).filter { it.isNotBlank() }.toSet(),
        onDismiss = { pickVpn = false },
        onApply = { packages ->
            ExtrasRepo.update { copy(vpnPackage = packages.singleOrNull().orEmpty(), vpnAction = false) }
            pickVpn = false
        }, limit = 1,
    )
    if (pickApps) AppPicker(
        tr("Выберите до шести приложений", "Choose up to six apps"), s.apps.toSet(),
        onDismiss = { pickApps = false },
        onApply = { selected ->
            ExtrasRepo.update { copy(apps = selected.toList()) }
            pickApps = false
        },
        limit = 6,
    )
}
