package com.akira.island.service

import android.app.KeyguardManager
import android.app.Notification
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.SourceAction
import com.akira.island.data.AppRule
import com.akira.island.data.SettingsRepo

internal object SourceActions {
    private var last: SourceAction? = null
    private var lastAt = 0L

    fun eligible(sbn: StatusBarNotification): Boolean = sbn.user == Process.myUserHandle() &&
        sbn.notification.visibility != Notification.VISIBILITY_SECRET &&
        sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 &&
        SettingsRepo.current.msgAppRules[sbn.packageName] != AppRule.NEVER

    fun ticket(sbn: StatusBarNotification, instance: Long): SourceAction? {
        // Older SDKs cannot publicly distinguish an Activity from a service/broadcast.
        if (Build.VERSION.SDK_INT < 31 || !eligible(sbn)) return null
        val pi = sbn.notification.contentIntent ?: return null
        if (!pi.isActivity || pi.creatorPackage != sbn.packageName || pi.creatorUserHandle != sbn.user) return null
        return SourceAction(sbn.key, sbn.packageName, instance, sbn.postTime)
    }

    @Synchronized fun open(service: NotifListener, action: SourceAction): Boolean = runCatching {
        val settings = SettingsRepo.current
        val active = settings.enabled && (
            IslandBus.live.value[action.key]?.let { (if (it.followed == null) settings.cardLive else it.isFollowedBy(settings)) && it.source == action && (!it.experimentalOnly || settings.structuredCards) } == true ||
            settings.cardProgress && IslandBus.progress.value[action.key]?.let { it.source == action && (!it.experimentalOnly || settings.structuredCards) } == true ||
            IslandBus.chrono.value[action.key]?.let { it.source == action &&
                if (it.recording) settings.cardRecording else settings.cardTimer } == true)
        val now = SystemClock.elapsedRealtime()
        if (!active || IslandBus.locked.value || IslandBus.keyguard.value ||
            last?.instance == action.instance && now - lastAt < 800 ||
            service.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != false) return false
        val current = service.getActiveNotifications(arrayOf(action.key))?.singleOrNull() ?: return false
        if (ticket(current, action.instance) != action) return false
        last = action
        lastAt = now
        Controls.send(service, current.notification.contentIntent)
    }.getOrDefault(false)
}
