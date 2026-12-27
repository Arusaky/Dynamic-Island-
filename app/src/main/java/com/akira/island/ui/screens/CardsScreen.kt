package com.akira.island.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardVoice
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.akira.island.R
import com.akira.island.ui.GroupSlider
import com.akira.island.core.tr
import com.akira.island.island.NetworkRateExample
import com.akira.island.data.IslandSettings
import com.akira.island.data.NewFeature
import com.akira.island.data.ExtrasRepo
import com.akira.island.data.SettingsRepo
import com.akira.island.ui.AppPicker
import com.akira.island.ui.Group
import com.akira.island.ui.GroupItem
import com.akira.island.ui.GroupToggle
import com.akira.island.ui.IconAction
import com.akira.island.ui.Page
import com.akira.island.ui.Pos
import com.akira.island.ui.SettingsDisclosure
import com.akira.island.ui.SectionHeader
import com.akira.island.ui.Tile
import com.akira.island.ui.settingsStrings

/** «Динамические карточки»: что остров показывает, пока это идёт, — по разделам. */
@Composable
fun CardsScreen(onBack: () -> Unit, onInstruction: () -> Unit, onExamples: () -> Unit) {
    val strings = settingsStrings()
    val s by SettingsRepo.state.collectAsState()
    val extras by ExtrasRepo.state.collectAsState()
    var pickMediaApps by rememberSaveable { mutableStateOf(false) }
    fun set(block: IslandSettings.() -> IslandSettings) = SettingsRepo.update(block)

    Page(strings.getString(R.string.cards_title), onBack,
        action = { IconAction(Icons.Outlined.Info, strings.getString(R.string.cards_help), onInstruction) }) {
        SectionHeader(strings.getString(R.string.cards_media_section), topSpace = 0.dp)
        Group {
            GroupToggle(Pos.First, Icons.Outlined.MusicNote, strings.getString(R.string.cards_media),
                strings.getString(R.string.cards_media_hint),
                s.cardMedia, color = Tile.Music, newFeatures = if (s.cardMedia) emptySet() else setOf(NewFeature.MEDIA_FILTER),
            ) { set { copy(cardMedia = it) } }
            SettingsDisclosure(s.cardMedia, s.reduceEffects) {
                GroupSlider(Pos.Middle, null, tr("Скрывать на паузе через", "Hide when paused after"),
                    s.pausedPlayerSeconds.toFloat(), 5f..300f, s.pausedPlayerSeconds.toString() + tr(" с", " s"),
                    steps = 58, color = Tile.Music) { value -> set { copy(pausedPlayerSeconds = Math.round(value)) } }
                GroupToggle(Pos.Middle, Icons.Outlined.Widgets, strings.getString(R.string.cards_filter),
                    null, s.mediaOnlySelectedApps, color = Tile.Music, newFeature = NewFeature.MEDIA_FILTER) {
                    set { copy(mediaOnlySelectedApps = it) }
                }
                SettingsDisclosure(s.mediaOnlySelectedApps, s.reduceEffects) {
                    GroupItem(Pos.Middle, Icons.Rounded.Apps,
                        strings.getString(R.string.cards_media_apps),
                        strings.getString(R.string.cards_media_selected, s.mediaAllowedApps.size), color = Tile.Music, onClick = {
                            SettingsRepo.featureDiscovery.acknowledge(NewFeature.MEDIA_FILTER)
                            pickMediaApps = true
                        }) { Arrow() }
                }
            }
            GroupToggle(Pos.Last, Icons.Outlined.Call, strings.getString(R.string.cards_calls),
                strings.getString(R.string.cards_calls_hint),
                s.cardCall, color = Tile.Music) { set { copy(cardCall = it) } }
        }

        SectionHeader(strings.getString(R.string.cards_time_section))
        Group {
            GroupToggle(Pos.First, Icons.Outlined.HourglassEmpty, strings.getString(R.string.cards_timer),
                strings.getString(R.string.cards_timer_hint),
                s.cardTimer, color = Tile.Time) { set { copy(cardTimer = it) } }
            GroupToggle(Pos.Middle, Icons.Outlined.Pause, strings.getString(R.string.cards_clock_buttons),
                strings.getString(R.string.cards_clock_buttons_hint),
                s.clockAutoTap, color = Tile.Time) { set { copy(clockAutoTap = it) } }
            GroupToggle(Pos.Middle, Icons.Outlined.KeyboardVoice, strings.getString(R.string.cards_assistant),
                null, s.timerFromAssistant, color = Tile.Time) { set { copy(timerFromAssistant = it) } }
            GroupToggle(if (s.cardAlarm) Pos.Middle else Pos.Last, Icons.Outlined.Alarm, strings.getString(R.string.cards_alarm),
                strings.getString(R.string.cards_alarm_hint, s.alarmLeadHours),
                s.cardAlarm, color = Tile.Time) { set { copy(cardAlarm = it) } }
            SettingsDisclosure(s.cardAlarm, s.reduceEffects) {
                GroupSlider(Pos.Middle, null, tr("До звонка", "Alarm lead time"),
                    s.alarmLeadHours.toFloat(), 1f..24f, s.alarmLeadHours.toString() + tr(" ч", " h"),
                    steps = 22, color = Tile.Time) { value -> set { copy(alarmLeadHours = Math.round(value)) } }
                GroupSlider(Pos.Middle, null, tr("Скрывать значок через", "Hide alarm icon after"),
                    extras.alarmIconSeconds.toFloat(), 0f..300f,
                    if (extras.alarmIconSeconds == 0) tr("Не скрывать", "Keep visible") else extras.alarmIconSeconds.toString() + tr(" с", " s"),
                    steps = 59, color = Tile.Time) { v -> ExtrasRepo.update { copy(alarmIconSeconds = Math.round(v)) } }
                GroupSlider(Pos.Last, null, tr("Поправка времени на острове", "Island alarm offset"),
                    s.alarmDisplayOffset.toFloat(), -120f..120f,
                    (if (s.alarmDisplayOffset > 0) "+" else "") + s.alarmDisplayOffset + tr(" мин", " min"),
                    steps = 15, color = Tile.Time) { v -> set { copy(alarmDisplayOffset = Math.round(v)) } }
            }
        }

        LocalTimerOptions(s)

        SectionHeader(strings.getString(R.string.cards_device_section))
        Group {
            GroupToggle(Pos.First, Icons.Outlined.FlashlightOn, strings.getString(R.string.cards_flashlight),
                null, s.cardTorch, color = Tile.Device) { set { copy(cardTorch = it) } }
            GroupToggle(Pos.Middle, Icons.Outlined.RadioButtonChecked, strings.getString(R.string.cards_recording),
                strings.getString(R.string.cards_recording_hint),
                s.cardRecording, color = Tile.Device) { set { copy(cardRecording = it) } }
            GroupToggle(Pos.Middle, Icons.Rounded.OfflineBolt, strings.getString(R.string.cards_charging),
                null, s.cardCharging, color = Tile.Battery) { set { copy(cardCharging = it) } }
            SettingsDisclosure(s.cardCharging, s.reduceEffects) {
                GroupToggle(Pos.Middle, Icons.Rounded.BatteryChargingFull, strings.getString(R.string.cards_charging_brief),
                    strings.getString(R.string.cards_charging_brief_hint),
                    s.chargingBrief, color = Tile.Battery) { set { copy(chargingBrief = it) } }
            }
            GroupToggle(Pos.Last, Icons.Rounded.BatteryChargingFull, strings.getString(R.string.cards_percent_only),
                strings.getString(R.string.cards_percent_only_hint),
                s.batteryPercentOnly, color = Tile.Battery) { set { copy(batteryPercentOnly = it) } }
        }

        SectionHeader(strings.getString(R.string.cards_network_section))
        Group {
            GroupToggle(Pos.First, Icons.Rounded.Downloading, strings.getString(R.string.cards_progress),
                strings.getString(R.string.cards_progress_hint),
                s.cardProgress, color = Tile.Teal) { set { copy(cardProgress = it) } }
            SettingsDisclosure(s.cardProgress, s.reduceEffects) {
                GroupToggle(Pos.Middle, Icons.Rounded.Speed, strings.getString(R.string.cards_network),
                    strings.getString(R.string.cards_network_hint),
                    s.showNetworkRate, color = Tile.Teal) { set { copy(showNetworkRate = it) } }
                SettingsDisclosure(s.showNetworkRate, s.reduceEffects) { NetworkRateExample() }
            }
            GroupToggle(Pos.Last, Icons.Rounded.Speed, strings.getString(R.string.cards_idle_rate),
                strings.getString(R.string.cards_idle_rate_hint),
                s.idleNetworkRate, color = Tile.Teal, newFeature = NewFeature.IDLE_NETWORK_RATE) { set { copy(idleNetworkRate = it) } }
        }

        IntegrationOptions(s, onExamples)

        SectionHeader(strings.getString(R.string.cards_travel_section))
        Group {
            GroupToggle(if (s.cardLive) Pos.First else Pos.Single, Icons.Rounded.Navigation,
                strings.getString(R.string.cards_travel),
                strings.getString(R.string.cards_travel_hint),
                s.cardLive, color = Tile.Teal) { set { copy(cardLive = it) } }
            SettingsDisclosure(s.cardLive, s.reduceEffects) {
                GroupToggle(Pos.Last, Icons.Rounded.AutoAwesome, strings.getString(R.string.cards_live_banner),
                    null, s.liveBanner, color = Tile.Teal) { set { copy(liveBanner = it) } }
            }
        }

        SectionHeader(strings.getString(R.string.cards_surprises))
        GroupToggle(Pos.Single, Icons.Rounded.AutoAwesome, strings.getString(R.string.cards_easter_eggs),
            strings.getString(R.string.cards_easter_eggs_hint),
            s.easterEggs, color = Tile.Red) { set { copy(easterEggs = it) } }
    }
    if (pickMediaApps) AppPicker(
        strings.getString(R.string.cards_media_apps), s.mediaAllowedApps,
        onDismiss = { pickMediaApps = false },
        onApply = { selected ->
            set { copy(mediaAllowedApps = selected) }
            pickMediaApps = false
        },
    )
}
