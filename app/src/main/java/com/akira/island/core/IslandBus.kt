package com.akira.island.core

import android.os.SystemClock
import android.view.Display
import com.akira.island.data.ExtrasRepo
import com.akira.island.data.IslandSettings
import com.akira.island.data.SettingsRepo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

// The settings sample uses exactly the same timeout as the real banner.
internal fun Notice.displayDurationMs(settings: IslandSettings): Long = when {
    alarm != null && settings.alarmBannerSeconds > 0 -> settings.alarmBannerSeconds.coerceIn(5, 60) * 1000L
    style == NoticeStyle.MESSAGE && settings.messageSeconds > 0 -> settings.messageSeconds * 1000L
    else -> settings.noticeDurationMs + extraMs
}

internal fun Notice.sameMilkContent(other: Notice?) = other != null && deliveryId == other.deliveryId &&
    message?.key == other.message?.key && title == other.title && message?.text == other.message?.text

internal fun Notice.renewsMilkTimeout(next: Notice?, queueEmpty: Boolean): Boolean =
    queueEmpty && next?.id == id && message != null && message.key == next.message?.key && !sameMilkContent(next)

/**
 * Общее состояние острова. Службы пишут сюда, капсула и приложение читают.
 * Всё живёт в одном процессе, поэтому хватает обычного синглтона.
 */
object IslandBus {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val serviceRunning = MutableStateFlow(false)
    val expanded = MutableStateFlow(false)
    internal val automaticActivity = MutableStateFlow<String?>(null)
    internal val automaticMessage = MutableStateFlow<Long?>(null)
    internal val arrivals = MutableSharedFlow<Long>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    internal fun canAutoOpen() = overlayVisible.value && screenOn.value && !keyguard.value &&
        !locked.value && !shadeOpen.value && !calibrating.value && reply.value == null && clockInput.value == null

    internal fun offerActivity(instance: Long): Boolean {
        if (instance <= 0L || !ExtrasRepo.state.value.autoExpandActivities || !canAutoOpen() ||
            expanded.value || notice.value != null || arrivals.subscriptionCount.value == 0) return false
        return arrivals.tryEmit(instance)
    }
    /** id активности, которую пользователь выбрал (например, кликом по пузырю) */
    val focus = MutableStateFlow<String?>(null)
    val pinnedActivity = MutableStateFlow<String?>(null)

    val media = MutableStateFlow<MediaInfo?>(null)
    internal val overlayVisible = MutableStateFlow(false)
    val lyrics = MutableStateFlow<Lyrics?>(null)
    /** Как идёт поиск текста для трека с ключом first */
    val lyricsStatus = MutableStateFlow<Pair<String, LyricsStatus>?>(null)
    val progress = MutableStateFlow<Map<String, ProgressInfo>>(emptyMap())
    val chrono = MutableStateFlow<Map<String, ChronoInfo>>(emptyMap())
    val calls = MutableStateFlow<Map<String, CallInfo>>(emptyMap())
    /** Входящий звонок смахнули — в острове его нет, пока он не закончится или не станет разговором */
    val callHidden = MutableStateFlow(false)
    /** Что может сделать только сама служба спец. возможностей; без службы команда теряется */
    val commands = MutableSharedFlow<ServiceCommand>(extraBufferCapacity = 4)
    val pinnedScore = MutableStateFlow<LiveInfo?>(null)
    val live = MutableStateFlow<Map<String, LiveInfo>>(emptyMap())
    /** Экран оплаты телефоном на виду — «Оплата · К терминалу», пока не заплатили или не ушли (PayMonitor) */
    val payReady = MutableStateFlow<PayReady?>(null)
    /** Ближайший будильник любого приложения «Часы» */
    val nextAlarm = MutableStateFlow<AlarmInfo?>(null)
    internal val hiddenAlarm = MutableStateFlow<HiddenAlarm?>(null)

