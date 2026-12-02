package com.akira.island.island

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.updateTransition
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.zIndex
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDp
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.akira.island.core.BatteryInfo
import com.akira.island.core.ChronoInfo
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.Lyrics
import com.akira.island.core.NoticeStyle
import com.akira.island.core.Tints
import com.akira.island.core.tr
import com.akira.island.core.trf
import com.akira.island.data.usesCardSurface
import com.akira.island.data.BubbleSide
import com.akira.island.data.Elasticity
import com.akira.island.data.MessageStyle
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import com.akira.island.data.LockScreenMode
import com.akira.island.data.PlayerStyle
import com.akira.island.data.SettingsRepo
import com.akira.island.data.shouldTimeOutIdle
import com.akira.island.data.TapAction
import com.akira.island.service.CallMonitor
import com.akira.island.service.NavScreen
import com.akira.island.service.Inbox
import com.akira.island.service.PayMonitor
import kotlinx.coroutines.delay
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch
import com.akira.island.service.followLevel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Пример активности для подбора ширины: стрелка направо и «300 м». */
private val WidthDemo = com.akira.island.core.LiveInfo(
    key = "width-demo", pkg = "", kind = com.akira.island.core.LiveKind.NAV, title = "", text = "", sub = "",
    icon = null, art = null, postTime = 0L, open = null, distance = tr("300 м", "300 m"), turn = com.akira.island.core.Turn.RIGHT,
)

/** Цвет острова на экране «Размер и положение»: его нужно спрятать под вырезом камеры. */
val CalibrationRed = Color(0xFFFF6B6B)

/** Запас вокруг острова в окне: под тень, «желе» и пузырь. */
const val ISLAND_PAD_DP = 12

/** Пауза после включения экрана, прежде чем остров выйдет из камеры. */
private const val WAKE_DELAY_MS = 90L

private data class Frame(val act: Act, val expanded: Boolean) {
    val key: String get() = "${act.id}|$expanded"
}

