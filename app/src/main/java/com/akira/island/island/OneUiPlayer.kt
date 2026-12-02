@file:OptIn(ExperimentalFoundationApi::class)

package com.akira.island.island

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.graphics.BlurMaskFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.HeartBroken
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.flow.first
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.R
import com.akira.island.core.BatteryInfo
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.Lyrics
import com.akira.island.core.MediaInfo
import com.akira.island.core.PlayerAction
import com.akira.island.core.tr
import com.akira.island.data.IslandSettings
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * Плеер «Как в One UI» (перенесён из режима дополнения OpenIsland).
 *
 * Смешивает оба стиля, не ломая свёрнутый остров:
 *  - От Dynamic Island остаётся корпус (форма, обводка, свечение, стекло), обложка слева
 *    и полоски справа — там же, где они стоят в свёрнутом острове, так что при раскрытии
 *    ничего не прыгает.
 *  - Из One UI — приглушённая обложка на фоне, строка аудиоустройства у камеры, шрифт Samsung,
 *    полоса с волнами в цвет обложки и круглые кнопки с действиями плеера по краям.
 */

/** Шрифт Samsung («sec» — это One UI Sans); на других телефонах — обычный sans-serif. */
private val OneUiFont = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { Font(DeviceFontFamilyName("sec"), it) },
)
private val OneUiText = TextStyle(color = Color.White, fontFamily = OneUiFont)
private val OneUiSecondary = Color(0xB3FFFFFF)
private val OneUiButtonFill = Color(0x1FFFFFFF)
private val OneUiButtonSize = 42.dp

/** Насколько видна обложка на фоне — как в музыкальной карточке One UI. */
private const val BACKDROP_ALPHA = 0.5f

/** Содержимое начинается под строкой аудиоустройства, которая стоит на уровне камеры. */
internal fun oneUiTopInset(s: IslandSettings): Dp =
    if (s.expandBelowStatusBar) OutputRowDropped else max(cameraInset(s).value, s.height + 6f).dp

/**
 * Боковой отступ плеера One UI. Замерено по музыкальной карточке One UI: текст и полоса стоят
 * в 26–29 dp от края; при 22 dp верхняя строка липла к скруглённому углу.
 */
internal val OneUiSidePadding = 26.dp

/** Нижний отступ: One UI оставляет сверху чуть больше воздуха, чем снизу. */
internal val OneUiBottomPadding = 16.dp

/**
 * С «Под строкой состояния» сверху нет камеры: строка вывода звука — обычная полоса, текст по центру
 * в 23 dp от края (в One UI — 22 dp), чтобы сверху было свободно, как в их карточке.
 */
private val OutputRowDropped = 46.dp

/**
 * Фон музыкальной карточки One UI: обложка вполсилы, темнеющая книзу и к краям. Лежит поверх
 * заливки острова (чёрной или стеклянной), так что обводка и свечение свёрнутого острова остаются.
 */
@Composable
internal fun OneUiCoverBackdrop(m: MediaInfo, modifier: Modifier = Modifier) {
    if (m.art == null) return
    Box(modifier) {
        // Переход как в One UI: новая обложка проявляется поверх старой внутри непрозрачного слоя,
        // а прозрачность применяется ко всему слою. Так на середине смены карточка не темнеет (раньше обе
        // гасли одновременно и карточка проходила через чёрный). Начинается, как только пришла обложка.
        // Наблюдаемое состояние: уходящая обложка и входящая. При смене m.art в той же композиции
        // рисуются обе (старая снизу, новая с прозрачностью 0), а потом новая проявляется.
        val fade = rememberArtFade(m.art)
        val shown = fade.shown
        val previous = fade.leaving
        Box(Modifier.fillMaxSize().graphicsLayer {
            alpha = BACKDROP_ALPHA
            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
        }) {
            previous?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
            shown?.let { art ->
                Image(art, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer {
                    alpha = if (previous != null) fade.progress else 1f
                })
            }
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.38f to Color.Transparent,
                    0.54f to Color.Black.copy(alpha = 0.16f),
                    0.68f to Color.Black.copy(alpha = 0.33f),
                    0.82f to Color.Black.copy(alpha = 0.49f),
                    0.93f to Color.Black.copy(alpha = 0.60f),
                    1f to Color.Black.copy(alpha = 0.65f),
                ),
            ),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 0.6f),
                    0.11f to Color.Black.copy(alpha = 0.43f),
                    0.21f to Color.Black.copy(alpha = 0.30f),
                    0.305f to Color.Black.copy(alpha = 0.14f),
                    0.5f to Color.Transparent,
                    0.695f to Color.Black.copy(alpha = 0.14f),
                    0.79f to Color.Black.copy(alpha = 0.30f),
                    0.89f to Color.Black.copy(alpha = 0.43f),
                    1f to Color.Black.copy(alpha = 0.6f),
                ),
            ),
        )
    }
}

