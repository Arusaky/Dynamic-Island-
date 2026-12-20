package com.akira.island.island

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.Shader
import android.os.SystemClock
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.testTag
import com.akira.island.core.*
import com.akira.island.data.IslandSettings
import com.akira.island.data.MessageStyle
import androidx.compose.runtime.rememberUpdatedState

internal val LocalIslandPreview = staticCompositionLocalOf { false }
internal val LocalPreviewKeyguard = staticCompositionLocalOf<Boolean?> { null }
enum class PreviewScene { IDLE, MUSIC, MESSAGE, TIMER, CHARGING }

/** The actual island renderer and animations, with isolated sample data and disabled phone actions. */
@Composable
fun AppearancePreview(s: IslandSettings, card: Boolean, scene: PreviewScene, event: Act? = null, notificationStyle: Boolean = false, twoActivities: Boolean = false,
    light: GlassTilt = GlassTilt.Zero, onLight: ((GlassTilt) -> Unit)? = null, fixedViewport: Boolean = false,
    previewKeyguard: Boolean = false, expandableEvent: Boolean = false, sampleLyrics: Lyrics? = null) {
    val sampleMedia = remember { MediaInfo("preview", "", "Night Drive", "Alex · Demo", null, previewTrackArtwork, Tints.Lavender,
        180_000, 72_000, SystemClock.elapsedRealtime(), 1f, true, true,
        artworkSecondaryAccent = Color(0xFFF18A9B)) }
    val media = sampleMedia.copy(playing = !s.reduceEffects)
    val timer = remember { TimerState(300_000, SystemClock.elapsedRealtime() + 192_000, pausedLeft = 192_000) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val message = remember(ctx, notificationStyle) {
        val text = if (notificationStyle) tr(
            "Привет! Я забронировала столик на семь. Встретимся у входа в парк?\nЗахвати, пожалуйста, фотоаппарат.\nДо встречи!",
            "Hi! I booked a table for seven. Shall we meet by the park entrance?\nPlease bring the camera.\nSee you soon!"
        ) else tr("Привет! Во сколько встречаемся?", "Hi! What time are we meeting?")
        AppMessage("preview", "", tr("Сообщения", "Messages"), text, null,
            com.akira.island.service.NotificationIcons.load(ctx, ctx.packageName), null)
    }
    val icon = Ios.chatbubble
    val notice = remember(message, icon) { Notice(tr("Анна", "Anna"), icon = icon, tint = Tints.Blue, style = NoticeStyle.MESSAGE, message = message) }
    val chargingStartedAt = remember(scene) { SystemClock.elapsedRealtime() }
    val act = when {
        event != null -> event
        scene == PreviewScene.MESSAGE -> Act.NoticeA(notice)
        scene == PreviewScene.TIMER -> Act.TimerA(timer)
        scene == PreviewScene.CHARGING -> Act.ChargingA(BatteryInfo(75, charging = true), chargingStartedAt,
            brief = !s.cardCharging || s.chargingBrief)
        scene == PreviewScene.IDLE -> Act.Idle
        else -> Act.MediaA(media)
    }
    val settings = if (scene == PreviewScene.MESSAGE && !notificationStyle)
        s.copy(messageStyle = if (card) MessageStyle.CARD else MessageStyle.PILL) else s
    val canExpand = expandableEvent || event == null && scene != PreviewScene.MESSAGE && scene != PreviewScene.CHARGING
    val positioned = canExpand && (settings.softExpansion || fixedViewport)
    val previewLabel = (event as? Act.NoticeA)?.n?.let { sample ->
        listOfNotNull(sample.title.takeIf(String::isNotBlank), sample.caption, sample.state).joinToString(", ").ifBlank { null }
    } ?: tr("Живой пример — действия телефона отключены", "Live preview — phone actions are disabled")
    val lightCallback by rememberUpdatedState(onLight)
    Box(Modifier.focusProperties { canFocus = false }.onPreviewKeyEvent { true }.clearAndSetSemantics {
        contentDescription = previewLabel
        testTag = "appearance-preview"
    }.pointerInput(Unit) {
        awaitPointerEventScope {
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val finger = event.changes.firstOrNull { it.pressed }
                    lightCallback?.invoke(if (finger == null) GlassTilt.Zero else GlassTilt(
                        (finger.position.x / size.width.coerceAtLeast(1) * 2f - 1f).coerceIn(-1f, 1f),
                        (finger.position.y / size.height.coerceAtLeast(1) * 2f - 1f).coerceIn(-1f, 1f),
                    ))
                    event.changes.forEach { it.consume() }
                }
            } finally { lightCallback?.invoke(GlassTilt.Zero) }
        }
    }, contentAlignment = if (positioned) Alignment.TopCenter else Alignment.TopStart) {
        CompositionLocalProvider(LocalIslandPreview provides true, LocalGlassTilt provides light,
            LocalPreviewKeyguard provides previewKeyguard) {
            IslandTheme {
                val pair = twoActivities && !card && (scene == PreviewScene.MUSIC || scene == PreviewScene.TIMER)
                val slot = animateDpAsState(if (pair && settings.bubble) miniDiameter(act, settings) + 6.dp else 0.dp, islandSpec(settings), label = "previewBubble")
                if (settings.messageStyle == MessageStyle.MILK && notificationStyle && scene == PreviewScene.MESSAGE) {
                    var parent by remember { mutableStateOf(Rect.Zero) }
                    var capsule by remember { mutableStateOf(Rect.Zero) }
                    Box(Modifier.onGloballyPositioned { parent = it.boundsInWindow() },
                        contentAlignment = Alignment.TopCenter) {
                        val sample = if (LocalGallery.current) milkExample(notice, message, settings) else notice
                        MilkBanner(sample, settings, if (settings.hideIdle || capsule.isEmpty) Rect.Zero
                            else capsule.translate(-parent.topLeft), {}, preview = true, previewReplyKey = message.key)
                        if (!settings.hideIdle) IslandBody(Act.Idle, false, settings, null,
                            BatteryInfo(72), false, { capsule = it })
                    }
                } else if (pair) {
                    val pairItems = listOf(Act.MediaA(media), Act.TimerA(timer))
                    val activities = if (settings.thirdActivity) pairItems + Act.ChargingA(BatteryInfo(75, charging = true)) else pairItems
                    CompositionLocalProvider(LocalActivities provides activities) {
                        IslandRow(slot, settings, if (settings.preferMusic) pairItems.first() else pairItems.last(), false, null,
                            BatteryInfo(72), settings.bubble, if (settings.preferMusic) pairItems.last() else pairItems.first(),
                            false, {}, {}, fixedViewport = settings.thirdActivity)
                    }
                } else if (positioned) {
                    IslandRow(slot, settings, act, card, sampleLyrics, BatteryInfo(72, charging = act is Act.ChargingA), false, null, false, {}, {},
                        fixedViewport = fixedViewport)
                } else IslandBody(act, card && canExpand, settings, sampleLyrics, BatteryInfo(72, act is Act.ChargingA), false, {})
            }
        }
    }
}