@Composable
fun IslandOverlay(
    onBodyBounds: (Rect) -> Unit = {},
    onBubbleBounds: (Rect) -> Unit = {},
    onBackdropShape: ((BackdropGeometry) -> Unit)? = null,
    onBackdropSampler: (((() -> Unit)?) -> Unit)? = null,
) {
    val saved by SettingsRepo.state.collectAsState()
    val powerSave by IslandBus.powerSave.collectAsState()
    // В энергосбережении Android с «Экономией заряда» остров обходится без живых эффектов
    val s = remember(saved, powerSave) { saved.forPowerSave(powerSave) }
    val media by IslandBus.media.collectAsState()
    val lyrics by IslandBus.lyrics.collectAsState()
    val progress by IslandBus.progress.collectAsState()
    val chrono by IslandBus.chrono.collectAsState()
    val calls by IslandBus.calls.collectAsState()
    val live by IslandBus.live.collectAsState()
    val torch by IslandBus.torch.collectAsState()
    val timer by IslandBus.timer.collectAsState()
    val stopwatch by IslandBus.stopwatch.collectAsState()
    val notice by IslandBus.notice.collectAsState()
    val battery by IslandBus.battery.collectAsState()
    val foreground by IslandBus.foregroundPackage.collectAsState()
    val expanded by IslandBus.expanded.collectAsState()
    val focus by IslandBus.focus.collectAsState()
    val pinned by IslandBus.pinned.collectAsState()
    val calibrating by IslandBus.calibrating.collectAsState()
    val nextAlarm by IslandBus.nextAlarm.collectAsState()
    val egg by IslandBus.egg.collectAsState()
    val payReady by IslandBus.payReady.collectAsState()
    val inbox by IslandBus.inbox.collectAsState()
    val weather by com.akira.island.service.WeatherRepo.state.collectAsState()
    val extras by com.akira.island.data.ExtrasRepo.state.collectAsState()
    val hotspot by com.akira.island.service.HotspotMonitor.state.collectAsState()
    val shadeOpen by IslandBus.shadeOpen.collectAsState()
    // Будильник появляется в острове за 12 часов и уходит, когда прозвенел: просыпаемся ровно в эти два момента,
    // а не каждые полминуты. Пока телефон спит, ожидание стоит — поэтому со включением экрана пересчитываем
    val screenOn by IslandBus.screenOn.collectAsState()
    var alarmNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(nextAlarm, screenOn) {
        val at = nextAlarm?.triggerAt ?: return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            alarmNow = now
            val next = when {
                now < at - ALARM_LEAD_MS -> at - ALARM_LEAD_MS
                now < at -> at
                else -> break
            }
            delay(next - now + 50)
        }
    }

    // Обратный отсчёт из чужого уведомления, дошедший до нуля, уходит через 3 секунды, а не висит «00:00».
    // Просыпаемся ровно к этому моменту; пока экран погашен, ожидание стоит — со включением пересчитываем
    var chronoNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(chrono, screenOn) {
        while (true) {
            val now = System.currentTimeMillis()
            chronoNow = now
            val next = chrono.values.filter { it.countDown && it.pausedMs == null }
                .map { it.base + ChronoInfo.DONE_MS }.filter { it >= now }.minOrNull() ?: break
            delay(next - now + 50)
        }
    }
    val chronoActive = chrono.values.filterNot { it.finished(chronoNow) }

    // «История уведомлений»: уведомление уходит из острова ровно к своему сроку; пока экран погашен, ожидание
    // стоит — со включением экрана пересчитываем. Выключили историю — список очищается
    LaunchedEffect(inbox, screenOn, s.historyMinutes) {
        while (true) {
            val now = System.currentTimeMillis()
            Inbox.prune(now)
            val next = Inbox.nextExpiry(now) ?: break
            delay(next + 50)
        }
    }

    // Пробная «живая активность» исчезает по времени, даже если таймер удаления не сработал (сон телефона)
    val hasExpiring = live.values.any { it.expiresAt > 0 }
    var wallNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(hasExpiring) {
        while (hasExpiring) {
            wallNow = System.currentTimeMillis()
            delay(1000)
        }
    }
    // Навигатор, у которого в уведомлении пусто, дополняется тем, что видно на его экране
    val screenNav by NavScreen.data.collectAsState()
    val liveActive = live.values.filter { it.expiresAt == 0L || wallNow < it.expiresAt }
        .map { NavScreen.merge(it, screenNav[it.pkg]) }
        .let { list -> list + screenNav.values.filter { sn -> sn.distance != null && list.none { it.pkg == sn.pkg } }.map(NavScreen::synthetic) }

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
    val acts = buildList {
        // Входящий звонок важнее всего, как на iPhone
        if (call != null && call.incoming && !callHidden) add(Act.CallA(call))
        notice?.let { n ->
            // Hide only the presentation while its source is in front. Do not cancel the Android
            // notification or remove history; returning before expiry can show the banner again.
            val source = n.message?.pkg ?: n.live?.pkg ?: n.openPkg ?: n.alarm?.pkg
            if (!s.hideWhenSourceOpen || source == null || source != foreground) add(Act.NoticeA(n))
        }

        val persistent = mutableListOf<Act>()
        val t = timer
        if (t != null && t.ringing) persistent += Act.TimerA(t)
        // Оплата телефоном — пока ждём терминал, она главнее остального
        payReady?.let { persistent += Act.PayA(it) }
        if (call != null && !call.incoming) persistent += Act.CallA(call)
        if (torch.on && s.cardTorch) persistent += Act.TorchA(torch)
        if (t != null && !t.ringing) persistent += Act.TimerA(t)
        if (s.cardLive) liveActive.maxByOrNull { it.postTime }?.let { persistent += Act.LiveA(it) }
        stopwatch?.let { persistent += Act.StopwatchA(it) }
        chronoActive.filter { if (it.recording) s.cardRecording else s.cardTimer }
            .maxByOrNull { it.postTime }?.let { persistent += Act.ChronoA(it) }
        val m = media
        if (s.cardMedia && m != null && !(s.hideWhenPlayerOpen && foreground == m.pkg)) {
            val at = if (s.preferMusic && m.playing) persistent.indexOfFirst {
                it !is Act.PayA && it !is Act.CallA && !(it is Act.TimerA && it.t.ringing)
            }.let { if (it < 0) persistent.size else it } else persistent.size
            persistent.add(at, Act.MediaA(m))
        }
        if (s.cardProgress) groupedProgress(progress.values.toList())?.let { persistent += Act.ProgressA(it) }
        if (s.evHotspot && hotspot.enabled == true) persistent += Act.HotspotA(hotspot)
        // «Только при подключении» — зарядка не занимает остров всё время, пока телефон заряжается
        if (s.cardCharging && battery.charging && !s.chargingBrief) persistent += Act.ChargingA(battery)
        if (s.historyMinutes != 0 && inbox.isNotEmpty()) persistent += Act.InboxA(inbox)
        if (extras.weatherEnabled && !extras.briefEnabled) weather?.let { persistent += Act.WeatherA(it) }
        // Ожидающий будильник остаётся доступен в пузырьке, не занимая основную капсулу.
        val alarm = nextAlarm
        if (s.cardAlarm && alarm != null && alarm.triggerAt - alarmNow in 1..ALARM_LEAD_MS) persistent += Act.AlarmA(alarm)

        if (s.hideWhenSourceOpen) persistent.removeAll { it.pkg != null && it.pkg == foreground }

        // Выбранная активность выходит вперёд, но звонящий таймер всегда главный
        val ringing = (persistent.firstOrNull() as? Act.TimerA)?.t?.ringing == true || call?.incoming == true
        val preferred = if (expanded) (focus ?: pinned) else (pinned ?: focus)
        val i = persistent.indexOfFirst { it.id == preferred }
        if (i > 0 && !ringing) persistent.add(0, persistent.removeAt(i))
        addAll(persistent)
    }

    // Пока двигают ползунок «Ширина с активностью», на острове пример: стрелка и метры
    val previewUntil by IslandBus.widthPreviewUntil.collectAsState()
    var previewNow by remember { mutableLongStateOf(0L) }
    LaunchedEffect(previewUntil) {
        while (true) {
            previewNow = android.os.SystemClock.elapsedRealtime()
            if (previewNow >= previewUntil) break
            delay(250)
        }
    }
    val previewing = previewNow < previewUntil

    // Во время подгонки размера показываем только пустую красную капсулу
    val primary = when {
        calibrating || s.collapseOnShade && shadeOpen -> Act.Idle
        previewing -> Act.LiveA(WidthDemo)
        pinned != null && acts.firstOrNull()?.let { it is Act.AlarmA && it.id == pinned } == true -> acts.first()
        else -> primaryWithPendingAlarm(acts, expanded, focus)
    }
    val incoming = (primary as? Act.CallA)?.c?.incoming == true
    // Вторая активность — кружком рядом, если его не выключили в «Поведении»
    val secondary = if (!s.bubble || primary.transient || incoming || calibrating || s.collapseOnShade && shadeOpen) null
    else secondaryWithPendingAlarm(acts, primary)
    val showExpanded = expanded && !primary.transient && !incoming && !calibrating && !(s.collapseOnShade && shadeOpen)
    val h = s.height.dp

    // Пузырь уходит с анимацией, поэтому помним последнюю активность в нём
    val lastSecondary = remember { arrayOfNulls<Act>(1) }
    if (secondary != null) lastSecondary[0] = secondary
    val bubbleVisible = secondary != null && !showExpanded
    // Место под пузырь читается при измерении: кадр анимации не пересобирает остров
    val slot = animateDpAsState(if (bubbleVisible) activeHeight(s) + 6.dp else 0.dp, islandSpec(s), label = "slot")

    // Раскрытая активность пропала (музыку закрыли, таймер отменили) — сворачиваемся, а не показываем часы
    val focusGone = expanded && focus != null && focus != Act.Idle.id && acts.none { it.id == focus }
    LaunchedEffect(focusGone) { if (focusGone) Controls.collapse() }
    val pinnedGone = pinned != null && acts.none { it.id == pinned }
    LaunchedEffect(pinnedGone) { if (pinnedGone) IslandBus.pinned.value = null }

    // «Сворачивать раскрытый остров»: если его столько секунд не трогают, он сворачивается сам
    LaunchedEffect(showExpanded, s.autoCollapseSec) {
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

    val keyguard by IslandBus.keyguard.collectAsState()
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
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // Оплата: волны NFC и вспышка успеха вокруг острова, как в ролике
        if (!calibrating) PayEffects(primary, { body.value }, s)
        // Пасхалка: свечение за островом, вспышки и звёзды поверх
        if (eggOn) EggGlow { body.value }
        // «Скрывать пустой остров»: он не пропадает рывком, а уходит в камеру и выходит из неё
        val top = TransformOrigin(0.5f, 0f)
        // При включении экрана (или при разблокировке, если остров скрыт на экране блокировки) остров
        // выходит из камеры с анимацией «Раскрытия острова», а не стоит там заранее. Пока экран выключен,
        // он свёрнут — так при включении никогда не мелькает кадр с полным островом.
        val awakeNow = rememberUpdatedState(screenOn && !(keyguard && s.lockScreen == LockScreenMode.HIDE))
        val spec = rememberUpdatedState(if (s.reduceEffects) tween<Float>(200) else islandSpec<Float>(s))
        LaunchedEffect(Unit) {
            snapshotFlow { awakeNow.value && IslandBus.wakeArmed }.collect { go ->
                if (!go) return@collect
                // Мгновение, чтобы экран успел включиться или ушла блокировка
                delay(WAKE_DELAY_MS)
                if (!awakeNow.value || !IslandBus.wakeArmed) return@collect
                IslandBus.wakeArmed = false
                androidx.compose.animation.core.animate(0f, 1f, animationSpec = spec.value) { v, _ ->
                    // Если экран снова погас на полпути, сервис уже свернул остров — не перебиваем
                    if (!IslandBus.wakeArmed) IslandBus.wakeProgress = v
                }
            }
        }
        Box(Modifier.graphicsLayer {
            val k = IslandBus.wakeProgress
            transformOrigin = top
            if (!s.reduceEffects) {
                scaleX = 0.3f + 0.7f * k
                scaleY = 0.3f + 0.7f * k
            }
            alpha = (k * 2.5f).coerceIn(0f, 1f)
        }) {
        AnimatedVisibility(
            !hidden,
            enter = if (s.reduceEffects) fadeIn() else scaleIn(islandSpec(s), initialScale = 0.3f, transformOrigin = top) + fadeIn(tween(120)),
            exit = if (s.reduceEffects) fadeOut() else scaleOut(islandSpec(s), targetScale = 0.3f, transformOrigin = top) + fadeOut(tween(160)),
        ) {
            val nonTransientActs = remember(acts) { acts.filterNot { it.transient } }
            CompositionLocalProvider(LocalActivities provides nonTransientActs) {
                IslandRow(slot, s, primary, showExpanded, lyrics, battery, bubbleVisible, lastSecondary[0], calibrating, onBody, onBubble, onBackdropShape, onBackdropSampler)
            }
        }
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

/** Only the area at the camera remains tappable after a timed hide, not the old wide capsule. */
@Composable
internal fun CameraWakeTarget(s: IslandSettings, onBounds: (Rect) -> Unit, onWake: () -> Unit) {
    val label = tr("Показать остров", "Show the island")
    Box(Modifier.layout { measurable, constraints ->
        val p = measurable.measure(constraints)
        val room = ((constraints.maxWidth - s.width.dp.roundToPx() - 2 * ISLAND_PAD_DP.dp.roundToPx()) / 2).coerceAtLeast(0)
        layout(p.width, p.height) { p.place(s.offsetX.dp.roundToPx().coerceIn(-room, room), 0) }
    }.padding(ISLAND_PAD_DP.dp)) {
        Box(Modifier.size(s.width.coerceIn(24, 48).dp, s.height.coerceIn(24, 48).dp)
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
) {
    // «Под строкой состояния»: раскрытый остров, уведомления, входящий звонок и широкие плашки
    // опускаются пружиной под строку состояния. Читается при размещении, поэтому кадр анимации не пересобирает остров
    val realDetail by IslandBus.messageDetail.collectAsState()
    val detail = realDetail && !LocalIslandPreview.current
    val dropTarget = if (shouldDropBelowStatusBar(primary, showExpanded, s, detail)) expandDrop(s) else 0.dp
    val drop = animateDpAsState(dropTarget, islandSpec(s), label = "expandDrop")
    // Капсула с активностью выше пустой на «Добавить высоту»: она растёт поровну вверх и вниз, чтобы
    // центр оставался там, где его выставили над камерой. Плашки событий и «Как вырез» по-прежнему растут вниз
    val centered = !showExpanded && !s.notch && primary !is Act.Idle && !primary.transient &&
        !(primary is Act.CallA && primary.c.incoming)
    val lift = animateDpAsState(if (centered) activeLift(s) else 0.dp, islandSpec(s), label = "activeLift")
    Row(
        Modifier
            // Сдвиг вбок — для камеры не по центру. Широкие плашки и раскрытый остров при этом не уезжают
            // за край экрана: сдвиг не больше, чем позволяет их ширина, — аватар и текст остаются видны
            .layout { measurable, constraints ->
                val p = measurable.measure(constraints)
                val dy = drop.value.roundToPx().coerceAtLeast(0) - lift.value.roundToPx()
                layout(p.width, p.height + dy.coerceAtLeast(0)) {
                    val room = ((constraints.maxWidth - p.width) / 2).coerceAtLeast(0)
                    p.place(s.offsetX.dp.roundToPx().coerceIn(-room, room), dy)
                }
            }
            .wrapContentSize(Alignment.TopCenter, unbounded = true)
            .padding(ISLAND_PAD_DP.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // Пустое место с другой стороны уравновешивает пузырь, чтобы остров стоял над камерой
        val left = s.bubbleSide == BubbleSide.LEFT
        if (left) BubbleSlot(slot, bubbleVisible, bubbleAct, s, onBubbleBounds, left = true) else Spacer(Modifier.animatedWidth(slot))
        IslandBody(primary, showExpanded, s, lyrics, battery, calibrating, onBodyBounds, onBackdropShape, onBackdropSampler)
        if (left) Spacer(Modifier.animatedWidth(slot)) else BubbleSlot(slot, bubbleVisible, bubbleAct, s, onBubbleBounds, left = false)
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
                n.style == NoticeStyle.PILL || (n.title.isBlank() && n.state == null) -> false
                else -> true
            }
        }
        else -> false
    }
}

/** Ширина из анимации — читается при измерении, а не при сборке, поэтому кадр анимации не пересобирает остров. */
private fun Modifier.animatedWidth(width: State<Dp>) = layout { measurable, constraints ->
    val w = width.value.roundToPx().coerceAtLeast(0)
    val p = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
    layout(w, p.height) { p.place(0, 0) }
}

/**
 * Пузырь второй активности. Он лежит под островом и отделяется от него каплей: пока место под него растёт,
 * пузырь выходит из-под края острова и вырастает, при уходе — прячется обратно.
 * Отдельная функция: внутри Row подставился бы RowScope.AnimatedVisibility.
 */
@Composable
private fun BubbleSlot(slot: State<Dp>, visible: Boolean, act: Act?, s: IslandSettings, onBounds: (Rect) -> Unit, left: Boolean) {
    LaunchedEffect(visible) { if (!visible) onBounds(Rect.Zero) }
    Box(
        Modifier
            .zIndex(-1f)
            .layout { measurable, constraints ->
                val w = slot.value.roundToPx().coerceAtLeast(0)
                val p = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
                // Справа пузырь прижат к дальнему краю места под него, слева — к ближнему краю экрана; пока место
                // растёт, он выходит из-под острова
                layout(w, p.height) { p.place(if (left) 0 else w - p.width, 0) }
            },
    ) {
        val drop = TransformOrigin(if (left) 1f else 0f, 0.5f)
        AnimatedVisibility(
            visible && act != null,
            enter = if (s.reduceEffects) fadeIn() else scaleIn(islandSpec(s), initialScale = 0.4f, transformOrigin = drop) + fadeIn(tween(90)),
            exit = if (s.reduceEffects) fadeOut() else scaleOut(islandSpec(s), targetScale = 0.4f, transformOrigin = drop) + fadeOut(tween(120, delayMillis = 60)),
        ) {
            if (act != null) Box(Modifier.onGloballyPositioned {
                onBounds(if (visible) it.boundsInWindow() else Rect.Zero)
            }) { Bubble(act, s) }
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
) {
    val preview = LocalIslandPreview.current
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val activities by rememberUpdatedState(LocalActivities.current)
    val scope = rememberCoroutineScope()
    val conf = LocalConfiguration.current
    // Раскрытый остров iPhone — 371 pt при ширине экрана 393 pt, то есть по 11 с каждой стороны;
    // «Ширина раскрытого острова» в «Оформлении» делает его уже
    val expandedWidth = expandedWidth(conf.screenWidthDp.dp, s)
    val h = s.height.dp

    val realDetail by IslandBus.messageDetail.collectAsState()
    val detail = realDetail && !preview
    val large = s.usesCardSurface(expanded, (primary as? Act.NoticeA)?.n?.style, detail)
    // Скругление, размер и содержимое идут по одному Transition, чтобы остров менялся как единое целое
    val frames = updateTransition(Frame(primary, expanded), label = "island")
    val corner = frames.animateDp(transitionSpec = { islandSpec(s) }, label = "corner") { f ->
        val fLarge = s.usesCardSurface(f.expanded, (f.act as? Act.NoticeA)?.n?.style, detail)
        val r = if (fLarge) s.expandedCornerRadius else s.cornerRadius
        if (r >= 0) r.dp else when {
            f.expanded && f.act is Act.MediaA && s.playerStyle == PlayerStyle.ONE_UI -> 36.dp
            f.expanded && (f.act is Act.MediaA || f.act is Act.TorchA) -> 46.dp
            f.expanded && f.act is Act.LiveA -> 42.dp
            f.expanded -> 44.dp
            f.act is Act.NoticeA && f.act.n.style == NoticeStyle.MESSAGE && s.messageStyle == MessageStyle.PILL -> 40.dp
            f.act is Act.NoticeA && (f.act.n.style == NoticeStyle.MESSAGE || f.act.n.style == NoticeStyle.EGG) -> 32.dp
            f.act is Act.NoticeA && f.act.n.style == NoticeStyle.UPDATE -> 36.dp
            f.act is Act.NoticeA && f.act.n.style == NoticeStyle.WIDE && f.act.n.title.isNotBlank() -> noticeHeight(s) / 2
            f.act is Act.NoticeA && (f.act.n.style == NoticeStyle.PAY_DONE ||
                f.act.n.style == NoticeStyle.LIVE || f.act.n.style == NoticeStyle.ALARM || f.act.n.style == NoticeStyle.SENT) -> noticeHeight(s) / 2
            f.act is Act.PayA -> noticeHeight(s) / 2
            f.act is Act.CallA && f.act.c.incoming -> callHeight(s) / 2
            f.act is Act.Idle -> h / 2
            else -> activeHeight(s) / 2
        }
    }
    val shape = remember(corner, s.notch, s.notchTopRadius) { AnimatedIslandShape(corner, s.notch, s.notchTopRadius) }
    val accent = primary.surfaceAccent(s)

    // Свечение цвета обложки, пока играет музыка («Эффекты»): с треком цвет плавно меняется, с паузой гаснет
    val playingArt = (primary as? Act.MediaA)?.m?.takeIf { it.playing }?.tone(s)
    val lastArt = remember { arrayOf(Color.White) }
    if (playingArt != null) lastArt[0] = playingArt
    val glowOn = s.fxGlow && !s.reduceEffects && !calibrating && playingArt != null
    val glowAlphaState = animateFloatAsState(if (glowOn) 1f else 0f, tween(500), label = "glowAlpha")
    val glowTintState = animateColorAsState(if (s.glowCustomColor) Color(s.glowColor) else lastArt[0], tween(500), label = "glowTint")
    // «Дыхание» свечения: часы читаются только при рисовании, остров не пересобирается
    // «Следовать за голосом»: свечение растёт и разгорается вместе с голосом в песне (вместо дыхания)
    val voice = rememberVoice(s)
    val shownVoice = remember { floatArrayOf(0f) }
    val glowClock = rememberFxClock(glowOn && (s.glowPulse || voice != null))
    // Ambient: цвета обложки вокруг острова; с новой песней плавно переходят в её цвета
    val ambientOn = s.glowAmbient && !s.glowCustomColor
    // Рамка в Ambient («Цвет и рамка»): подстраивается под текущую активность — по обложке/иконке или её акценту
    val ambientEdge = s.outlineAmbient && s.outlineFromArt &&
        (!s.outlineAmbientExpandedOnly || expanded)
    val ambient = remember { AmbientGlow() }
    val ambientBitmap = primary.ambientBitmap()
    val ambientFallback = primary.ambientFallbackTint(s, battery)
    LaunchedEffect(ambientOn || ambientEdge, ambientBitmap, ambientFallback) {
        if (!(ambientOn || ambientEdge)) return@LaunchedEffect
        val colors = if (ambientBitmap != null) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { ambientColors(ambientBitmap) }
        } else null
        val target = colors ?: ambientColorsFromTint(ambientFallback.toArgb())
        val first = !ambient.ready
        ambient.retarget(target)
        if (first) ambient.progress = 1f
        else androidx.compose.animation.core.animate(0f, 1f, animationSpec = tween(500, easing = FastOutSlowInEasing)) { v, _ -> ambient.progress = v }
    }

    // «Как фрукт»: при раскрытии остров сплющивается и отпружинивает
    val jellyX = remember { Animatable(1f) }
    val jellyY = remember { Animatable(1f) }
    var firstRun by remember { mutableStateOf(true) }
    LaunchedEffect(expanded) {
        if (firstRun) {
            firstRun = false
            return@LaunchedEffect
        }
        if (s.expandStyle != ExpandStyle.FRUIT || s.reduceEffects || s.elasticity == Elasticity.NONE) return@LaunchedEffect
        val amp = 0.07f * (1.25f - s.elasticity.damping)
        // Отскок затухает по «Упругости»: сильная — как раньше, слабая — почти без колебаний
        val rebound = spring<Float>(dampingRatio = (s.elasticity.damping * 0.62f).coerceAtLeast(0.3f), stiffness = 260f)
        val dir = if (expanded) 1f else -1f
        launch {
            jellyX.animateTo(1f - amp * dir, tween(110))
            jellyX.animateTo(1f, rebound)
        }
        launch {
            jellyY.animateTo(1f + amp * dir, tween(110))
            jellyY.animateTo(1f, rebound)
        }
    }
    // Оттягивание вниз пальцем
    val pull = remember { Animatable(0f) }
    // Под пальцем капсула сразу чуть вздувается (как остров на iPhone): отклик виден с первого кадра,
    // даже если само действие случится при отпускании или после ожидания двойного касания
    val press = remember { Animatable(0f) }
    // При раскрытии карточка выходит из вздутой капсулы и сдувается, пока растёт
    LaunchedEffect(expanded) { if (expanded) press.animateTo(0f, PressOut) }

    // Liquid Glass: при смене содержимого по стеклу пробегает блик, при наклоне телефона блики сдвигаются
    val tilt = IslandBus.glassTilt.collectAsState()
    val previewTilt = LocalGlassTilt.current
    val sheen = remember { Animatable(-1f) }
    LaunchedEffect(primary.id, expanded, s.liquidGlass, s.reduceEffects) {
        sheen.snapTo(-1f)
        if (!s.liquidGlass || s.reduceEffects) return@LaunchedEffect
        sheen.snapTo(0f)
        sheen.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
        sheen.snapTo(-1f)
    }

    // Короткая пилюля (режим звука) вздрагивает вбок, как остров на iPhone при переключении «Звонок/Бесшумно»
    val shake = remember { Animatable(0f) }
    val pillId = (primary as? Act.NoticeA)?.n?.takeIf { it.style == NoticeStyle.PILL }?.id
    LaunchedEffect(pillId) {
        if (pillId == null || s.reduceEffects || !s.fxShake) return@LaunchedEffect
        for (x in floatArrayOf(-8f, 7f, -5f, 3.5f, -2f, 0f)) shake.animateTo(x, tween(60))
    }

    val current by rememberUpdatedState(primary)
    val isExpanded by rememberUpdatedState(expanded)
    val settings by rememberUpdatedState(s)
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
            val geometry = BackdropGeometry(c.boundsInWindow(),
                with(backdropDensity) { corner.value.toPx() }*scale,
                with(backdropDensity) { (if (s.notch) s.notchTopRadius.dp else corner.value).toPx() }*scale,
                !calibrating && !egg && scale.isFinite(), large)
            if (reportedBackdrop[0] != geometry) {
                reportedBackdrop[0] = geometry
                onBackdropShape(geometry)
            }
        }
    }
    DisposableEffect(onBackdropSampler, s.usesBackdropBlur, s.notch, s.notchTopRadius, large, calibrating, egg, preview, backdropDensity) {
        onBackdropSampler?.invoke { reportBackdrop() }
        onDispose { onBackdropSampler?.invoke(null) }
    }
    Box(
        Modifier
            .onGloballyPositioned { onBounds(it.boundsInWindow()) }
            .graphicsLayer {
                // Пасхалка: остров подпрыгивает в такт песни; оплата прошла — на миг подрастает
                val bump = if (preview) 1f else Egg.bump() * PayFx.pop.floatValue
                val p = press.value
                scaleX = jellyX.value * (1f + 0.03f * pull.value) * (1f + PRESS_SCALE_X * p) * bump
                scaleY = jellyY.value * (1f + 0.08f * pull.value) * (1f + PRESS_SCALE_Y * p) * bump
                translationX = shake.value.dp.toPx()
                transformOrigin = TransformOrigin(0.5f, 0f)
            }
            .then(if (s.usesBackdropBlur && !preview && onBackdropShape != null) {
                Modifier.onGloballyPositioned { backdropCoordinates[0] = it; reportBackdrop() }
            } else Modifier)
            .then(if (s.fxGlow && !s.reduceEffects && !calibrating) Modifier.drawBehind {
                val ga = glowAlphaState.value
                if (ga <= 0f) return@drawBehind
                val gt = glowTintState.value
                glowClock.value // Перерисовка каждый кадр, пока свечение дышит или следует за голосом
                val heard = voice?.value?.level
                val (alphaMul, spreadMul) = if (heard != null) {
                    shownVoice[0] = followLevel(shownVoice[0], heard)
                    val l = shownVoice[0]
                    (0.35f + 0.85f * l) to (0.8f + 0.55f * l)
                } else {
                    val breath = if (s.glowPulse) glowBreath(glowClock.value) else 1f
                    breath to (0.9f + 0.1f * breath)
                }
                val balance = if (s.glowBalance) glowBalance(gt, compact = !expanded) else 1f
                val glowA = (ga * alphaMul * balance).coerceAtMost(1f)
                if (ambientOn && ambient.ready) {
                    ambientIslandGlow(ambient, glowA, corner.value.toPx(), s.notch,
                        strength = s.glowStrength / 100f, spread = (s.glowSpread * spreadMul).dp, softness = s.glowSoftness)
                } else {
                    islandGlow(gt, glowA, corner.value.toPx(), s.notch,
                        strength = s.glowStrength / 100f, spread = (s.glowSpread * spreadMul).dp, softness = s.glowSoftness)
                }
            } else Modifier)
            .then(
                if (calibrating) Modifier.clip(shape).background(CalibrationRed).border(2.dp, Color.White, shape)
                else Modifier.islandSurface(s, large, shape, accent, tilt = { previewTilt ?: tilt.value }, sheen = { sheen.value },
                    ambient = if (ambientEdge) ambient else null),
            )
            .then(
                if (egg && !calibrating) {
                    Modifier.drawWithContent {
                        drawContent()
                        eggRim(corner.value.toPx(), s.notch)
                    }
                } else {
                    Modifier
                },
            )
            .then(if (preview) Modifier else Modifier
            // Любое касание — раскрытый остров не свернётся сам из-под пальца.
            // А свёрнутая капсула вздувается, пока на ней палец (мгновенный отклик на касание)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    IslandBus.lastTouch = SystemClock.elapsedRealtime()
                    val swell = !isExpanded && !settings.reduceEffects
                    if (swell) scope.launch { press.animateTo(1f, PressIn) }
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        IslandBus.lastTouch = SystemClock.elapsedRealtime()
                    } while (event.changes.any { it.pressed })
                    if (swell) scope.launch {
                        // Если возможно двойное касание, капсула остаётся вздутой, пока ждём: так остров раскрывается
                        // прямо из неё, а не сдувается и растёт заново
                        if (settings.doubleTapAction != TapAction.NOTHING && !isExpanded) delay(DOUBLE_TAP_MS)
                        press.animateTo(0f, PressOut)
                    }
                }
            }
            .pointerInput(s.doubleTapAction != TapAction.NOTHING, s.longPressAction != TapAction.NOTHING) {
                val doubleOn = settings.doubleTapAction != TapAction.NOTHING
                val longOn = settings.longPressAction != TapAction.NOTHING
                val onDouble: ((Offset) -> Unit)? = if (!doubleOn) null else {
                    { _: Offset ->
                        haptic()
                        perform(context, settings.doubleTapAction, current)
                    }
                }
                val onLong: ((Offset) -> Unit)? = if (!longOn) null else {
                    { _: Offset ->
                        haptic()
                        perform(context, settings.longPressAction, current)
                    }
                }
                detectIslandTaps(
                    onPress = { haptic() },
                    onTap = { onTap(context, current, isExpanded, settings) },
                    onDoubleTap = onDouble?.let { d -> { d(Offset.Zero) } },
                    onLongPress = onLong?.let { l -> { l(Offset.Zero) } },
                    // В раскрытом острове двойного касания не ждём: касание карточки сразу её закрывает
                    doubleTapNow = { !isExpanded },
                )
            }
            .pointerInput(Unit) {
                val threshold = 36.dp.toPx()
                // Раскрыть потягиванием вниз и закрыть смахиванием вверх: срабатывает, как только палец пройдёт
                // этот путь, не дожидаясь отпускания (считается после системного порога перетаскивания).
                // Путь для раскрытия должен быть коротким: One UI забирает в строку состояния любой свайп вниз
                // от самого верха, как только он пройдёт ~26 dp (transferTouchGesture), а остров как раз там;
                // если ждать дольше, жест отменялся и остров только растягивался
                val pullCommit = PULL_EXPAND_DP.dp.toPx()
                val commit = SWIPE_COLLAPSE_DP.dp.toPx()
                val side = 56.dp.toPx()
                // Быстрый короткий жест (flick) тоже считается, как в системных списках и панелях
                val fling = FLING_DP_PER_S.dp.toPx()
                var dx = 0f
                var dy = 0f
                // Этот жест уже раскрыл или закрыл остров на середине: дальше остров идёт за пальцем, а при
                // отпускании больше ничего не делает
                var done = false
                // Пока палец не отпущен, остров следует за его направлением, как шторка уведомлений: раскрылся
                // на середине жеста — палец пошёл вверх, и он закрывается, снова вниз — снова раскрывается.
                // [open] — состояние, которое оставил этот жест (из Compose оно придёт кадром позже), а [extreme] —
                // самая дальняя точка пальца в текущем направлении
                val reverse = REVERSE_DP.dp.toPx()
                var open = false
                var extreme = 0f
                var actId: String? = null
                val velocity = androidx.compose.ui.input.pointer.util.VelocityTracker()
                fun pullExpands(act: Act) = settings.swipeExpand && !act.transient && (act !is Act.Idle || settings.idleExpand)
                // Смахнуть капсулу вбок: другая активность или, с музыкой, другая песня
                fun sideSwipe(act: Act, left: Boolean) {
                    when {
                        settings.swipeActivities && activities.size > 1 -> {
                            val i = activities.indexOfFirst { it.id == act.id }.coerceAtLeast(0)
                            val next = Math.floorMod(i + if (left) 1 else -1, activities.size)
                            IslandBus.pinned.value = activities[next].id
                            IslandBus.focus.value = activities[next].id
                        }
                        act is Act.MediaA && settings.swipeTracks -> {
                            haptic()
                            // Как в ПК-версии: толкнуть влево — следующий трек
                            if (left) Controls.next() else Controls.prev()
                        }
                    }
                }
                val sideOnCancel = SIDE_ON_CANCEL_DP.dp.toPx()
                detectDragGestures(
                    onDragStart = {
                        dx = 0f
                        dy = 0f
                        done = false
                        open = isExpanded
                        actId = current.id
                        velocity.resetTracking()
                    },
                    onDragEnd = {
                        scope.launch { pull.animateTo(0f, spring(dampingRatio = 0.45f)) }
                        if (done) return@detectDragGestures
                        val v = velocity.calculateVelocity()
                        val vertical = abs(dy) > abs(dx)
                        val down = vertical && (dy > threshold || v.y > fling && dy > 0f)
                        val up = vertical && (dy < -threshold || -v.y > fling && dy < 0f)
                        val sideways = !vertical && (abs(dx) > side || abs(v.x) > fling && abs(dx) > threshold / 2)
                        val left = dx < 0
                        val act = current
                        when {
                            !isExpanded && down && pullExpands(act) -> {
                                haptic()
                                Controls.expand(act.id)
                            }
                            isExpanded && up -> {
                                haptic()
                                Controls.collapse()
                            }
                            // Несколько плееров (YouTube, YouTube Music…): в раскрытом острове смахивание вбок
                            // или потягивание вниз переключает на следующий, как страницы плееров
                            isExpanded && act is Act.MediaA && IslandBus.mediaSources.value.size > 1 && sideways -> {
                                haptic()
                                Controls.switchMediaSource(if (left) 1 else -1)
                            }
                            isExpanded && act is Act.MediaA && IslandBus.mediaSources.value.size > 1 && down -> {
                                haptic()
                                Controls.switchMediaSource(1)
                            }
                            // Смахнуть уведомление вверх, как баннер на iPhone. Порог полный, чтобы палец,
                            // чуть съехавший при нажатии «Ответить», не убирал плашку.
                            // Сообщение приложения при этом отменяется и в самой шторке уведомлений.
                            !isExpanded && up && act is Act.NoticeA -> {
                                val key = act.n.message?.key
                                if (key != null && com.akira.island.service.NotifListener.canDismiss(key)) {
                                    haptic()
                                    com.akira.island.service.NotifListener.dismiss(key)
                                } else {
                                    IslandBus.notice.value = null
                                }
                            }
                            // Подсказку оплаты тоже можно смахнуть
                            !isExpanded && up && act is Act.PayA -> PayMonitor.clearReady()
                            // И входящий звонок, если не хочется отвечать: звонок идёт дальше, но остров свободен
                            !isExpanded && up && act is Act.CallA && act.c.incoming -> {
                                haptic()
                                Controls.hideIncomingCall()
                            }
                            !isExpanded && sideways -> sideSwipe(act, left)
                        }
                    },
                    onDragCancel = {
                        scope.launch { pull.animateTo(0f, spring(dampingRatio = 0.45f)) }
                        // Система забрала потягивание вниз (отдала строке состояния): значит, хотели раскрыть
                        val act = current
                        if (!done && !isExpanded && pullExpands(act) && dy > 0f && dy >= abs(dx)) {
                            done = true
                            haptic()
                            Controls.expand(act.id)
                        }
                        // То же с быстрым смахиванием вбок: One UI забирает в строку состояния быстрые жесты от верха
                        // (в первые полсекунды), и сюда он приходит отменённым. Раньше приходилось задержать палец,
                        // прежде чем смахнуть, чтобы переключить трек
                        if (!done && !isExpanded && abs(dx) > abs(dy) && abs(dx) > sideOnCancel) {
                            done = true
                            sideSwipe(act, dx < 0)
                        }
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        velocity.addPosition(change.uptimeMillis, change.position)
                        dx += amount.x
                        dy += amount.y
                        if (done) {
                            if (open) {
                                extreme = maxOf(extreme, dy)
                                if (dy < extreme - reverse) {
                                    open = false
                                    extreme = dy
                                    haptic()
                                    Controls.collapse()
                                }
                            } else {
                                extreme = minOf(extreme, dy)
                                val id = actId
                                if (dy > extreme + reverse && id != null) {
                                    open = true
                                    extreme = dy
                                    haptic()
                                    Controls.expand(id)
                                }
                            }
                            return@detectDragGestures
                        }
                        val act = current
                        val vertical = abs(dy) > abs(dx)
                        if (!isExpanded && pullExpands(act)) {
                            // Капсула тянется за пальцем и, пройдя путь, сразу раскрывается
                            scope.launch { pull.snapTo((dy / (pullCommit * 3)).coerceIn(0f, 1f)) }
                            if (vertical && dy > pullCommit) {
                                done = true
                                open = true
                                extreme = dy
                                actId = act.id
                                haptic()
                                Controls.expand(act.id)
                                scope.launch { pull.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 500f)) }
                            }
                        } else if (isExpanded && vertical && dy < -commit) {
                            done = true
                            open = false
                            extreme = dy
                            haptic()
                            Controls.collapse()
                        }
                    },
                )
            }),
    ) {
        // Смена содержимого: с «Жидким раскрытием» новое вырастает из прежнего вместе с формой острова,
        // без него — прежнее перетекание. Форма в обоих случаях меняется пружиной из «Раскрытия острова»
        val widths = remember { HashMap<String, Int>() }
        frames.AnimatedContent(
            contentAlignment = Alignment.TopCenter,
            contentKey = { it.key },
            transitionSpec = {
                val change = if (s.liquidExpand) EnterTransition.None togetherWith ExitTransition.None else classicChange(s)
                change.using(SizeTransform(clip = true) { _, _ -> islandSpec(s) })
            },
        ) { f ->
            Box(if (s.liquidExpand) liquidFlow(f.key, frames, widths, s) else classicFlow(s)) {
                if (f.expanded) {
                    ExpandedContent(f.act, s, lyrics, battery, expandedWidth)
                } else {
                    CompactContent(f.act, s, expandedWidth)
                }
            }
        }
    }
}

