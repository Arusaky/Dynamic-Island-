package com.akira.island.island

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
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

/** The capsule and bubble remain independent siblings above this layer. */
@Composable
internal fun MilkBanner(target: Notice?, s: IslandSettings, anchor: Rect, onBounds: (Rect) -> Unit,
    preview: Boolean = false, anchorProvider: (() -> Rect)? = null) {
    var shown by remember { mutableStateOf<Notice?>(null) }
    val latest by rememberUpdatedState(target)
    var measured by remember { mutableIntStateOf(0) }
    var priorHeight by remember { mutableFloatStateOf(0f) }
    val rise = remember { Animatable(0f) }
    val swap = remember { Animatable(1f) }
    var ready by remember { mutableStateOf(false) }
    val instant = s.reduceEffects || s.expandStyle == ExpandStyle.INSTANT
    val targetKey = target?.message?.key
    LaunchedEffect(targetKey, instant) {
        ready = false
        if (targetKey == null) {
            rise.animateTo(0f, tween(if (instant) 0 else (300 * rise.value).toInt(), easing = LinearEasing))
            priorHeight = 0f
            shown = null
            return@LaunchedEffect
        }
        if (shown != null && shown?.message?.key != targetKey) {
            val currentHeight = if (priorHeight == 0f) measured.toFloat()
                else priorHeight + (measured - priorHeight) * swap.value
            priorHeight = currentHeight
            swap.animateTo(0f, tween(if (instant) 0 else 120))
        }
        shown = latest
        if (rise.value < 1f) rise.animateTo(1f, tween(if (instant) 0 else (500 * (1f - rise.value)).toInt(), easing = LinearEasing))
        if (swap.value < 1f) swap.animateTo(1f, tween(if (instant) 0 else 160))
        priorHeight = 0f
        ready = true
    }
    val n = target?.takeIf { it.message?.key == shown?.message?.key } ?: shown ?: return
    val m = n.message ?: return
    SideEffect { if (shown?.message?.key == m.key && target != null) shown = n }
    val replying = !preview && IslandBus.reply.collectAsState().value != null
    val enabled = ready && target?.id == n.id && !preview
    val inlineDetail = enabled && IslandBus.messageDetail.collectAsState().value
    val bounds by rememberUpdatedState(onBounds)
    var area by remember { mutableStateOf(Rect.Zero) }
    DisposableEffect(enabled, area) {
        if (enabled) bounds(area)
        onDispose { if (enabled) bounds(Rect.Zero) }
    }
    val density = LocalDensity.current
    val safe = if (preview) 0.dp else maxOf(statusBarHeight(),
        with(density) { WindowInsets.displayCutout.getTop(this).toDp() }) + ISLAND_PAD_DP.dp - s.topOffsetDp.dp
    val currentAnchor = anchorProvider?.invoke() ?: anchor
    val attached = !currentAnchor.isEmpty
    val top = if (attached) with(density) { currentAnchor.bottom.toDp() } else safe.coerceAtLeast(0.dp)
    val y = maxOf(top + 14.dp, safe + 6.dp)
    val dark = isSystemInDarkTheme()
    val ink = if (dark) Color(0xfffafafc) else Color(0xff17171b)
    val surface = if (dark) Color(0xf0202024) else Color(0xeffbfaf7)
    val content = if (enabled) Modifier else Modifier.clearAndSetSemantics {}
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = y), contentAlignment = Alignment.TopCenter) {
        val width = minOf(480.dp, maxWidth * .94f, (maxWidth - 24.dp).coerceAtLeast(1.dp))
        val anchorX = if (attached) currentAnchor.center.x else with(density) {
            (maxWidth / 2 + s.offsetXDp.dp).coerceIn(0.dp, maxWidth).toPx()
        }
        val origin = anchorX - with(density) { ((maxWidth - width) / 2).toPx() }
        val gap = with(density) { (y - top).toPx() }
        val shape = Modifier.drawWithCache {
            val path = Path()
            val bridge = Path()
            val outline = Path()
            val edge = Stroke(1.dp.toPx())
            val shade = List(5) { Stroke((it + 1) * 4.dp.toPx()) }
            val radius = 24.dp.toPx()
            val aim = origin.coerceIn(-size.width, size.width * 2)
            onDrawWithContent {
                val t = rise.value
                if (t <= 0f || size.minDimension <= 0f) return@onDrawWithContent
                val pose = milkPose(t, attached)
                val w = size.width * pose.width
                val full = if (priorHeight > 0) priorHeight + (size.height - priorHeight) * swap.value else size.height
                val h = full * pose.height
                val x = aim + (size.width / 2 - aim) * t.phase(.38f, .80f)
                val start = -gap
                val y0 = start * (1 - pose.drop) + (1 - swap.value) * 3.dp.toPx()
                val r = minOf(w, h) * .5f
                val corner = r + (minOf(r, radius) - r) * t.phase(.48f, .88f)
                val rect = Rect(x - w / 2, y0, x + w / 2, y0 + h)
                path.reset()
                path.addRoundRect(RoundRect(rect, CornerRadius(corner)))
                val neck = if (instant) 0f else minOf(16.dp.toPx() * pose.neck, w / 4)
                val silhouette = if (neck > .25f && y0 > start + .5f) {
                    val dx = minOf(w / 2, corner + neck)
                    val end = neckTarget(aim, x, w, dx)
                    val middle = (start + y0) * .5f
                    bridge.reset()
                    bridge.moveTo(aim - neck * 1.65f, start - 1f)
                    bridge.cubicTo(aim - neck * .55f, middle, end - neck * .55f, y0, end - neck, y0 + 1f)
                    bridge.lineTo(end, y0 + h * .5f)
                    bridge.lineTo(end + neck, y0 + 1f)
                    bridge.cubicTo(end + neck * .55f, y0, aim + neck * .55f, middle, aim + neck * 1.65f, start - 1f)
                    bridge.close()
                    if (outline.op(path, bridge, PathOperation.Union)) outline else path
                } else path
                translate(top = 3.dp.toPx()) {
                    shade.forEach { drawPath(silhouette, Color.Black.copy(alpha = .036f * t), style = it) }
                }
                drawPath(silhouette, surface)
                drawPath(silhouette, Color.White.copy(alpha = .32f), style = edge)
                clipPath(silhouette) {
                    translate(left = x - size.width / 2, top = y0) {
                        scale(minOf(pose.width, pose.height), pivot = Offset(size.width / 2, 0f)) {
                            this@onDrawWithContent.drawContent()
                        }
                    }
                }
            }
        }
        val context = LocalContext.current
        Column(Modifier.width(width).onGloballyPositioned { area = it.boundsInWindow(); measured = it.size.height }.then(shape)
            .graphicsLayer { alpha = milkPose(rise.value, attached).foreground * swap.value }
            .then(content)
            .pointerInput(n.id, enabled) {
                if (enabled) {
                    var drag = 0f
                    detectVerticalDragGestures(onDragStart = { drag = 0f }, onDragEnd = {
                        if (drag < -24.dp.toPx() && IslandBus.notice.value?.id == n.id) IslandBus.notice.value = null
                    }) { _, dy -> drag += dy }
                }
            }.clickable(enabled = enabled && !replying && s.tapAction != TapAction.NOTHING,
                onClickLabel = if (inlineDetail && s.tapAction == TapAction.EXPAND) TapAction.OPEN_APP.title else s.tapAction.title) {
                handleMessageTap(context, n, s.tapAction)
            }.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                if (s.messageIconMode != MessageIconMode.NONE) {
                    NotifIcon(if (s.messageIconMode == MessageIconMode.APP) m.copy(avatar = null) else m,
                        n, 40.dp, surface, s.notificationShape)
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    if (inlineDetail) Text(m.appName, fontSize = 12.sp, color = ink.copy(alpha = .7f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(n.title,
                        color = ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 19.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (m.text.isNotBlank()) Text(m.text,
                        color = ink, fontSize = 14.sp, lineHeight = 18.sp,
                        maxLines = if (inlineDetail) 12 else s.msgLines.coerceIn(1, 6), overflow = TextOverflow.Ellipsis)
                }
            }
            val action = m.actions.singleOrNull { it.isReply && it.inputs.all { i -> i.allowFreeFormInput } &&
                it.intent.creatorPackage == m.pkg && it.intent.creatorUserHandle == android.os.Process.myUserHandle() &&
                (android.os.Build.VERSION.SDK_INT < 31 || !it.intent.isImmutable) }
            if (preview && s.msgActions) {
                Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                    Row(Modifier.background(ink.copy(alpha = .08f), CircleShape).padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.Reply, null, Modifier.size(17.dp), tint = ink)
                        Spacer(Modifier.width(5.dp))
                        Text(tr("Ответить", "Reply"), fontSize = 14.sp, color = ink)
                    }
                }
            }
            if (!preview && action != null && s.msgActions) key(n.id) {
                MilkReply(n.id, m.key, action, enabled, ink, instant)
            }
        }
    }
}