/** Preview controls never post a real notification or invoke a PendingIntent. */
internal class MilkDemo(val touch: MilkTouch? = null) {
    var banner = Rect.Zero
    var index by mutableIntStateOf(0)
    var manual by mutableStateOf(false)
    var visible by mutableStateOf(true)

    fun next() {
        manual = true
        index++
        visible = true
    }

    fun dismiss() {
        manual = true
        visible = false
    }
}

internal val LocalMilkDemo = staticCompositionLocalOf<MilkDemo?> { null }

@Composable
private fun milkExample(notice: Notice, message: AppMessage, s: IslandSettings): Notice? {
    val demo = LocalMilkDemo.current ?: remember { MilkDemo() }
    val samples = remember(notice) {
        listOf(
            notice.copy(title = tr("Встреча", "Meeting"), message = message.copy(
                key = "preview-reminder", appName = tr("Календарь", "Calendar"),
                text = tr("Сегодня в 18:30", "Today at 6:30 PM"), appIcon = null),
                icon = androidx.compose.material.icons.Icons.Rounded.Event),
            notice.copy(message = message.copy(appName = tr("Сообщения", "Messages"),
                avatar = milkAvatar("A", 0xffb79cda.toInt()))),
            notice.copy(title = tr("Заказ в пути", "Order on the way"), message = message.copy(
                key = "preview-delivery", appName = tr("Доставка", "Delivery"),
                text = tr("Курьер приедет через 5 минут", "The courier will arrive in 5 minutes"), appIcon = null),
                icon = androidx.compose.material.icons.Icons.Rounded.LocalShipping),
            notice.copy(title = tr("Лев", "Leo"), message = message.copy(appName = tr("Сообщения", "Messages"),
                text = tr("Я уже на месте 👋", "I'm here 👋"), avatar = milkAvatar(tr("Л", "L"), 0xffeca96a.toInt()))),
        )
    }
    val instant = s.reduceEffects || s.expandStyle == com.akira.island.data.ExpandStyle.INSTANT
    LaunchedEffect(demo, demo.manual, instant) {
        if (demo.manual || instant) return@LaunchedEffect
        for (i in 1..samples.lastIndex) {
            kotlinx.coroutines.delay(if (i == 1) 1750L else 1000L)
            if (demo.manual) break
            demo.index = i
        }
    }
    return if (demo.visible) samples[demo.index % samples.size].copy(deliveryId = demo.index.toLong()) else null
}

private fun milkAvatar(letter: String, tint: Int): androidx.compose.ui.graphics.ImageBitmap {
    val bitmap = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(tint)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = 66f
        isFakeBoldText = true
    }
    canvas.drawText(letter, 64f, 64f - (paint.ascent() + paint.descent()) / 2f, paint)
    return bitmap.asImageBitmap()
}

/** A small local cover so the Waves backdrop and record label can be previewed offline. */
internal val previewTrackArtwork by lazy {
    val bitmap = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = LinearGradient(0f, 0f, 144f, 112f,
        intArrayOf(0xFF131A3A.toInt(), 0xFF6D4076.toInt(), 0xFFE18C98.toInt()), null, Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, 144f, 144f, paint)
    paint.shader = null
    paint.color = 0xFFFFC5AC.toInt()
    canvas.drawCircle(104f, 52f, 16f, paint)
    paint.color = 0xFF313351.toInt()
    canvas.drawPath(AndroidPath().apply {
        moveTo(0f, 94f)
        lineTo(31f, 61f)
        lineTo(67f, 85f)
        lineTo(111f, 70f)
        lineTo(144f, 86f)
        lineTo(144f, 144f)
        lineTo(0f, 144f)
        close()
    }, paint)
    paint.color = 0xFF171A30.toInt()
    canvas.drawPath(AndroidPath().apply {
        moveTo(91f, 82f)
        lineTo(99f, 82f)
        lineTo(120f, 144f)
        lineTo(22f, 144f)
        close()
    }, paint)
    paint.color = 0xFFD58DAB.toInt()
    paint.strokeWidth = 2f
    canvas.drawLine(87f, 106f, 80f, 118f, paint)
    canvas.drawLine(75f, 125f, 63f, 144f, paint)
    bitmap.asImageBitmap()
}