/**
 * Прежнее перетекание, как в ролике: старое тает за 1/6 с, уменьшаясь, новое проявляется чуть позже
 * из 90% размера. Скорость — от «Длительности» (по умолчанию как в ролике).
 */
private fun classicChange(s: IslandSettings): ContentTransform {
    val m = motionScale(s)
    val origin = TransformOrigin(0.5f, 0.3f)
    val inSpec = tween<Float>((300 * m).toInt(), delayMillis = (100 * m).toInt(), easing = ExpoOut)
    val outSpec = tween<Float>((167 * m).toInt(), easing = LinearEasing)
    val enter = if (s.reduceEffects) {
        fadeIn(tween(150))
    } else {
        fadeIn(inSpec) + scaleIn(inSpec, initialScale = 0.9f, transformOrigin = origin)
    }
    val exit = if (s.reduceEffects) {
        fadeOut(tween(90))
    } else {
        fadeOut(outSpec) + scaleOut(outSpec, targetScale = 0.95f, transformOrigin = origin)
    }
    return enter togetherWith exit
}

/** Размытие к прежнему перетеканию (Android 12+): новое проявляется из 7 dp, уходящее размывается до 5 dp. */
@Composable
private fun AnimatedVisibilityScope.classicFlow(s: IslandSettings): Modifier {
    val m = motionScale(s)
    val blur = transition.animateFloat(
        transitionSpec = {
            if (targetState == EnterExitState.Visible) tween((300 * m).toInt(), delayMillis = (100 * m).toInt(), easing = ExpoOut)
            else tween((167 * m).toInt())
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
    return Modifier.graphicsLayer { blurLayer(blur.value) }
}

/**
 * «Жидкое раскрытие», как в образце: новое содержимое вырастает из прежнего вместе с формой острова и проявляется
 * из размытия, прежнее растягивается или сжимается к размеру нового и тает. Ход — та же пружина, что у формы,
 * поэтому содержимое не обгоняет форму и не отстаёт. [widths] — ширина каждого содержимого, запомненная при измерении.
 */
@Composable
private fun AnimatedVisibilityScope.liquidFlow(key: String, frames: Transition<Frame>, widths: HashMap<String, Int>, s: IslandSettings): Modifier {
    // «Другое» содержимое: для нового — прежнее, для уходящего — новое. Если на полпути направление
    // сменилось (раскрыли и тут же свернули), «другое» остаётся прежним — масштаб идёт дальше без скачка
    val target = frames.targetState.key
    val other = if (key == target) frames.currentState.key else target
    val from = remember { arrayOfNulls<String>(1) }
    if (other != key) from[0] = other
    // 0 — содержимого ещё (или уже) нет, 1 — оно на месте; читается только при рисовании
    val presence = transition.animateFloat({ islandSpec(s) }, label = "presence") { if (it == EnterExitState.Visible) 1f else 0f }
    // Проявление и таяние — своя пружина, быстрее и без отскока: новое видно уже в начале хода
    val fade = transition.animateFloat({ fadeSpec(s) }, label = "fade") { if (it == EnterExitState.Visible) 1f else 0f }
    DisposableEffect(key) { onDispose { widths.remove(key) } }
    val zoom = !s.reduceEffects
    val blurDp = if (s.reduceEffects || !s.fxBlur) 0f else 14f
    return Modifier.layout { measurable, constraints ->
        val content = measurable.measure(constraints)
        widths[key] = content.width
        layout(content.width, content.height) {
            content.placeWithLayer(0, 0) {
                val p = presence.value
                val a = fade.value.coerceIn(0f, 1f)
                alpha = a
                val ow = from[0]?.let { widths[it] }
                if (zoom && ow != null && content.width > 0) {
                    val k = (ow.toFloat() / content.width).coerceIn(0.25f, 3f)
                    scaleX = k + (1f - k) * p
                    scaleY = scaleX
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                // Размытие сильное в начале и сходит к концу хода; на уже прозрачном слое эффект не считаем
                if (a < 0.02f) {
                    renderEffect = null
                } else {
                    val rest = (1f - p).coerceAtLeast(0f)
                    blurLayer(blurDp * rest * sqrt(rest))
                }
            }
        }
    }
}

/** Размытие слоя на [dp] — на Android 12+, где оно есть, и только когда заметно. */
private object BlurEffectCache {
    private val effects = object : LinkedHashMap<Int, BlurEffect>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, BlurEffect>?) = size > 64
    }
    fun effect(px: Float): BlurEffect {
        // Шаг в 2 px уменьшает переключение ядер размытия в GPU без заметной разницы в движении
        val key = ((px / 2f).roundToInt() * 2).coerceAtLeast(1)
        return effects.getOrPut(key) { BlurEffect(key.toFloat(), key.toFloat(), TileMode.Decal) }
    }
}

private fun GraphicsLayerScope.blurLayer(dp: Float) {
    // Graphics layers retain their properties: explicitly clear a previous effect on the final frame.
    renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dp > 0.3f) BlurEffectCache.effect(dp.dp.toPx()) else null
}

