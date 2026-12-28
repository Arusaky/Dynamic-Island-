package com.akira.island.island

import com.akira.island.service.NotificationIcons.forShape
import com.akira.island.service.isFollowedBy

import com.akira.island.data.CompactTrackInfo
import com.akira.island.data.PlayerStyle
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.snap
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.pow
import android.content.Context
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.updateTransition
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.akira.island.core.formatDuration
import com.akira.island.core.BatteryInfo
import com.akira.island.core.ChronoInfo
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.Lyrics
import com.akira.island.core.Notice
import com.akira.island.core.NoticeStyle
import com.akira.island.core.RecordingKind
import com.akira.island.core.Tints
import com.akira.island.core.tr
import com.akira.island.core.trf
import com.akira.island.data.usesCardSurface
import com.akira.island.data.BubbleSide
import com.akira.island.data.Elasticity
import com.akira.island.data.MessageStyle
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import com.akira.island.data.ExtrasRepo
import com.akira.island.data.EventLight
import com.akira.island.data.withCardLook
import com.akira.island.data.SettingsRepo
import com.akira.island.data.shouldTimeOutIdle
import com.akira.island.data.shouldUpdateDeadlines
import com.akira.island.data.TapAction
import com.akira.island.service.CallMonitor
import com.akira.island.service.NavScreen
import com.akira.island.service.Inbox
import com.akira.island.service.PayMonitor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Пример активности для подбора ширины: стрелка направо и «300 м». */
private val WidthDemo = com.akira.island.core.LiveInfo(
    key = "width-demo", pkg = "", kind = com.akira.island.core.LiveKind.NAV, title = "", text = "", sub = "",
    icon = null, art = null, postTime = 0L, open = null, distance = tr("300 м", "300 m"), turn = com.akira.island.core.Turn.RIGHT,
)

/** Цвет острова на экране «Размер и положение»: его нужно спрятать под вырезом камеры. */
val CalibrationRed = Color(0xFFFF6B6B)

/** Запас вокруг острова в окне: под тень, «желе» и пузырь. */
const val ISLAND_PAD_DP = 12

private data class PageTurn(val from: String, val to: String, val direction: Int)

internal fun activityNeighbor(items: List<Act>, current: Act, dx: Float): Act? {
    if (items.size < 2 || dx == 0f || current.urgent || current.transient) return null
    val i = items.indexOfFirst { it.id == current.id }
    if (i < 0) return null
    return items[Math.floorMod(i + if (dx < 0) 1 else -1, items.size)]
}

private data class Frame(
    val activityId: String,
    val expanded: Boolean,
    val packageName: String?,
    val presentation: String?,
    val paired: Boolean = false,
    val compactBubbleSpace: Dp = 0.dp,
)

private fun Act.motionFrame(expanded: Boolean): Frame {
    val presentation = when (this) {
        is Act.NoticeA -> n.style.name
        is Act.LiveA -> l.kind.name
        is Act.ChronoA -> c.recordingKind?.name ?: if (c.countDown) "countdown" else "stopwatch"
        is Act.CallA -> if (c.incoming) "incoming" else "active"
        is Act.TimerA -> if (t.ringing) "ringing" else null
        else -> null
    }
    return Frame(id, expanded, pkg, presentation)
}

@Composable
private fun sceneActivity(frame: Frame, target: Frame, activity: Act): Act {
    val last = remember(frame) { arrayOf(activity) }
    if (frame == target) {
        SideEffect { last[0] = activity }
        return activity
    }
    return last[0]
}

