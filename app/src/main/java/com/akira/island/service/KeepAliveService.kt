package com.akira.island.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import android.provider.Settings
import com.akira.island.core.IslandBus
import com.akira.island.R
import com.akira.island.core.tr
import com.akira.island.data.SettingsRepo
import com.akira.island.data.LauncherVisibility
import com.akira.island.ui.Perms

/**
 * «Не выгружать остров»: служба на переднем плане с тихим уведомлением. Процесс с такой службой Android
 * не закрывает вместе с приложением, когда его смахивают из недавних, — остров остаётся на экране.
 * Поддерживает foreground-уведомление и проверяет подключение слушателя только при включённом экране.
 */
class KeepAliveService : Service() {
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main.immediate)
    private var statusUpdates: kotlinx.coroutines.Job? = null
    private var maintenance: kotlinx.coroutines.Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        SettingsRepo.init(this)
        // Запущенная через startForegroundService служба обязана выйти на передний план, даже если её уже выключили:
        // иначе Android закрывает приложение с ошибкой. Поэтому сначала выходим, потом при необходимости уходим
        val shown = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(ID, notification())
            }
        }.isSuccess
        if (!shown || !SettingsRepo.current.keepAlive || !SettingsRepo.current.enabled) {
            stopSelf()
            return START_NOT_STICKY
        }
        running = true
        statusUpdates?.cancel()
        statusUpdates = scope.launch {
            IslandBus.serviceRunning.collectLatest { attached ->
                if (!attached) delay(3_000) // tolerate a short rebind without flashing a warning
                if (running && (Build.VERSION.SDK_INT < 33 ||
                        checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                        android.content.pm.PackageManager.PERMISSION_GRANTED)) runCatching {
                    getSystemService(NotificationManager::class.java)?.notify(ID, notification())
                }
            }
        }
        maintenance?.cancel()
        maintenance = scope.launch {
            IslandBus.screenOn.collectLatest { screenOn ->
                if (screenOn) while (SettingsRepo.current.keepAlive && SettingsRepo.current.enabled) {
                    if (Perms.notifications(this@KeepAliveService) && !NotifListener.isConnected) {
                        NotifListener.requestReconnect(this@KeepAliveService)
                    }
                    delay(60_000)
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        scope.cancel()
        super.onDestroy()
    }

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java)?.createNotificationChannel(
            NotificationChannel(CHANNEL, tr("Работа острова", "Island running"), NotificationManager.IMPORTANCE_MIN).apply {
                description = tr("Не даёт Android закрыть остров, когда его смахивают из недавних",
                    "Keeps Android from closing the island when it's swiped away from recent apps")
                setShowBadge(false)
            },
        )
        // Нажатие открывает настройки острова
        val open = PendingIntent.getActivity(this, 0, LauncherVisibility.settingsIntent(this), PendingIntent.FLAG_IMMUTABLE)
        val restore = PendingIntent.getActivity(this, 1,
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
        val attached = IslandBus.serviceRunning.value
        return Notification.Builder(this, CHANNEL)
            .setOnlyAlertOnce(true)
            .setSmallIcon(R.drawable.ic_tab_island)
            .setContentTitle(if (attached) tr("Остров работает", "The island is running")
                else tr("Остров подключается", "Connecting the island"))
            .setContentText(if (attached) tr("Уведомление не даёт системе закрыть остров", "This notification keeps the system from closing the island")
                else tr("Если остров не появился, нажмите «Восстановить остров»", "If the island stays hidden, tap Restore island"))
            .setContentIntent(open)
            .addAction(Notification.Action.Builder(null,
                tr("Восстановить остров", "Restore island"), restore).build())
            .setOngoing(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()
    }

    companion object {
        @Volatile private var running = false
        private var lastRequest: Long? = null

        internal fun recoverIfNeeded(context: Context) {
            val s = SettingsRepo.current
            if (running || !s.enabled || !s.keepAlive || !IslandBus.screenOn.value) return
            val elapsed = lastRequest?.let { android.os.SystemClock.elapsedRealtime() - it }
            if (elapsed == null || elapsed >= 60_000L) sync(context)
        }

        private const val ID = 7
        private const val CHANNEL = "keep_alive"

        /**
         * Запустить или остановить по настройке. Служба нужна, только пока включён сам остров (спец. возможности).
         * Из фона Android 12+ может её не запустить — тогда она запустится, когда откроют приложение.
         */
        fun sync(context: Context) {
            val intent = Intent(context, KeepAliveService::class.java)
            if (SettingsRepo.current.keepAlive && SettingsRepo.current.enabled && Perms.accessibility(context)) {
                lastRequest = android.os.SystemClock.elapsedRealtime()
                runCatching { context.startForegroundService(intent) }
            } else {
                context.stopService(intent)
            }
        }
    }
}