/**
 * Касания острова: как detectTapGestures, но без потерянных касаний и с более быстрым двойным.
 *  - Двойное касание ждём только при [doubleTapNow] (в раскрытом острове нет: касание сразу его закрывает).
 *  - Второе касание ждём лишь DOUBLE_TAP_MS, и считается оно, только если пришлось рядом с первым.
 *  - Если второе касание пришлось в другое место, первое выполняется, а второе обрабатывается как новое:
 *    оно никогда не «застревает» в прошлом жесте (раньше приходилось ждать, чтобы коснуться снова).
 */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectIslandTaps(
    onPress: () -> Unit,
    onTap: () -> Unit,
    onDoubleTap: (() -> Unit)?,
    onLongPress: (() -> Unit)?,
    doubleTapNow: () -> Boolean = { true },
) = awaitPointerEventScope {
    var carried: androidx.compose.ui.input.pointer.PointerInputChange? = null
    while (true) {
        val down = carried ?: awaitFirstDown()
        carried = null
        onPress()
        var timedOut = false
        var up: androidx.compose.ui.input.pointer.PointerInputChange? = null
        if (onLongPress == null) up = waitForUpOrCancellation()
        else if (withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { up = waitForUpOrCancellation(); true } == null) timedOut = true
        if (timedOut) {
            onLongPress?.invoke()
            // Остаток жеста принадлежит долгому нажатию
            do {
                val event = awaitPointerEvent()
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
            continue
        }
        val first = up ?: continue
        first.consume()
        if (onDoubleTap == null || !doubleTapNow()) { onTap(); continue }
        val second = withTimeoutOrNull(DOUBLE_TAP_MS) { awaitFirstDown() }
        if (second == null) { onTap(); continue }
        if ((second.position - down.position).getDistance() > DOUBLE_TAP_SLOP_DP.dp.toPx()) {
            // Это другое касание в другом месте: первое считается одиночным, а второе начинается заново
            onTap()
            carried = second
            continue
        }
        second.consume()
        val secondUp = waitForUpOrCancellation()
        if (secondUp != null) { secondUp.consume(); onDoubleTap() } else onTap()
    }
}

/** Время на второе касание двойного и насколько близко к первому оно должно прийтись. */
private const val DOUBLE_TAP_MS = 200L
private const val DOUBLE_TAP_SLOP_DP = 48

/** Насколько вздувается капсула под пальцем (больше в высоту: она намного ниже, чем шире). */
private const val PRESS_SCALE_X = 0.05f
private const val PRESS_SCALE_Y = 0.09f
private val PressIn = spring<Float>(dampingRatio = 0.85f, stiffness = 1500f)
private val PressOut = spring<Float>(dampingRatio = 0.55f, stiffness = 600f)

/**
 * Путь (после порога перетаскивания), чтобы раскрыть потягиванием вниз — короткий, пока One UI не забрал жест
 * в строку состояния, — и чтобы закрыть смахиванием вверх, а также скорость, которая считается flick.
 */
private const val PULL_EXPAND_DP = 8
private const val SWIPE_COLLAPSE_DP = 28
/** Насколько палец должен вернуться, не отпуская, чтобы отменить сделанное жестом (раскрыть ↔ закрыть). */
private const val REVERSE_DP = 20
/** Путь вбок (после порога перетаскивания), который уже считается смахиванием, если система отменила жест. */
private const val SIDE_ON_CANCEL_DP = 6
private const val FLING_DP_PER_S = 700

private fun onTap(context: Context, act: Act, expanded: Boolean, s: IslandSettings) {
    if (expanded) {
        // Только что раскрытый остров не закрывается от касания мимо кнопки (палец шёл к ней)
        if (IslandBus.justExpanded()) return
        Controls.collapse()
        return
    }
    if (s.tapAction == TapAction.SCROLL_TOP) {
        perform(context, s.tapAction, act)
        return
    }
    when (act) {
        is Act.NoticeA -> {
            // Пока вводят ответ, нажатие по карточке не должно открывать приложение
            if (IslandBus.reply.value != null) return
            // Нажатие на уведомление приложения открывает его, как на iPhone
            if (act.n.message != null) {
                if (s.tapAction == TapAction.DISMISS_NOTIFICATION) {
                    perform(context, s.tapAction, act)
                    return
                }
                IslandBus.messageDetail.value = true
                return
            }
            act.n.openPkg?.let { Controls.openApp(context, it) }
            act.n.alarm?.let { openAlarm(context, it) }
            IslandBus.notice.value = null
        }
        // Пустой остров раскрывается, если это не выключили в «Поведении»
        is Act.Idle -> if (s.idleExpand) Controls.expand(act.id)
        // Оплата: нажатие открывает приложение оплаты (окно Google открывать нечего)
        is Act.PayA -> if (act.pkg != PayMonitor.GMS) Controls.openApp(context, act.pkg)
        is Act.TimerA -> if (act.t.ringing) Controls.cancelTimer() else perform(context, s.tapAction, act)
        is Act.CallA -> if (act.c.incoming) {
            Controls.openCall(context, act.c)
        } else {
            perform(context, s.tapAction, act)
        }
        else -> perform(context, s.tapAction, act)
    }
}

private fun perform(context: Context, action: TapAction, act: Act) {
    if (action == TapAction.SCROLL_TOP) {
        Controls.scrollToTop()
        return
    }
    if (act is Act.NoticeA && act.n.message != null) {
        if (IslandBus.locked.value) return
        val message = act.n.message
        when (action) {
            TapAction.OPEN_APP -> {
                if (!Controls.send(context, message.intent)) Controls.openApp(context, message.pkg)
                IslandBus.notice.value = null
            }
            TapAction.DISMISS_NOTIFICATION -> {
                if (!com.akira.island.service.NotifListener.dismiss(message.key)) android.widget.Toast.makeText(context,
                    tr("Не удалось удалить уведомление", "Couldn't dismiss notification"), android.widget.Toast.LENGTH_SHORT).show()
            }
            else -> Unit
        }
        return
    }
    if (act.transient) return
    val hasMedia = IslandBus.media.value != null
    when (action) {
        TapAction.EXPAND -> Controls.expand(act.id)
        TapAction.OPEN_APP -> act.pkg?.let { Controls.openApp(context, it) } ?: Controls.expand(act.id)
        TapAction.PLAY_PAUSE -> if (hasMedia) Controls.playPause() else Controls.expand(act.id)
        TapAction.NEXT_TRACK -> if (hasMedia) Controls.next() else Controls.expand(act.id)
        TapAction.SCREENSHOT -> Controls.screenshot()
        TapAction.SCROLL_TOP -> Unit // Handled above, including the idle island and transient cards.
        TapAction.NOTHING -> Unit
        TapAction.DISMISS_NOTIFICATION -> Unit
    }
}

/** Вторая активность — круглый пузырь справа от острова. */
private fun Act.surfaceAccent(s: IslandSettings): Color? = when (this) {
    is Act.MediaA -> m.tone(s)
    is Act.NoticeA -> n.message?.accent ?: n.tint
    is Act.ChargingA, is Act.CallA -> Tints.Green
    is Act.TimerA, is Act.StopwatchA, is Act.ChronoA -> Tints.Orange
    is Act.TorchA -> Tints.Yellow
    is Act.ProgressA, is Act.HotspotA -> Tints.Blue
    is Act.LiveA -> liveTint(l.kind)
    else -> null
}

private fun Act.ambientBitmap(): androidx.compose.ui.graphics.ImageBitmap? = when (this) {
    is Act.MediaA -> m.art
    is Act.NoticeA -> n.message?.avatar ?: n.message?.appIcon ?: n.appIcon
    is Act.InboxA -> items.firstOrNull()?.let { it.avatar ?: it.appIcon }
    is Act.CallA -> c.avatar
    is Act.LiveA -> l.art ?: l.icon
    is Act.ProgressA -> p.icon
    is Act.ChronoA -> c.icon
    is Act.PayA -> p.icon
    else -> null
}

private fun Act.ambientFallbackTint(s: IslandSettings, battery: BatteryInfo): Color = when (this) {
    is Act.MediaA -> m.tone(s)
    is Act.NoticeA -> n.message?.accent ?: n.tint
    is Act.InboxA -> Tints.Blue
    is Act.ChargingA -> when {
        battery.level <= 15 -> Tints.Red
        battery.level <= 30 -> Tints.Orange
        else -> Tints.Green
    }
    is Act.CallA -> Tints.Green
    is Act.TimerA, is Act.StopwatchA, is Act.ChronoA, is Act.AlarmA -> Tints.Orange
    is Act.TorchA -> Tints.Yellow
    is Act.ProgressA, is Act.HotspotA, is Act.WeatherA, is Act.PayA -> Tints.Blue
    is Act.LiveA -> liveTint(l.kind)
    is Act.Idle -> if (battery.charging) Tints.Green else Color(s.outlineColor)
}

@Composable
private fun Bubble(act: Act, s: IslandSettings) {
    IslandTextTheme(s) { BubbleContent(act, s) }
}

@Composable
private fun BubbleContent(act: Act, s: IslandSettings) {
    val h = activeHeight(s)
    val preview = LocalIslandPreview.current
    val haptic = rememberHaptic()
    val tilt = IslandBus.glassTilt.collectAsState()
    val previewTilt = LocalGlassTilt.current
    val currentAct by rememberUpdatedState(act)
    val isLeft by rememberUpdatedState(s.bubbleSide == BubbleSide.LEFT)
    val now = rememberNow(500, active = act is Act.TimerA)
    Box(
        Modifier
            .size(h)
            .islandSurface(s, false, CircleShape, act.surfaceAccent(s), tilt = { previewTilt ?: tilt.value })
            .then(
                if (preview) Modifier
                else Modifier
                    .clickable {
                        haptic()
                        Controls.expand(currentAct.id)
                    }
                    .pointerInput(Unit) {
                        val pullCommit = PULL_EXPAND_DP.dp.toPx()
                        val inwardCommit = 18.dp.toPx()
                        val cancelMin = SIDE_ON_CANCEL_DP.dp.toPx()
                        var dx = 0f
                        var dy = 0f
                        var done = false
                        fun tryCommit(minInward: Float, minDown: Float) {
                            if (done) return
                            val towardCenter = if (isLeft) dx else -dx
                            if (abs(dx) >= abs(dy) && towardCenter > minInward) {
                                done = true
                                haptic()
                                IslandBus.pinned.value = currentAct.id
                                if (IslandBus.expanded.value) IslandBus.focus.value = currentAct.id
                            } else if (dy > minDown && dy > abs(dx)) {
                                done = true
                                haptic()
                                Controls.expand(currentAct.id)
                            }
                        }
                        detectDragGestures(
                            onDragStart = {
                                dx = 0f
                                dy = 0f
                                done = false
                            },
                            onDragEnd = { tryCommit(cancelMin, cancelMin) },
                            onDragCancel = { tryCommit(cancelMin, cancelMin) },
                            onDrag = { change, amount ->
                                change.consume()
                                dx += amount.x
                                dy += amount.y
                                tryCommit(inwardCommit, pullCommit)
                            },
                        )
                    },
            ),
        contentAlignment = Alignment.Center,
    ) {
        val inner: Dp = h * 0.62f
        when (act) {
            is Act.MediaA -> Art(act.m.art, h * 0.72f, h / 2)
            is Act.TimerA -> {
                ProgressRing(
                    progress = if (act.t.totalMs > 0) act.t.left(now).toFloat() / act.t.totalMs else 0f,
                    color = Tints.Orange,
                    modifier = Modifier.size(inner),
                    stroke = 2.5.dp,
                )
                Icon(Ios.timer, null, tint = Tints.Orange, modifier = Modifier.size(inner * 0.5f))
            }
            is Act.StopwatchA -> Icon(Ios.stopwatch, null, tint = Tints.Orange, modifier = Modifier.size(inner * 0.8f))
            is Act.AlarmA -> Icon(Ios.alarm, tr("Будильник", "Alarm"), tint = AlarmTint, modifier = Modifier.size(inner * 0.8f))
            is Act.TorchA -> Icon(Ios.flashlight, null, tint = Tints.Yellow, modifier = Modifier.size(inner * 0.75f))
            is Act.ChronoA -> AppIcon(act.c.icon, inner, act.c.recordingKind?.icon ?: Ios.timer,
                if (act.c.recording) Tints.Red else Tints.Orange)
            is Act.ProgressA -> {
                ProgressRing(act.p.fraction, Tints.Blue, Modifier.size(inner), stroke = 2.5.dp)
                Icon(Ios.download, null, tint = Tints.Blue, modifier = Modifier.size(inner * 0.5f))
            }
            is Act.CallA -> Icon(Ios.call, null, tint = Tints.Green, modifier = Modifier.size(inner * 0.7f))
            is Act.LiveA -> LiveGlyph(act.l, inner, liveTint(act.l.kind))
            is Act.ChargingA -> Icon(Ios.flash, null, tint = Tints.Green, modifier = Modifier.size(inner * 0.7f))
            is Act.WeatherA -> Icon(Icons.Rounded.WbSunny, null, tint = Tints.Yellow, modifier = Modifier.size(inner))
            is Act.HotspotA -> Icon(androidx.compose.material.icons.Icons.Rounded.WifiTethering,
                tr("Точка доступа", "Hotspot"), tint = Tints.Blue, modifier = Modifier.size(inner))
            is Act.InboxA -> AppIcon(act.items.last().appIcon, inner, Ios.chatbubble, Tints.Blue)
            else -> Unit
        }
    }
}

/**
 * Свечение вокруг острова: кольца, всё прозрачнее наружу, — мягкий ореол без размытия, в запасе окна.
 * У «Как вырез» верх прямой, как у самого острова.
 *
 * [strength] — сила у кромки (0.5 — как было: десять колец по 6 %), [spread] — докуда доходит,
 * [softness] — как быстро гаснет: 0 — плотное у кромки, 50 — ровно, 100 — рассеянное до края.
 * Прозрачность каждого кольца подобрана так, чтобы наложенные кольца давали ровно нужный спад.
 */
private val SolidGlowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)
private var SolidGlowBlurPx = -1f