@Composable
fun IslandOverlay(
    onBodyBounds: (Rect) -> Unit = {},
    onBubbleBounds: (Rect) -> Unit = {},
    onBannerBounds: (Rect) -> Unit = {},
    onBannerSampler: (((() -> Rect)?) -> Unit)? = null,
    onBackdropShape: ((BackdropGeometry) -> Unit)? = null,
    onBackdropSampler: (((() -> Unit)?) -> Unit)? = null,
    onIdleNetworkVisible: ((Boolean) -> Unit)? = null,
    rotation: Int = 0,
    onIslandVisible: ((Boolean) -> Unit)? = null,
    onCircleSampler: ((Boolean, (() -> Rect)?) -> Unit)? = null,
) {
    val saved by SettingsRepo.state.collectAsState()
    val extras by ExtrasRepo.state.collectAsState()
    val powerSave by IslandBus.powerSave.collectAsState()
    // В энергосбережении Android с «Экономией заряда» остров обходится без живых эффектов
    val base = remember(saved, powerSave) { saved.forPowerSave(powerSave) }
    val besideCamera = base.landscape == com.akira.island.data.LandscapeMode.CAMERA &&
        IslandBus.landscape.collectAsState().value
    val countOnly = besideCamera && preferMessageCount(base.messageStyle,
        expandedWidth(LocalConfiguration.current.screenWidthDp.dp, base).value,
        compactGap(base).value, LocalDensity.current.fontScale)
    val s = remember(base, countOnly) { if (countOnly) base.copy(messageStyle = MessageStyle.ICON) else base }
    val media by IslandBus.media.collectAsState()
    val lyrics by IslandBus.lyrics.collectAsState()
    val progress by IslandBus.progress.collectAsState()
    val chrono by IslandBus.chrono.collectAsState()
    val calls by IslandBus.calls.collectAsState()
    val live by IslandBus.live.collectAsState()
    val pinnedScore by IslandBus.pinnedScore.collectAsState()
    val torch by IslandBus.torch.collectAsState()
    val timers by com.akira.island.core.IslandTimers.all.collectAsState()
    val stopwatch by IslandBus.stopwatch.collectAsState()
    val notice by IslandBus.notice.collectAsState()
    val battery by IslandBus.battery.collectAsState()
    val foreground by IslandBus.foregroundPackage.collectAsState()
    val expanded by IslandBus.expanded.collectAsState()
    val focus by IslandBus.focus.collectAsState()
    val pinned by IslandBus.pinnedActivity.collectAsState()
    val calibrating by IslandBus.calibrating.collectAsState()
    val nextAlarm by IslandBus.nextAlarm.collectAsState()
    val hiddenAlarm by IslandBus.hiddenAlarm.collectAsState()
    val egg by IslandBus.egg.collectAsState()
    val payReady by IslandBus.payReady.collectAsState()
    val keyguard by IslandBus.keyguard.collectAsState()
    val unread by IslandBus.unread.collectAsState()
    val inbox by IslandBus.inbox.collectAsState()
    val hotspot by com.akira.island.service.HotspotMonitor.state.collectAsState()
    val shadeOpen by IslandBus.shadeOpen.collectAsState()
    // Будильник появляется в острове за 12 часов и уходит, когда прозвенел: просыпаемся ровно в эти два момента,
    // а не каждые полминуты. Пока телефон спит, ожидание стоит — поэтому со включением экрана пересчитываем
    val screenOn by IslandBus.screenOn.collectAsState()
    val displayState by IslandBus.displayState.collectAsState()
    // Off and on can be conflated while the overlay is not drawing. A wake still resets wall-clock delays.
    val wakeRevision by IslandBus.screenWakeRevision.collectAsState()
    val updateDeadlines = shouldUpdateDeadlines(screenOn, displayState, s.hideOnAod)
    var alarmNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val alarmLeadMs = s.alarmLeadHours.coerceIn(1, 24) * 3_600_000L
    LaunchedEffect(nextAlarm, wakeRevision, updateDeadlines, alarmLeadMs) {
        if (!updateDeadlines) return@LaunchedEffect
        val at = nextAlarm?.triggerAt ?: return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            alarmNow = now
            val next = when {
                now < at - alarmLeadMs -> at - alarmLeadMs
                now < at -> at
                else -> break
            }
            delay(next - now + 50)
        }
    }

    // Обратный отсчёт из чужого уведомления, дошедший до нуля, уходит через 3 секунды, а не висит «00:00».
    // Просыпаемся ровно к этому моменту; пока экран погашен, ожидание стоит — со включением пересчитываем
    var chronoNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(chrono, wakeRevision, updateDeadlines) {
        if (!updateDeadlines) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            chronoNow = now
            val next = chrono.values.filter { it.countDown && it.pausedMs == null }
                .map { it.base + ChronoInfo.DONE_MS }.filter { it >= now }.minOrNull() ?: break
            delay(next - now + 50)
        }
    }
    val chronoActive = remember(chrono, chronoNow) { chrono.values.filterNot { it.finished(chronoNow) } }

    // «История уведомлений»: уведомление уходит из острова ровно к своему сроку; пока экран погашен, ожидание
    // стоит — со включением экрана пересчитываем. Выключили историю — список очищается
    LaunchedEffect(inbox, wakeRevision, updateDeadlines, s.historyMinutes) {
        if (s.historyMinutes == 0) {
            Inbox.clear()
            return@LaunchedEffect
        }
        if (!updateDeadlines) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            Inbox.prune(now)
            val next = Inbox.nextExpiry(now) ?: break
            delay(next + 50)
        }
    }

    // Пробная «живая активность» исчезает по времени, даже если таймер удаления не сработал (сон телефона)
    val expirations = remember(live) { live.values.map { it.expiresAt }.filter { it > 0 }.distinct().sorted() }
    var wallNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(expirations, wakeRevision, updateDeadlines) {
        if (!updateDeadlines || expirations.isEmpty()) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            wallNow = now
            val next = expirations.firstOrNull { it > now } ?: break
            delay(next - now)
        }
    }
    // Навигатор, у которого в уведомлении пусто, дополняется тем, что видно на его экране
    val screenNav by NavScreen.data.collectAsState()
    val liveActive = remember(live, wallNow, screenNav) {
        val merged = live.values.filter { it.expiresAt == 0L || wallNow < it.expiresAt }
            .map { NavScreen.merge(it, screenNav[it.pkg]) }
        merged + screenNav.values.filter { sn -> sn.distance != null && merged.none { it.pkg == sn.pkg } }.map(NavScreen::synthetic)
    }

    val call = if (!s.cardCall) null else {
        val tel = calls[CallMonitor.KEY]
        val fromApp = calls.filterKeys { it != CallMonitor.KEY }.values.maxByOrNull { it.postTime }
        when {
            fromApp == null -> tel
            tel == null -> fromApp
            // У звонилки богаче карточка (имя, фото, кнопки), а состояние надёжнее у телефона
            else -> fromApp.copy(
                incoming = tel.incoming,
                base = if (!tel.incoming && fromApp.incoming) tel.base else fromApp.base,
                avatar = fromApp.avatar ?: tel.avatar,
            )
        }
    }
    // Смахнутый входящий не показываем, пока звонит (сбрасывает служба, когда звонить перестали)
    val callHidden by IslandBus.callHidden.collectAsState()
    val pulse by IslandBus.chargingPulse.collectAsState()
    val charging = chargingActivity(
        battery, sticky = s.cardCharging && !s.chargingBrief, expanded = expanded,
        pulse = pulse?.takeIf { screenOn && it.isCurrent(SystemClock.elapsedRealtime()) },
    )
    LaunchedEffect(expanded) {
        if (expanded) IslandBus.chargingPulse.value = null
    }
    val mode = contextMode(IslandBus.profilePackage.collectAsState().value.takeUnless { keyguard }, s.gameApps, s.mapApps)
    val minimal = s.minimalCamera && besideCamera
    val privateScreen = keyguard || IslandBus.locked.collectAsState().value
    val allowedLive = liveActive.filter { it.followed == null && (!it.experimentalOnly || s.structuredCards) && s.msgAppRules[it.pkg] != com.akira.island.data.AppRule.NEVER }
    val allowedProgress = progress.values.filter { (!it.experimentalOnly || s.structuredCards) && it.key !in live && s.msgAppRules[it.pkg] != com.akira.island.data.AppRule.NEVER }
    val milk = s.messageStyle == MessageStyle.MILK && notice?.style == NoticeStyle.MESSAGE && notice?.message != null
    val banner = notice?.takeIf {
        milk && s.cardMessages && !privateScreen && screenOn && !minimal && mode == ContextMode.NORMAL &&
            !calibrating && !shadeOpen && call?.incoming != true && timers.none { t -> t.ringing } &&
            s.msgAppRules[it.message?.pkg] != com.akira.island.data.AppRule.NEVER &&
            (!s.hideWhenSourceOpen || it.message?.pkg != foreground)
    }
    val candidates = buildList<Act> {
        // Входящий звонок важнее всего, как на iPhone
        if (call != null && call.incoming && !callHidden) add(Act.CallA(call))
        notice?.takeUnless { milk }?.takeIf {
            (!minimal && mode == ContextMode.NORMAL && (it.live == null || !privateScreen &&
                s.cardLive && (!it.live.experimentalOnly || s.structuredCards) &&
                (it.live.instance == 0L || live[it.live.key]?.instance == it.live.instance) &&
                s.msgAppRules[it.live.pkg] != com.akira.island.data.AppRule.NEVER)) || it.alarm != null || it.battery?.let { level -> level <= 10 } == true ||
                it.style == com.akira.island.core.NoticeStyle.PAY_DONE
        }?.let { n ->
            // Hide only the presentation while its source is in front. Do not cancel the Android
            // notification or remove history; returning before expiry can show the banner again.
            val source = n.message?.pkg ?: n.live?.pkg ?: n.openPkg ?: n.alarm?.pkg
            if (!s.hideWhenSourceOpen || source == null || source != foreground) add(Act.NoticeA(n))
        }

        val persistent = mutableListOf<Act>()
        timers.filter { it.ringing }.forEach { persistent += Act.TimerA(it) }
        // Оплата телефоном — пока ждём терминал, она главнее остального
        payReady?.let { persistent += Act.PayA(it) }
        if (call != null && !call.incoming) persistent += Act.CallA(call)
        if (torch.on && s.cardTorch) persistent += Act.TorchA(torch)
        timers.filterNot { it.ringing }.forEach { persistent += Act.TimerA(it) }
        if (!privateScreen && mode == ContextMode.NORMAL) {
            val followed = liveActive.filter { it.followed != null && it.isFollowedBy(s) }
            followed.sortedByDescending { it.postTime }.forEach { persistent += Act.LiveA(it) }
            if (!minimal && extras.pinnedGoogleScore && followed.none { it.followed is com.akira.island.core.Followed.Game }) {
                pinnedScore?.takeIf { it.isFollowedBy(s) }?.let { persistent += Act.LiveA(it) }
            }
        }
        if (s.cardLive && (s.activityQueue || mode == ContextMode.MAP))
            allowedLive.forEach { persistent += Act.LiveA(it) }
        else if (s.cardLive && !privateScreen) allowedLive.maxByOrNull { it.postTime }?.let { persistent += Act.LiveA(it) }
        stopwatch?.let { persistent += Act.StopwatchA(it) }
        chronoActive.filter { if (it.recording) s.cardRecording else s.cardTimer }
            .maxByOrNull { it.postTime }?.let { persistent += Act.ChronoA(it) }
        val m = media
        if (s.cardMedia && m != null && !(s.hideWhenPlayerOpen && foreground == m.pkg)) {
            val at = if (s.preferMusic && (m.playing || m.loading)) persistent.indexOfFirst {
                it !is Act.PayA && it !is Act.CallA && !(it is Act.TimerA && it.t.ringing)
            }.let { if (it < 0) persistent.size else it } else persistent.size
            persistent.add(at, Act.MediaA(m))
        }
        if (s.cardProgress && s.activityQueue) {
            allowedProgress.forEach { persistent += Act.ProgressA(it) }
        } else if (s.cardProgress && !privateScreen) groupedProgress(allowedProgress)?.let { persistent += Act.ProgressA(it) }
        if (s.evHotspot && hotspot.enabled == true) persistent += Act.HotspotA(hotspot)
        // «Только при подключении» — зарядка не занимает остров всё время, пока телефон заряжается
        if (charging != null && !charging.brief) persistent += charging
        val badges = if (s.unreadBadge && s.cardMessages && !keyguard && com.akira.island.service.NotifListener.isConnected) {
            unread.filter { item ->
                s.msgAppRules[item.pkg] != com.akira.island.data.AppRule.NEVER &&
                    (s.msgInApp || item.pkg != foreground)
            }
        } else emptyList()
        val history = if (s.historyMinutes != 0) inbox else emptyList()
        if (history.isNotEmpty() || badges.isNotEmpty()) persistent += Act.InboxA(history, badges)
        // Ожидающий будильник остаётся доступен в пузырьке, не занимая основную капсулу.
        val alarm = nextAlarm
        if (s.cardAlarm && alarm != null && alarm.triggerAt - alarmNow in 1..alarmLeadMs &&
            hiddenAlarm?.matches(alarm, extras.alarmIconSeconds) != true) persistent += Act.AlarmA(alarm)

        if (s.hideWhenSourceOpen) persistent.removeAll {
            it.pkg != null && it.pkg == foreground && (it as? Act.ChronoA)?.c?.recordingKind != RecordingKind.VOICE
        }

        // Выбранная активность выходит вперёд, но звонящий таймер всегда главный
        val ringing = (persistent.firstOrNull() as? Act.TimerA)?.t?.ringing == true || call?.incoming == true
        val selected = focus ?: pinned.takeIf { s.bubble && s.bubbleGestures }
        val i = persistent.indexOfFirst { it.id == selected }
        if (i > 0 && !ringing) persistent.add(0, persistent.removeAt(i))
        addAll(persistent)
    }

    var memory by remember { mutableStateOf(Relay()) }
    val (next, acts) = relay(memory, candidates, focus, pinned.takeIf { s.bubble && s.bubbleGestures },
        mode, s.activityQueue, privateScreen, s.preferMusic)
    androidx.compose.runtime.SideEffect { if (next != memory) memory = next }

    // Пока двигают ползунок «Ширина с активностью», на острове пример: стрелка и метры
    val previewUntil by IslandBus.widthPreviewUntil.collectAsState()
    var previewing by remember(previewUntil, wakeRevision) {
        mutableStateOf(previewUntil > SystemClock.elapsedRealtime())
    }
    LaunchedEffect(previewUntil, wakeRevision) {
        if (previewing) {
            delay((previewUntil - SystemClock.elapsedRealtime()).coerceAtLeast(0))
            previewing = false
        }
    }

    // Во время подгонки размера показываем только пустую красную капсулу
    val primary = when {
        calibrating || s.collapseOnShade && shadeOpen -> Act.Idle
        previewing -> Act.LiveA(WidthDemo)
        else -> primaryWithPendingAlarm(acts, expanded, focus).let { main ->
            if (main is Act.Idle && charging?.brief == true) charging else main
        }
    }
    val incoming = (primary as? Act.CallA)?.c?.incoming == true
    // Вторая активность — кружком рядом, если его не выключили в «Поведении»
    val secondary = if (minimal || !s.bubble || primary.transient || incoming || calibrating || s.collapseOnShade && shadeOpen) null
    else secondaryWithPendingAlarm(acts, primary)
        ?: charging?.takeIf { it.brief && primary !is Act.ChargingA }
    LaunchedEffect(minimal, expanded, primary.urgent) {
        if (minimal && expanded && !primary.urgent) Controls.collapse()
    }
    val overlayVisible by IslandBus.overlayVisible.collectAsState()
    val canAutoShow = overlayVisible && screenOn && !privateScreen && !shadeOpen && !calibrating &&
        !minimal && mode == ContextMode.NORMAL && !incoming && !primary.urgent && !LocalIslandPreview.current
    ActivityArrivals(acts, extras.autoExpandActivities && canAutoShow)
    LaunchedEffect(canAutoShow, extras.autoExpandMessages, notice?.id) {
        if ((!canAutoShow || !extras.autoExpandMessages) && IslandBus.automaticMessage.value != null) {
            IslandBus.automaticMessage.value = null
            IslandBus.messageDetail.value = false
        }
    }
    val showExpanded = (!minimal || primary.urgent) && expanded && !primary.transient && !incoming && !calibrating && !(s.collapseOnShade && shadeOpen)
    val h = s.heightDp.dp

    // Пузырь уходит с анимацией, поэтому помним последнюю активность в нём
    val lastSecondary = remember { arrayOfNulls<Act>(1) }
    if (secondary != null) lastSecondary[0] = secondary
    val bubbleVisible = secondary != null && !showExpanded
    // Место под пузырь читается при измерении: кадр анимации не пересобирает остров
    val slot = animateDpAsState(if (bubbleVisible) miniDiameter(primary, s) + 6.dp else 0.dp,
        islandSpec(s), label = "slot")

    val pinAvailable = pinned != null && candidates.any { it.id == pinned && !it.transient }
    LaunchedEffect(pinned, pinAvailable, s.bubble, s.bubbleGestures) {
        if (pinned != null && (!pinAvailable || !s.bubble || !s.bubbleGestures)) IslandBus.pinnedActivity.value = null
    }

    // Раскрытая активность пропала (музыку закрыли, таймер отменили) — сворачиваемся, а не показываем часы
    val focusGone = expanded && focus != null && focus != Act.Idle.id && acts.none { it.id == focus }
    LaunchedEffect(focusGone) { if (focusGone) Controls.collapse() }

    // «Сворачивать раскрытый остров»: если его столько секунд не трогают, он сворачивается сам
    val clockInput by IslandBus.clockInput.collectAsState()
    LaunchedEffect(showExpanded, s.autoCollapseSec, clockInput) {
        if (clockInput != null) return@LaunchedEffect
        val limit = s.autoCollapseSec * 1000L
        if (!showExpanded || limit <= 0) return@LaunchedEffect
        val opened = SystemClock.elapsedRealtime()
        while (true) {
            val idle = SystemClock.elapsedRealtime() - maxOf(opened, IslandBus.lastTouch)
            if (idle >= limit) break
            delay(limit - idle)
        }
        Controls.collapse()
    }

    val autoHideEligible = shouldTimeOutIdle(s, primary is Act.Idle && secondary == null, showExpanded, calibrating, screenOn, keyguard, shadeOpen)
    var idleTimedOut by remember { mutableStateOf(false) }
    var idleWakeRevision by remember { mutableLongStateOf(0L) }
    LaunchedEffect(autoHideEligible, s.idleHideSec, idleWakeRevision) {
        idleTimedOut = false
        if (!autoHideEligible) return@LaunchedEffect
        val started = SystemClock.elapsedRealtime()
        val timeout = s.idleHideSec.coerceIn(1, 300) * 1000L
        // Sleep to the deadline; touches extend it without a polling loop.
        while (true) {
            val remaining = timeout - (SystemClock.elapsedRealtime() - maxOf(started, IslandBus.lastTouch))
            if (remaining <= 0) break
            delay(remaining)
        }
        idleTimedOut = true
    }
    val timedHidden = autoHideEligible && idleTimedOut
    // Explicitly hiding the empty capsule retains its previous non-interactive behavior.
    val hidden = timedHidden || s.hideIdle && primary is Act.Idle && secondary == null && !showExpanded && !calibrating && !(s.evLock && keyguard)
    LaunchedEffect(hidden, onIslandVisible) { onIslandVisible?.invoke(!hidden) }
    val idleRateVisible = s.idleNetworkRate && !hidden && !showExpanded && !keyguard && !calibrating &&
        !(s.collapseOnShade && shadeOpen) && primary is Act.Idle
    if (onIdleNetworkVisible != null) {
        DisposableEffect(idleRateVisible) {
            onIdleNetworkVisible(idleRateVisible)
            onDispose { onIdleNetworkVisible(false) }
        }
    }
    val wakeBounds = remember { mutableStateOf(Rect.Zero) }

    // Спрятанный остров не ловит касания, даже пока уходит
    if (hidden) {
        SideEffect {
            onBodyBounds(if (timedHidden) wakeBounds.value else Rect.Zero)
            onBubbleBounds(Rect.Zero)
        }
    }
    val hiddenNow = rememberUpdatedState(hidden)
    val timedHiddenNow = rememberUpdatedState(timedHidden)

    // Где остров в окне — вокруг него рисуются эффекты пасхалки
    val body = remember { mutableStateOf(Rect.Zero) }
    val onBody = remember(onBodyBounds) {
        { r: Rect ->
            body.value = r
            onBodyBounds(if (hiddenNow.value) { if (timedHiddenNow.value) wakeBounds.value else Rect.Zero } else r)
        }
    }
    val onBubble = remember(onBubbleBounds) { { r: Rect -> onBubbleBounds(if (hiddenNow.value) Rect.Zero else r) } }
    val eggOn = egg && !calibrating

    // Остров меряется по своему размеру, а не по окну, и стоит сверху по центру окна
    var viewport by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    Box(Modifier.fillMaxSize().onSizeChanged { viewport = it }, contentAlignment = Alignment.TopCenter) {
        // Fluid Milk keeps its surface and touch window while showing the conversation.
        // The capsule (including any ongoing activity) stays independent of the banner.
        if (s.messageStyle == MessageStyle.MILK && !privateScreen && s.cardMessages && screenOn &&
            !calibrating && !shadeOpen && !minimal && !incoming && mode == ContextMode.NORMAL) {
            // Only observe animated bounds while a notification is actually being drawn.
            MilkBanner(banner, s, Rect.Zero, onBannerBounds, onBannerSampler = onBannerSampler, anchorProvider = {
                val rect = body.value
                when {
                    hidden || rect.isEmpty -> Rect.Zero
                    rotation < 0 -> Rect(viewport.width - rect.bottom, rect.left, viewport.width - rect.top, rect.right)
                    rotation > 0 -> Rect(rect.top, viewport.height - rect.right, rect.bottom, viewport.height - rect.left)
                    else -> rect
                }
            })
        }
        // Оплата: волны NFC и вспышка успеха вокруг острова, как в ролике
        if (!calibrating) PayEffects(primary, { body.value }, s)
        // Пасхалка: свечение за островом, вспышки и звёзды поверх
        if (eggOn) EggGlow { body.value }
        // «Скрывать пустой остров»: он не пропадает рывком, а уходит в камеру и выходит из неё
        val animateCamera = !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT
        AnimatedVisibility(
            !hidden,
            enter = when {
                s.expandStyle == ExpandStyle.INSTANT -> EnterTransition.None
                s.reduceEffects -> fadeIn()
                else -> fadeIn(tween(if (s.cameraReveal) 85 else 150))
            },
            exit = when {
                s.expandStyle == ExpandStyle.INSTANT -> ExitTransition.None
                s.reduceEffects -> fadeOut()
                else -> fadeOut(tween(135, delayMillis = if (s.cameraRetract) 95 else 0))
            },
        ) {
            val camera = transition.animateFloat(transitionSpec = {
                when {
                    !animateCamera -> snap()
                    targetState == EnterExitState.Visible && s.cameraReveal -> tween(325, easing = FastOutSlowInEasing)
                    targetState != EnterExitState.Visible && s.cameraRetract -> tween(230, easing = FastOutSlowInEasing)
                    else -> snap()
                }
            }, label = "camera aperture") { state ->
                if (state == EnterExitState.Visible || !animateCamera ||
                    state == EnterExitState.PreEnter && !s.cameraReveal ||
                    state == EnterExitState.PostExit && !s.cameraRetract) 1f else 0f
            }
            CompositionLocalProvider(LocalAperture provides camera,
                LocalActivities provides acts.filterNot { it.transient },
                LocalCycle provides cycleOrder(acts, next.order),
                LocalQuiet provides next.quiet,
                LocalToggleQuiet provides { id: String ->
                    val old = memory.quiet
                    memory = memory.copy(quiet = if (id in old) old - id else old + id)
                }) {
                val bubble = lastSecondary[0]?.withoutChargingWave(showExpanded)
                val rowStyle = remember(s, shadeOpen) {
                    if (s.collapseOnShade && shadeOpen && !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT)
                        s.copy(expandStyle = ExpandStyle.HYPEROS, durationPercent = 0, liquidExpand = false, fxBlur = false)
                    else s
                }
                IslandRow(slot, rowStyle, primary, showExpanded, lyrics, battery, bubbleVisible, bubble, calibrating,
                    onBody, onBubble, onBackdropShape, onBackdropSampler, rotation, onCircleSampler = onCircleSampler)
            }
        }
        val gps by com.akira.island.service.GpsIndicatorService.status.collectAsState()
        val satellite = gps == com.akira.island.service.GpsStatus.ACTIVE && !privateScreen
        if ((s.sensorStatus || satellite) && s.enabled && screenOn && rotation == 0 && !LocalIslandPreview.current) {
            SensorStatus(s.sensorStatusLeft, compactGap(s).value.toInt(),
                !hidden && !showExpanded && !calibrating && !shadeOpen && !primary.transient && !eggOn,
                sensors = s.sensorStatus, gps = satellite) { body.value }
        }
        if (timedHidden) CameraWakeTarget(s, onBounds = { r ->
            wakeBounds.value = r
            onBodyBounds(r)
        }) {
            IslandBus.lastTouch = SystemClock.elapsedRealtime()
            idleTimedOut = false
            idleWakeRevision++
        }
        if (eggOn) {
            EggSparks { body.value }
            EggDriver({ body.value }, s)
        }
        com.akira.island.face.FaceUnlockLayer(s, allowed = !calibrating && !shadeOpen &&
            !showExpanded && !eggOn)
    }
}

