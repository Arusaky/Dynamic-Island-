package com.akira.island.island

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.akira.island.core.*
import com.akira.island.data.*
import com.akira.island.service.NotifListener
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

// Android can reuse both the conversation key and the visible notice id
// between finger-down and finger-up. Only act on the delivery that was drawn.
internal fun Notice.matchesMilkDelivery(current: Notice?) = current?.id == id && sameMilkContent(current)

private fun AppMessage.replyAction() = actions.singleOrNull { it.isReply && it.inputs.all { i -> i.allowFreeFormInput } &&
    runCatching { it.intent.creatorPackage == pkg && it.intent.creatorUserHandle == android.os.Process.myUserHandle() }.getOrDefault(false) &&
    (android.os.Build.VERSION.SDK_INT < 31 || !it.intent.isImmutable) }

/** The capsule and bubble remain independent siblings above this layer. */
@Composable
internal fun MilkBanner(target: Notice?, s: IslandSettings, anchor: Rect, onBounds: (Rect) -> Unit,
    preview: Boolean = false, anchorProvider: (() -> Rect)? = null,
    onBannerSampler: (((() -> Rect)?) -> Unit)? = null, previewReplyKey: String? = null) {
    var shown by remember { mutableStateOf<Notice?>(null) }
    var outgoing by remember { mutableStateOf<Notice?>(null) }
    val latest by rememberUpdatedState(target)
    val rise = remember { Animatable(0f) }
    var inkMotion by remember { mutableStateOf(MilkInkMotion()) }
    val swap = remember { Animatable(1f) }
    var ready by remember { mutableStateOf(false) }
    val instant = s.reduceEffects || s.expandStyle == ExpandStyle.INSTANT
    val targetKey = target?.message?.key
    val activeReply = if (preview) null else IslandBus.reply.collectAsState().value
    val replying = activeReply != null
    // Do not tear down an active editor when Android refreshes a conversation in place.
    val editing = activeReply != null && activeReply.noticeId == target?.id
    LaunchedEffect(targetKey, target?.deliveryId, target?.title, target?.message?.text, instant) {
        if (editing && shown?.id == target?.id) {
            shown = latest
            return@LaunchedEffect
        }
        ready = false
        if (!instant && inkMotion.closing && targetKey != null && outgoing != null && !target.sameMilkContent(shown)) {
            // A third delivery arrived as a partial replacement was being
            // withdrawn. Pinch back to the bead before the new text takes over.
            if (rise.value > .40f) rise.animateTo(.40f, tween(115, easing = LinearEasing))
            outgoing = null
            shown = null
        }
        inkMotion = inkMotion.towardExit(targetKey == null, rise.value)
        if (targetKey == null) {
            // Freeze an in-flight wave while shrinking. Completing it here would
            // briefly print the rest of a message that was already withdrawn.
            if (outgoing == null) swap.snapTo(1f)
            rise.animateTo(0f, tween(if (instant) 0 else (MILK_EXIT_MS * rise.value).toInt(),
                easing = CubicBezierEasing(.12f, .52f, .60f, .95f)))
            outgoing = null
            shown = null
            return@LaunchedEffect
        }
        val resume = !instant && outgoing != null && target.sameMilkContent(shown)
        val replace = !instant && inkMotion.at(rise.value) >= .58f && shown != null && !target.sameMilkContent(shown)
        if (!replace && !resume) {
            outgoing = null
            swap.snapTo(1f)
            shown = latest
        }
        // If text is already visible, finish the current reveal before the next impact.
        if (rise.value < 1f) rise.animateTo(1f, tween(if (instant) 0 else
            (MILK_ENTER_MS * (1f - rise.value)).toInt(), easing = LinearEasing))
        if (replace) {
            if (outgoing != null) {
                swap.animateTo(1f, tween((140 * (1f - swap.value)).toInt(), easing = LinearEasing))
                outgoing = null
            }
            // A burst during free fall retargets the bead without teleporting it to the top.
            if (swap.value >= MILK_IMPACT) swap.snapTo(0f)
            swap.animateTo(MILK_IMPACT, tween((MILK_SWAP_MS * (MILK_IMPACT - swap.value)).toInt(), easing = LinearEasing))
            outgoing = shown
            shown = latest
        }
        if (replace || resume)
            swap.animateTo(1f, tween((MILK_SWAP_MS * (1f - swap.value)).toInt(), easing = LinearEasing))
        outgoing = null
        ready = true
    }
    val n = target?.takeIf { it.sameMilkContent(shown) || editing && it.id == shown?.id } ?: shown ?: return
    val m = n.message ?: return
    SideEffect { if (n === target && shown != n) shown = n }
    // The card already occupies its final bounds before the text finishes fading in.
    // Replacements must still wait for the outgoing delivery to leave the card.
    val settled by remember(rise) { derivedStateOf { rise.value >= MILK_BOUNDS_SETTLED } }
    val enabled = (ready || settled && outgoing == null && !inkMotion.closing) && target === n && !preview
    val inlineDetail = !preview && target?.id == n.id && IslandBus.messageDetail.collectAsState().value
    val automatic = inlineDetail && IslandBus.automaticMessage.collectAsState().value == n.id
    // A dismissed card must leave in the shape the reader saw. Interaction
    // and the hold still end immediately, even during the exit animation.
    var lastDetail by remember(n.id) { mutableStateOf(false) }
    if (target != null) SideEffect { lastDetail = inlineDetail }
    val detail = if (target == null) lastDetail else inlineDetail
    val detailMs = if (instant) 0 else (animDurationMs(s) * 3 / 4).coerceIn(160, 400)
    val reveal = key(n.id, n.deliveryId) {
        animateFloatAsState(if (detail) 1f else 0f, tween(detailMs, easing = SoftExpansionEasing),
            label = "milkHistory")
    }
    val hasDetail by remember(reveal) { derivedStateOf { reveal.value > 0f } }
    val showingDetail = detail || hasDetail
    // Keep the timeout paused while reading or typing. The editor must not release
    // the reader's hold when the keyboard closes or a delivery refreshes in place.
    if (!preview) {
        SideEffect {
            if (n.matchesMilkDelivery(IslandBus.notice.value)) {
                IslandBus.noticeHold.value = inlineDetail && !automatic || editing
            }
        }
        DisposableEffect(n.id) {
            onDispose {
                val current = IslandBus.notice.value
                if (current == null || current.id == n.id) {
                    IslandBus.noticeHold.value = false
                    IslandBus.messageDetail.value = false
                }
            }
        }
    }
    val bounds by rememberUpdatedState(onBounds)
    var area by remember { mutableStateOf(Rect.Zero) }
    val demo = if (preview) LocalMilkDemo.current else null
    fun reportArea(rect: Rect) {
        if (enabled) bounds(rect)
        if (ready && demo != null) demo.banner = rect
    }
    // Resizing should move the hit region, never clear it between two frames.
    DisposableEffect(enabled, demo, ready && demo != null) {
        reportArea(area)
        onDispose {
            if (enabled) bounds(Rect.Zero)
            demo?.banner = Rect.Zero
        }
    }
    val density = LocalDensity.current
    val safe = if (preview) 0.dp else maxOf(statusBarHeight(),
        with(density) { WindowInsets.displayCutout.getTop(this).toDp() }) + ISLAND_PAD_DP.dp - s.topOffsetDp.dp
    val currentAnchor = anchorProvider?.invoke() ?: anchor
    val attached = !currentAnchor.isEmpty
    val top = if (attached) with(density) { currentAnchor.bottom.toDp() } else (safe - 16.dp).coerceAtLeast(0.dp)
    val y = maxOf(top + 18.dp, safe + 6.dp)
    val extras by ExtrasRepo.state.collectAsState()
    val look = extras.cardLooks[CardKind.MESSAGE.name]
    val surface = remember(s, look) { s.withCardLook(look) }
    val base = milkBase(surface)
    val ink = milkInk(base)
    val requested = rememberAccent(s, m.accent)
    val accent = remember(base, requested) { milkAccent(base, requested) }
    val content = if (enabled) Modifier else Modifier.clearAndSetSemantics {}
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = y), contentAlignment = Alignment.TopCenter) {
        val width = expandedWidth(maxWidth, s).coerceAtLeast(1.dp)
        val anchorX = if (attached) currentAnchor.center.x else with(density) {
            (maxWidth / 2 + s.offsetXDp.dp).coerceIn(0.dp, maxWidth).toPx()
        }
        val origin = anchorX - with(density) { ((maxWidth - width) / 2).toPx() }
        val gap = with(density) { (y - top).toPx() }
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val touch = if (instant) null else if (preview) demo?.touch else remember { MilkTouch(scope) }
        val enter = { rise.value }
        // Keep the text inside the shrinking shape until it pinches into a bead.
        val opacity = { inkMotion.at(rise.value) }
        val change = { swap.value }
        val extra = if (showingDetail && s.msgActions && !replying) m.actions.firstOrNull { !it.isReply } else null
        val action = if (!preview && s.msgActions) m.replyAction() else null
        val sampleReply = preview && s.msgActions && (previewReplyKey == null || m.key == previewReplyKey)
        val available = minOf(maxHeight, s.expandedMaxHeight.dp)
        val historyHeight = (available - 24.dp - (if (extra != null) 48.dp else 0.dp) -
            (if (action != null || sampleReply) 60.dp else 0.dp)).coerceAtLeast(64.dp)
        val scale = s.contentScale.coerceIn(70, 130) / 100f
        val narrow = width - 32.dp < 200.dp * scale * density.fontScale.coerceAtLeast(1f)
        val short = historyHeight < 122.dp * scale * density.fontScale.coerceAtLeast(1f)
        val haptic = rememberHaptic()
        val holdHaptic = rememberHaptic(HapticKind.HOLD)
        val swipeHaptic = rememberHaptic(HapticKind.SWIPE)
        val gestureSettings by rememberUpdatedState(s)
        fun act(action: TapAction, hold: Boolean = false): Boolean {
            if (!enabled || replying || !n.matchesMilkDelivery(IslandBus.notice.value)) return false
            if (IslandBus.locked.value || IslandBus.keyguard.value || IslandBus.reply.value != null) return false
            if (hold) holdHaptic() else haptic()
            handleMessageTap(context, n, action)
            return true
        }
        val gestures = if (!enabled || replying) Modifier else Modifier
            .semantics(mergeDescendants = true) {
                if (s.tapAction != TapAction.NOTHING) {
                    val label = if (inlineDetail && s.tapAction == TapAction.EXPAND) TapAction.OPEN_APP.title else s.tapAction.title
                    onClick(label) { act(s.tapAction) }
                }
                if (s.longPressAction != TapAction.NOTHING) onLongClick(s.longPressAction.title) { act(s.longPressAction, hold = true) }
            }
            .pointerInput(n.deliveryId, s.tapAction, s.doubleTapAction, s.longPressAction) {
                detectTapGestures(
                    onTap = if (s.tapAction == TapAction.NOTHING) null else { _ -> act(s.tapAction) },
                    onDoubleTap = if (s.doubleTapAction == TapAction.NOTHING) null else { _ -> act(s.doubleTapAction) },
                    onLongPress = if (s.longPressAction == TapAction.NOTHING) null else { _ -> act(s.longPressAction, hold = true) },
                )
            }
        Box(Modifier.width(width).testTag("milk-banner")
            .claimMessageOnTouch(n, automatic && enabled)
            .onGloballyPositioned {
                val rect = it.boundsInWindow()
                if (rect != area) {
                    area = rect
                    reportArea(rect)
                }
            }.then(content)
            .pointerInput(n.deliveryId, enabled) {
                if (enabled) {
                    var drag = 0f
                    detectVerticalDragGestures(onDragStart = { drag = 0f }, onDragEnd = {
                        val current = IslandBus.notice.value
                        if (drag < -24.dp.toPx() && n.matchesMilkDelivery(current) && swipeNotice(n, gestureSettings)) swipeHaptic()
                    }) { _, dy -> drag += dy }
                }
            }.observeMilkTouch(touch, enabled, n.deliveryId).milkPress(touch)
            .then(gestures)) {
            MilkSurface(surface, origin, gap, enter, change, onBannerSampler, touch, look != null)
            Column(Modifier.milkReveal(origin, gap, enter, change, old = false, switching = outgoing != null)
                // History already animates its height. A second size animation
                // would lag behind it and cut off the latest message.
                .then(if (showingDetail) Modifier else Modifier.animateContentSize(tween(if (instant) 0 else 240)))
                .padding(horizontal = 16.dp, vertical = 10.dp)) {
                val scroll = key(n.id, showingDetail) { rememberScrollState() }
                // Let Text ellipsize at the last complete line in the summary.
                // Only the open conversation needs an unbounded scrollable body.
                val limited = Modifier.heightIn(max = historyHeight)
                Box(if (showingDetail) limited.verticalScroll(scroll, enabled = scroll.maxValue > 0) else limited) {
                    MilkSummary(n, s, ink, detail, opacity, narrow, short, interactive = enabled && !replying && inlineDetail,
                        reveal = if (showingDetail) reveal else null, detailMs = detailMs)
                }
                if (sampleReply) {
                    Box(Modifier.arrive { milkBody(opacity()) }) { MilkSampleReply(accent) }
                }
                if (action != null) key(n.id) {
                    Column(Modifier.arrive { milkBody(opacity()) }) {
                        MilkReply(n, m.key, action, enabled, ink, accent, instant)
                    }
                }
                if (extra != null) {
                    Box(Modifier.fillMaxWidth().growHistory(reveal, .5f).arrive { milkBody(opacity()) },
                        contentAlignment = Alignment.Center) {
                        TextButton(enabled = enabled && inlineDetail, onClick = {
                            if (n.matchesMilkDelivery(IslandBus.notice.value)) {
                                if (NotifListener.performMilkAction(n, extra)) {
                                    IslandBus.notice.compareAndSet(n, null)
                                } else {
                                    android.widget.Toast.makeText(context,
                                        tr("Не удалось выполнить действие", "Couldn't perform action"),
                                        android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        }) {
                            Text(extra.title, color = accent, fontSize = 14.sp, maxLines = 2,
                                fontWeight = FontWeight.Medium, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            outgoing?.let { old ->
                // The outgoing snapshot is purely visual. It never owns an action or an editor.
                Column(Modifier.matchParentSize().clipToBounds().clearAndSetSemantics {}
                    .milkReveal(origin, gap, enter, change, old = true, switching = true)
                    .wrapContentHeight(Alignment.Top, unbounded = true)
                    .padding(horizontal = 16.dp, vertical = 10.dp)) {
                    MilkSummary(old, s, ink, false, opacity, narrow, short)
                    if (s.msgActions && (if (preview) previewReplyKey == null || old.message?.key == previewReplyKey else old.message?.replyAction() != null)) {
                        Box(Modifier.arrive { milkBody(opacity()) * (1f - change().phase(MILK_IMPACT, .52f)) }) {
                            MilkSampleReply(accent)
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.arrive(alphaAt: () -> Float) = graphicsLayer {
    val progress = alphaAt()
    alpha = progress
    translationY = (1f - progress) * 5.dp.toPx()
    scaleX = .96f + .04f * progress
    scaleY = scaleX
    transformOrigin = TransformOrigin(0f, .5f)
}

// Measure text at its final width so lines never rewrap mid-transition.
// Reserve exactly the height that is drawn, moving the latest message with it.
private fun Modifier.growHistory(reveal: State<Float>, pivot: Float = 0f) = layout { measurable, constraints ->
    val child = measurable.measure(constraints)
    val p = reveal.value.coerceIn(0f, 1f)
    val height = (child.height * p).roundToInt().coerceIn(constraints.minHeight, constraints.maxHeight)
    layout(child.width, height) {
        if (p > 0f) child.placeRelativeWithLayer(0, 0) {
            transformOrigin = TransformOrigin(pivot, 0f)
            scaleX = p
            scaleY = p
            alpha = p.phase(.22f, .90f)
        }
    }
}

@Composable
private fun MilkSummary(
    n: Notice, s: IslandSettings, ink: Color, detail: Boolean, enter: () -> Float,
    narrow: Boolean, short: Boolean, interactive: Boolean = false,
    reveal: State<Float>? = null, detailMs: Int = 0,
) {
    val m = n.message ?: return
    val dim = ink.copy(alpha = .7f)
    val earlier = remember(reveal, m.history, m.text) {
        if (reveal != null) m.earlierMessages() else emptyList()
    }
    val latest = m.text.ifEmpty { m.history.lastOrNull().orEmpty() }
    val position = s.notificationIconPosition.takeUnless { s.messageIconMode == MessageIconMode.NONE }
    Scaled(s.contentScale) {
        @Composable fun Face() {
            Box(Modifier.arrive { milkIcon(enter()) }) {
                NotifIcon(if (s.messageIconMode == MessageIconMode.APP) m.copy(avatar = null) else m,
                    n, if (short) 24.dp else if (narrow) 32.dp else 42.dp, milkBase(s), s.notificationShape)
            }
        }
        @Composable fun DetailActions(progress: State<Float>) {
            Row(Modifier.growHistory(progress, 1f).clip(CircleShape).background(ink.copy(alpha = 0.12f))
                .clickable(enabled = interactive, onClickLabel = tr("Свернуть", "Collapse")) {
                    if (n.matchesMilkDelivery(IslandBus.notice.value)) IslandBus.messageDetail.value = false
                }.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (earlier.isNotEmpty()) Text((earlier.size + 1).toString(), color = ink,
                    fontSize = 13.sp, style = Digits)
                Icon(Icons.Rounded.KeyboardArrowUp, tr("Свернуть", "Collapse"),
                    Modifier.size(18.dp), tint = ink)
            }
            if (interactive && m.clearable) {
                Spacer(Modifier.width(6.dp))
                RoundButton(Ios.close, size = 30.dp, iconScale = 0.48f, fg = ink,
                    bg = ink.copy(alpha = 0.12f), label = tr("Закрыть", "Dismiss")) {
                    if (n.matchesMilkDelivery(IslandBus.notice.value) &&
                        !IslandBus.locked.value && !IslandBus.keyguard.value) NotifListener.dismiss(m.key)
                }
            }
        }
        @Composable fun MessageBody() {
            Column(Modifier.arrive { milkBody(enter()) }) {
                if (reveal != null && earlier.isNotEmpty()) {
                    Column(Modifier.growHistory(reveal)) {
                        for (line in earlier) Text(line, color = dim, fontSize = 15.sp, lineHeight = 20.sp)
                    }
                }
                // Keep the measured collapsed height for a long message. A new
                // delivery has its own wave and must not inherit that height.
                if (latest.isNotBlank()) key(n.deliveryId, latest) {
                    Text(latest, Modifier.animateContentSize(tween(detailMs, easing = SoftExpansionEasing)),
                        color = ink, fontSize = 15.sp, lineHeight = 20.sp,
                        maxLines = if (detail) Int.MAX_VALUE else s.msgLines.coerceIn(1, 6),
                        overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (position == MessageIconPosition.CENTER) {
                Face()
                Spacer(Modifier.height(6.dp))
            }
            // On narrow banners only the heading shares a row with the icon.
            val headerHeight = if (narrow) 0.dp else 52.dp
            Row(Modifier.fillMaxWidth().heightIn(min = headerHeight), verticalAlignment = Alignment.Top) {
                if (position == MessageIconPosition.LEFT) {
                    Face()
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f).heightIn(min = headerHeight).wrapContentHeight()) {
                    Column(Modifier.arrive { milkHeading(enter()) }) {
                        if ((!short || detail) && m.appName.isNotBlank() && n.title != m.appName) Text(m.appName, fontSize = 12.sp,
                            lineHeight = 15.sp, color = dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(n.title, Modifier.weight(1f, fill = reveal != null), color = ink, fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp, lineHeight = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (!narrow && reveal != null) {
                                DetailActions(reveal)
                            } else if (!narrow) {
                                Text(tr("сейчас", "now"), Modifier.padding(start = 6.dp), color = dim, fontSize = 12.sp,
                                    lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (!narrow) MessageBody()
                }
                if (position == MessageIconPosition.RIGHT) {
                    Spacer(Modifier.width(10.dp))
                    Face()
                }
            }
            if (narrow) {
                if (reveal != null) Row(Modifier.fillMaxWidth().arrive { milkHeading(enter()) },
                    horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    DetailActions(reveal)
                }
                Box(Modifier.fillMaxWidth().padding(top = 3.dp)) { MessageBody() }
            }
        }
    }
}

@Composable
private fun MilkSampleReply(ink: Color) {
    Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
        Row(Modifier.border(1.dp, ink.copy(alpha = .22f), CircleShape)
            .background(ink.copy(alpha = .08f), CircleShape).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Rounded.Reply, null, Modifier.size(17.dp), tint = ink)
            Spacer(Modifier.width(5.dp))
            Text(tr("Ответить", "Reply"), fontSize = 14.sp, color = ink)
        }
    }
}

@Composable
private fun MilkReply(notice: Notice, key: String, action: MsgAction, enabled: Boolean, ink: Color, accent: Color, instant: Boolean) {
    val id = notice.id
    val reply by IslandBus.reply.collectAsState()
    val editing = enabled && reply?.noticeId == id
    var draft by remember { mutableStateOf("") }
    var sent by remember(id, key, notice.deliveryId, notice.title, notice.message?.text) { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    val open by animateFloatAsState(if (editing) 1f else 0f, tween(if (instant) 0 else 205), label = "Reply")
    val valid = reply?.action?.intent == action.intent
    val focusManager = LocalFocusManager.current
    DisposableEffect(id, enabled) {
        onDispose {
            if (IslandBus.reply.value?.noticeId == id) { IslandBus.reply.value = null }
        }
    }
    LaunchedEffect(editing, valid, sent) {
        if (sent) {
            delay(500)
            val current = IslandBus.notice.value
            if (current?.id == id && notice.sameMilkContent(current)) IslandBus.notice.compareAndSet(current, null)
        } else if (editing && valid) {
            withFrameNanos { }
            focus.requestFocus()
            keyboard?.show()
        } else {
            if (IslandBus.reply.value?.noticeId == id) { IslandBus.reply.value = null }
            draft = ""
            failed = false
        }
    }
    fun submit() {
        if (sent || !editing || !valid || draft.isBlank()) return
        if (!NotifListener.submitMilk(id, key, action, draft)) {
            failed = true
            return
        }
        sent = true
        draft = ""
        failed = false
        focusManager.clearFocus()
        keyboard?.hide()
        IslandBus.reply.value = null
    }
    val green = if (ink.luminance() > .5f) Color(0xff60e69b) else Color(0xff087d45)
    val wash = ink.copy(alpha = .08f)
    val label = tr("Ответить", "Reply")
    BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        val width = minOf(122.dp, maxWidth) + (maxWidth - 122.dp).coerceAtLeast(0.dp) * open
        when {
            sent -> Icon(Icons.Rounded.CheckCircle, tr("Ответ передан приложению", "Reply passed to app"),
                Modifier.size(32.dp), tint = green)
            editing && valid -> Row(Modifier.width(width), verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(draft, { draft = it; failed = false }, Modifier.weight(1f).focusRequester(focus)
                    .background(wash, CircleShape).heightIn(min = 44.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                    singleLine = true, textStyle = TextStyle(color = ink, fontSize = 15.sp),
                    cursorBrush = SolidColor(accent), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submit() }),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (draft.isEmpty()) Text(label, color = ink.copy(alpha = .65f), fontSize = 14.sp, maxLines = 1)
                            inner()
                        }
                    })
                IconButton(onClick = { submit() }, enabled = draft.isNotBlank()) {
                    Icon(Icons.Rounded.ArrowCircleUp, tr("Отправить", "Send"), Modifier.size(36.dp),
                        tint = if (draft.isBlank()) ink.copy(alpha = .38f) else accent)
                }
            }
            else -> TextButton(onClick = {
                if (enabled && notice.matchesMilkDelivery(IslandBus.notice.value) && !IslandBus.locked.value && !IslandBus.keyguard.value) {
                    IslandBus.noticeHold.value = true
                    IslandBus.reply.value = ReplyState(id, action)
                }
            }, enabled = enabled, modifier = Modifier.width(width), border = BorderStroke(1.dp, accent.copy(alpha = .22f)),
                colors = ButtonDefaults.textButtonColors(containerColor = accent.copy(alpha = .08f), contentColor = accent)) {
                Icon(Icons.AutoMirrored.Rounded.Reply, null, Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(label, fontSize = 14.sp, maxLines = 1)
            }
        }
    }
    if (failed) Text(tr("Не удалось отправить. Попробуйте ещё раз.", "Couldn’t send. Try again."),
        color = ink, fontSize = 13.sp)
}