fun DrawScope.islandGlow(
    color: Color,
    alpha: Float,
    corner: Float,
    notch: Boolean = false,
    strength: Float = 0.5f,
    spread: Dp = 10.dp,
    softness: Int = 50,
) {
    val reach = spread.toPx()
    if (reach <= 0f || alpha <= 0f || strength <= 0f) return
    val peak = (1f - 0.94f.pow(20f * strength.coerceIn(0f, 1f))) * alpha.coerceIn(0f, 1f)
    if (!notch && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val canvas = drawContext.canvas.nativeCanvas
        if (canvas.isHardwareAccelerated) {
            val softFactor = 0.55f + 0.45f * (softness.coerceIn(0, 100) / 100f)
            val blurPx = (reach * softFactor).roundToInt().coerceAtLeast(1).toFloat()
            if (blurPx != SolidGlowBlurPx) {
                SolidGlowBlurPx = blurPx
                SolidGlowPaint.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.OUTER)
            }
            SolidGlowPaint.color = color.copy(alpha = (peak * 1.15f).coerceAtMost(1f)).toArgb()
            val r = corner.coerceIn(0f, minOf(size.width, size.height) * 0.5f)
            canvas.drawRoundRect(0f, 0f, size.width, size.height, r, r, SolidGlowPaint)
            return
        }
    }
    // Чем шире свечение, тем больше колец, чтобы не было видно ступенек
    val rings = (spread.value / 1.25f).roundToInt().coerceIn(10, 32)
    val falloff = 2f.pow((50 - softness.coerceIn(0, 100)) / 25f)
    fun target(k: Int) = if (k > rings) 0f else peak * (1f - (k - 1f) / rings).pow(falloff)
    for (k in 1..rings) {
        // Полоса k закрыта кольцами k..rings: 1 − Π(1 − aⱼ) = target(k)
        val ring = 1f - (1f - target(k)) / (1f - target(k + 1))
        if (ring <= 0.001f) continue
        val d = reach * k / rings
        val w = size.width + 2 * d
        val h = size.height + 2 * d
        val r = (corner + d).coerceIn(0f, minOf(w, h) * 0.5f)
        if (!notch) {
            drawRoundRect(color, topLeft = Offset(-d, -d), size = Size(w, h), cornerRadius = CornerRadius(r, r), alpha = ring)
        } else {
            drawIslandRect(color, Offset(-d, -d), Size(w, h), r, true, alpha = ring)
        }
    }
}

