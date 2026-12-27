package com.akira.island.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.GnssStatus
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.content.ContextCompat
import com.akira.island.R
import com.akira.island.core.IslandBus
import com.akira.island.core.tr
import com.akira.island.data.SettingsRepo
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal enum class GpsStatus { OFF, STARTING, IDLE, ACTIVE, NO_ACCESS, DISABLED, NO_SERVICE, UNAVAILABLE }

/** Status only. No getLastKnownLocation, location updates, coordinates or attribution to other apps. */
class GpsIndicatorService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var registered = false
    private var receiverRegistered = false
    private val manager by lazy { getSystemService(LocationManager::class.java) }

    private val listener = object : GnssStatus.Callback() {
        override fun onStarted() { if (registered) status.value = GpsStatus.ACTIVE }
        override fun onStopped() { if (registered) status.value = GpsStatus.IDLE }
        override fun onSatelliteStatusChanged(value: GnssStatus) {
            // Registration may occur in the middle of a navigation session.
            if (registered) status.value = GpsStatus.ACTIVE
        }
    }

    private val providers = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (!providerOn(context)) finish(GpsStatus.DISABLED)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("MissingPermission") // Both start and registration recheck precise access.
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP || status.value == GpsStatus.OFF) {
            finish(GpsStatus.OFF)
            return START_NOT_STICKY
        }
        if (registered) return START_NOT_STICKY
        try {
            if (!precise(this)) {
                finish(GpsStatus.NO_ACCESS)
                return START_NOT_STICKY
            }
            if (Build.VERSION.SDK_INT >= 29) startForeground(ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            else startForeground(ID, notification())
            ContextCompat.registerReceiver(this, providers, IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION),
                ContextCompat.RECEIVER_NOT_EXPORTED)
            receiverRegistered = true
            if (!providerOn(this)) {
                finish(GpsStatus.DISABLED)
                return START_NOT_STICKY
            }
            @Suppress("DEPRECATION")
            registered = if (Build.VERSION.SDK_INT >= 30) manager.registerGnssStatusCallback(mainExecutor, listener)
                else manager.registerGnssStatusCallback(listener, Handler(Looper.getMainLooper()))
            if (!registered) {
                finish(GpsStatus.UNAVAILABLE)
                return START_NOT_STICKY
            }
            status.value = GpsStatus.IDLE
            scope.launch {
                combine(SettingsRepo.state, IslandBus.serviceRunning) { s, running -> s.enabled && running }
                    .first { !it }
                finish(GpsStatus.OFF)
            }
        } catch (_: SecurityException) {
            finish(GpsStatus.NO_ACCESS)
        } catch (_: RuntimeException) {
            finish(GpsStatus.UNAVAILABLE)
        }
        return START_NOT_STICKY
    }

    private fun finish(result: GpsStatus) {
        release()
        status.value = result
        stopSelf()
    }

    private fun release() {
        if (registered) runCatching { manager.unregisterGnssStatusCallback(listener) }
        registered = false
        if (receiverRegistered) runCatching { unregisterReceiver(providers) }
        receiverRegistered = false
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onDestroy() {
        scope.cancel()
        release()
        if (running(status.value)) status.value = GpsStatus.OFF
        super.onDestroy()
    }

    private fun notification(): Notification {
        val label = tr("Индикатор GPS", "GPS indicator")
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, label, NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
        val stop = PendingIntent.getService(this, ID, Intent(this, GpsIndicatorService::class.java).setAction(STOP),
            PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_tab_island)
            .setContentTitle(label).setOngoing(true).setShowWhen(false)
            .setContentText(tr("Остров следит за состоянием GPS без координат", "Watching GPS activity without coordinates"))
            .addAction(Notification.Action.Builder(null, tr("Выключить", "Stop"), stop).build())
            .setCategory(Notification.CATEGORY_SERVICE).build()
    }

    companion object {
        private const val CHANNEL = "island.gps.activity"
        private const val ID = 180457
        private const val STOP = "com.akira.island.STOP_GPS_INDICATOR"
        internal val status = MutableStateFlow(GpsStatus.OFF)
        internal fun running(value: GpsStatus) =
            value == GpsStatus.STARTING || value == GpsStatus.ACTIVE || value == GpsStatus.IDLE
        internal fun precise(c: Context) =
            c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        private fun providerOn(c: Context) = runCatching {
            c.getSystemService(LocationManager::class.java).isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)

        // Start only from the visible settings screen. Never from boot, restored data or the overlay.
        internal fun start(c: Context) {
            status.value = when {
                !IslandBus.serviceRunning.value || !SettingsRepo.current.enabled -> GpsStatus.NO_SERVICE
                !precise(c) -> GpsStatus.NO_ACCESS
                !providerOn(c) -> GpsStatus.DISABLED
                else -> GpsStatus.STARTING
            }
            if (status.value == GpsStatus.STARTING) {
                runCatching { c.startForegroundService(Intent(c, GpsIndicatorService::class.java)) }
                    .onFailure { status.value = GpsStatus.UNAVAILABLE }
            }
        }

        internal fun stop(c: Context) {
            status.value = GpsStatus.OFF
            c.stopService(Intent(c, GpsIndicatorService::class.java))
        }
    }
}