/**
 * Верхняя строка карточки One UI — куда идёт звук и кнопка, чтобы его переключить, —
 * по бокам от камеры, там, где у свёрнутого острова обложка и полоски.
 */
@Composable
internal fun OneUiOutputRow(m: MediaInfo, s: IslandSettings, width: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val output = remember(m.key) { currentOutputName(context) } ?: tr("Этот телефон", "This phone")
    val dropped = s.expandBelowStatusBar
    Row(modifier.fillMaxWidth().height(if (dropped) OutputRowDropped else s.height.dp).padding(horizontal = OneUiSidePadding),
        verticalAlignment = Alignment.CenterVertically) {
        // Не заходя под камеру посередине (кроме опущенного острова)
        Text(output, style = OneUiText.copy(color = Color.White.copy(alpha = 0.88f), fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = if (dropped) width - OneUiSidePadding * 2 - 34.dp else width / 2 - OneUiSidePadding - 26.dp))
        Spacer(Modifier.weight(1f))
        Icon(ImageVector.vectorResource(R.drawable.oneui_audio_output), tr("Вывод звука", "Audio output"), tint = Color.White,
            modifier = Modifier.size(26.dp).clip(CircleShape).clickable { Controls.openOutput(context) }
                .padding(start = 2.dp, end = 3.dp, top = 1.5.dp, bottom = 1.5.dp))
    }
}

@Composable
internal fun OneUiMediaExpanded(m: MediaInfo, s: IslandSettings, lyrics: Lyrics?, battery: BatteryInfo) {
    val context = LocalContext.current
    val palette = remember(m.oneUiAccent) { m.oneUiPalette() }
    val clock = rememberNowState(if (s.reduceEffects) 1_000 else 100, active = m.playing)
    Column {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val narrow = maxWidth < 260.dp
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayerArt(m, s, Modifier.size(if (narrow) 44.dp else 56.dp).clickable { Controls.openApp(context, m.pkg) })
                Spacer(Modifier.width(if (narrow) 8.dp else 13.dp))
                Column(Modifier.weight(1f)) {
                    val titleFit = rememberMarqueeOverflow(m.title)
                    Text(m.title, style = OneUiText.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold), maxLines = 1,
                        onTextLayout = titleFit.onTextLayout,
                        modifier = Modifier.marqueeFade(titleFit).basicMarquee(iterations = Int.MAX_VALUE))
                    if (m.artist.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(m.artist, style = OneUiText.copy(color = OneUiSecondary, fontSize = 13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.width(if (narrow) 6.dp else 10.dp))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (s.showPlayerBattery && battery.level in 0..100) PlayerBattery(battery, percentOnly = narrow)
                    val egg by IslandBus.egg.collectAsState()
                    // Тот же цвет и то же место, что у полосок свёрнутого острова
                    if (egg) SoulHeart(Modifier.size(24.dp))
                    else Equalizer(m.tone(s), m.playing, s.liveEqualizer, Modifier.size(if (narrow) 20.dp else 28.dp, 22.dp), voice = rememberVoice(s))
                }
            }
        }
        MediaLyrics(m, s, lyrics, clock)
        Spacer(Modifier.height(10.dp))
        // Без длительности (при смене трека плеер сообщает её не сразу; у радио её нет вовсе)
        // видна пустая полоса — ничего не мигает и высота острова не меняется
        OneUiSeekBar(m, s, palette, clock)
        Spacer(Modifier.height(8.dp))
        OneUiControls(m.like, m.dislike, m.playing)
    }
}