/** Медленное «дыхание» свечения: от 70 до 100 % силы за 3,2 секунды. */
private fun glowBreath(timeMs: Long): Float = 0.85f + 0.15f * sin(2 * PI * (timeMs % 3_200L) / 3_200.0).toFloat()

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

/** Форма острова: капсула со скруглениями или, у «Как вырез», прямой верх у края экрана. */
fun islandShape(corner: Dp, s: IslandSettings): RoundedCornerShape =
    if (s.notch) RoundedCornerShape(s.notchTopRadius.dp, s.notchTopRadius.dp, corner, corner) else RoundedCornerShape(corner)

fun islandShape(corner: Dp, notch: Boolean): RoundedCornerShape =
    if (notch) RoundedCornerShape(0.dp, 0.dp, corner, corner) else RoundedCornerShape(corner)

/** Форма острова со скруглением из анимации: рамка и стекло читают его при рисовании и обновляются без пересборки. */
private class AnimatedIslandShape(private val corner: State<Dp>, private val notch: Boolean, private val topRadius: Int) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val maxR = minOf(size.width, size.height) * 0.5f
        val bottom = with(density) { corner.value.toPx() }.coerceIn(0f, maxR)
        val top = if (notch) with(density) { topRadius.dp.toPx() }.coerceIn(0f, maxR) else bottom
        val topCr = CornerRadius(top, top)
        val bottomCr = CornerRadius(bottom, bottom)
        return Outline.Rounded(RoundRect(0f, 0f, size.width, size.height, topCr, topCr, bottomCr, bottomCr))
    }
}

