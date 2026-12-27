package com.akira.island.island

import android.os.SystemClock
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.content.Context
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import com.akira.island.core.IslandBus
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import com.akira.island.core.MediaInfo
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.Tints
import com.akira.island.core.Turn
import com.akira.island.data.AccentMode
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import com.akira.island.data.SettingsRepo
import com.akira.island.data.TouchStrength
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import androidx.lifecycle.lifecycleScope
import kotlin.math.pow
import kotlin.math.sqrt
import kotlinx.coroutines.launch

/** Анимация формы острова по настройкам «Стиль раскрытия», «Длительность» и «Упругость». */
fun <T> islandSpec(s: IslandSettings, settle: Boolean = false): FiniteAnimationSpec<T> {
    if (s.notch && !s.reduceEffects && s.expandStyle == ExpandStyle.FRUIT) {
        // Keep all four bounds on the same timeline and the top edge fixed.
        val duration = 245 + 3 * s.durationPercent.coerceIn(0, 100)
        return tween(if (settle) duration * 85 / 100 else duration, easing = NotchEasing)
    }
    val damping = if (settle || s.notch || s.reduceEffects) 1f else s.elasticity.damping
    return when (s.expandStyle) {
        ExpandStyle.INSTANT -> snap()
        ExpandStyle.SOFT -> softExpansionSpec(s, closing = settle)
        ExpandStyle.HYPEROS -> tween(quickExpansionDurationMs(s, settle), easing = QuickExpansionEasing)
        // A shorter, more responsive spring with no separate squash phase.
        ExpandStyle.SPRING -> spring(dampingRatio = (1f - (1f - damping) * 1.18f).coerceAtLeast(.45f),
            stiffness = animStiffness(s) * 2.15f)
        ExpandStyle.FRUIT -> spring(dampingRatio = damping, stiffness = animStiffness(s))
    }
}

// Even the slow end of the Quick slider should stay responsive. Keep the
// whole range useful instead of clamping the last two thirds to one speed.
private val NotchEasing = CubicBezierEasing(.21f, .8f, .28f, 1f)
private val QuickExpansionEasing = CubicBezierEasing(.13f, .72f, .22f, 1f)

internal fun quickExpansionDurationMs(s: IslandSettings, closing: Boolean): Int {
    val ms = 130 + s.durationPercent.coerceIn(0, 100) * 17 / 10
    return if (closing) ms * 4 / 5 else ms
}

/** Жёсткость пружины в ролике (damping 12, stiffness 190, mass 0.85): остров перетекает за полсекунды с перелётом. */
private const val VIDEO_STIFFNESS = 223f

/**
 * «Длительность»: 0% — быстрее всего, 100% — медленнее всего. По умолчанию (35%) — ровно как в ролике;
 * в обе стороны жёсткость меняется в разы, поэтому ползунок заметен по всей длине.
 */
fun animStiffness(s: IslandSettings): Float {
    val t = s.durationPercent.coerceIn(0, 100) / 100f
    return if (t <= 0.35f) {
        1200f * (VIDEO_STIFFNESS / 1200f).pow(t / 0.35f)
    } else {
        VIDEO_STIFFNESS * (60f / VIDEO_STIFFNESS).pow((t - 0.35f) / 0.65f)
    }
}

/** Во сколько раз всё медленнее, чем в ролике: по ней же идут проявление содержимого и размытие. */
fun motionScale(s: IslandSettings): Float = if (s.expandStyle == ExpandStyle.INSTANT) 0.5f else sqrt(VIDEO_STIFFNESS / animStiffness(s))

/** Плавность из ролика: быстро в начале и долго мягко дотягивает (cubic-bezier 0.16, 1, 0.3, 1). */
val ExpoOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

fun animDurationMs(s: IslandSettings): Int = 160 + s.durationPercent.coerceIn(0, 100) * 6

/** Текущее время (elapsedRealtime) с обновлением раз в [periodMs]; пока экран погашен — не обновляется. */
@Composable
fun rememberNow(periodMs: Long, active: Boolean = true): Long = rememberNowState(periodMs, active).value