/** Кнопки One UI: вместе по центру, круглые и приглушённые; действия плеера — по краям. */
@Composable
private fun OneUiControls(like: PlayerAction?, dislike: PlayerAction?, playing: Boolean) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(OneUiButtonSize), contentAlignment = Alignment.Center) {
        // В One UI они в 60 и 111 dp от центра; в узком острове сдвигаются чуть ближе
        val k = ((maxWidth.value / 2 - OneUiButtonSize.value / 2) / 111f).coerceIn(0.6f, 1f)
        like?.let { a ->
            PlainAction(if (a.on) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, Modifier.offset(x = (-111 * k).dp)) {
                Controls.playerAction(a.action)
            }
        }
        RoundButton(ImageVector.vectorResource(R.drawable.oneui_skip_previous), Modifier.offset(x = (-60 * k).dp),
            size = OneUiButtonSize, bg = OneUiButtonFill, iconScale = 0.46f) { Controls.prev() }
        OneUiPlayPause(playing)
        RoundButton(ImageVector.vectorResource(R.drawable.oneui_skip_next), Modifier.offset(x = (60 * k).dp),
            size = OneUiButtonSize, bg = OneUiButtonFill, iconScale = 0.46f) { Controls.next() }
        dislike?.let { a ->
            PlainAction(Icons.Rounded.HeartBroken, Modifier.offset(x = (111 * k).dp)) { Controls.playerAction(a.action) }
        }
    }
}

/**
 * Пуск/пауза как в One UI: при смене значок сжимается почти в точку и вырастает уже другим.
 */
@Composable
private fun OneUiPlayPause(playing: Boolean) {
    val haptic = rememberHaptic()
    Box(
        Modifier.size(OneUiButtonSize).clip(CircleShape).background(OneUiButtonFill).clickable { haptic(); Controls.playPause() },
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.animation.AnimatedContent(
            targetState = playing,
            transitionSpec = {
                (androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(200, delayMillis = 70), initialScale = 0.15f) +
                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(150, delayMillis = 70))) togetherWith
                    (androidx.compose.animation.scaleOut(androidx.compose.animation.core.tween(140), targetScale = 0.15f) +
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(110)))
            },
            label = "playPause",
        ) { p ->
            Icon(ImageVector.vectorResource(if (p) R.drawable.oneui_pause else R.drawable.oneui_play), null, tint = Color.White,
                modifier = Modifier.size(OneUiButtonSize * 0.46f))
        }
    }
}

/** Действие плеера (лайк…): только белый значок, как в One UI. */
@Composable
private fun PlainAction(icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    RoundButton(icon, modifier, size = OneUiButtonSize, bg = Color.Transparent, iconScale = 0.57f, onClick = onClick)
}

// ---- Полоса с волнами -------------------------------------------------------------------------

/** Один слой волн. Длины волн в dp, чтобы не менялись в зависимости от того, сколько трека прошло. */
private class Ribbon(val height: Float, val wavelengthA: Float, val wavelengthB: Float, val speedA: Float, val speedB: Float,
                     val phase: Float, val alpha: Float)

// Волн в One UI немного, они широкие и светлые и бегут к точке со скоростью около 70 dp/s.
private val Ribbons = listOf(
    Ribbon(1.00f, 150f, 88f, speed(90f, 150f), speed(60f, 88f), 0.0f, 1f),
    Ribbon(0.85f, 130f, 75f, speed(78f, 130f), speed(48f, 75f), 2.1f, 1f),
    Ribbon(0.70f, 120f, 68f, speed(96f, 120f), speed(72f, 68f), 4.0f, 0.95f),
    Ribbon(0.55f, 106f, 60f, speed(72f, 106f), speed(54f, 60f), 5.5f, 0.9f),
)