/** Заливка острова: цвет из «Цвета капсулы» с непрозрачностью из «Оформления». */
fun islandFill(s: IslandSettings): Color = Color(s.color).let { it.copy(alpha = it.alpha * s.islandOpacity.coerceIn(10, 100) / 100f) }

/**
 * Ширина раскрытого острова и широких плашек: почти во всю ширину экрана, уже — по «Ширине раскрытого острова»,
 * но не уже капсулы и не шире экрана.
 */
fun expandedWidth(screen: Dp, s: IslandSettings): Dp {
    val full = (screen - 22.dp).coerceAtMost(460.dp)
    return (full * (s.expandedWidthPercent.coerceIn(60, 100) / 100f)).coerceAtLeast((s.width.dp + 60.dp).coerceAtMost(full))
}


private val LocalActivities = staticCompositionLocalOf<List<Act>> { emptyList() }

/** Stable aggregate: notification update times must not switch between downloads every second. */
internal fun groupedProgress(items: List<com.akira.island.core.ProgressInfo>): com.akira.island.core.ProgressInfo? {
    if (items.isEmpty()) return null
    val first = items.minWithOrNull(compareBy<com.akira.island.core.ProgressInfo> { it.postTime }.thenBy { it.key })!!
    if (items.size == 1) return first
    val unknown = items.any { it.indeterminate || it.max <= 0 }
    return first.copy(key = "downloads", title = trf("Загрузок: {0}", "Downloads: {0}", items.size),
        progress = (items.sumOf { it.fraction.toDouble() } / items.size * 1000).toInt(), max = 1000,
        indeterminate = unknown, transferDetails = null)
}
