package com.akira.island.ui.screens

import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Build
import com.akira.island.R
import com.akira.island.core.*
import com.akira.island.island.Ios
import com.akira.island.service.SystemEventNotices
import com.akira.island.update.UpdateChecker

internal val liveExamples = setOf(Example.CHARGE, Example.SOUND, Example.MESSAGE, Example.CALL,
    Example.TIMER, Example.ALARM, Example.PAY, Example.ROUTE, Example.UPDATE)

// Only an explicit second button reaches the service. Browsing the catalogue never posts an event.
internal fun showLiveExample(context: Context, id: Example) {
    val events = SystemEventNotices(context)
    when (id) {
        Example.CHARGE -> IslandBus.showChargingPulse(BatteryInfo(75, charging = true))
        Example.SOUND -> events.ringer(android.media.AudioManager.RINGER_MODE_SILENT)?.let(IslandBus::post)
        Example.MESSAGE -> showMessage(context)
        Example.CALL -> if (IslandBus.calls.value.isEmpty()) Controls.showTestCall()
        Example.TIMER -> Controls.startTimer(1)
        Example.ALARM -> IslandBus.post(events.alarm(AlarmInfo(System.currentTimeMillis() + 3600000, null, null)))
        Example.PAY -> IslandBus.post(events.paid(tr("1 250 ₽", "$12.50"), tr("Пример", "Example")))
        Example.ROUTE -> Controls.showTestLive(context)
        Example.UPDATE -> UpdateChecker.showDemo(context)
        else -> Unit
    }
}

private fun showMessage(context: Context) {
    // Пробные кнопки: «Ответить» с полем ввода, как у Telegram и WhatsApp
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
    val test = PendingIntent.getBroadcast(context, 0, Intent("com.akira.island.TEST").setPackage(context.packageName), flags)
    val input = RemoteInput.Builder("reply").setLabel(tr("Ответить", "Reply")).build()
    IslandBus.post(
        Notice(
            tr("Анна", "Anna"), icon = Ios.load(context, R.drawable.ios_chatbubble_ellipses), tint = Tints.Blue,
            style = NoticeStyle.MESSAGE,
            extraMs = 4_500,
            message = AppMessage("test", context.packageName, tr("Остров", "Island"),
                tr("Привет! Так выглядит уведомление в острове", "Hi! This is how a notification looks in the island"),
                null, com.akira.island.service.NotificationIcons.load(context, context.packageName), null,
                actions = listOf(
                    MsgAction(tr("Ответить", "Reply"), test, listOf(input)),
                    MsgAction(tr("Пометить прочитанным", "Mark as read"), test),
                ),
                history = listOf(tr("Как дела?", "How are you?"), tr("Есть минутка?", "Got a minute?"),
                    tr("Привет! Так выглядит уведомление в острове", "Hi! This is how a notification looks in the island")),
            ),
        ),
    )
}