private fun speed(dpPerSecond: Float, wavelengthDp: Float): Float = (-2 * PI * dpPerSecond / wavelengthDp).toFloat()

private val TrackColor = Color(0x66FFFFFF)
private val TimeColor = Color(0x80FFFFFF)
private val BarThickness = 4.5.dp
private val ThumbRadius = 6.dp
private val ThumbRing = 1.9.dp
private const val SEEK_HOLD_MS = 1_200L

/**
 * Полоса музыкальной карточки One UI: толстая, с мягкими волнами в цвет обложки на уже
 * прослушанной части и точкой с белым кольцом. На паузе волны успокаиваются.
 * Нажатие или перетаскивание — перемотка.
 */
@Composable
private fun OneUiSeekBar(m: MediaInfo, s: IslandSettings, palette: OneUiPalette, clock: State<Long>) {
    val current by rememberUpdatedState(m)
    val waves = rememberFxClock(m.playing && !s.reduceEffects)
    var drag by remember { mutableStateOf<Float?>(null) }
    // После перемотки держим новую позицию, пока плеер до неё не дойдёт
    var hold by remember { mutableStateOf<Pair<Float, Long>?>(null) }

    // Смена трека как в One UI (снято покадрово с их карточки): полоса не пропадает.
    // Волны сглаживаются и принимают цвет нового трека; когда плеер сообщает позицию нового трека,
    // точка возвращается в начало и волны снова растут вместе с музыкой.
    var settling by remember { mutableStateOf(false) }
    val firstTrack = remember { booleanArrayOf(true) }
    LaunchedEffect(m.key) {
        if (firstTrack[0]) { firstTrack[0] = false; return@LaunchedEffect }
        val stale = current.positionTime
        settling = true
        kotlinx.coroutines.withTimeoutOrNull(1_500) {
            androidx.compose.runtime.snapshotFlow { current.positionTime }.first { it != stale }
        }
        settling = false
    }
    // Цвет волн перетекает в цвет нового трека, а не меняется рывком
    val shownPalette = remember { arrayOf(palette) }
    val fromPalette = remember { arrayOf(palette) }
    val paletteMix = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(palette) {
        if (palette == shownPalette[0]) return@LaunchedEffect
        fromPalette[0] = mixPalette(fromPalette[0], shownPalette[0], paletteMix.value)
        shownPalette[0] = palette
        paletteMix.snapTo(0f)
        paletteMix.animateTo(1f, androidx.compose.animation.core.tween(320, easing = androidx.compose.animation.core.FastOutSlowInEasing))
    }

    fun fraction(): Float {
        val media = current
        if (media.durationMs <= 0) return 0f
        drag?.let { return it }
        val now = clock.value
        hold?.takeIf { SystemClock.elapsedRealtime() < it.second }?.let { return it.first }
        return (media.positionAt(now).toFloat() / media.durationMs).coerceIn(0f, 1f)
    }

    fun seek(f: Float) {
        val media = current
        if (!media.canSeek || media.durationMs <= 0) return
        Controls.seekTo((f.coerceIn(0f, 1f) * media.durationMs).toLong())
        hold = f to SystemClock.elapsedRealtime() + SEEK_HOLD_MS
    }

    val energy by animateFloatAsState(
        when {
            s.reduceEffects -> 0f
            drag != null -> 1.25f
            settling -> 0f // Смена трека: сглаживаются
            m.playing -> 1f
            else -> 0f
        },
        if (settling) spring(dampingRatio = 1f, stiffness = Spring.StiffnessLow)
        else spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessVeryLow), label = "oneUiWaves",
    )
    val thumbScale by animateFloatAsState(if (drag != null) 1.4f else 1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium), label = "oneUiThumb")
    val halo = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    val shown by remember { derivedStateOf { (fraction() * current.durationMs / 1000).toLong() } }

    Column(Modifier.fillMaxWidth()) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(30.dp)
                .pointerInput(Unit) { detectTapGestures { seek(it.x / size.width) } }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { if (current.canSeek && current.durationMs > 0) drag = (it.x / size.width).coerceIn(0f, 1f) },
                        onDragEnd = { drag?.let { seek(it) }; drag = null },
                        onDragCancel = { drag = null },
                    ) { change, _ ->
                        if (drag == null) return@detectHorizontalDragGestures
                        change.consume()
                        drag = (change.position.x / size.width).coerceIn(0f, 1f)
                    }
                },
        ) {
            val seconds = (waves.value % 3_600_000L) / 1000f
            val left = BarThickness.toPx() / 2
            val right = size.width - left
            val baseline = size.height - 9.dp.toPx()
            val pal = mixPalette(fromPalette[0], shownPalette[0], paletteMix.value)
            val thumbX = left + (right - left) * fraction()

            // One UI оставляет зазор между точкой и остальной полосой
            val trackStart = thumbX + (ThumbRadius + ThumbRing + 4.dp).toPx() * thumbScale
            if (trackStart < right) {
                drawLine(TrackColor, Offset(trackStart, baseline), Offset(right, baseline), BarThickness.toPx(), StrokeCap.Round)
            }
            val maxHeight = 11.dp.toPx() * energy
            if (thumbX - left > 4f && maxHeight > 0.5f) drawWaves(pal, left, thumbX, baseline, maxHeight, seconds)
            if (thumbX > left) drawLine(pal.primary, Offset(left, baseline), Offset(thumbX, baseline), BarThickness.toPx(), StrokeCap.Round)
            drawThumb(pal, thumbX, baseline, thumbScale, halo)
        }
        Row(Modifier.fillMaxWidth().height(14.dp).padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            val style = OneUiText.copy(color = TimeColor, fontSize = 10.5.sp)
            Text(paddedTime(shown * 1000), style = style)
            Spacer(Modifier.weight(1f))
            if (m.durationMs > 0) Text(paddedTime(m.durationMs), style = style)
        }
    }
}