    internal fun hideAlarmIcon(alarm: AlarmInfo, timeoutSeconds: Int? = null) {
        val actual = nextAlarm.value ?: return
        val hidden = HiddenAlarm(alarm.reportedAt, alarm.pkg, timeoutSeconds)
        if (hidden.matches(actual, ExtrasRepo.state.value.alarmIconSeconds)) hiddenAlarm.value = hidden
    }
    /** Звонящие будильники и таймеры других приложений («Часы»): ключи их уведомлений */
    val ringingAlarms = MutableStateFlow<Set<String>>(emptySet())
    val torch = MutableStateFlow(TorchState())
    val timer = MutableStateFlow<TimerState?>(null)
    val stopwatch = MutableStateFlow<StopwatchState?>(null)
    val notice = MutableStateFlow<Notice?>(null)
    /** User expanded the compact notification to read it inside the island. */
    val messageDetail = MutableStateFlow(false)
    /** «История уведомлений»: показанные сообщения, которые ещё ждут в острове */
    val unread = MutableStateFlow<List<InboxItem>>(emptyList())
    val inbox = MutableStateFlow<List<InboxItem>>(emptyList())
    /** Идёт ввод ответа на уведомление: окну острова нужен фокус, чтобы показать клавиатуру */
    // A field owns focus only while its editor is visible. Never store the entered text here.
    val clockInput = MutableStateFlow<Any?>(null)
    val reply = MutableStateFlow<ReplyState?>(null)
    /** Обе оси наклона от -1 до 1, в координатах острова. */
    val glassTilt = MutableStateFlow(GlassTilt.Zero)
    /** До какого момента (elapsedRealtime) показывать пример активности — пока двигают ползунок ширины */
    val widthPreviewUntil = MutableStateFlow(0L)
    /** Человек читает или отвечает — уведомление не убирается по таймеру */
    val noticeHold = MutableStateFlow(false)
    val battery = MutableStateFlow(BatteryInfo())
    internal val chargingPulse = MutableStateFlow<ChargingPulse?>(null)
    /** Режим звука (AudioManager.RINGER_MODE_*) и «Не беспокоить» — для кнопок раскрытого острова */
    val ringer = MutableStateFlow(2)
    val dnd = MutableStateFlow(false)
    val profilePackage = MutableStateFlow<String?>(null)
    val foregroundPackage = MutableStateFlow<String?>(null)
    /** Expanded notification shade/quick settings detected by the accessibility service. */
    val shadeOpen = MutableStateFlow(false)
    val landscape = MutableStateFlow(false)
    /** Поворот экрана для острова «У камеры»: −90 — камера слева, 90 — справа, 0 — портрет */
    val displayRotation = MutableStateFlow(0)
    /** На сколько градусов повёрнут остров в своём окне сейчас (0 — как обычно, сверху) */
    val contentRotation = MutableStateFlow(0)
    /** Вне часов «По расписанию» остров не показывается */
    val offSchedule = MutableStateFlow(false)
    /** Экран включён. Пока он погашен, датчик наклона и чтение экрана навигатора не работают — бережём батарею */
    val screenOn = MutableStateFlow(true)
    internal val displayState = MutableStateFlow(Display.STATE_UNKNOWN)
    internal val screenWakeRevision = MutableStateFlow(0L)
    /** Включено энергосбережение Android — с «Экономией заряда» остров без живых эффектов */
    val powerSave = MutableStateFlow(false)
    /** Телефон заблокирован PIN-кодом, графическим ключом или паролем: тексты сообщений и кнопки скрыты */
    val locked = MutableStateFlow(false)
    /** На экране — экран блокировки (с PIN-кодом или без): в капсуле замок, если он включён в «Событиях» */
    val keyguard = MutableStateFlow(false)
    /** Открыт экран «Размер и положение»: остров красный, чтобы подогнать его под камеру */
    val calibrating = MutableStateFlow(false)
    /** Играет та самая песня — остров празднует (пасхалка, Egg.kt) */
    val egg = MutableStateFlow(false)
    /** Последнее касание раскрытого острова — чтобы не сворачивать его из-под пальца */
    @Volatile
    var lastTouch = 0L