private val LocalAperture = androidx.compose.runtime.staticCompositionLocalOf<State<Float>?> { null }

internal fun apertureAxis(start: Float, progress: Float, delay: Float): Float =
    start + (1f - start) * ((progress - delay) / (1f - delay)).coerceIn(0f, 1f)

/** Only the area at the camera remains tappable after a timed hide, not the old wide capsule. */
@Composable
internal fun CameraWakeTarget(s: IslandSettings, onBounds: (Rect) -> Unit, onWake: () -> Unit) {
    val label = tr("Показать остров", "Show the island")
    Box(Modifier.layout { measurable, constraints ->
        val p = measurable.measure(constraints)
        val room = ((constraints.maxWidth - idleWidth(s).roundToPx() - 2 * ISLAND_PAD_DP.dp.roundToPx()) / 2).coerceAtLeast(0)
        layout(p.width, p.height) { p.place(s.offsetXDp.dp.roundToPx().coerceIn(-room, room), 0) }
    }.padding(ISLAND_PAD_DP.dp)) {
        Box(Modifier.size(s.widthDp.coerceIn(24f, 48f).dp, s.heightDp.coerceIn(24f, 48f).dp)
            .onGloballyPositioned { onBounds(it.boundsInWindow()) }
            .testTag("idle-island-wake")
            .semantics { contentDescription = label }
            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClickLabel = label, onClick = onWake))
    }
}

@Composable
internal fun IslandRow(
    slot: State<Dp>,
    s: IslandSettings,
    primary: Act,
    showExpanded: Boolean,
    lyrics: Lyrics?,
    battery: BatteryInfo,
    bubbleVisible: Boolean,
    bubbleAct: Act?,
    calibrating: Boolean,
    onBodyBounds: (Rect) -> Unit,
    onBubbleBounds: (Rect) -> Unit,
    onBackdropShape: ((BackdropGeometry) -> Unit)? = null,
    onBackdropSampler: (((() -> Unit)?) -> Unit)? = null,
    rotation: Int = 0,
    fixedViewport: Boolean = false,
    onCircleSampler: ((Boolean, (() -> Rect)?) -> Unit)? = null,
) {
    val extras by ExtrasRepo.state.collectAsState()
    val compactWidth = remember { mutableIntStateOf(0) }
    val wrapPreview = LocalIslandPreview.current && !fixedViewport
    val left = s.bubbleSide == BubbleSide.LEFT
    val detail by IslandBus.messageDetail.collectAsState()
    val bubbleDiameter = miniDiameter(primary, s)
    val thirdDiameter = miniDiameter(primary, s, third = true)
    val third = if (s.thirdActivity && bubbleVisible && bubbleAct != null && !wrapPreview) {
        LocalActivities.current.firstOrNull { it.id != primary.id && it.id != bubbleAct.id && !it.transient }
    } else null
    val viewport = LocalConfiguration.current.screenWidthDp.dp
    val fitsThird = third != null && compactWidth.intValue > 0 && with(LocalDensity.current) {
        val margin = if (extras.oppositeBubbles) maxOf(bubbleDiameter, thirdDiameter) + 6.dp
            else bubbleDiameter + thirdDiameter + 12.dp
        compactWidth.intValue.toDp() + (margin + ISLAND_PAD_DP.dp + abs(s.offsetXDp).dp) * 2 <= viewport
    }
    val split = extras.oppositeBubbles && fitsThird
    val areas = remember(onBubbleBounds) { BubbleAreas(onBubbleBounds) }
    val extraSlot = animateDpAsState(if (fitsThird && !split) thirdDiameter + 6.dp else 0.dp,
        if (s.reduceEffects || s.expandStyle == ExpandStyle.INSTANT) snap() else islandSpec(s), label = "third slot")
    val landscape = !LocalIslandPreview.current && IslandBus.landscape.collectAsState().value
    val moveBelow = !calibrating && !wrapPreview && !landscape && rotation == 0 &&
        shouldDropBelowStatusBar(primary, showExpanded, s, detail && !LocalIslandPreview.current)
    val below = if (moveBelow) (statusBarHeight() + 4.dp - s.topOffsetDp.dp).coerceAtLeast(0.dp) else 0.dp
    val drop = animateDpAsState(below, if (s.reduceEffects || s.expandStyle == ExpandStyle.INSTANT) snap() else islandSpec(s, settle = !moveBelow), label = "belowStatusBar")
    val paired = bubbleVisible && !showExpanded && !calibrating && !s.activityQueue &&
        primary !is Act.Idle && !primary.transient && !primary.urgent && primary.id !in LocalQuiet.current &&
        !(s.minimalCamera && landscape) &&
        !(primary is Act.MediaA && s.compactTrackInfo != CompactTrackInfo.NONE)
    val reserveBubble = paired || (primary is Act.MediaA && !showExpanded && bubbleVisible &&
        s.compactTrackInfo != CompactTrackInfo.NONE)
    val reportCompactWidth: (Int) -> Unit = remember { { compactWidth.intValue = it } }
    Layout(
        modifier = Modifier.padding(vertical = ISLAND_PAD_DP.dp),
        content = {
            BubbleSlot(bubbleVisible, bubbleAct, s, bubbleDiameter, thirdDiameter, areas.main, left,
                third.takeIf { fitsThird && !split }, onCircleSampler, extras.alarmIconSeconds)
            IslandBody(primary, showExpanded, s, lyrics, battery, calibrating, onBodyBounds,
                onBackdropShape, onBackdropSampler, onCompactWidth = reportCompactWidth, rotation = rotation, belowStatusBar = moveBelow,
                paired = paired, compactBubbleSpace = if (reserveBubble) bubbleDiameter + 6.dp else 0.dp)
            if (split) {
                DisposableEffect(areas) { onDispose { areas.opposite(Rect.Zero) } }
                BubbleSlot(true, third, s, thirdDiameter, thirdDiameter, areas.opposite, !left, null,
                    onCircleSampler, extras.alarmIconSeconds, thirdSlot = true)
            }
        },
    ) { children, constraints ->
        val pad = ISLAND_PAD_DP.dp.roundToPx()
        val offset = s.offsetXDp.dp.roundToPx()
        val maxBodyWidth = if (wrapPreview || !constraints.hasBoundedWidth) Constraints.Infinity
            else islandBodyWidthLimit(constraints.maxWidth, pad, 0)
        val loose = Constraints(maxWidth = maxBodyWidth, maxHeight = constraints.maxHeight)
        val dy = drop.value.roundToPx().coerceAtLeast(0)
        val bodyMaxHeight = if (constraints.hasBoundedHeight) (constraints.maxHeight - dy).coerceAtLeast(0) else Constraints.Infinity
        val body = children[1].measure(loose.copy(maxHeight = bodyMaxHeight))
        val bubble = children[0].measure(loose)
        val opposite = children.getOrNull(2)?.measure(loose)
        val width = if (constraints.hasBoundedWidth && !wrapPreview) constraints.maxWidth
            else (body.width + 2 * (bubble.width + pad)).coerceIn(constraints.minWidth, constraints.maxWidth)
        layout(width, maxOf(body.height + dy, bubble.height, opposite?.height ?: 0).coerceIn(constraints.minHeight, constraints.maxHeight)) {
            val oppositeSlot = if (opposite == null) 0 else opposite.width + 6.dp.roundToPx()
            val placement = islandPlacement(width, body.width, compactWidth.intValue, bubble.width,
                (slot.value + extraSlot.value).roundToPx(), pad, offset, left, oppositeSlot)
            val anchorHeight = if (bubbleVisible && !primary.transient)
                minOf(body.height, compactCapsuleHeight(primary, s).roundToPx()) else compactCapsuleHeight(primary, s).roundToPx()
            bubble.place(placement.bubbleX, ((anchorHeight - bubble.height) / 2).coerceAtLeast(-pad))
            if (opposite != null) {
                val x = if (left) placement.bodyX + body.width + 6.dp.roundToPx()
                    else placement.bodyX - oppositeSlot
                opposite.place(x, ((anchorHeight - opposite.height) / 2).coerceAtLeast(-pad))
            }
            body.place(placement.bodyX, dy)
        }
    }
}

/** Нужно ли опускать остров под строку состояния: всё, что шире/выше компактной капсулы у камеры. */
internal fun shouldDropBelowStatusBar(primary: Act, showExpanded: Boolean, s: IslandSettings, detail: Boolean = false): Boolean {
    if (!s.expandBelowStatusBar) return false
    if (showExpanded) return true
    return when (primary) {
        is Act.CallA -> primary.c.incoming
        is Act.PayA -> true
        is Act.NoticeA -> {
            val n = primary.n
            when {
                n.message != null && detail -> true
                n.style == NoticeStyle.MESSAGE && n.message != null && s.messageStyle == MessageStyle.ICON -> false
                n.style == NoticeStyle.MESSAGE && n.message != null && s.messageStyle == MessageStyle.PILL -> false
                n.style == NoticeStyle.PILL || (n.title.isBlank() && n.state == null) -> false
                else -> true
            }
        }
        else -> false
    }
}

