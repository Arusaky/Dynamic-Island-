package com.akira.island.ui.screens

import com.akira.island.data.NewFeature
import android.app.AlarmManager
import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.akira.island.core.*
import com.akira.island.data.*
import com.akira.island.service.TimerNotification
import com.akira.island.ui.*

@Composable
internal fun LocalTimerOptions(s: IslandSettings) {
    val context = LocalContext.current
    val notifications = TimerNotification.available(context)
    val request = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted -> SettingsRepo.update { copy(timerNotification = granted) } }
    Group {
        GroupToggle(Pos.Single, Icons.Rounded.Notifications, tr("Таймер на экране блокировки", "Lock screen timer"),
            if (notifications) tr("Только ближайший, без названия. Видимость задаёт Android.",
                "Next timer only, without the name. Android controls visibility.")
            else tr("Уведомления недоступны. Сигнал работает отдельно.", "Notifications unavailable. Alarms work independently."),
            s.timerNotification, newFeature = NewFeature.TIMER_NOTIFICATION, color = Tile.Time) { v ->
            if (v && Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(
                    android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                request.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            } else SettingsRepo.update { copy(timerNotification = v) }
        }
    }
    val exact by IslandTimers.exact.collectAsState()
    val allowed = Build.VERSION.SDK_INT < 31 || runCatching {
        context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
    }.getOrDefault(false)
    if (!exact || !allowed) SettingsHint(tr("Без разрешения на точные сигналы таймер может сработать позже в режиме сна.",
        "Without exact alarm access, alerts may be delayed during sleep."))
}