    private var listenerGeneration = 0L
    private var nextRevision = 0L
    private data class QueuedNotice(val notice: Notice, val revision: Long, val generation: Long)
    // A burst of messages should not disappear behind a single long-lived card.
    private val queue = Channel<QueuedNotice>(capacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private val messageRevisions = object : LinkedHashMap<String, Long>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?) = size > 256
    }

    init {
        scope.launch {
            for (queued in queue) {
                val n = queued.notice
                val key = n.message?.key
                fun removed() = key != null && (queued.generation != listenerGeneration || messageRevisions[key] != queued.revision) ||
                    n.live?.let { l -> l.instance != 0L && (live.value[l.key]?.instance != l.instance ||
                        !SettingsRepo.current.cardLive || !SettingsRepo.current.liveBanner ||
                        l.experimentalOnly && !SettingsRepo.current.structuredCards || keyguard.value || locked.value) } == true
                if (removed()) continue
                val s = SettingsRepo.current
                // «Задержка появления»; подтверждения того, что вы только что сделали (отправлено, оплачено), — сразу
                if (s.noticeDelayMs > 0 && n.style != NoticeStyle.SENT && n.style != NoticeStyle.PAY_DONE) delay(s.noticeDelayMs.toLong())
                if (removed()) continue
                val auto = n.message != null && ExtrasRepo.state.value.autoExpandMessages &&
                    canAutoOpen() && !expanded.value && calls.value.values.none { it.incoming }
                automaticMessage.value = n.id.takeIf { auto }
                messageDetail.value = auto
                noticeHold.value = false
                notice.value = n
                val message = n.style == NoticeStyle.MESSAGE
                val duration = n.displayDurationMs(s)
                // Уведомление уходит по времени или раньше, если его смахнули кликом
                // Android can reuse the same notification id for another message.
                // Give that message its own reading time, without restarting on metadata updates.
                val milk = message && s.messageStyle == com.akira.island.data.MessageStyle.MILK
                var visible = n
                while (true) {
                    val changed = withTimeoutOrNull(duration) {
                        notice.first { current ->
                            current?.id != n.id || (milk && visible.renewsMilkTimeout(current, waitingIsEmpty()))
                        }
                    }
                    if (changed?.id != n.id) break
                    visible = changed
                }
                // «Пока не смахнёте»: плашка ждёт, пока её не уберут; пришло следующее событие — уступает ему
                if (message && s.messageSeconds < 0 && notice.value?.id == n.id && waitingIsEmpty()) {
                    val seen = posted.value
                    combine(notice, posted) { cur, p -> cur?.id != n.id || p != seen }.first { it }
                }
                // Пока отвечают или листают переписку, карточка остаётся; потом ещё чуть-чуть
                while (notice.value?.id == n.id && noticeHold.value) {
                    combine(notice, noticeHold) { current, holding -> current?.id != n.id || !holding }.first { it }
                    if (notice.value?.id != n.id) break
                    val changed = withTimeoutOrNull(1500) {
                        combine(notice, noticeHold) { current, holding -> current?.id != n.id || holding }.first { it }
                    }
                    if (changed == null) break
                }
                if (notice.value?.id == n.id) notice.value = null
                if (automaticMessage.compareAndSet(n.id, null)) messageDetail.value = false
                // Короткая пауза между плашками, чтобы они не слипались, — но без заметного ожидания
                if (!milk) delay(110)
            }
        }
    }

    internal fun showChargingPulse(battery: BatteryInfo) {
        val duration = SettingsRepo.current.noticeDurationMs.coerceIn(1_500, 10_000)
        val pulse = ChargingPulse(battery.copy(charging = true), SystemClock.elapsedRealtime(), duration)
        chargingPulse.value = pulse
        scope.launch {
            delay(duration.toLong())
            chargingPulse.compareAndSet(pulse, null)
        }
    }

    /** Сколько событий отправлено в очередь — по нему плашка «пока не смахнёте» узнаёт, что пришло следующее */
    private val posted = MutableStateFlow(0)

    fun post(n: Notice) {
        // Only the latest pending snapshot of a chat belongs in the queue. An already
        // visible conversation keeps its identity and any open reply editor.
        val revision = n.message?.let { message ->
            (++nextRevision).also { messageRevisions[message.key] = it }
        } ?: 0L
        val current = notice.value
        if (n.message != null && current?.message != null &&
            SettingsRepo.current.messageStyle == com.akira.island.data.MessageStyle.MILK) {
            if (n.message.key == current.message.key) {
                notice.value = n.copy(id = current.id)
                return
            }
            // Let the queue advance immediately, except while answering or acknowledging.
            if (!noticeHold.value && reply.value == null) notice.value = null
        }
        queue.trySend(QueuedNotice(n, revision, listenerGeneration))
        posted.value++
    }

    internal fun listenerGone() {
        listenerGeneration++
        notice.value?.message?.let { removeMessage(it.key) }
    }

    /** Invalidate queued copies too, so a notification dismissed in the shade cannot reappear later. */
    fun removeMessage(key: String) {
        messageRevisions.remove(key)
        if (notice.value?.message?.key == key) {
            notice.value = null
            automaticMessage.value = null
            messageDetail.value = false
            noticeHold.value = false
            reply.value = null
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun waitingIsEmpty(): Boolean = queue.isEmpty
}

/** Команды службе: скриншот без острова, блокировка, выключение и прокрутка по явному жесту. */
enum class ServiceCommand { SCREENSHOT, LOCK, TURN_OFF, SCROLL_TOP }