internal fun islandBodyWidthLimit(viewportWidth: Int, padding: Int, bubbleSpace: Int): Int =
    (viewportWidth - 2 * (padding + bubbleSpace)).coerceAtLeast(0)

internal fun activityGlow(s: IslandSettings, torch: Boolean, download: Boolean, charging: Boolean,
    vpn: Boolean = false, app: String? = null): Long? =
    s.glowingEvent(emptyMap(), torch, download, charging, vpn, app)?.let(s::eventColor)

/** Both sides share one touch window. Each circle still has its own hit target and blur. */
private class BubbleAreas(val report: (Rect) -> Unit) {
    private var a = Rect.Zero
    private var b = Rect.Zero
    val main: (Rect) -> Unit = { a = it; publish() }
    val opposite: (Rect) -> Unit = { b = it; publish() }

    private fun publish() = report(when {
        a.isEmpty -> b
        b.isEmpty -> a
        else -> Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom))
    })
}

internal data class IslandPlacement(val bodyX: Int, val bubbleX: Int)

internal fun islandPlacement(
    width: Int,
    body: Int,
    compact: Int,
    bubble: Int,
    slot: Int,
    pad: Int,
    offset: Int,
    left: Boolean,
    oppositeSlot: Int = 0,
): IslandPlacement {
    val anchor = if (compact > 0) minOf(body, compact) else body
    val extent = slot.coerceAtLeast(0)
    val half = maxOf((body + 1) / 2, (anchor + 1) / 2 + maxOf(extent, oppositeSlot))
    val room = (width / 2 - half - pad).coerceAtLeast(0)
    val center = width / 2 + offset.coerceIn(-room, room)
    val bubbleX = if (left) center - anchor / 2 - extent else center + anchor / 2 + extent - bubble
    return IslandPlacement(center - body / 2, bubbleX)
}

@Composable
private fun BubbleSlot(visible: Boolean, act: Act?, s: IslandSettings, diameter: Dp, thirdDiameter: Dp, onBounds: (Rect) -> Unit, left: Boolean, third: Act?,
    onCircleSampler: ((Boolean, (() -> Rect)?) -> Unit)?, alarmSeconds: Int, thirdSlot: Boolean = false) {
    val sampler = onCircleSampler.takeIf { visible && s.usesBackdropBlur }
    // Count only time the icon is actually presented, including a third slot.
    val alarm = (act as? Act.AlarmA)?.a ?: (third as? Act.AlarmA)?.a
    if (visible && alarm != null && alarmSeconds > 0 && !LocalIslandPreview.current &&
        IslandBus.screenOn.collectAsState().value && IslandBus.overlayVisible.collectAsState().value &&
        !IslandBus.shadeOpen.collectAsState().value) {
        LaunchedEffect(alarm.reportedAt, alarm.pkg, alarmSeconds) {
            delay(alarmSeconds * 1_000L)
            if (!IslandBus.expanded.value) IslandBus.hideAlarmIcon(alarm, alarmSeconds)
        }
    }
    LaunchedEffect(visible) { if (!visible) onBounds(Rect.Zero) }
    Box {
        val drop = TransformOrigin(if (left) 1f else 0f, 0.5f)
        val enter = fadeIn(tween(135, easing = FastOutSlowInEasing))
        val exit = fadeOut(tween(120))
        AnimatedVisibility(
            visible && act != null,
            enter = when {
                s.expandStyle == ExpandStyle.INSTANT -> EnterTransition.None
                s.reduceEffects -> enter
                else -> scaleIn(islandSpec(s), initialScale = 0.62f, transformOrigin = drop) + enter
            },
            exit = when {
                s.expandStyle == ExpandStyle.INSTANT -> ExitTransition.None
                s.reduceEffects -> exit
                else -> scaleOut(islandSpec(s), targetScale = 0.72f, transformOrigin = drop) + exit
            },
        ) {
            if (act != null) Row(Modifier.onGloballyPositioned {
                onBounds(if (visible) it.boundsInWindow() else Rect.Zero)
            }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (third != null && left) androidx.compose.runtime.key(third.id) { IslandTextTheme(s) { BubbleContent(third, s, thirdDiameter, true, left, sampler) } }
                androidx.compose.runtime.key(act.id) { IslandTextTheme(s) { BubbleContent(act, s, diameter, thirdSlot, left, sampler) } }
                if (third != null && !left) androidx.compose.runtime.key(third.id) { IslandTextTheme(s) { BubbleContent(third, s, thirdDiameter, true, left, sampler) } }
            }
        }
    }
}