internal fun untilNextMinute(now: Long): Long = 60_000L - Math.floorMod(now, 60_000L)

/** HH:mm has no seconds. Re-align on wake, clock changes and time zone changes. */
@Composable
internal fun rememberClockMinute(): Long {
    val revision by IslandBus.screenWakeRevision.collectAsState()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var now by remember(revision) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lifecycle, revision) {
        lifecycle.whileDrawing {
            while (true) {
                val wall = System.currentTimeMillis()
                now = wall
                delay(untilNextMinute(wall))
            }
        }
    }
    return now
}

/** Can be read in DrawScope, so progress does not recompose or remeasure the player. */
@Composable
fun rememberNowState(periodMs: Long, active: Boolean = true): State<Long> {
    return rememberUiTime(periodMs, active, wall = false)
}

@Composable
private fun rememberUiTime(periodMs: Long, active: Boolean, wall: Boolean): State<Long> {
    fun readClock() = if (wall) System.currentTimeMillis() else SystemClock.elapsedRealtime()
    val now = remember(wall) { mutableLongStateOf(readClock()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, periodMs, active, wall) {
        if (active) lifecycle.whileDrawing {
            while (true) {
                now.longValue = readClock()
                delay(periodMs.coerceAtLeast(1L))
            }
        }
    }
    return now
}

/**
 * Значение «туда-обратно» за [halfMs] в каждую сторону с плавным разгоном и торможением — как
 * infiniteRepeatable(tween(halfMs, FastOutSlowInEasing), RepeatMode.Reverse), но от общего времени [t].
 */
fun pingPong(t: Long, halfMs: Int): Float {
    val p = (t % (2L * halfMs)).toFloat() / halfMs
    return FastOutSlowInEasing.transform(if (p < 1f) p else 2f - p)
}

/** То же для настенных часов (System.currentTimeMillis). */
@Composable
fun rememberWallNow(periodMs: Long, active: Boolean = true): Long {
    return rememberUiTime(periodMs, active, wall = true).value
}

enum class HapticKind {
    TAP, HOLD, SWIPE;

    fun strength(s: com.akira.island.data.IslandSettings): TouchStrength =
        if (!s.haptics) TouchStrength.OFF else when (this) {
            TAP -> s.tapStrength
            HOLD -> s.holdStrength
            SWIPE -> s.swipeStrength
        }
}

@Composable
fun rememberHaptic(kind: HapticKind = HapticKind.TAP): () -> Unit {
    val view = LocalView.current
    val context = LocalContext.current
    val preview = LocalIslandPreview.current
    val owner = LocalLifecycleOwner.current
    return remember(view, context, preview, kind, owner) {
        {
            val strength = kind.strength(SettingsRepo.current)
            if (!preview && strength != TouchStrength.OFF) {
                val performed = runCatching {
                    view.performHapticFeedback(when (strength) {
                        TouchStrength.LIGHT -> HapticFeedbackConstants.CLOCK_TICK
                        TouchStrength.STRONG -> HapticFeedbackConstants.LONG_PRESS
                        else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
                            HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
                    })
                }.getOrDefault(false)
                // The fallback crosses Binder several times on some overlay windows.
                // Keep it off the gesture thread and discard stale feedback after a stall.
                if (!performed) {
                    val pressedAt = SystemClock.uptimeMillis()
                    owner.lifecycleScope.launch(Dispatchers.IO) {
                        runCatching {
                            if (Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 0)
                                return@runCatching
                            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
                            } else {
                                @Suppress("DEPRECATION")
                                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                            }
                            if (vibrator?.hasVibrator() == true && SystemClock.uptimeMillis() - pressedAt < 100L) {
                                val click = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                                    VibrationEffect.createPredefined(when (strength) {
                                        TouchStrength.LIGHT -> VibrationEffect.EFFECT_TICK
                                        TouchStrength.STRONG -> VibrationEffect.EFFECT_HEAVY_CLICK
                                        else -> VibrationEffect.EFFECT_CLICK
                                    })
                                else when (strength) {
                                    TouchStrength.LIGHT -> VibrationEffect.createOneShot(7, 64)
                                    TouchStrength.STRONG -> VibrationEffect.createOneShot(20, 220)
                                    else -> VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE)
                                }
                                if (Build.VERSION.SDK_INT >= 33) vibrator.vibrate(click,
                                    android.os.VibrationAttributes.createForUsage(android.os.VibrationAttributes.USAGE_TOUCH))
                                else vibrator.vibrate(click, android.media.AudioAttributes.Builder()
                                    .setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build())
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Draws playback-synced pulses without recomposing the island each frame. */
@Composable
internal fun Equalizer(color: Color, playing: Boolean, animate: Boolean, modifier: Modifier = Modifier, bars: Int = 7,
    media: MediaInfo? = null, endColor: Color? = null, background: Color = Color.Black,
    spectrum: androidx.compose.runtime.State<com.akira.island.service.VoiceAnalyzer.Frame?>? = null) {
    val moving = playing && animate
    // Spectrum updates drive their own frames. Restart the fallback clock only on signal loss.
    val hasSignal = if (spectrum != null) remember(spectrum) { derivedStateOf { spectrum.value != null } }.value else false
    val time = rememberFxClock(moving && !hasSignal)
    val tint = remember(color, background) { equalizerTint(color, background) }
    val brush = remember(tint, media != null, endColor) {
        if (endColor != null) Brush.horizontalGradient(listOf(tint, equalizerTint(endColor)))
        else if (media != null) SolidColor(tint) else Brush.verticalGradient(listOf(lerp(tint, Color.White, 0.32f), tint))
    }
    Canvas(modifier) {
        val w = size.width / (bars + (bars - 1) * 0.75f)
        // Observe FFT levels only in the draw phase. No recomposition for individual beats.
        val voice = spectrum?.value
        val frame = if (moving && voice == null) time.value else 0L
        for (i in 0 until bars) {
            val edge = minOf(i, bars - 1 - i)
            val envelope = when (edge) { 0 -> 0.48f; 1 -> 0.8f; else -> 1f }
            val h = when {
                voice != null -> {
                    val band = voice.bands[i * voice.bands.lastIndex / (bars - 1).coerceAtLeast(1)]
                    .14f + .86f * (.57f * band + .43f * voice.level).coerceIn(0f, 1f)
                }
                moving -> if (media != null) musicBar(frame, i) else stableEqualizerBar(frame, i)
                playing -> 0.3f + 0.45f * ((i * 37) % 10) / 10f
                else -> 0f
            }
            val bh = (size.height * h * envelope).coerceAtLeast(w)
            drawRoundRect(
                brush = brush,
                topLeft = Offset(i * 1.75f * w, (size.height - bh) / 2),
                size = Size(w, bh),
                cornerRadius = CornerRadius(w / 2),
            )
        }
    }
}

/** Free-running bars from the stable player, also used when a device disallows FFT. */
internal fun stableEqualizerBar(time: Long, bar: Int): Float =
    0.25f + 0.75f * (0.6f * pingPong(time, 420 + (bar * 173) % 380) +
        0.4f * pingPong(time + bar * 211L, 700 + (bar * 97) % 400))

// Smooth the attack and decays between beats without sampling the microphone.
internal fun musicBar(time: Long, bar: Int): Float {
    val wave = stableEqualizerBar(time, bar)
    val transient = stableEqualizerBar(time + 137L, bar + 3)
    val t = ((wave * .78f + transient * .22f - .25f) / .75f).coerceIn(0f, 1f)
    return .17f + .83f * t * t * (3f - 2f * t)
}

internal fun equalizerTint(color: Color, background: Color = Color.Black): Color {
    val bg = background.luminance()
    val light = bg <= .18f
    val target = if (light) Color.White else Color.Black
    fun readable(c: Color): Boolean {
        val fg = c.luminance()
        return if (light) fg >= maxOf(.32f, 4f * (bg + .05f) - .05f)
            else (bg + .05f) >= 4f * (fg + .05f)
    }
    if (readable(color)) return color
    var low = 0f
    var high = 1f
    repeat(8) {
        val mid = (low + high) / 2f
        if (readable(lerp(color, target, mid))) high = mid else low = mid
    }
    return lerp(color, target, high)
}

/** Батарейка как в iOS: заливка по уровню заряда и «носик» справа. */
@Composable
fun BatteryGlyph(level: Int, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val nub = size.height * 0.16f
        val bodyW = size.width - nub - 1.5.dp.toPx()
        val r = size.height * 0.32f
        val stroke = size.height * 0.09f
        drawRoundRect(color.copy(alpha = 0.52f), topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(bodyW - stroke, size.height - stroke), cornerRadius = CornerRadius(r), style = Stroke(stroke))
        val inset = size.height * 0.17f
        val fillW = (bodyW - inset * 2) * (level.coerceIn(0, 100) / 100f)
        if (fillW > 0f) {
            drawRoundRect(
                color,
                topLeft = Offset(inset, inset),
                size = Size(fillW.coerceAtLeast(stroke), size.height - inset * 2),
                cornerRadius = CornerRadius(r * 0.7f),
            )
        }
        drawRoundRect(
            color.copy(alpha = 0.5f),
            topLeft = Offset(bodyW + 1.5.dp.toPx(), size.height * 0.29f),
            size = Size(nub, size.height * 0.42f),
            cornerRadius = CornerRadius(nub / 2),
        )
    }
}

@Composable
fun ProgressRing(
    progress: Float?,
    color: Color,
    modifier: Modifier = Modifier,
    stroke: Dp = 3.dp,
    track: Color = color.copy(alpha = 0.22f),
    animate: Boolean = true,
) {
    val time = if (progress == null && animate) rememberFxClock(true) else null
    Canvas(modifier) {
        val px = stroke.toPx()
        val inset = px / 2
        val arcSize = Size((size.width - px).coerceAtLeast(0f), (size.height - px).coerceAtLeast(0f))
        drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(px))
        val sweep = progress?.let { 360f * it.coerceIn(0f, 1f) } ?: 105f
        val rotation = (time?.value?.rem(1_150)?.toFloat() ?: 0f) * (360f / 1_150f)
        if (sweep > 0f) drawArc(color, -90f + rotation, sweep, false, Offset(inset, inset), arcSize,
            style = Stroke(px, cap = StrokeCap.Round))
    }
}

@Composable
fun Art(art: ImageBitmap?, size: Dp, corner: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(Color(0xFF2C2C2E)),
        contentAlignment = Alignment.Center,
    ) {
        if (art != null) {
            Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(Ios.music, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(size * 0.5f))
        }
    }
}

/** В острове круглые изображения обозначают контакты, скруглённые квадраты — приложения. */
internal val IslandAppIconShape: Shape = androidx.compose.foundation.shape.GenericShape { size, _ ->
    // Straight edges blending into the corners. Only app artwork uses this mask.
    val w = size.width
    val h = size.height
    val r = minOf(w, h) * .32f
    val c = r * .27f
    moveTo(r, 0f)
    lineTo(w - r, 0f)
    cubicTo(w - c, 0f, w, c, w, r)
    lineTo(w, h - r)
    cubicTo(w, h - c, w - c, h, w - r, h)
    lineTo(r, h)
    cubicTo(c, h, 0f, h - c, 0f, h - r)
    lineTo(0f, r)
    cubicTo(0f, c, c, 0f, r, 0f)
    close()
}

@Composable
fun AppIcon(icon: ImageBitmap?, size: Dp, fallback: ImageVector, tint: Color, modifier: Modifier = Modifier,
    shape: Shape = IslandAppIconShape) {
    if (icon != null) {
        Image(icon, null, modifier.size(size).clip(shape))
    } else {
        Icon(fallback, null, tint = tint, modifier = modifier.size(size))
    }
}

/** Optional main-action accent; red and green retain their call/warning meanings. */
private fun controlTint(color: Color): Color {
    val accent = IslandType.actionAccent ?: return color
    val rgb = color.copy(alpha = 1f)
    return if (rgb == Tints.Orange || rgb == Tints.Lavender || rgb == Tints.Blue) accent.copy(alpha = color.alpha) else color
}

@Composable
fun RoundButton(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    bg: Color = Color.White.copy(alpha = 0.14f),
    fg: Color = Color.White,
    iconScale: Float = 0.52f,
    iconRotation: Float = 0f,
    label: String? = null,
    onClick: () -> Unit,
) {
    val haptic = rememberHaptic()
    // Кнопка чуть проседает под пальцем, как на iPhone
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.88f else 1f, spring(dampingRatio = 0.5f, stiffness = 600f), label = "press")
    Box(
        modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(controlTint(bg))
            .clickable(interaction, indication = null, enabled = !LocalIslandPreview.current, onClickLabel = label, role = Role.Button) { haptic(); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = controlTint(fg), modifier = Modifier.size(size * iconScale).graphicsLayer { rotationZ = iconRotation })
    }
}

@Composable
fun PillButton(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    bg: Color = Color.White.copy(alpha = 0.14f),
    fg: Color = Color.White,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    val haptic = rememberHaptic()
    Row(
        modifier
            .clip(CircleShape)
            .background(controlTint(bg))
            .clickable(enabled = !LocalIslandPreview.current) { haptic(); onClick() }
            .padding(horizontal = if (compact) 11.dp else 14.dp, vertical = if (compact) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = controlTint(fg), modifier = Modifier.size(if (compact) 18.dp else 20.dp))
        Spacer(Modifier.width(if (compact) 5.dp else 6.dp))
        // Длинная подпись («Не беспокоить», «Без звука») чуть уменьшается, а не обрезается
        FitText(text, controlTint(fg), 14.sp, 11.sp, FontWeight.Medium.island, Modifier.weight(1f, fill = false), customizable = false)
    }
}

/**
 * Знак бесконтактной оплаты (Contactless Indicator, EMVCo) — тот самый, что печатают на терминалах
 * и картах: четыре дуги, растущие вправо. Как в ролике: дуги загораются по очереди изнутри наружу,
 * полный круг — 0,8 с.
 */
@Composable
fun ContactlessWaves(color: Color, animate: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "waves")
    val moving = if (animate) transition.animateFloat(0f, 1f, infiniteRepeatable(tween(800, easing = LinearEasing)), label = "phase") else null
    Canvas(modifier) {
        val phase = moving?.value ?: 0.6f
        // Сетка 24×24, как у значка в ролике: центр дуг слева посередине
        val k = size.minDimension / 24f
        val c = Offset(4f * k, size.height / 2)
        for (i in 0..3) {
            val r = (4f + 4.2f * i) * k
            val bright = 0.35f + 0.65f * (1f - kotlin.math.abs(phase - (i + 1) / 5f) * 4f).coerceIn(0f, 1f)
            drawArc(
                color.copy(alpha = if (animate) bright else 1f),
                startAngle = -43f,
                sweepAngle = 86f,
                useCenter = false,
                topLeft = Offset(c.x - r, c.y - r),
                size = Size(2 * r, 2 * r),
                style = Stroke(width = 2.2f * k, cap = StrokeCap.Round),
            )
        }
    }
}

/** Зелёный круг выпрыгивает с пружиной, следом прорисовывается галочка — как «Оплачено» в ролике. */
@Composable
fun CheckBadge(color: Color, animate: Boolean, modifier: Modifier = Modifier) {
    val pop = remember { Animatable(if (animate) 0f else 1f) }
    val draw = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (!animate) return@LaunchedEffect
        launch { pop.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = 220f)) }
        delay(100)
        draw.animateTo(1f, tween(300, easing = LinearEasing))
    }
    Canvas(modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }) {
        val w = size.width
        drawCircle(color)
        val tick = Path().apply {
            moveTo(w * 0.31f, w * 0.513f)
            lineTo(w * 0.445f, w * 0.65f)
            lineTo(w * 0.704f, w * 0.364f)
        }
        val part = Path()
        val measure = PathMeasure()
        measure.setPath(tick, false)
        measure.getSegment(0f, measure.length * draw.value, part, true)
        drawPath(part, Color.White, style = Stroke(width = w * 0.093f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * Строка, которая уменьшает шрифт (от [max] до [min]), если не помещается, — вместо многоточия.
 * Многоточие остаётся на крайний случай: очень длинный текст или крупный шрифт Android.
 */
@Composable
fun FitText(
    text: String,
    color: Color,
    max: TextUnit,
    min: TextUnit,
    weight: FontWeight,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    customizable: Boolean = true,
) {
    val measurer = rememberTextMeasurer()
    val base = LocalTextStyle.current.merge(style)
    BoxWithConstraints(modifier) {
        val room = constraints.maxWidth
        val size = remember(text, room, max, min, base, weight, measurer) {
            fun fits(size: TextUnit) =
                measurer.measure(text, base.copy(fontSize = size, fontWeight = weight), maxLines = 1).size.width <= room
            if (fits(max)) return@remember max
            // Длинный секундомер обновляется десять раз в секунду. Подбираем размер с шагом 0,5 sp двоичным поиском.
            var low = 0
            var high = ((max.value - min.value) * 2).toInt()
            while (low + 1 < high) {
                val mid = (low + high) / 2
                if (fits((min.value + mid * 0.5f).sp)) low = mid else high = mid
            }
            (min.value + low * 0.5f).sp
        }
        // Тот же стиль, по которому мерили: шрифт темы и его межбуквенный интервал
        Text(text, color = color, fontSize = size, fontWeight = weight, maxLines = 1, softWrap = false,
            overflow = TextOverflow.Ellipsis, style = base, customizable = customizable)
    }
}

/** Цвет кнопок карточки уведомления по настройке: сиреневый, системный, из аватара или свой. */
@Composable
fun rememberAccent(s: IslandSettings, adaptive: Color? = null): Color {
    val context = LocalContext.current
    return remember(s.accentMode, s.accentColor, adaptive) { resolveAccent(context, s, adaptive) }
}

fun resolveAccent(context: android.content.Context, s: IslandSettings, adaptive: Color?): Color = when (s.accentMode) {
    AccentMode.DEFAULT -> Tints.Lavender
    AccentMode.CUSTOM -> Color(s.accentColor)
    AccentMode.ADAPTIVE -> adaptive ?: Tints.Lavender
    AccentMode.SYSTEM -> systemAccent(context) ?: Tints.Lavender
}

/** Акцент обоев (Material You) — светлый тон 200, хорошо читается на чёрном. Только Android 12+. */
fun systemAccent(context: android.content.Context): Color? =
    if (android.os.Build.VERSION.SDK_INT >= 31) {
        runCatching { Color(context.getColor(android.R.color.system_accent1_200)) }.getOrNull()
    } else {
        null
    }

/** Чем рисовать поверх [accent]: чёрным на светлом цвете, белым на тёмном. */
fun onAccent(accent: Color): Color = if (accent.luminance() > 0.5f) Color(0xFF1B1830) else Color.White

/**
 * Стрелка манёвра, как в навигаторе: прямо, налево, направо или разворот. Рисуется линией
 * со скруглёнными концами, поэтому одинаково чёткая в капсуле и в раскрытом виде.
 */
@Composable
fun TurnArrow(turn: Turn, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val k = size.minDimension / 100f
        fun p(x: Float, y: Float) = Offset(x * k, y * k)
        // Рисуем «направо», налево — зеркало по горизонтали
        val flip = turn == Turn.LEFT
        fun x(v: Float) = if (flip) 100f - v else v
        val body = Path()
        val head = Path()
        when (turn) {
            Turn.STRAIGHT -> {
                body.moveTo(50 * k, 86 * k); body.lineTo(50 * k, 20 * k)
                head.moveTo(30 * k, 40 * k); head.lineTo(50 * k, 18 * k); head.lineTo(70 * k, 40 * k)
            }
            Turn.RIGHT, Turn.LEFT -> {
                // Как значок поворота в ролике: вверх, скругление и вправо, наконечник — уголком
                body.moveTo(x(25f) * k, 92 * k); body.lineTo(x(25f) * k, 50 * k)
                body.quadraticBezierTo(x(25f) * k, 33.3f * k, x(41.7f) * k, 33.3f * k); body.lineTo(x(79f) * k, 33.3f * k)
                head.moveTo(x(62.5f) * k, 16.7f * k); head.lineTo(x(79f) * k, 33.3f * k); head.lineTo(x(62.5f) * k, 50 * k)
            }
            Turn.UTURN -> {
                body.moveTo(30 * k, 88 * k); body.lineTo(30 * k, 40 * k)
                body.quadraticBezierTo(30 * k, 14 * k, 54 * k, 14 * k)
                body.quadraticBezierTo(76 * k, 14 * k, 76 * k, 40 * k); body.lineTo(76 * k, 62 * k)
                head.moveTo(60 * k, 48 * k); head.lineTo(76 * k, 66 * k); head.lineTo(92 * k, 48 * k)
            }
        }
        val stroke = Stroke(width = 11.7f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(body, color, style = stroke)
        drawPath(head, color, style = stroke)
    }
}


/**
 * A clipped outline with independent widths for all four sides. The inside follows the outer rounded
 * corners with each radius reduced by its adjacent edge width, so corners have no rectangular seams.
 * Shape state is read at draw time; animated rounding does not rebuild the content.
 */
fun Modifier.islandEdgeOutline(shape: Shape, color: Color, top: Dp, right: Dp, bottom: Dp, left: Dp): Modifier =
    drawWithCache {
        val t = top.toPx().coerceIn(0f, size.height / 2)
        val r = right.toPx().coerceIn(0f, size.width / 2)
        val b = bottom.toPx().coerceIn(0f, size.height / 2)
        val l = left.toPx().coerceIn(0f, size.width / 2)
        val outline = shape.createOutline(size, layoutDirection, this)
        val outer = Path()
        val inner = Path()
        val hasInside = size.width > l + r && size.height > t + b
        when (outline) {
            is Outline.Rounded -> {
                val rr = outline.roundRect
                outer.addRoundRect(rr)
                if (hasInside) {
                    fun inset(c: CornerRadius, x: Float, y: Float) = CornerRadius((c.x - x).coerceAtLeast(0f), (c.y - y).coerceAtLeast(0f))
                    inner.addRoundRect(RoundRect(
                        l, t, size.width - r, size.height - b,
                        inset(rr.topLeftCornerRadius, l, t), inset(rr.topRightCornerRadius, r, t),
                        inset(rr.bottomRightCornerRadius, r, b), inset(rr.bottomLeftCornerRadius, l, b),
                    ))
                }
            }
            is Outline.Rectangle -> {
                outer.addRect(outline.rect)
                if (hasInside) inner.addRect(Rect(l, t, size.width - r, size.height - b))
            }
            is Outline.Generic -> {
                outer.addPath(outline.path)
                if (hasInside && shape is AnimatedIslandShape && shape.notch) {
                    inner.notchContour(size, shape.shoulder.toPx(), shape.bottom.toPx(), l, t, r, b)
                } else if (hasInside) inner.addRect(Rect(l, t, size.width - r, size.height - b))
            }
        }
        onDrawWithContent {
            drawContent()
            if (t + r + b + l > 0f && color.alpha > 0f) {
                if (hasInside) clipPath(inner, clipOp = ClipOp.Difference) { drawPath(outer, color) }
                else drawPath(outer, color)
            }
        }
    }