private fun DrawScope.drawWaves(palette: OneUiPalette, left: Float, thumbX: Float, baseline: Float, maxHeight: Float, seconds: Float, alpha: Float = 1f) {
    val span = thumbX - left
    // Без тёмного слоя: цвет полосы, светлее, бледный и тёплый белый — уложены, как листы бумаги
    val colors = listOf(palette.primary, palette.secondary, lerp(palette.primary, Color.White, 0.55f), palette.highlight)
    val step = 2.5f
    Ribbons.forEachIndexed { index, ribbon ->
        val fill = Path()
        fill.moveTo(left, baseline)
        var x = left
        while (true) {
            val u = ((x - left) / span).coerceIn(0f, 1f)
            val xDp = (x - left) / density
            // Две несовпадающие волны выглядят живыми, а не как зацикленная анимация
            val wave = 0.6f * sin(2 * PI * xDp / ribbon.wavelengthA + ribbon.speedA * seconds + ribbon.phase) +
                0.4f * sin(2 * PI * xDp / ribbon.wavelengthB + ribbon.speedB * seconds + ribbon.phase * 1.7)
            val swell = (0.5f + 0.5f * wave.toFloat()).coerceIn(0f, 1f)
            fill.lineTo(x, baseline - maxHeight * ribbon.height * flatEnvelope(u) * (0.15f + 0.85f * swell.pow(1.5f)))
            if (x >= thumbX) break
            x = min(x + step, thumbX)
        }
        fill.lineTo(thumbX, baseline)
        fill.close()
        drawPath(fill, colors[index].copy(alpha = ribbon.alpha * alpha), blendMode = BlendMode.SrcOver)
    }
}

/** Одинаковая высота по всей прослушанной части, с плавным началом и подходом к точке. */
private fun flatEnvelope(u: Float): Float = smoothstep(0f, 0.3f, u) * (1f - smoothstep(0.8f, 1f, u))

private fun smoothstep(from: Float, to: Float, x: Float): Float {
    val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3 - 2 * t)
}