@Composable
internal fun IslandBody(
    primary: Act,
    expanded: Boolean,
    s: IslandSettings,
    lyrics: Lyrics?,
    battery: BatteryInfo,
    calibrating: Boolean,
    onBounds: (Rect) -> Unit,
    onBackdropShape: ((BackdropGeometry) -> Unit)? = null,
    onBackdropSampler: (((() -> Unit)?) -> Unit)? = null,
    onCompactWidth: ((Int) -> Unit)? = null,
    rotation: Int = 0,
    belowStatusBar: Boolean = false,
    paired: Boolean = false,
    compactBubbleSpace: Dp = 0.dp,
) {
    val preview = LocalIslandPreview.current
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val swipeHaptic = rememberHaptic(HapticKind.SWIPE)
    val holdHaptic = rememberHaptic(HapticKind.HOLD)
    val activities by rememberUpdatedState(LocalCycle.current)
    val scope = rememberCoroutineScope()
    val conf = LocalConfiguration.current
    // Раскрытый остров iPhone — 371 pt при ширине экрана 393 pt, то есть по 11 с каждой стороны;
    // «Ширина раскрытого острова» в «Оформлении» делает его уже
    val expandedWidth = expandedWidth(conf.screenWidthDp.dp, s)
    val h = s.heightDp.dp

    val cornerDefault = when {
        expanded && s.activityQueue -> 32.dp
        expanded && primary is Act.TorchA -> 46.dp
        expanded -> ExpandedIslandCorner
        primary is Act.NoticeA && primary.n.style == NoticeStyle.MESSAGE && s.messageStyle == MessageStyle.PILL -> 40.dp
        primary is Act.NoticeA && (primary.n.style == NoticeStyle.MESSAGE || primary.n.style == NoticeStyle.EGG) -> 38.dp
        primary is Act.NoticeA && primary.n.style == NoticeStyle.UPDATE -> 38.dp
        primary is Act.NoticeA && primary.n.style == NoticeStyle.WIDE && primary.n.title.isNotBlank() -> noticeHeight(s) / 2
        primary is Act.NoticeA && (primary.n.style == NoticeStyle.PAY_DONE ||
            primary.n.style == NoticeStyle.LIVE || primary.n.style == NoticeStyle.ALARM || primary.n.style == NoticeStyle.SENT) -> noticeHeight(s) / 2
        primary is Act.PayA -> noticeHeight(s) / 2
        primary is Act.CallA && primary.c.incoming -> callHeight(s) / 2
        primary is Act.Idle -> h / 2
        else -> activeHeight(s) / 2
    }
    val realDetail by IslandBus.messageDetail.collectAsState()
    val detail = realDetail && !preview && primary is Act.NoticeA && primary.n.message != null
    val large = primary is Act.PayA || (primary is Act.CallA && primary.c.incoming) ||
        s.usesCardSurface(expanded, (primary as? Act.NoticeA)?.n?.style, detail)
    val extras by ExtrasRepo.state.collectAsState()
    val look = if (large && !LocalGlobalAppearance.current) extras.cardLooks[primary.cardKind().name] else null
    val surface = remember(s, look) { s.withCardLook(look) }
    val radius = if (large) s.expandedCornerRadius else s.cornerRadius
    val cornerTarget = if (radius >= 0) radius.dp else cornerDefault
    // Скругление читается при рисовании: кадр раскрытия перерисовывает рамку и стекло, а не пересобирает остров
    val liquid = s.liquidExpand && !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT
    val corner = animateDpAsState(cornerTarget,
        islandSpec(s, settle = !expanded), label = "corner")
    val shoulder = s.notchShoulder()
    val shoulderPx = with(LocalDensity.current) { shoulder.roundToPx() }
    val shape = remember(corner, s.notch, shoulder) { AnimatedIslandShape(corner, s.notch, shoulder) }
    val accent = primary.surfaceAccent()
    val scene = primary.motionFrame(expanded).copy(paired = paired, compactBubbleSpace = compactBubbleSpace)
    // An in-flight press or drag belongs to the card and phase on which it began.
    // In particular, never turn a press on a countdown into an alarm acknowledgement.
    val gestureNotice = (primary as? Act.NoticeA)?.n?.deliveryId
    val frames = updateTransition(scene, label = "island")
    // Keep the same playhead through a quick reversal. Only draw/layer code reads each tick.
    val opening = if (liquid) frames.animateFloat(
        transitionSpec = { islandSpec(s, settle = !targetState.expanded) }, label = "liquidOpen"
    ) { if (it.expanded) 1f else 0f } else null
    val gradientMedia = (primary as? Act.MediaA)?.m?.takeIf { look == null && (expanded || liquid) && s.playerGradient && !calibrating }
    val playerLightActive = expanded && gradientMedia != null
    val playerTouch = remember(playerLightActive) { mutableStateOf(PlayerLightTouch()) }
    val cardRotation = if (s.expandStyle == ExpandStyle.SOFT &&
        (frames.currentState.expanded || frames.targetState.expanded)) rotation else 0
    val waveArtwork = (primary as? Act.MediaA)?.m?.art?.takeIf {
        (expanded || liquid && (frames.currentState.expanded || frames.isRunning)) && look == null && !calibrating && s.playerStyle == PlayerStyle.WAVES
    }
    val animateBackdrop = !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT
    // Discard the previous material's artwork opacity on selection, not the content or gestures.
    val playerBackdrop = androidx.compose.runtime.key(s.material, look != null) {
        wavesArtworkBackdrop(waveArtwork, animate = animateBackdrop, rotation = cardRotation, opening = opening)
            .then(playerGradient(gradientMedia, s.usesBackdropBlur, animated = animateBackdrop, rotation = cardRotation, opening = opening))
    }
    val playerHighlight = if (expanded && gradientMedia != null)
        Modifier.playerTouchHighlight(gradientMedia, playerTouch, s.reduceEffects) else Modifier

    // Свечение цвета обложки, пока играет музыка («Эффекты»): с треком цвет плавно меняется, с паузой гаснет
    val playingMedia = (primary as? Act.MediaA)?.m?.takeIf { it.playing }
    val lastArt = remember { arrayOf(Color.White) }
    if (playingMedia != null) lastArt[0] = playingMedia.accent
    val sample = if (preview) LocalEventSample.current else null
    val event = if (s.stateGlow && sample != null) sample.takeUnless { extras.eventLights[it] == EventLight.OFF }
    else if (s.stateGlow) {
        val torchOn = if (preview) primary is Act.TorchA else IslandBus.torch.collectAsState().value.on
        val downloading = if (preview) primary is Act.ProgressA else IslandBus.progress.collectAsState().value.values.any {
            it.transferDetails?.direction == com.akira.island.core.TransferDirection.DOWN &&
                (it.indeterminate || it.progress < it.max)
        }
        val vpn = s.vpnGlow && !preview && com.akira.island.service.SystemEventObservation.state.collectAsState().value.vpn == true
        val app = if (!preview && s.glowApps.isNotEmpty() && !IslandBus.keyguard.collectAsState().value)
            IslandBus.foregroundPackage.collectAsState().value else null
        s.glowingEvent(extras.eventLights, torchOn, downloading, battery.charging, vpn, app)
    } else null
    val stateTint = event?.let(s::eventColor)
    val motion = extras.eventLights[event] ?: EventLight.DEFAULT
    val pulse = when {
        stateTint == null -> s.glowPulse
        motion == EventLight.DEFAULT -> s.stateGlowPulse
        else -> motion == EventLight.BREATHE
    }
    val glowOn = !s.reduceEffects && !calibrating && (stateTint != null || s.fxGlow && playingMedia != null)
    val glowAlpha = animateFloatAsState(if (glowOn) 1f else 0f, tween(500), label = "glowAlpha")
    val glowTint = animateColorAsState(stateTint?.let { Color(it) } ?: if (s.glowCustomColor) Color(s.glowColor) else lastArt[0], tween(500), label = "glowTint")
    val glowClock = rememberFxClock(glowOn && (pulse || motion.moves))
    val moving = if (glowOn && motion.moves && stateTint != null) remember(motion, stateTint) {
        MovingLight(motion, Color(stateTint))
    } else null
    val ambientOn = glowOn && (if (stateTint != null) motion == EventLight.DEFAULT && s.gradientGlow else s.glowAmbient && !s.glowCustomColor)
    val ambient = if (ambientOn) remember { AmbientGlow() } else null
    val ambientBitmap = if (stateTint == null) playingMedia?.art else null
    val ambientFallback = stateTint?.let { Color(it) } ?: playingMedia?.accent
    LaunchedEffect(ambient, ambientBitmap, ambientFallback) {
        if (ambient == null || ambientFallback == null) return@LaunchedEffect
        val colors = ambientBitmap?.let { withContext(Dispatchers.Default) { ambientColors(it) } }
        val first = !ambient.ready
        ambient.retarget(colors ?: ambientColorsFromTint(ambientFallback.toArgb()))
        if (first) ambient.progress = 1f
        else animate(0f, 1f, animationSpec = tween(500, easing = FastOutSlowInEasing)) { value, _ -> ambient.progress = value }
    }

    // «Как Фрукт» uses the original 82 ms squeeze and rebound at the default
    // tempo. A single signed value keeps both axes in phase on a quick reversal.
    val jelly = remember { Animatable(0f, visibilityThreshold = .0002f) }
    var previousExpanded by remember { mutableStateOf(expanded) }
    val elastic = !s.notch && s.expandStyle == ExpandStyle.FRUIT && !s.reduceEffects && s.elasticity != Elasticity.NONE
    LaunchedEffect(expanded, elastic, s.elasticity, s.durationPercent) {
        val changed = previousExpanded != expanded
        previousExpanded = expanded
        if (!changed || !elastic) {
            jelly.snapTo(0f)
            return@LaunchedEffect
        }
        val tempo = motionScale(s)
        val amplitude = .045f * (1.25f - s.elasticity.damping)
        jelly.animateTo(if (expanded) amplitude else -amplitude, tween((82 * tempo).toInt()))
        jelly.animateTo(0f, spring(dampingRatio = (s.elasticity.damping + .12f).coerceAtMost(1f),
            stiffness = 340f / (tempo * tempo)))
    }
    // Оттягивание вниз пальцем
    val aperture = LocalAperture.current
    val pull = remember { Animatable(0f) }
    val pageOffset = remember(scene) { Animatable(0f) }
    var pageTurn by remember { mutableStateOf<PageTurn?>(null) }
    LaunchedEffect(scene, pageTurn) {
        if (pageTurn != null) {
            delay(420L)
            pageTurn = null
        }
    }
    val pressScale = remember { Animatable(1f) }

    // Liquid Glass: при смене содержимого по стеклу пробегает блик, при наклоне телефона блики сдвигаются
    val tilt = IslandBus.glassTilt.collectAsState()
    val previewTilt = LocalGlassTilt.current
    val sheen = remember { Animatable(-1f) }
    LaunchedEffect(primary.id, expanded, s.material, s.reduceEffects) {
        sheen.snapTo(-1f)
        if (!s.liquidGlass || s.reduceEffects) return@LaunchedEffect
        sheen.snapTo(0f)
        sheen.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
        sheen.snapTo(-1f)
    }

    // Короткая пилюля (режим звука) вздрагивает вбок, как остров на iPhone при переключении «Звонок/Бесшумно»
    val shake = remember { Animatable(0f) }
    val pillId = (primary as? Act.NoticeA)?.n?.takeIf { it.style == NoticeStyle.PILL && it.state != null }?.id
    val shakeEnabled = s.fxShake && !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT
    LaunchedEffect(pillId, shakeEnabled) {
        if (pillId != null && shakeEnabled) {
            shake.animateTo(-4.5f, tween(65, easing = FastOutSlowInEasing))
            shake.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 440f))
        } else shake.snapTo(0f)
    }

    val current by rememberUpdatedState(primary)
    val isExpanded by rememberUpdatedState(expanded)
    val settings by rememberUpdatedState(s)
    val holdSource = s.phoneGestures && !primary.transient && !primary.urgent && primary.pkg != null
    val realEgg by IslandBus.egg.collectAsState()
    val egg = realEgg && !preview
    // Native material follows the drawn contour, including spring/drag transforms.
    // Touch bounds retain their existing behavior.
    val reportedBackdrop = remember { arrayOfNulls<BackdropGeometry>(1) }
    val backdropCoordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val backdropDensity = LocalDensity.current
    fun reportBackdrop() {
        if (s.usesBackdropBlur && !preview && onBackdropShape != null) {
            val c = backdropCoordinates[0]?.takeIf { it.isAttached && it.size.width > 0 && it.size.height > 0 } ?: return
            val origin = c.localToWindow(Offset.Zero)
            val x = c.localToWindow(Offset(c.size.width.toFloat(), 0f))
            val y = c.localToWindow(Offset(0f, c.size.height.toFloat()))
            val scale = maxOf((x-origin).getDistance()/c.size.width, (y-origin).getDistance()/c.size.height)
            // Android blur windows are convex. Keep the blur in the central body
            // so that no rectangle leaks through either concave shoulder.
            val inset = shoulderPx.toFloat().coerceAtMost(c.size.width * .25f)
            val area = if (inset == 0f) c.boundsInWindow() else {
                val p = c.localToWindow(Offset(inset, 0f))
                val q = c.localToWindow(Offset(c.size.width - inset, c.size.height.toFloat()))
                Rect(minOf(p.x, q.x), minOf(p.y, q.y), maxOf(p.x, q.x), maxOf(p.y, q.y)).intersect(c.boundsInWindow())
            }
            val geometry = BackdropGeometry(area,
                with(backdropDensity) { corner.value.coerceAtLeast(0.dp).toPx() }*scale,
                with(backdropDensity) { (if (s.notch) 0.dp else corner.value.coerceAtLeast(0.dp)).toPx() }*scale,
                !calibrating && !egg && scale.isFinite(), large, look)
            if (reportedBackdrop[0] != geometry) {
                reportedBackdrop[0] = geometry
                onBackdropShape(geometry)
            }
        }
    }
    val trackBackdrop = s.usesBackdropBlur && !preview && onBackdropShape != null
    if (trackBackdrop && onBackdropSampler != null) {
        DisposableEffect(onBackdropSampler, onBackdropShape, s.material, s.notch, shoulderPx,
            large, calibrating, egg, backdropDensity, look, corner) {
            reportedBackdrop[0] = null
            onBackdropSampler { reportBackdrop() }
            // Even when the pill is static, seed the first frame from the last layout.
            reportBackdrop()
            onDispose { onBackdropSampler(null) }
        }
    }
    Box(
        Modifier
            .onGloballyPositioned { onBounds(it.boundsInWindow()) }
            .graphicsLayer {
                // Пасхалка: остров подпрыгивает в такт песни; оплата прошла — на миг подрастает
                val bump = if (preview) 1f else Egg.bump() * PayFx.pop.floatValue
                scaleX = if (s.notch) 1f else pressScale.value * (1f - jelly.value) * (1f + 0.03f * pull.value) * bump
                scaleY = if (s.notch) 1f else pressScale.value * (1f + jelly.value) * (1f + 0.08f * pull.value) * bump
                translationX = shake.value.dp.toPx()
                transformOrigin = TransformOrigin(0.5f, 0f)
                val reveal = aperture?.value ?: 1f
                if (reveal < 1f && size.width > 0f && size.height > 0f) {
                    val seed = minOf(13.dp.toPx(), size.height, size.width)
                    // The lens opens vertically before stretching sideways. On the way
                    // back, its centre stays at the calibrated camera, even off-axis.
                    scaleX *= apertureAxis(seed / size.width, reveal, .15f)
                    scaleY *= apertureAxis(seed / size.height, reveal, 0f)
                    transformOrigin = TransformOrigin(.5f, if (s.notch) 0f else (h.toPx() / (2 * size.height)).coerceIn(0f, .5f))
                }
            }
            // Keep the post-transform coordinates while solid, too. Changing the material
            // alone does not guarantee a layout pass or a fresh positioning callback.
            .onGloballyPositioned {
                backdropCoordinates[0] = it
                if (trackBackdrop) reportBackdrop()
            }
            .then(if (trackBackdrop && onBackdropSampler == null) Modifier.drawWithContent {
                reportBackdrop()
                drawContent()
            } else Modifier)
            .then(if ((s.fxGlow || s.stateGlow) && !s.reduceEffects && !calibrating) Modifier.drawBehind {
                val opacity = glowAlpha.value
                if (opacity <= 0f) return@drawBehind
                val radiusPx = corner.value.coerceAtLeast(0.dp).toPx()
                val breath = if (pulse) glowBreath(glowClock.value) else 1f
                val balance = if (s.glowBalance) glowBalance(glowTint.value, compact = !large) else 1f
                val alpha = (opacity * breath * balance).coerceAtMost(1f)
                inset(horizontal = shoulder.toPx().coerceAtMost(size.width * .25f), vertical = 0f) {
                    if (moving != null) {
                        moving.position(size, glowClock.value)
                        glowRings(moving.brush, moving.path, alpha, radiusPx, s.notch,
                            s.glowStrength / 100f, s.glowSpread.dp, s.glowSoftness)
                    } else if (ambientOn && ambient?.ready == true) {
                        ambientIslandGlow(ambient, alpha, radiusPx, s.notch, s.glowStrength / 100f, s.glowSpread.dp, s.glowSoftness)
                    } else {
                        islandGlow(glowTint.value, alpha, radiusPx, s.notch, s.glowStrength, s.glowSpread, s.glowSoftness)
                    }
                }
            } else Modifier)
            .then(
                if (calibrating) Modifier.clip(shape).background(CalibrationRed).border(2.dp, Color.White, shape)
                else Modifier.islandSurface(surface, large, shape, accent,
                    tilt = { previewTilt ?: tilt.value }, sheen = { sheen.value },
                    artworkBackdrop = playerBackdrop, touchHighlight = playerHighlight, rotation = cardRotation),
            )
            .then(
                if (egg && !calibrating) {
                    Modifier.drawWithContent {
                        drawContent()
                        eggRim(corner.value.coerceAtLeast(0.dp).toPx(), s.notch)
                    }
                } else {
                    Modifier
                },
            )
            .then(if (playerLightActive) Modifier.trackPlayerLight(playerTouch) else Modifier)
            .then(if (preview) Modifier else Modifier
            // Любое касание — раскрытый остров не свернётся сам из-под пальца
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        IslandBus.lastTouch = SystemClock.elapsedRealtime()
                    }
                }
            }
            .pointerInput(s.doubleTapAction != TapAction.NOTHING, holdSource, s.longPressAction != TapAction.NOTHING, scene, gestureNotice) {
                val doubleOn = settings.doubleTapAction != TapAction.NOTHING
                val longOn = holdSource || settings.longPressAction != TapAction.NOTHING
                val onDouble: ((Offset) -> Unit)? = if (!doubleOn) null else {
                    { _: Offset ->
                        perform(context, settings.doubleTapAction, current)
                    }
                }
                val onLong: ((Offset) -> Unit)? = if (!longOn) null else {
                    { _: Offset ->
                        holdHaptic()
                        if (holdSource) openActivitySource(context, current)
                        else perform(context, settings.longPressAction, current)
                    }
                }
                detectTapGestures(
                    onPress = {
                        haptic()
                        if (!isExpanded && !settings.reduceEffects && settings.expandStyle != ExpandStyle.INSTANT && !settings.notch) {
                            val press = scope.launch { pressScale.animateTo(0.964f, tween(70)) }
                            try { tryAwaitRelease() } finally {
                                press.cancel()
                                scope.launch { pressScale.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 520f)) }
                            }
                        }
                    },
                    onTap = { onTap(context, current, isExpanded, settings) },
                    onDoubleTap = onDouble,
                    onLongPress = onLong,
                )
            }
            .pointerInput(rotation, scene, gestureNotice) {
                val threshold = 36.dp.toPx()
                val side = 56.dp.toPx()
                var dx = 0f
                var dy = 0f
                detectDragGestures(
                    onDragStart = {
                        dx = 0f
                        dy = 0f
                    },
                    onDragEnd = {
                        scope.launch { pull.animateTo(0f, spring(dampingRatio = 0.45f)) }
                        val vertical = abs(dy) > abs(dx)
                        val destination = if (!isExpanded && !vertical && abs(dx) > side && settings.swipeActivities)
                            activityNeighbor(activities, current, dx) else null
                        if (destination == null) scope.launch {
                            pageOffset.animateTo(0f, spring(dampingRatio = .9f, stiffness = 510f))
                        }
                        val act = current
                        when {
                            !isExpanded && vertical && dy > threshold && settings.swipeExpand && !act.transient &&
                                act.canExpand(settings) -> {
                                swipeHaptic()
                                Controls.expand(act.expansionTarget)
                            }
                            isExpanded && collapseSwipe(dx, dy, threshold,
                                if (settings.expandStyle == ExpandStyle.SOFT) rotation else 0) -> {
                                swipeHaptic()
                                Controls.collapse()
                            }
                            // Смахнуть уведомление вверх, как баннер на iPhone. Порог полный, чтобы палец,
                            // чуть съехавший при нажатии «Ответить», не убирал плашку.
                            !isExpanded && vertical && dy < -threshold && act is Act.NoticeA -> {
                                if (swipeNotice(act.n, settings)) swipeHaptic()
                            }
                            // Подсказку оплаты тоже можно смахнуть
                            !isExpanded && vertical && dy < -threshold && act is Act.PayA -> PayMonitor.clearReady()
                            // И входящий звонок, если не хочется отвечать: звонок идёт дальше, но остров свободен
                            !isExpanded && vertical && dy < -threshold && act is Act.CallA && act.c.incoming -> {
                                swipeHaptic()
                                Controls.hideIncomingCall()
                            }
                            destination != null -> {
                                swipeHaptic()
                                pageTurn = PageTurn(act.id, destination.id, if (dx < 0) -1 else 1)
                                IslandBus.focus.value = destination.id
                            }
                            !isExpanded && !vertical && abs(dx) > side && act is Act.MediaA && settings.swipeTracks -> {
                                swipeHaptic()
                                // Как в ПК-версии: толкнуть влево — следующий трек
                                if (dx < 0) Controls.next(act.m.pkg, act.m.sessionToken) else Controls.prev(act.m.pkg, act.m.sessionToken)
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { pull.animateTo(0f) }
                        scope.launch { pageOffset.animateTo(0f) }
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        dx += amount.x
                        dy += amount.y
                        if (!isExpanded && settings.swipeActivities && !settings.reduceEffects &&
                            settings.expandStyle != ExpandStyle.INSTANT && activities.size > 1 &&
                            !current.transient && !current.urgent && (abs(dx) > abs(dy) || pageOffset.value != 0f)) {
                            val shift = if (abs(dx) > abs(dy) && activityNeighbor(activities, current, dx) != null)
                                (dx / side).coerceIn(-1.6f, 1.6f) else 0f
                            scope.launch { pageOffset.snapTo(shift) }
                        }
                        if (!isExpanded && settings.swipeExpand && abs(dy) > abs(dx) && current.canExpand(settings)) {
                            scope.launch { pull.snapTo((dy / (threshold * 3)).coerceIn(0f, 1f)) }
                        }
                    },
                )
            })
            .padding(horizontal = shoulder),
    ) {
        // Keep live updates such as track position in the same scene.
        val viewport = remember { mutableStateOf(IntSize.Zero) }
        frames.AnimatedContent(
            modifier = if (liquid) Modifier.onSizeChanged { viewport.value = it } else Modifier,
            contentAlignment = Alignment.TopCenter,
            transitionSpec = {
                val resizing = initialState.expanded != targetState.expanded
                val playerChange = !resizing && initialState.idlePlayerPair(targetState)
                val softCard = s.softExpansion && (initialState.expanded || targetState.expanded)
                val turn = pageTurn?.takeIf { !resizing && !targetState.expanded && !s.reduceEffects &&
                    it.from == initialState.activityId && it.to == targetState.activityId }
                val change = when {
                    s.expandStyle == ExpandStyle.INSTANT -> EnterTransition.None togetherWith ExitTransition.None
                    turn != null -> {
                        val ms = (190 * motionScale(s)).toInt().coerceIn(120, 330)
                        (slideInHorizontally(tween(ms, easing = ExpoOut)) { -turn.direction * it / 2 } +
                            fadeIn(tween(ms * 3 / 4))) togetherWith
                            (slideOutHorizontally(tween(ms)) { turn.direction * it / 2 } + fadeOut(tween(ms / 2)))
                    }
                    playerChange -> playerHandoff(s, targetState.activityId != Act.Idle.id)
                    initialState.expanded && targetState.expanded &&
                        initialState.mediaRecorderPair(targetState) -> {
                        val half = if (s.reduceEffects) 0 else 120
                        fadeIn(tween(half, delayMillis = half)) togetherWith fadeOut(tween(half))
                    }
                    liquid && (resizing || !targetState.expanded) -> EnterTransition.None togetherWith ExitTransition.None
                    softCard -> softContentChange(s, resizing, targetState.expanded)
                    initialState.expanded && targetState.expanded -> switchExpandedActivity(s)
                    s.expandStyle == ExpandStyle.HYPEROS -> {
                        val ms = quickExpansionDurationMs(s, closing = !targetState.expanded)
                        fadeIn(tween(ms * 2 / 3, easing = ExpoOut)) togetherWith fadeOut(tween(ms / 2))
                    }
                    s.notch ->
                        fadeIn(tween(140, easing = ExpoOut)) togetherWith fadeOut(tween(155))
                    else -> classicChange(s)
                }
                change.using(SizeTransform(clip = !s.notch && android.os.Build.VERSION.SDK_INT > 30) { _, _ ->
                    // A new compact activity can replace the target before the island has finished closing.
                    // Settle without a bounce so the shape cannot shrink through the compact capsule.
                    when {
                        playerChange && !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT ->
                            tween(pageMotionMs(s), easing = ExpoOut)
                        resizing -> expansionSizeSpec(s, opening = targetState.expanded)
                        softCard -> softExpansionSpec(s, resizing)
                        else -> islandSpec(s, settle = !targetState.expanded)
                    }
                })
            },
        ) { frame ->
            val act = sceneActivity(frame, scene, primary).withoutChargingWave(expanded)
            val reportWidth = if (frame == scene && !frame.expanded && onCompactWidth != null)
                Modifier.onSizeChanged { onCompactWidth(it.width + 2 * shoulderPx) } else Modifier
            val contentMotion = when {
                // Use a single fade for this handoff. A second liquid alpha would
                // make the foreground disappear at the midpoint.
                frames.currentState.expanded == frames.targetState.expanded &&
                    frames.currentState.idlePlayerPair(frames.targetState) -> Modifier
                opening != null -> liquidFlow(frame.expanded, opening, viewport, jelly.asState(), s,
                    resizingNotch = frames.currentState.expanded != frames.targetState.expanded,
                    alignCover = act is Act.MediaA && !frame.paired && rotation == 0 && !s.activityQueue)
                frames.currentState.expanded && frames.targetState.expanded -> Modifier
                s.softExpansion && (frames.currentState.expanded || frames.targetState.expanded) -> Modifier
                s.notch || s.expandStyle == ExpandStyle.INSTANT || s.expandStyle == ExpandStyle.HYPEROS -> Modifier
                else -> classicFlow(s)
            }
            // Reserve room only in the compact layout. Applying this to the parent
            // reflows the outgoing player on the very first frame of a collapse.
            val fitAtCamera = if (!frame.expanded && frame.compactBubbleSpace > 0.dp) Modifier.layout { measurable, constraints ->
                val width = if (constraints.hasBoundedWidth)
                    islandBodyWidthLimit(constraints.maxWidth, 0, frame.compactBubbleSpace.roundToPx()).coerceAtLeast(constraints.minWidth)
                else constraints.maxWidth
                val capsule = measurable.measure(constraints.copy(maxWidth = width))
                layout(capsule.width, capsule.height) { capsule.place(0, 0) }
            } else if (frame.expanded && s.expandStyle == ExpandStyle.SOFT) Modifier.layout { measurable, constraints ->
                val width = if (constraints.hasBoundedWidth) {
                    val minimum = (if (rotation == 0) 240.dp else 180.dp).roundToPx()
                    softExpansionWidth(constraints.maxWidth, s.offsetXDp.dp.roundToPx(), minimum)
                        .coerceAtLeast(constraints.minWidth)
                } else constraints.maxWidth
                val card = measurable.measure(constraints.copy(maxWidth = width))
                layout(card.width, card.height) { card.place(0, 0) }
            } else Modifier
            val swapping = frames.isRunning && frames.currentState.mediaRecorderPair(frames.targetState)
            val block = if (swapping || frame != scene && frame.mediaRecorderPair(scene)) {
                Modifier.clearAndSetSemantics {}.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                    }
                }
            } else Modifier
            // Keep the outgoing layer at its last finger position through the handoff.
            val outgoing = remember(frame) { arrayOf(pageOffset) }
            val offset = if (frame == scene) pageOffset else outgoing[0]
            // A rapid swipe back can reuse a layer before its exit has finished.
            if (frame == scene) SideEffect { outgoing[0] = pageOffset }
            val drag = if (!frame.expanded && s.swipeActivities && !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT)
                Modifier.graphicsLayer {
                    translationX = offset.value * minOf(size.width * .24f, 44.dp.toPx())
                    alpha = 1f - .22f * abs(offset.value)
                } else Modifier
            Box(reportWidth.then(drag).then(contentMotion).then(fitAtCamera).then(block)) {
                if (frame.expanded && s.expandStyle == ExpandStyle.SOFT && rotation != 0) {
                    val scroll = rememberScrollState()
                    val inset = cameraInset(s)
                    Box(Modifier.uprightSideCard(rotation).absolutePadding(
                        left = if (rotation < 0) inset else 0.dp,
                        right = if (rotation > 0) inset else 0.dp,
                    ).verticalScroll(scroll, enabled = scroll.maxValue > 0)) {
                        ExpandedContent(act, s, lyrics, battery, expandedWidth, sideCamera = true)
                    }
                } else if (frame.expanded) ExpandedContent(act, s, lyrics, battery, expandedWidth, sideCamera = belowStatusBar)
                else if (frame.paired) IslandTextTheme(s) { PairedCapsule(act, s) }
                else CompactContent(act, s, expandedWidth, belowStatusBar)
            }
        }
    }
}