@Composable
private fun MilkReply(id: Long, key: String, action: MsgAction, enabled: Boolean, ink: Color, instant: Boolean) {
    val reply by IslandBus.reply.collectAsState()
    val editing = enabled && reply?.noticeId == id
    var draft by remember { mutableStateOf("") }
    var sent by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    val open by animateFloatAsState(if (editing) 1f else 0f, tween(if (instant) 0 else 205), label = "Reply")
    val valid = reply?.action?.intent == action.intent
    val focusManager = LocalFocusManager.current
    DisposableEffect(id, enabled) {
        onDispose {
            if (IslandBus.reply.value?.noticeId == id) IslandBus.reply.value = null
            if (IslandBus.notice.value?.id == id) IslandBus.noticeHold.value = false
        }
    }
    LaunchedEffect(editing, valid, sent) {
        if (sent) {
            delay(500)
            if (IslandBus.notice.value?.id == id) IslandBus.notice.value = null
        } else if (editing && valid) {
            withFrameNanos { }
            focus.requestFocus()
            keyboard?.show()
        } else {
            if (IslandBus.reply.value?.noticeId == id) IslandBus.reply.value = null
            if (IslandBus.notice.value?.id == id) IslandBus.noticeHold.value = false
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
                    cursorBrush = SolidColor(green), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submit() }),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (draft.isEmpty()) Text(label, color = ink.copy(alpha = .65f), fontSize = 14.sp, maxLines = 1)
                            inner()
                        }
                    })
                IconButton(onClick = { submit() }, enabled = draft.isNotBlank()) {
                    Icon(Icons.Rounded.ArrowCircleUp, tr("Отправить", "Send"), Modifier.size(36.dp),
                        tint = if (draft.isBlank()) ink.copy(alpha = .38f) else green)
                }
            }
            else -> TextButton(onClick = {
                if (enabled && IslandBus.notice.value?.id == id && !IslandBus.locked.value && !IslandBus.keyguard.value) {
                    IslandBus.noticeHold.value = true
                    IslandBus.reply.value = ReplyState(id, action)
                }
            }, enabled = enabled, modifier = Modifier.width(width),
                colors = ButtonDefaults.textButtonColors(containerColor = wash, contentColor = ink)) {
                Icon(Icons.AutoMirrored.Rounded.Reply, null, Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(label, fontSize = 14.sp, maxLines = 1)
            }
        }
    }
    if (failed) Text(tr("Не удалось отправить. Попробуйте ещё раз.", "Couldn’t send. Try again."),
        color = ink, fontSize = 13.sp)
}