/** Точка One UI: заливка цветом, белое кольцо и мягкое свечение вокруг. */
private fun DrawScope.drawThumb(palette: OneUiPalette, x: Float, y: Float, scale: Float, halo: android.graphics.Paint, alpha: Float = 1f) {
    val radius = ThumbRadius.toPx() * scale
    val ring = ThumbRing.toPx() * scale
    drawIntoCanvas { canvas ->
        halo.maskFilter = BlurMaskFilter(7.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
        halo.color = palette.primary.copy(alpha = 0.6f * alpha).toArgb()
        canvas.nativeCanvas.drawCircle(x, y, radius + ring * 1.5f, halo)
    }
    drawCircle(Color.White.copy(alpha = alpha), radius + ring, Offset(x, y))
    drawCircle(palette.primary.copy(alpha = alpha), radius, Offset(x, y))
}

/** Смесь двух палитр, чтобы цвет волн перетекал от трека к треку. */
private fun mixPalette(a: OneUiPalette, b: OneUiPalette, t: Float): OneUiPalette =
    if (t >= 1f) b else if (t <= 0f) a else OneUiPalette(lerp(a.deep, b.deep, t), lerp(a.primary, b.primary, t),
        lerp(a.secondary, b.secondary, t), lerp(a.highlight, b.highlight, t))

/** «02:05» — так One UI пишет время. */
private fun paddedTime(ms: Long): String {
    val total = ms.coerceAtLeast(0) / 1000
    return "%02d:%02d".format(total / 60, total % 60)
}

/**
 * Куда идёт звук, как показывает One UI: для Bluetooth — имя, заданное в телефоне,
 * иначе название устройства. null — сам телефон.
 */
@SuppressLint("MissingPermission")
private fun currentOutputName(context: Context): String? {
    val audio = context.getSystemService(AudioManager::class.java) ?: return null
    val bluetooth = setOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        runCatching {
            val device = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type in bluetooth && it.address.isNotBlank() }
                ?: return@runCatching null
            val remote = context.getSystemService(BluetoothManager::class.java)?.adapter?.getRemoteDevice(device.address)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) remote?.alias else remote?.name
        }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
    }
    val external = bluetooth + setOf(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET)
    return runCatching {
        audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type in external }?.productName?.toString()?.takeIf { it.isNotBlank() }
    }.getOrNull()
}

/**
 * Переход между обложками: [leaving] — уходящая (null, если перехода нет), [shown] — входящая,
 * [progress] (0→1) — насколько видна новая. Прогресс сбрасывается в 0 в той же композиции, где пришла
 * обложка, поэтому лишнего кадра с новой не бывает. Если во время перехода приходит ещё одна (YouTube Music
 * сначала шлёт копию старой, а потом новую), уходящая сохраняется и переход начинается заново.
 */
@androidx.compose.runtime.Stable
internal class ArtFade(initial: androidx.compose.ui.graphics.ImageBitmap?) {
    var shown by mutableStateOf(initial)
    var leaving by mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    var progress by androidx.compose.runtime.mutableFloatStateOf(1f)
    var token by androidx.compose.runtime.mutableIntStateOf(0)
}

@Composable
internal fun rememberArtFade(art: androidx.compose.ui.graphics.ImageBitmap?, durationMs: Int = 420): ArtFade {
    val fade = remember { ArtFade(art) }
    if (art !== fade.shown) {
        if (fade.leaving == null) {
            // Начало перехода: видимая обложка становится уходящей, новая проявляется с 0
            fade.leaving = fade.shown
            fade.progress = 0f
        }
        // Если переход уже шёл, уходящая остаётся и переход продолжается с того же места — назад не откатывается
        fade.shown = art
        fade.token++
    }
    LaunchedEffect(fade.token) {
        if (fade.leaving == null) { fade.progress = 1f; return@LaunchedEffect }
        val from = fade.progress
        androidx.compose.animation.core.animate(from, 1f, animationSpec = androidx.compose.animation.core.tween(
            (durationMs * (1f - from)).toInt().coerceAtLeast(1), easing = androidx.compose.animation.core.FastOutSlowInEasing)) { value, _ ->
            fade.progress = value
        }
        fade.leaving = null
    }
    return fade
}