private fun softContentChange(s: IslandSettings, resizing: Boolean, opening: Boolean): ContentTransform {
    val duration = softExpansionDurationMs(s, resizing, closing = !opening)
    val delay = if (resizing && opening) duration / 6 else 0
    val enter = fadeIn(tween(duration * 2 / 3, delayMillis = delay, easing = SoftExpansionEasing))
    val exit = fadeOut(tween(duration * 2 / 3))
    if (!resizing || !opening) return enter togetherWith exit
    return (enter + slideInVertically(tween(duration, easing = SoftExpansionEasing)) { it / 18 }) togetherWith exit
}

internal fun pageMotionMs(s: IslandSettings): Int =
    if (s.expandStyle == ExpandStyle.HYPEROS) quickExpansionDurationMs(s, false)
    else (255 * motionScale(s)).toInt().coerceIn(165, 380)

private fun Frame.idlePlayerPair(other: Frame) =
    (activityId == Act.Idle.id && other.activityId.startsWith("media")) ||
        (other.activityId == Act.Idle.id && activityId.startsWith("media"))

private fun playerHandoff(s: IslandSettings, entering: Boolean): ContentTransform {
    if (s.reduceEffects) return fadeIn(tween(110)) togetherWith fadeOut(tween(90))
    val duration = pageMotionMs(s)
    val direction = if (entering) 1 else -1
    val enter = fadeIn(tween(duration * 3 / 4, easing = FastOutSlowInEasing)) +
        scaleIn(tween(duration, easing = ExpoOut), initialScale = .91f) +
        slideInVertically(tween(duration, easing = ExpoOut)) { direction * it / 9 }
    val exit = fadeOut(tween(duration / 2)) + scaleOut(tween(duration * 2 / 3), targetScale = .94f)
    return enter togetherWith exit
}

private fun Frame.mediaRecorderPair(other: Frame): Boolean {
    fun Frame.recorder() = activityId.startsWith("chrono:") && RecordingKind.entries.any { it.name == presentation }
    return recorder() && other.activityId.startsWith("media") || other.recorder() && activityId.startsWith("media")
}

private fun switchExpandedActivity(s: IslandSettings): ContentTransform {
    val duration = (210 * motionScale(s)).toInt()
    val enter = fadeIn(tween(duration, easing = FastOutSlowInEasing))
    val exit = fadeOut(tween(duration * 3 / 4))
    if (s.reduceEffects || s.notch) return enter togetherWith exit
    return (enter + slideInHorizontally(tween(duration)) { it / 10 }) togetherWith
        (exit + slideOutHorizontally(tween(duration)) { -it / 10 })
}

