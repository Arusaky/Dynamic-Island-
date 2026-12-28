package com.akira.island.ui.screens

import com.akira.island.data.NewFeature
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.akira.island.core.IslandBus
import com.akira.island.core.tr
import com.akira.island.data.ExtrasRepo
import com.akira.island.data.SettingsRepo
import com.akira.island.service.VoiceMeter
import com.akira.island.service.VoiceStatus
import com.akira.island.ui.*

@Composable
internal fun VocalSettings() {
    val context = LocalContext.current
    val x by ExtrasRepo.state.collectAsState()
    val status by VoiceMeter.status.collectAsState()
    var rejected by remember { mutableStateOf(false) }
    fun enable(granted: Boolean) {
        rejected = !granted
        if (granted) {
            SettingsRepo.update { copy(fxEqualizer = true) }
            ExtrasRepo.update { copy(followVocals = true) }
        }
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { enable(it) }
    GroupToggle(Pos.Middle, Icons.Rounded.GraphicEq, "Follow Vocals",
        tr("Полоски реагируют на частоты голоса в общем звуке телефона. Android запросит доступ к микрофону. Приложение использует только спектр воспроизведения. Звук не сохраняется.",
            "Bars react to vocal frequencies in the phone’s output mix. Android asks for microphone permission. Only the playback spectrum is used. No audio is saved."),
        x.followVocals, color = Tile.Teal, badge = tr("Экспериментально", "Experimental"),
        newFeature = NewFeature.FOLLOW_VOCALS) { checked ->
        when {
            !checked -> ExtrasRepo.update { copy(followVocals = false) }
            context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED -> enable(true)
            else -> request.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    if (rejected) SettingsHint(tr("Доступ к аудио не выдан. Режим выключен.", "Audio permission denied. Mode is off."))
    if (x.followVocals) {
        GroupSlider(Pos.Middle, null, tr("Чувствительность", "Sensitivity"),
            x.vocalSensitivity.toFloat(), 0f..100f, "${x.vocalSensitivity}%", newFeature = NewFeature.VOCAL_SENSITIVITY, color = Tile.Pink) { value ->
            ExtrasRepo.update { copy(vocalSensitivity = value.toInt()) }
        }
        SettingsHint(when {
            !SettingsRepo.state.collectAsState().value.fxEqualizer -> tr("Чтобы полоски двигались, включите «Живой эквалайзер».", "Turn on Live equalizer to animate bars.")
            IslandBus.powerSave.collectAsState().value -> tr("Пауза для экономии заряда", "Paused for battery saver")
            status == VoiceStatus.DENIED -> tr("Доступ отозван. Включите режим заново.", "Permission lost. Toggle the mode again.")
            status == VoiceStatus.UNSUPPORTED -> tr("Телефон не даёт прочитать спектр. Работает обычный эквалайзер.", "Playback spectrum unavailable. Using the normal equalizer.")
            status == VoiceStatus.SILENT -> tr("Нет сигнала. Попробуйте другой плеер.", "No signal. Try another player.")
            status == VoiceStatus.ACTIVE -> tr("Спектр доступен", "Playback spectrum available")
            else -> tr("Запустите музыку и посмотрите на настоящий остров. Вверху показан пример.",
                "Start playing music and look at the island. The preview is simulated.")
        })
    }
}
