package com.akira.island.service

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.app.Person
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.palette.graphics.Palette
import androidx.core.graphics.drawable.toBitmap
import com.akira.island.core.AppMessage
import com.akira.island.core.IslandBus
import com.akira.island.core.MsgAction
import com.akira.island.core.Notice
import com.akira.island.core.NoticeStyle
import com.akira.island.core.Tints
import com.akira.island.R
import com.akira.island.core.tr
import com.akira.island.core.trf
import com.akira.island.data.AccentMode
import com.akira.island.data.AppRule
import com.akira.island.data.SettingsRepo
import com.akira.island.island.Ios

/**
 * Уведомления приложений в острове, как баннеры на iPhone: сообщения из Telegram,
 * WhatsApp, почта и т. п. Показываются только те, что система и так показала бы всплывающими.
 */
object Messages {
    private val deduplicator = MessageDeduplicator()
    private data class Group(val pkg: String, val group: String, val user: android.os.UserHandle)
    private val summaries = mutableMapOf<String, Group>()
    // Only keep keys awaiting the first ranking, never message text or intents.
    private val unranked = object : LinkedHashMap<String, String>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > 128
    }

    internal fun rankingChanged(map: NotificationListenerService.RankingMap) {
        if (unranked.isEmpty()) return
        val rank = NotificationListenerService.Ranking()
        val s = SettingsRepo.current
        unranked.entries.removeAll { (key, pkg) ->
            if (!map.getRanking(key, rank)) return@removeAll false
            if (useSystemBannerOnly(s.systemHighPriority, rank.importance, s.msgAppRules[pkg] == AppRule.ALWAYS))
                withdrawBanner(key)
            true
        }
    }

    private fun withdrawBanner(key: String) {
        if (IslandBus.notice.value?.message?.key == key &&
            (IslandBus.noticeHold.value || IslandBus.messageDetail.value || IslandBus.reply.value != null)) return
        IslandBus.removeMessage(key)
    }

    internal fun listenerGone() {
        unranked.clear()
        summaries.clear()
    }

    private fun rememberSummary(sbn: StatusBarNotification) {
        summaries[sbn.key] = Group(sbn.packageName, sbn.groupKey, sbn.user)
    }

    // Children may arrive after the initial coalescing delay. Replace only this
    // group's temporary island copy. Android's notification is left untouched.
    internal fun replaceSummary(sbn: StatusBarNotification) {
        if (summaries.isEmpty() || sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val group = Group(sbn.packageName, sbn.groupKey, sbn.user)
        val keys = summaries.filterValues { it == group }.keys
        for (key in keys) {
            summaries.remove(key)
            unranked.remove(key)
            deduplicator.retireSummary(key, group.pkg)
            IslandBus.removeMessage(key)
            IslandBus.unread.value = IslandBus.unread.value.filterNot { it.key == key }
            Inbox.remove(key)
        }
    }

    private val skipCategories = setOf(
        Notification.CATEGORY_TRANSPORT,
        Notification.CATEGORY_CALL,
        Notification.CATEGORY_PROGRESS,
        Notification.CATEGORY_SERVICE,
        Notification.CATEGORY_SYSTEM,
        Notification.CATEGORY_STATUS,
        // Wire category names are plain strings and can also be supplied by apps on Android 8.
        "navigation",
        "stopwatch",
        "location_sharing",
    )

    // A summary is useful only when Android supplies actual chat messages and no child
    // notification can represent this conversation. Never expose group-wide actions.
    internal fun standaloneChat(sbn: StatusBarNotification, active: Array<StatusBarNotification>): Boolean {
        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY == 0 || n.category != Notification.CATEGORY_MESSAGE ||
            sbn.user != android.os.Process.myUserHandle() || sbn.isOngoing) return false
        @Suppress("DEPRECATION")
        if (n.extras.getParcelableArray(Notification.EXTRA_MESSAGES).isNullOrEmpty()) return false
        return active.none { it.key != sbn.key && it.groupKey == sbn.groupKey &&
            it.packageName == sbn.packageName && it.user == sbn.user }
    }

    internal fun restoreBadge(service: NotificationListenerService, sbn: StatusBarNotification,
        active: Array<StatusBarNotification>): com.akira.island.core.InboxItem? {
        val s = SettingsRepo.current
        val n = sbn.notification
        val pkg = sbn.packageName
        val summary = n.flags and Notification.FLAG_GROUP_SUMMARY != 0
        if (summary && !standaloneChat(sbn, active)) return null
        if (!s.enabled || !s.cardMessages || !s.unreadBadge || s.msgAppRules[pkg] == AppRule.NEVER ||
            sbn.isOngoing || n.flags and Notification.FLAG_FOREGROUND_SERVICE != 0 ||
            n.category in skipCategories || ownLastMessage(n.extras)) return null
        val rank = NotificationListenerService.Ranking()
        if (service.currentRanking?.getRanking(sbn.key, rank) == true &&
            (!rank.matchesInterruptionFilter() || !allowsMessageImportance(rank.importance, s.msgQuiet, s.msgAppRules[pkg] == AppRule.ALWAYS))) return null
        if (summary) rememberSummary(sbn)
        val app = NotificationParser.appLabel(service, pkg)
        return com.akira.island.core.InboxItem(sbn.key, pkg, app, app, "", null,
            NotificationIcons.load(service, pkg), n.contentIntent, sbn.postTime, true, clearable = !summary && sbn.isClearable)
    }

    fun maybeShow(service: NotificationListenerService, sbn: StatusBarNotification, appName: String, standalone: Boolean = false) {
        val s = SettingsRepo.current
        if (!s.cardMessages || !s.enabled) return
        val n = sbn.notification ?: return
        val pkg = sbn.packageName
        // Ignore ongoing entries, foreground services and summaries with child notifications.
        if (sbn.isOngoing) return
        if (!standalone && n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (n.flags and Notification.FLAG_FOREGROUND_SERVICE != 0) return
        NotifApps.seen(service, pkg, appName)
        val rule = s.msgAppRules[pkg]
        if (rule != AppRule.ALWAYS && n.category in skipCategories) return NotifDebug.add(pkg, trf("Служебное: {0}", "Service notification: {0}", n.category))
        if (rule == AppRule.NEVER) return NotifDebug.add(pkg, tr("Выключено для приложения", "Turned off for this app"))
        // Пока открыто само приложение, оно и так показывает сообщение — если не попросили показывать и тогда
        if (!s.msgInApp && IslandBus.foregroundPackage.value == pkg) return NotifDebug.add(pkg, tr("Приложение открыто", "The app is open"))

        // Тихие и свёрнутые не показываем — как и система, если не попросили («Тихие уведомления» или
        // «Всегда» для приложения). Заглушённые «Не беспокоить» не показываем никогда
        val ranking = NotificationListenerService.Ranking()
        val ranked = runCatching { service.currentRanking?.getRanking(sbn.key, ranking) == true }.getOrDefault(false)
        val systemOnly = useSystemBannerOnly(s.systemHighPriority, if (ranked) ranking.importance else null, rule == AppRule.ALWAYS)
        if (ranked) {
            unranked.remove(sbn.key)
            if (systemOnly) withdrawBanner(sbn.key)
            if (!allowsMessageImportance(ranking.importance, s.msgQuiet, rule == AppRule.ALWAYS)) {
                return NotifDebug.add(pkg, tr("Тихое уведомление — включите «Тихие уведомления» или «Всегда» для приложения",
                    "Silent notification — turn on Silent notifications or Always for this app"))
            }
            if (!ranking.matchesInterruptionFilter()) return NotifDebug.add(pkg, tr("«Не беспокоить»", "Do Not Disturb"))
        }

        // Экран блокировки: как в шторке — уведомления там скрыты, «секретные» не показываются,
        // у остальных без разрешения показывать содержимое видно только название приложения
        val locked = IslandBus.locked.value
        if (locked && !Lockscreen.showsNotifications(service)) {
            return NotifDebug.add(pkg, tr("На экране блокировки уведомления выключены", "Notifications are off on the lock screen"))
        }
        val visibility = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ranked) {
            val override = ranking.lockscreenVisibilityOverride
            if (override != NotificationListenerService.Ranking.VISIBILITY_NO_OVERRIDE) override else n.visibility
        } else {
            n.visibility
        }
        val secret = visibility == Notification.VISIBILITY_SECRET
        if (locked && secret) return NotifDebug.add(pkg, tr("Скрыто на экране блокировки", "Hidden on the lock screen"))
        val sensitive = Lockscreen.isSecure(service) &&
            (secret || visibility == Notification.VISIBILITY_PRIVATE && !Lockscreen.showsPrivate(service))

        val ex = n.extras ?: return
        // Мессенджер дописал в уведомление ваш же ответ — это не новое сообщение
        if (ownLastMessage(ex)) return NotifDebug.add(pkg, tr("Ваше же сообщение", "Your own message"))
        val title = (ex.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?: ex.getCharSequence(Notification.EXTRA_TITLE))?.toString()?.trim().orEmpty()
        val text = lastMessage(ex)
            ?: (ex.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim()
            ?: ""
        if (title.isEmpty() && text.isEmpty()) return NotifDebug.add(pkg, tr("Без текста", "No text"))

        @Suppress("DEPRECATION")
        val messages = ex.getParcelableArray(Notification.EXTRA_MESSAGES)
        val last = messages?.lastOrNull() as? Bundle
        @Suppress("DEPRECATION")
        val senderIdentity = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val person = runCatching { last?.getParcelable<Person>("sender_person") }.getOrNull()
            person?.key ?: person?.name?.toString()
        } else null
        val identity = MessageIdentity(
            title, text,
            senderIdentity ?: last?.getCharSequence("sender")?.toString().orEmpty(),
            last?.getLong("time", 0L)?.takeIf { it > 0 } ?: n.`when`.takeIf { it > 0 } ?: sbn.postTime,
            messages?.size ?: n.number,
        )
        if (!standalone) replaceSummary(sbn)
        if (!deduplicator.shouldShow(sbn.key, pkg, identity, s.msgDedupe, SystemClock.elapsedRealtime())) {
            return NotifDebug.add(pkg, tr("Повтор", "Repeat"))
        }

        if (standalone) rememberSummary(sbn)
        if (!ranked && s.systemHighPriority && rule != AppRule.ALWAYS) unranked[sbn.key] = pkg
        val avatar = runCatching {
            n.getLargeIcon()?.loadDrawable(service)?.toBitmap(128, 128)?.asImageBitmap()
        }.getOrNull()
        val canAct = s.messageStyle != com.akira.island.data.MessageStyle.MILK || SourceActions.eligible(sbn)
        val actions = if (!standalone && s.msgActions && canAct) buttons(n) else emptyList()
        val lines = history(ex)
        val message = AppMessage(
            key = sbn.key,
            pkg = sbn.packageName,
            appName = appName,
            text = text,
            avatar = avatar,
            appIcon = NotificationIcons.load(service, sbn.packageName),
            intent = n.contentIntent,
            actions = actions,
            // Разбор палитры нужен только для цвета кнопок «Из аватара»
            accent = if (s.accentMode == AccentMode.ADAPTIVE) accentOf(avatar ?: NotificationParser.icon(service, sbn.packageName)) else null,
            history = lines,
            partialHistory = n.category == Notification.CATEGORY_MESSAGE && n.number > maxOf(1, lines.size),
            sensitive = sensitive,
            clearable = !standalone && sbn.isClearable,
        )
        if (systemOnly) {
            NotifDebug.add(pkg, tr("Высокая важность · только Android", "High importance · Android only"))
        } else {
            IslandBus.post(
                Notice(
                    title = title.ifEmpty { appName },
                    icon = Ios.load(service, R.drawable.ios_chatbubble_ellipses),
                    tint = Tints.Blue,
                    style = NoticeStyle.MESSAGE,
                    message = message,
                    // Текст читать дольше, чем короткое событие, а с кнопками — ещё дольше: нужно успеть нажать
                    extraMs = if (actions.isEmpty()) 2_000 else 4_500,
                ),
            )
            NotifDebug.add(pkg, tr("Показано", "Shown"))
        }
        // «История уведомлений»: после плашки сообщение ждёт в острове
        if (s.unreadBadge) {
            // No message body, sender, or avatar is retained for the badge.
            val badge = com.akira.island.core.InboxItem(message.key, message.pkg, message.appName, message.appName,
                "", null, message.appIcon, message.intent, System.currentTimeMillis(), true, clearable = message.clearable)
            IslandBus.unread.value = (IslandBus.unread.value.filterNot { it.key == message.key } + badge).takeLast(50)
        }
        if (s.historyMinutes != 0) Inbox.add(message, title.ifEmpty { appName })
        // Для «Системных плашек»: какой мессенджер и всплывает ли у него ещё своя плашка поверх острова
        SystemBanners.onMessage(sbn.packageName, n.channelId, popsUp = !ranked || ranking.importance >= NotificationManager.IMPORTANCE_HIGH)
    }

    /**
     * Кнопки из уведомления, как в шторке: сначала «Ответить» (с полем ввода), потом ещё одна —
     * «Пометить прочитанным» и т. п. Больше двух в острове не помещается.
     */
    internal fun buttons(n: Notification): List<MsgAction> {
        val all = n.actions?.mapNotNull { a ->
            val intent = a.actionIntent ?: return@mapNotNull null
            val title = a.title?.toString()?.trim().orEmpty()
            if (title.isEmpty()) return@mapNotNull null
            val inputs = a.remoteInputs?.filter { it.allowFreeFormInput }.orEmpty()
            MsgAction(title, intent, inputs)
        }.orEmpty()
        val reply = all.firstOrNull { it.isReply }
        val read = all.firstOrNull { a ->
            !a.isReply && listOf("прочит", "read").any { it in a.title.lowercase() }
        }
        val other = all.firstOrNull { !it.isReply }
        return listOfNotNull(reply, read ?: other)
    }

    /** Все сообщения переписки для списка под карточкой: у групп с именем отправителя. */
    internal fun history(ex: Bundle): List<String> {
        @Suppress("DEPRECATION")
        val arr = ex.getParcelableArray(Notification.EXTRA_MESSAGES).orEmpty()
        if (arr.size <= 1) {
            val lines = ex.getCharSequenceArray(Notification.EXTRA_TEXT_LINES).orEmpty()
                .mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }.takeLast(25)
            if (lines.size > 1) return lines
        }
        // Read the MessagingStyle wire extra on older Android too; no newer platform API is invoked.
        val group = ex.getBoolean("android.isGroupConversation", false)
        fun parse(entries: Array<out Parcelable>) = entries.takeLast(25).mapNotNull { p ->
            val b = p as? Bundle ?: return@mapNotNull null
            val text = b.getCharSequence("text")?.toString()?.trim()?.take(2048).orEmpty()
            if (text.isEmpty()) return@mapNotNull null
            HistoryLine(b.getLong("time"), senderName(b).orEmpty(), text)
        }
        @Suppress("DEPRECATION")
        val past = ex.getParcelableArray(Notification.EXTRA_HISTORIC_MESSAGES).orEmpty()
        return mergeHistory(parse(past), parse(arr), group)
    }

    /** Яркий цвет аватара или значка приложения — читается на чёрном и подходит для кнопок. */
    private fun accentOf(image: ImageBitmap?): Color? {
        image ?: return null
        return runCatching {
            val palette = Palette.from(image.asAndroidBitmap()).maximumColorCount(12).generate()
            val rgb = palette.getVibrantColor(palette.getLightVibrantColor(palette.getDominantColor(0)))
            if (rgb == 0) return null
            val c = Color(rgb)
            // Тёмный цвет на чёрной капсуле не виден — подсвечиваем
            if (c.luminance() < 0.4f) lerp(c, Color.White, 0.45f) else c
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun senderName(message: Bundle): String? =
        message.getCharSequence("sender")?.toString()?.takeIf { it.isNotBlank() }
            ?: if (Build.VERSION.SDK_INT >= 28) message.getParcelable<android.app.Person>("sender_person")?.name?.toString()
            else null

    /** У переписок (MessagingStyle) берём последнее сообщение с именем отправителя в группах. */
    private fun lastMessage(ex: Bundle): String? {
        @Suppress("DEPRECATION")
        val arr: Array<Parcelable>? = ex.getParcelableArray(Notification.EXTRA_MESSAGES)
        val last = arr?.lastOrNull() as? Bundle ?: return null
        val text = last.getCharSequence("text")?.toString()?.trim() ?: return null
        // Read the MessagingStyle wire extra on older Android too; no newer platform API is invoked.
        val group = ex.getBoolean("android.isGroupConversation", false)
        val sender = senderName(last)
        return if (group && !sender.isNullOrBlank()) "$sender: $text" else text
    }

    /**
     * Own messages are identified positively by the user's MessagingStyle person. Missing sender
     * metadata is also used by third-party incoming notifications, so absence alone is not evidence.
     */
    private fun ownLastMessage(ex: Bundle): Boolean {
        @Suppress("DEPRECATION")
        val arr: Array<Parcelable> = ex.getParcelableArray(Notification.EXTRA_MESSAGES) ?: return false
        val last = arr.lastOrNull() as? Bundle ?: return false
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && sentByMe(last, ex)
    }

    /** Отправитель сообщения [message] — тот же человек, что EXTRA_MESSAGING_PERSON уведомления. */
    @RequiresApi(Build.VERSION_CODES.P)
    private fun sentByMe(message: Bundle, ex: Bundle): Boolean {
        @Suppress("DEPRECATION")
        val sender = runCatching { message.getParcelable<Person>("sender_person") }.getOrNull()
        @Suppress("DEPRECATION")
        val me = runCatching { ex.getParcelable<Person>(Notification.EXTRA_MESSAGING_PERSON) }.getOrNull() ?: return false
        if (me.key != null && sender?.key != null) return sender.key == me.key
        val name = (sender?.name ?: message.getCharSequence("sender"))?.toString()
        return !name.isNullOrBlank() && name == me.name?.toString()
    }

    fun forget(key: String) {
        unranked.remove(key)
        val summary = summaries.remove(key)
        if (summary == null) deduplicator.forget(key) else deduplicator.retireSummary(key, summary.pkg)
    }

    /**
     * Уведомление убрали (прочитали в приложении или смахнули в шторке). Если его плашку держат дольше обычного
     * («Показ уведомлений» больше авто или «пока не смахнёте») — она уходит тоже.
     */
    fun onRemoved(key: String) {
        IslandBus.removeMessage(key)
    }
}

/** Настройки экрана блокировки, как их понимает шторка. */
private object Lockscreen {
    /** Есть ли PIN-код, графический ключ или пароль: без них система содержимое не прячет. */
    fun isSecure(context: Context): Boolean =
        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    /** «Уведомления на заблокированном экране» не выключены. */
    fun showsNotifications(context: Context): Boolean = secureInt(context, "lock_screen_show_notifications", 1) != 0

    /** Разрешено показывать содержимое уведомлений; если настройку не прочитать — считаем, что нет. */
    fun showsPrivate(context: Context): Boolean = secureInt(context, "lock_screen_allow_private_notifications", 0) != 0

    /** Настройку ни разу не меняли — у системы она включена; прочитать нельзя — [unreadable]. */
    private fun secureInt(context: Context, name: String, unreadable: Int): Int = try {
        Settings.Secure.getInt(context.contentResolver, name)
    } catch (_: Settings.SettingNotFoundException) {
        1
    } catch (_: Exception) {
        unreadable
    }
}