private fun classicChange(s: IslandSettings): ContentTransform {
    val m = motionScale(s)
    val origin = TransformOrigin(0.5f, 0.3f)
    val inSpec = tween<Float>((225 * m).toInt(), easing = ExpoOut)
    val outSpec = tween<Float>((150 * m).toInt(), easing = LinearEasing)
    val enter = if (s.reduceEffects) {
        fadeIn(tween(150))
    } else {
        fadeIn(inSpec) + scaleIn(inSpec, initialScale = 0.95f, transformOrigin = origin)
    }
    val exit = if (s.reduceEffects) {
        fadeOut(tween(90))
    } else {
        fadeOut(outSpec) + scaleOut(outSpec, targetScale = 0.97f, transformOrigin = origin)
    }
    return enter togetherWith exit
}

/** Размытие к прежнему перетеканию (Android 12+): новое проявляется из 7 dp, уходящее размывается до 5 dp. */
@Composable
private fun AnimatedVisibilityScope.classicFlow(s: IslandSettings): Modifier {
    val m = motionScale(s)
    val blurCache = remember { BlurEffectCache() }
    val blur = transition.animateFloat(
        transitionSpec = {
            if (targetState == EnterExitState.Visible) tween((225 * m).toInt(), easing = ExpoOut)
            else tween((150 * m).toInt())
        },
        label = "blur",
    ) { state ->
        when {
            s.reduceEffects || !s.fxBlur -> 0f
            state == EnterExitState.PreEnter -> 7f
            state == EnterExitState.PostExit -> 5f
            else -> 0f
        }
    }
    return Modifier.graphicsLayer { blurLayer(blur.value, blurCache) }
}

@Composable
private fun AnimatedVisibilityScope.liquidFlow(
    card: Boolean, opening: State<Float>, viewport: State<IntSize>, jelly: State<Float>,
    s: IslandSettings, alignCover: Boolean, resizingNotch: Boolean,
): Modifier {
    val blurCache = remember { BlurEffectCache() }
    val leading = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1f else -1f
    // A child transition keeps the outgoing layer alive and handles compact-to-compact changes.
    val presence = transition.animateFloat({
        islandSpec(s, settle = !card || targetState != EnterExitState.Visible)
    }, label = "liquidForeground") { if (it == EnterExitState.Visible) 1f else 0f }
    return Modifier.graphicsLayer {
        val box = viewport.value
        val open = opening.value.coerceIn(0f, 1f)
        // During a notch collapse, presence and open have separate timelines. Fading
        // the compact glyphs twice leaves a dim frame, especially on reversal.
        val ink = liquidInk(card, open, if (s.notch && resizingNotch) 1f else presence.value, s.notch)
        // The small glyphs follow the growing capsule, then give way to a uniformly
        // scaled card. Keep spare height balanced around the controls on rebound.
        // The surface can stretch, but a round button should stay round.
        val squash = jelly.value
        val scale = liquidScale(size.width, size.height, box.width, box.height,
            maxScale = if (card) 1f else 1f + .38f * open, squash = squash)
        scaleX = scale / (1f - squash)
        scaleY = scale / (1f + squash)
        transformOrigin = TransformOrigin(0.5f, 0f)
        // The album cover is at the leading edge of both layouts. Use spare
        // width to bring the two covers together, then ease back to center.
        val handoff = if (alignCover) 1f - open.phase(.18f, .60f) else 0f
        translationX = if (card) leading * (box.width - size.width * scaleX).coerceAtLeast(0f) * .4f * handoff else 0f
        translationY = (box.height - size.height * scaleY).coerceAtLeast(0f) * .5f * (1f - handoff)
        alpha = ink
        val blur = if (s.notch || !s.fxBlur || ink <= 0f) 0f else if (card) 3.5f else 5f
        blurLayer(blur * (1f - ink) * (1f - ink), blurCache)
    }
}

/** Размытие слоя на [dp] — на Android 12+, где оно есть, и только когда заметно. */
private class BlurEffectCache {
    private val effects = object : LinkedHashMap<Int, BlurEffect>(48, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, BlurEffect>?) = size > 48
    }
    fun effect(px: Float): BlurEffect {
        val key = (px * 2f).toInt().coerceAtLeast(1)
        return effects.getOrPut(key) { BlurEffect(key / 2f, key / 2f, TileMode.Decal) }
    }
}

private fun GraphicsLayerScope.blurLayer(dp: Float, cache: BlurEffectCache) {
    // Graphics layers retain their properties: explicitly clear a previous effect on the final frame.
    renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dp > 0.3f) cache.effect(dp.dp.toPx()) else null
}

private fun Act.withoutChargingWave(opening: Boolean): Act =
    if (opening && this is Act.ChargingA && waveStartedAt != null) copy(waveStartedAt = null) else this

internal fun swipeNotice(shown: Notice, s: IslandSettings): Boolean {
    val current = IslandBus.notice.value ?: return false
    if (current.id != shown.id || current.deliveryId != shown.deliveryId ||
        current.message?.key != shown.message?.key || IslandBus.reply.value != null) return false
    val key = current.message?.key
    if (s.swipeDismissSystem && key != null && !IslandBus.locked.value && !IslandBus.keyguard.value &&
        com.akira.island.service.NotifListener.dismiss(key)) return true
    return IslandBus.notice.compareAndSet(current, null)
}

internal fun Act.canExpand(s: IslandSettings): Boolean = expansionTarget != Act.Idle.id || s.idleExpand

private val Act.expansionTarget: String get() = if (this is Act.ChargingA) Act.Idle.id else id

internal fun openBadge(context: Context, act: Act.InboxA) {
    val latest = act.badges.lastOrNull() ?: return
    val settings = SettingsRepo.current
    if (!IslandBus.locked.value && !IslandBus.keyguard.value && settings.cardMessages && settings.unreadBadge &&
        settings.msgAppRules[latest.pkg] != com.akira.island.data.AppRule.NEVER &&
        com.akira.island.service.NotifListener.isConnected && IslandBus.unread.value.any { it === latest }) {
        if (Controls.openNotificationTarget(context, latest.intent, latest.pkg)) {
            com.akira.island.service.Inbox.clearVisible(listOf(latest))
            Controls.collapse()
        }
    }
}

private fun openActivitySource(context: Context, act: Act) {
    if (IslandBus.keyguard.value || IslandBus.locked.value) return
    val ticket = when (act) {
        is Act.LiveA -> act.l.source
        is Act.ProgressA -> act.p.source
        is Act.ChronoA -> act.c.source
        is Act.MediaA -> {
            if (IslandBus.media.value?.activityId == act.id) Controls.openApp(context, act.m.pkg)
            return
        }
        else -> null
    }
    if (ticket != null) com.akira.island.service.NotifListener.openSource(ticket)
    else if (act.canExpand(SettingsRepo.current)) Controls.expand(act.expansionTarget)
}

/** Null means the surface has its own action, e.g. answering a call or stopping an alarm. */
internal fun Act.singleTapAction(s: IslandSettings): TapAction? = when {
    this is Act.NoticeA -> s.tapAction.takeIf { n.message != null }
    this is Act.PayA || this is Act.TimerA && t.ringing || this is Act.CallA && c.incoming -> null
    this is Act.InboxA && items.isEmpty() -> null
    !canExpand(s) -> TapAction.NOTHING
    else -> TapAction.EXPAND
}

private fun onTap(context: Context, act: Act, expanded: Boolean, s: IslandSettings) {
    if (expanded) {
        if (act is Act.MediaA && s.playerGradient) return
        Controls.collapse()
        return
    }
    act.singleTapAction(s)?.let {
        perform(context, it, act)
        return
    }
    when (act) {
        is Act.NoticeA -> {
            if (IslandBus.reply.value != null || IslandBus.notice.value?.id != act.n.id) return
            if (act.n.live != null && s.phoneGestures) {
                act.n.live.source?.let { com.akira.island.service.NotifListener.openSource(it) }
            } else act.n.openPkg?.let { Controls.openApp(context, it) }
            act.n.alarm?.let { openAlarm(context, it) }
            IslandBus.notice.value = null
        }
        is Act.InboxA -> openBadge(context, act)
        is Act.PayA -> if (act.pkg != PayMonitor.GMS) Controls.openApp(context, act.pkg)
        is Act.TimerA -> Controls.cancelTimer(act.t)
        is Act.CallA -> Controls.openCall(context, act.c)
        else -> Unit
    }
}

// The island itself always expands. Only a message uses the selected single-tap binding.
internal fun handleMessageTap(context: Context, notice: Notice, action: TapAction) {
    if (IslandBus.locked.value || IslandBus.keyguard.value || IslandBus.reply.value != null) return
    val current = IslandBus.notice.value ?: return
    val message = current.message ?: return
    if (current.id != notice.id || current.deliveryId != notice.deliveryId || message.key != notice.message?.key) return
    when (action) {
        TapAction.EXPAND -> if (IslandBus.messageDetail.value) Controls.openNotice(context, current)
            else IslandBus.messageDetail.value = true
        TapAction.OPEN_APP -> Controls.openNotice(context, current)
        TapAction.DISMISS_NOTIFICATION -> {
            if (!com.akira.island.service.NotifListener.dismiss(message.key)) android.widget.Toast.makeText(context,
                tr("Не удалось удалить уведомление", "Couldn't dismiss notification"), android.widget.Toast.LENGTH_SHORT).show()
        }
        TapAction.PLAY_PAUSE -> IslandBus.media.value?.let { Controls.playPause(it.pkg, it.sessionToken) }
        TapAction.NEXT_TRACK -> IslandBus.media.value?.let { Controls.next(it.pkg, it.sessionToken) }
        TapAction.SCREENSHOT -> Controls.screenshot()
        TapAction.SCROLL_TOP -> Controls.scrollToTop()
        TapAction.NOTHING -> Unit
    }
}

private fun perform(context: Context, action: TapAction, act: Act) {
    if (act is Act.NoticeA && act.n.message != null) {
        handleMessageTap(context, act.n, action)
        return
    }
    if (action == TapAction.SCROLL_TOP) {
        Controls.scrollToTop()
        return
    }
    if (act.transient) return
    fun expand() { if (act.canExpand(SettingsRepo.current)) Controls.expand(act.expansionTarget) }
    val media = (act as? Act.MediaA)?.m ?: IslandBus.media.value
    when (action) {
        TapAction.EXPAND -> expand()
        TapAction.OPEN_APP -> when (act) {
            is Act.LiveA -> act.l.source?.let { com.akira.island.service.NotifListener.openSource(it) }
            is Act.ProgressA -> act.p.source?.let { com.akira.island.service.NotifListener.openSource(it) }
            else -> act.pkg?.let { Controls.openApp(context, it) } ?: expand()
        }
        TapAction.PLAY_PAUSE -> if (media != null) Controls.playPause(media.pkg, media.sessionToken) else expand()
        TapAction.NEXT_TRACK -> if (media != null) Controls.next(media.pkg, media.sessionToken) else expand()
        TapAction.SCREENSHOT -> Controls.screenshot()
        TapAction.SCROLL_TOP -> Unit // Handled above, including the idle island and transient cards.
        TapAction.NOTHING -> Unit
        TapAction.DISMISS_NOTIFICATION -> Unit
    }
}

/** Вторая активность — круглый пузырь справа от острова. */
private fun Act.surfaceAccent(): Color? = when (this) {
    is Act.MediaA -> m.accent
    is Act.NoticeA -> n.message?.accent ?: n.tint
    is Act.ChargingA, is Act.CallA -> Tints.Green
    is Act.TimerA, is Act.StopwatchA, is Act.ChronoA -> Tints.Orange
    is Act.TorchA -> Tints.Yellow
    is Act.ProgressA, is Act.HotspotA -> Tints.Blue
    is Act.LiveA -> liveTint(l.kind)
    else -> null
}

private fun glowBreath(timeMs: Long): Float =
    0.85f + 0.15f * kotlin.math.sin(2 * Math.PI * (timeMs % 3_200L) / 3_200.0).toFloat()

