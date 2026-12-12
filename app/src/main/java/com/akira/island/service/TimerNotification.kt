package com.akira.island.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.SystemClock
import com.akira.island.R
import com.akira.island.core.TimerState
import com.akira.island.core.tr

/** One silent projection, never a copy of a notification from another application. */
internal object TimerNotification {
    private const val CHANNEL = "island_timers"
    private const val ID = 0x746d

    fun available(context: Context): Boolean = runCatching {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }.getOrDefault(false)

    fun show(context: Context, t: TimerState?) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            if (t == null || !available(context)) {
                manager.cancel(ID)
                return
            }
            manager.createNotificationChannel(NotificationChannel(CHANNEL,
                tr("Таймеры острова", "Island timers"), NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false)
                setSound(null, null)
            })
            val title = when {
                t.ringing -> tr("Время вышло", "Time’s up")
                t.paused -> tr("Таймер на паузе", "Timer paused")
                else -> tr("Таймер", "Timer")
            }
            fun builder() = Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_tab_island).setContentTitle(title)
                .setCategory(Notification.CATEGORY_ALARM).setOnlyAlertOnce(true)
                .setOngoing(true).setShowWhen(!t.paused && !t.ringing)
                .setUsesChronometer(!t.paused && !t.ringing).setChronometerCountDown(true)
                .setWhen(System.currentTimeMillis() + t.left(SystemClock.elapsedRealtime()))
            val public = builder().setVisibility(Notification.VISIBILITY_PUBLIC).build()
            manager.notify(ID, builder().setVisibility(Notification.VISIBILITY_PRIVATE).setPublicVersion(public).build())
        }
    }
}
