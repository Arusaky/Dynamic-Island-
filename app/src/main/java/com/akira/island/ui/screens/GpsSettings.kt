package com.akira.island.ui.screens

import com.akira.island.data.NewFeature
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.akira.island.core.IslandBus
import com.akira.island.core.tr
import com.akira.island.data.SettingsRepo
import com.akira.island.service.GpsIndicatorService
import com.akira.island.service.GpsStatus
import com.akira.island.ui.*

@Composable
internal fun GpsSettings() {
    val context = LocalContext.current
    val current by GpsIndicatorService.status.collectAsState()
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        GpsIndicatorService.start(context)
    }
    GroupToggle(Pos.Single, Icons.Rounded.MyLocation, tr("Индикатор GPS", "GPS indicator"),
        tr("Синяя точка при работе спутникового GPS. Android требует точную геолокацию и служебное уведомление. Остров не получает координаты.",
            "Blue dot while satellite GPS is active. Android requires precise location and a service notification. No coordinates are requested."),
        GpsIndicatorService.running(current), newFeature = NewFeature.GPS, color = Tile.Blue) { on ->
        when {
            !on -> GpsIndicatorService.stop(context)
            !IslandBus.serviceRunning.value || !SettingsRepo.current.enabled -> GpsIndicatorService.status.value = GpsStatus.NO_SERVICE
            GpsIndicatorService.precise(context) -> GpsIndicatorService.start(context)
            else -> request.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        }
    }
    val message = when (current) {
        GpsStatus.IDLE -> tr("Ожидание GPS. Запустите навигацию в картах.", "Waiting for GPS. Start navigation in Maps.")
        GpsStatus.ACTIVE -> tr("Спутниковый GPS активен", "Satellite GPS is active")
        GpsStatus.NO_ACCESS -> tr("Нужен точный доступ при использовании. Индикатор выключен.", "Precise access while in use is required. Indicator off.")
        GpsStatus.DISABLED -> tr("Включите геолокацию телефона и повторите.", "Turn on device location and try again.")
        GpsStatus.NO_SERVICE -> tr("Сначала включите остров.", "Enable the island first.")
        GpsStatus.UNAVAILABLE -> tr("Телефон не предоставил данные GPS.", "GPS status is unavailable.")
        else -> null
    }
    if (message != null) SettingsHint(message)
}