@Composable
private fun BubbleContent(act: Act, s: IslandSettings, h: Dp, third: Boolean, left: Boolean,
    onCircleSampler: ((Boolean, (() -> Rect)?) -> Unit)?) {
    // Sample each drawn circle independently. The row also contains the gap and
    // can be mirrored or rotated, and the two diameters need not be equal.
    val trackCircle = if (onCircleSampler != null) {
        val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
        DisposableEffect(onCircleSampler, third) {
            onCircleSampler(third) { coords[0]?.takeIf { it.isAttached }?.boundsInWindow() ?: Rect.Zero }
            onDispose { onCircleSampler(third, null) }
        }
        Modifier.onGloballyPositioned { coords[0] = it }
    } else Modifier
    val haptic = rememberHaptic()
    val tilt = IslandBus.glassTilt.collectAsState()
    val previewTilt = LocalGlassTilt.current
    val badgeContext = LocalContext.current
    val description = if (IslandBus.locked.collectAsState().value || IslandBus.keyguard.collectAsState().value)
        tr("Активность", "Activity") else act.queueLabel()
    val currentAct by rememberUpdatedState(act)
    val swipeHaptic = rememberHaptic(HapticKind.SWIPE)
    val latestSettings by rememberUpdatedState(s)
    val isLeft by rememberUpdatedState(left)
    val gestures = s.bubbleGestures && !LocalIslandPreview.current
    val wave = (act as? Act.ChargingA)?.waveStartedAt?.let { chargingWave(s, it) } ?: Modifier
    Box(
        Modifier
            .size(h)
            .then(trackCircle)
            .semantics { contentDescription = description }
            .islandSurface(s, false, CircleShape, act.surfaceAccent(), tilt = { previewTilt ?: tilt.value })
            .then(wave)
            .then(if (gestures) Modifier.pointerInput(Unit) {
                val down = 36.dp.toPx()
                val inward = 18.dp.toPx()
                var dx = 0f
                var dy = 0f
                detectDragGestures(
                    onDragStart = { dx = 0f; dy = 0f },
                    onDragEnd = {
                        val target = currentAct
                        val towardCenter = if (isLeft) dx else -dx
                        when {
                            abs(dx) >= abs(dy) && towardCenter > inward &&
                                !target.transient && target !is Act.AlarmA && target.expansionTarget == target.id -> {
                                swipeHaptic()
                                IslandBus.pinnedActivity.value = target.id
                                if (!IslandBus.expanded.value) IslandBus.focus.value = null
                            }
                            dy > down && dy > abs(dx) && target.canExpand(latestSettings) -> {
                                swipeHaptic()
                                Controls.expand(target.expansionTarget)
                            }
                        }
                    },
                ) { change, amount ->
                    change.consume()
                    dx += amount.x
                    dy += amount.y
                }
            } else Modifier)
            .clickable(enabled = act.canExpand(s)) {
                haptic()
                if (act is Act.InboxA && act.badges.isNotEmpty()) openBadge(badgeContext, act)
                else Controls.expand(act.expansionTarget)
            },
        contentAlignment = Alignment.Center,
    ) {
        if (act.id in LocalQuiet.current) {
            QuietMark()
            return@Box
        }
        ActivityGlyph(act, s, h)
    }
}

/** Камера остаётся на оси капсулы. Основной значок находится с противоположной от кружка стороны. */
@Composable
private fun PairedCapsule(act: Act, s: IslandSettings) {
    val h = compactCapsuleHeight(act, s)
    val width = maxOf(s.widthDp.dp + s.activeWidth.dp / 2, compactGap(s) + h * 2)
    val edge = if (s.bubbleSide == BubbleSide.LEFT) Alignment.CenterEnd else Alignment.CenterStart
    val inset = if (act is Act.TimerA && !act.t.paused && !act.t.ringing) h * 0.15f else 0.dp
    Box(Modifier.size(width, h).padding(horizontal = inset), contentAlignment = edge) {
        Box(Modifier.size(h), contentAlignment = Alignment.Center) {
            ActivityGlyph(act, s, h)
        }
    }
}

@Composable
private fun ActivityGlyph(act: Act, s: IslandSettings, h: Dp) {
    val now = rememberNow(500, active = act is Act.TimerA && !act.t.paused && !act.t.ringing)
    val inner: Dp = h * 0.62f
    when (act) {
        is Act.MediaA -> {
            if (act.m.loading) PlayerIndicator(act.m, s, Modifier.size(inner))
            else Art(act.m.art, inner, inner * 0.22f)
        }
        is Act.TimerA -> {
            val remaining = act.t.left(now)
            if (!act.t.ringing && !act.t.paused && remaining in 1L..3_599_000L && h >= 32.dp) {
                val color = if (remaining <= 10_000) Tints.Red else Tints.Orange
                FitText(formatDuration(remaining + 999), color, 13.sp, 8.sp, FontWeight.SemiBold.island,
                    Modifier.padding(horizontal = 3.dp), style = Digits)
                return
            }
            ProgressRing(
                progress = if (act.t.totalMs > 0) remaining.toFloat() / act.t.totalMs else 0f,
                color = Tints.Orange,
                modifier = Modifier.size(inner),
                stroke = 2.5.dp,
            )
            Icon(act.t.statusIcon, if (act.t.paused) tr("Пауза", "Paused") else tr("Таймер", "Timer"),
                tint = Tints.Orange, modifier = Modifier.size(inner * 0.55f))
        }
        is Act.StopwatchA -> Icon(act.w.statusIcon, if (act.w.running) tr("Секундомер", "Stopwatch") else tr("Пауза", "Paused"),
            tint = Tints.Orange, modifier = Modifier.size(inner * 0.8f))
        is Act.AlarmA -> Icon(Ios.alarm, tr("Будильник", "Alarm"), tint = AlarmTint, modifier = Modifier.size(inner * 0.8f))
        is Act.TorchA -> Icon(Ios.flashlight, null, tint = Tints.Yellow, modifier = Modifier.size(inner * 0.75f))
        is Act.ChronoA -> {
            val kind = act.c.recordingKind
            val tint = if (kind != null) Tints.Red else Tints.Orange
            when {
                act.c.pausedMs != null -> Icon(Ios.pause, tr("Пауза", "Paused"), tint = tint, modifier = Modifier.size(inner))
                kind != null -> Icon(kind.icon, kind.title, tint = tint, modifier = Modifier.size(inner))
                else -> AppIcon(act.c.icon, inner, Ios.timer, tint)
            }
        }
        is Act.ProgressA -> {
            ProgressRing(act.p.fraction.takeUnless { act.p.indeterminate }, Tints.Blue,
                Modifier.size(inner), stroke = 2.5.dp, animate = !s.reduceEffects)
            Icon(act.p.transferIcon, null, tint = Tints.Blue, modifier = Modifier.size(inner * 0.5f))
        }
        is Act.CallA -> Icon(Ios.call, null, tint = Tints.Green, modifier = Modifier.size(inner * 0.7f))
        is Act.LiveA -> LiveGlyph(act.l, inner, liveTint(act.l.kind))
        is Act.ChargingA -> Icon(Ios.flash, tr("Зарядка", "Charging"), tint = Tints.Green, modifier = Modifier.size(inner * 0.7f))
        is Act.HotspotA -> Icon(androidx.compose.material.icons.Icons.Rounded.WifiTethering,
            tr("Точка доступа", "Hotspot"), tint = Tints.Blue, modifier = Modifier.size(inner))
        is Act.InboxA -> AppIcon((act.badges.lastOrNull() ?: act.items.lastOrNull())?.appIcon?.let { forShape(it, s.notificationShape) }, inner, Ios.chatbubble, Tints.Blue, shape = notificationShape(s.notificationShape))
        else -> Unit
    }
}

/**
 * Свечение вокруг острова: десять колец, всё прозрачнее наружу, — мягкий ореол без размытия, в запасе окна.
 * У «Как вырез» верх прямой, как у самого острова.
 */
fun DrawScope.islandGlow(color: Color, alpha: Float, corner: Float, notch: Boolean = false,
    strength: Int = 50, spreadDp: Int = 10, softness: Int = 50,
) {
    if (strength <= 0 || spreadDp <= 0) return
    val spread = spreadDp.dp.toPx()
    for (i in 1..10) {
        val d = spread * i / 10f
        val falloff = if (softness == 50) 1f else (1f - (i - 1) / 10f).pow((50 - softness) / 50f)
        val opacity = (0.06f * alpha * strength / 50f * falloff).coerceAtMost(0.35f)
        drawIslandRect(color, Offset(-d, -d), Size(size.width + 2 * d, size.height + 2 * d), corner + d, notch, alpha = opacity)
    }
}

/** Контур формы острова со скруглением [corner] в [topLeft] — для свечения, волн и кромки вокруг него. */
private fun DrawScope.islandOutline(topLeft: Offset, size: Size, corner: Float, notch: Boolean, draw: DrawScope.(Outline) -> Unit) {
    val outline = islandShape(corner.coerceAtLeast(0f).toDp(), notch).createOutline(size, layoutDirection, this)
    translate(topLeft.x, topLeft.y) { draw(outline) }
}

/** Прямоугольник той же формы, что остров: у «Как вырез» верхние углы прямые. */
fun DrawScope.drawIslandRect(
    color: Color,
    topLeft: Offset,
    size: Size,
    corner: Float,
    notch: Boolean,
    style: DrawStyle = Fill,
    alpha: Float = 1f,
) = islandOutline(topLeft, size, corner, notch) { drawOutline(it, color, alpha, style) }

fun DrawScope.drawIslandRect(
    brush: Brush,
    topLeft: Offset,
    size: Size,
    corner: Float,
    notch: Boolean,
    style: DrawStyle = Fill,
    alpha: Float = 1f,
) = islandOutline(topLeft, size, corner, notch) { drawOutline(it, brush, alpha, style) }

fun islandShape(corner: Dp, s: IslandSettings): Shape =
    if (s.notch) AnimatedIslandShape(mutableStateOf(corner), true, s.notchShoulder()) else RoundedCornerShape(corner)

fun islandShape(corner: Dp, notch: Boolean): RoundedCornerShape =
    if (notch) RoundedCornerShape(0.dp, 0.dp, corner, corner) else RoundedCornerShape(corner)

/** Форма острова со скруглением из анимации: рамка и стекло читают его при рисовании и обновляются без пересборки. */
internal class AnimatedIslandShape(private val corner: State<Dp>, val notch: Boolean, val shoulder: Dp) : Shape {
    constructor(corner: State<Dp>, notch: Boolean, topRadius: Int) : this(corner, notch, topRadius.dp)
    val bottom get() = corner.value.coerceAtLeast(0.dp)
    // Clip, shadow and outline can all request the same asymmetric path during one frame.
    private var lastSize = Size.Zero
    private var lastDensity = 0f
    private var lastRadius = 0.dp
    private var cached: Outline? = null

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val radius = corner.value.coerceAtLeast(0.dp)
        if (lastSize == size && lastDensity == density.density && lastRadius == radius) cached?.let { return it }
        val outline = if (notch) with(density) {
            Outline.Generic(androidx.compose.ui.graphics.Path().apply { notchContour(size, shoulder.toPx(), radius.toPx()) })
        } else RoundedCornerShape(radius).createOutline(size, layoutDirection, density)
        lastSize = size
        lastDensity = density.density
        lastRadius = radius
        cached = outline
        return outline
    }
}

/** Заливка острова: цвет из «Цвета капсулы» с непрозрачностью из «Оформления». */
fun islandFill(s: IslandSettings): Color = Color(s.color).let { it.copy(alpha = it.alpha * s.islandOpacity.coerceIn(10, 100) / 100f) }

// Allow an avatar and a short readable text run on each side of the cutout.
// Tapping the count still opens the full card. Never replace the separate fluid banner.
internal fun preferMessageCount(style: MessageStyle, widthDp: Float, gapDp: Float, fontScale: Float): Boolean =
    (style == MessageStyle.CARD || style == MessageStyle.PILL) &&
        (widthDp - gapDp) / 2f < 48f + 64f * fontScale.coerceAtLeast(1f)

/**
 * Ширина раскрытого острова и широких плашек: почти во всю ширину экрана, уже — по «Ширине раскрытого острова»,
 * но не уже капсулы и не шире экрана.
 */
fun expandedWidth(screen: Dp, s: IslandSettings): Dp {
    val full = (screen - (if (s.activityQueue) 28.dp else 22.dp)).coerceAtMost(460.dp)
    return (full * (s.expandedWidthPercent.coerceIn(60, 100) / 100f)).coerceAtLeast((s.widthDp.dp + 60.dp).coerceAtMost(full))
}


internal val LocalActivities = staticCompositionLocalOf<List<Act>> { emptyList() }

/** Stable aggregate: notification update times must not switch between downloads every second. */
internal fun groupedProgress(items: List<com.akira.island.core.ProgressInfo>): com.akira.island.core.ProgressInfo? {
    if (items.isEmpty()) return null
    val first = items.minWithOrNull(compareBy<com.akira.island.core.ProgressInfo> { it.postTime }.thenBy { it.key })!!
    if (items.size == 1) return first
    val unknown = items.any { it.indeterminate || it.max <= 0 }
    return first.copy(key = "downloads", instance = 0, source = null, title = trf("Загрузок: {0}", "Downloads: {0}", items.size),
        progress = (items.sumOf { it.fraction.toDouble() } / items.size * 1000).toInt(), max = 1000,
        indeterminate = unknown, transferDetails = null)
}
