@file:OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)

package com.akira.island.island

import com.akira.island.service.NotificationIcons.forShape

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.basicMarquee
import com.akira.island.data.CompactTrackInfo
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.akira.island.core.AppMessage
import com.akira.island.core.InboxItem
import com.akira.island.core.CallInfo
import com.akira.island.core.Controls
import com.akira.island.core.RecordingKind
import com.akira.island.core.IslandBus
import com.akira.island.core.LiveInfo
import com.akira.island.core.LiveKind
import com.akira.island.core.MsgAction
import com.akira.island.core.ReplyState
import com.akira.island.core.MediaInfo
import com.akira.island.core.Notice
import com.akira.island.core.NoticeStyle
import com.akira.island.core.Tints
import com.akira.island.core.formatDuration
import com.akira.island.data.IslandSettings
import com.akira.island.data.TapAction
import com.akira.island.data.ExpandStyle
import kotlin.math.roundToInt
import com.akira.island.data.MessageStyle
import com.akira.island.data.MessageIconMode
import com.akira.island.data.MessageIconPosition
import com.akira.island.data.retainedNotificationCount
import androidx.compose.foundation.verticalScroll
import android.text.format.DateFormat
import java.util.Date
import com.akira.island.data.SettingsRepo
import androidx.compose.runtime.collectAsState
import com.akira.island.core.tr
import com.akira.island.core.trf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.ScrollState
import com.akira.island.service.NotifListener

/** Цифры одной ширины, чтобы время не «прыгало». Шрифт и толщина — из «Оформления → Шрифт» */
val Digits: TextStyle
    get() = TextStyle(fontFamily = IslandType.family, fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold.island)

/** Высота активной капсулы с выбранной пользователем прибавкой. */
fun activeHeight(s: IslandSettings): Dp = (s.heightDp + s.activeExtra).dp

internal fun miniDiameter(act: Act, s: IslandSettings, third: Boolean = false): Dp {
    val percent = if (third) s.thirdScale else s.bubbleScale
    return (compactCapsuleHeight(act, s) * (percent.coerceIn(65, 130) / 100f)).coerceAtLeast(18.dp)
}

internal fun compactCapsuleHeight(act: Act, s: IslandSettings): Dp =
    if (act is Act.Idle) s.heightDp.dp else activeHeight(s)

/** Свободное место над камерой посередине — содержимое туда не заходит. */
fun compactGap(s: IslandSettings): Dp =
    if (s.notch) s.cutoutWidth.coerceIn(18, 90).dp else s.cameraGap.dp.coerceAtLeast(8.dp)

internal fun idleWidth(s: IslandSettings): Dp = if (s.notch)
    maxOf(s.widthDp.dp, compactGap(s) + s.heightDp.dp * 1.6f) else s.widthDp.dp

/** Самое широкое содержимое одной боковой части. */
fun sideMax(s: IslandSettings): Dp = activeHeight(s) * 2.6f

/** Высота события: заметно выше свёрнутого острова, как у раскрытых уведомлений iPhone (62 при высоте 37). */
fun noticeHeight(s: IslandSettings): Dp = (s.heightDp.dp * 1.68f).coerceAtLeast(56.dp)

/** Высота входящего звонка: аватар, имя и две большие кнопки в одну строку (84 при высоте 37). */
fun callHeight(s: IslandSettings): Dp = (s.heightDp.dp * 2.27f).coerceAtLeast(76.dp)

@Composable
private fun IdleNetworkText(arrow: String, bytesPerSecond: Double?, color: Color) {
    val rate = bytesPerSecond?.let { transferRateText(it) } ?: "—"
    Text("$arrow $rate", color = color, fontSize = 10.sp, style = Digits, maxLines = 1,
        softWrap = false, overflow = TextOverflow.Ellipsis)
}

/** Ниже этой линии камера уже не мешает тексту — сюда ставится содержимое раскрытых карточек. */
fun cameraInset(s: IslandSettings): Dp = s.heightDp.dp * 0.5f + 11.5.dp

@Composable
fun CompactContent(act: Act, s: IslandSettings, wideWidth: Dp, belowStatusBar: Boolean = false) {
    IslandTextTheme(s) { CompactContentBody(act, s, wideWidth, belowStatusBar) }
}

@Composable
private fun CompactContentBody(act: Act, s: IslandSettings, wideWidth: Dp, belowStatusBar: Boolean) {
    val h = compactCapsuleHeight(act, s)
    val gap = compactGap(s)
    val side = sideMax(s)
    val icon = h * 0.5f
    val quiet = act.id in LocalQuiet.current
    if (quiet || (s.minimalCamera && s.landscape == com.akira.island.data.LandscapeMode.CAMERA &&
            (LocalGallery.current || !LocalIslandPreview.current && IslandBus.landscape.collectAsState().value) &&
            act !is Act.Idle && !act.transient && !act.urgent)) {
        CompactRow(s, h, gap, side, minimal = true, left = {}, right = {
            if (quiet) QuietMark() else MinimalGlyph(act, icon)
        })
        return
    }
    when (act) {
        // Пустая капсула: при желании часы слева от камеры, актуальный заряд справа.
        is Act.Idle -> {
            val realKeyguard by IslandBus.keyguard.collectAsState()
            val keyguard = LocalPreviewKeyguard.current ?: realKeyguard
            val realBattery by IslandBus.battery.collectAsState()
            val battery = if (LocalIslandPreview.current) com.akira.island.core.BatteryInfo(72) else realBattery
            val extras by com.akira.island.data.ExtrasRepo.state.collectAsState()
            val weather = if (extras.compactWeather && extras.weatherEnabled && !keyguard && !s.idleNetworkRate)
                com.akira.island.service.WeatherRepo.state.collectAsState().value?.takeIf { it.city == extras.weatherCity }
                else null
            if (s.notch && IslandBus.calibrating.collectAsState().value && !LocalIslandPreview.current) {
                Box(Modifier.size(idleWidth(s), h), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.size(gap, h * .84f)
                        .background(Color.Black.copy(alpha = .46f), RoundedCornerShape(bottomStart = h / 2, bottomEnd = h / 2)))
                }
            } else if (weather != null) {
                CompactRow(s, h, gap, side,
                    left = {
                        Icon(when (weather.code) {
                            0 -> if (weather.isDay == false) Icons.Rounded.DarkMode else Icons.Rounded.WbSunny
                            in 51..99 -> Icons.Rounded.WaterDrop
                            else -> Icons.Rounded.Cloud
                        }, weather.summary(), Modifier.size(h * .50f),
                            tint = if (weather.code == 0 && weather.isDay != false) Color(0xFFFFD60A) else Color(0xFFA8DEFF))
                    },
                    right = { FitText(weather.formattedTemperature(extras.fahrenheit), Color.White, 14.sp, 10.sp, FontWeight.SemiBold.island, style = Digits) })
            } else if (s.idleNetworkRate && !keyguard && !IslandBus.calibrating.collectAsState().value) {
                val preview = LocalIslandPreview.current
                val rate = if (preview) null else com.akira.island.service.NetworkRates.state.collectAsState().value
                CompactRow(s, h, gap, side,
                    left = { IdleNetworkText("↓", if (preview) 24576.0 else rate?.incoming, Tints.Blue) },
                    right = { IdleNetworkText("↑", if (preview) 8192.0 else rate?.outgoing, Color.White) },
                )
            } else if (s.idleClockBattery) {
                val now = rememberClockMinute()
                val context = LocalContext.current
                CompactRow(s, h, gap, side,
                    left = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (s.evLock && keyguard) {
                                Icon(Ios.lock, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(DateFormat.getTimeFormat(context).format(Date(now)), color = Color.White, fontSize = 13.sp, style = Digits)
                        }
                    },
                    right = {
                        if (battery.level >= 0) Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${battery.level}%", color = if (battery.level <= 15) Tints.Red else Color.White, fontSize = 12.sp, style = Digits)
                            if (!s.batteryPercentOnly) {
                                Spacer(Modifier.width(4.dp))
                                BatteryGlyph(battery.level, if (battery.charging) Tints.Green else Color.White, Modifier.size(22.dp, 11.dp))
                            }
                        }
                    },
                )
            } else Box(Modifier.size(idleWidth(s), h), contentAlignment = Alignment.CenterStart) {
                AnimatedVisibility(s.evLock && keyguard, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                    Icon(Ios.lock, null, tint = Color.White, modifier = Modifier.padding(start = s.heightDp.dp * 0.38f).size(s.heightDp.dp * 0.46f))
                }
            }
        }

        is Act.HotspotA -> CompactRow(s, h, gap, side,
            left = { Icon(Icons.Rounded.WifiTethering, tr("Точка доступа", "Hotspot"), tint = Tints.Blue, modifier = Modifier.size(icon)) },
            right = { Text(act.status.clients?.toString() ?: tr("Вкл", "On"), color = Color.White,
                fontSize = 17.sp, style = Digits) },
        )

        is Act.MediaA -> MediaCompact(act.m, s)

        is Act.TimerA -> {
            val now = rememberNow(250, active = !act.t.paused && !act.t.ringing)
            if (act.t.ringing) {
                val wobble = rememberInfiniteTransition(label = "bell")
                val angle = if (s.reduceEffects || !s.fxShake) null
                else wobble.animateFloat(-18f, 18f, infiniteRepeatable(tween(120), RepeatMode.Reverse), label = "a")
                CompactRow(s, h, gap, side * 1.4f,
                    left = {
                        Icon(act.t.statusIcon, tr("Время вышло", "Time's up"), tint = Tints.Orange, modifier = Modifier.size(icon).graphicsLayer {
                            rotationZ = angle?.value ?: 0f
                            transformOrigin = TransformOrigin(0.5f, 0.1f)
                        })
                    },
                    right = { Text(tr("Таймер", "Timer"), color = Tints.Orange, fontSize = 16.sp, fontWeight = FontWeight.SemiBold.island) },
                )
            } else {
                val left = act.t.left(now)
                val color = if (left <= 10_000 && !act.t.paused) Tints.Red else Tints.Orange
                CompactRow(s, h, gap, side * 1.4f,
                    left = {
                        Box(Modifier.size(h * .6f), contentAlignment = Alignment.Center) {
                            ProgressRing(left.toFloat() / act.t.totalMs.coerceAtLeast(1L), color,
                                Modifier.size(h * .6f), stroke = h * .06f)
                            Icon(act.t.statusIcon, if (act.t.paused) tr("Пауза", "Paused") else tr("Таймер", "Timer"),
                                tint = color, modifier = Modifier.size(h * .32f))
                        }
                    },
                    right = { TimeText(formatDuration(left + 999), color, 17, FontWeight.SemiBold.island) },
                )
            }
        }

        is Act.StopwatchA -> {
            val now = rememberNow(250, active = act.w.running)
            CompactRow(s, h, gap, side * 1.4f,
                left = { Icon(act.w.statusIcon, if (act.w.running) tr("Секундомер", "Stopwatch") else tr("Пауза", "Paused"), tint = Tints.Orange, modifier = Modifier.size(icon)) },
                right = { TimeText(formatDuration(act.w.elapsed(now)), Tints.Orange, 17, FontWeight.SemiBold.island) },
            )
        }

        is Act.ChronoA -> {
            val now = rememberWallNow(1_000, active = act.c.pausedMs == null)
            // Запись экрана — красная, как на iPhone; таймеры и секундомеры Часов — оранжевые
            val recording = act.c.isRecording
            val tint = if (recording) Tints.Red else Tints.Orange
            CompactRow(s, h, gap, side * 1.4f,
                left = {
                    when {
                        act.c.pausedMs != null -> Icon(Ios.pause, tr("Пауза", "Paused"), tint = tint, modifier = Modifier.size(icon))
                        act.c.recordingKind == RecordingKind.VOICE -> Equalizer(tint, true, s.liveEqualizer,
                            Modifier.size(h * 0.62f, h * 0.42f).semantics { contentDescription = RecordingKind.VOICE.title }, bars = 5)
                        act.c.recordingKind == RecordingKind.SCREEN -> Box(
                            Modifier.size(h * .43f).background(tint.copy(alpha = .24f), CircleShape)
                                .padding(h * .075f).background(tint, CircleShape)
                                .semantics { contentDescription = RecordingKind.SCREEN.title }
                        )
                        recording -> Icon(act.c.recordingKind!!.icon, act.c.recordingKind.title, tint = tint, modifier = Modifier.size(icon))
                        else -> AppIcon(act.c.icon, h * 0.56f, Ios.timer, tint)
                    }
                },
                right = {
                    val digits = if (act.c.recordingKind == RecordingKind.SCREEN) Color.White else tint
                    TimeText(formatDuration(act.c.elapsed(now)), digits, 17, FontWeight.SemiBold.island)
                },
            )
        }

        is Act.CallA -> if (act.c.incoming) {
            IncomingCall(act.c, s, wideWidth)
        } else {
            val now = rememberWallNow(500)
            CompactRow(s, h, gap, side * 2f,
                left = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Ios.call, null, tint = Tints.Green, modifier = Modifier.size(h * 0.42f))
                        Spacer(Modifier.width(6.dp))
                        TimeText(formatDuration(now - act.c.base), Tints.Green, 15)
                    }
                },
                right = { Equalizer(Tints.Green, true, s.liveEqualizer, Modifier.size(h * 0.78f, h * 0.52f),
                    bars = 9, endColor = Tints.Yellow) },
            )
        }

        is Act.TorchA -> CompactRow(s, h, gap, side,
            left = { Icon(Ios.flashlight, null, tint = Tints.Yellow, modifier = Modifier.size(icon)) },
            right = { GlowDot(Tints.Yellow, h * 0.26f, !s.reduceEffects) },
        )

        is Act.ProgressA -> CompactRow(s, h, gap, side,
            left = { AppIcon(act.p.icon, h * 0.56f, act.p.transferIcon, Tints.Blue) },
            right = {
                if (act.p.indeterminate) {
                    ProgressRing(null, Tints.Blue, Modifier.size(h * 0.52f), stroke = 2.5.dp, animate = !s.reduceEffects)
                } else {
                    // Кольцо доезжает до нового процента, а не прыгает
                    val fraction by animateFloatAsState(act.p.fraction, tween(450, easing = FastOutSlowInEasing), label = "progress")
                    ProgressRing(fraction, Tints.Blue, Modifier.size(h * 0.52f), stroke = 3.dp)
                }
            },
        )

        is Act.ChargingA -> {
            val wave = act.waveStartedAt?.let { chargingWave(s, it) } ?: Modifier
            Box(wave.testTag("compact-charging")) {
                CompactRow(s, h, gap, side * 1.6f,
                    left = { Icon(Ios.flash, null, tint = Tints.Green, modifier = Modifier.size(icon)) },
                    right = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (act.b.level in 0..100) {
                                TimeText("${act.b.level}%", Tints.Green, 15)
                                if (!s.batteryPercentOnly) {
                                    Spacer(Modifier.width(5.dp))
                                    BatteryGlyph(act.b.level, Tints.Green, Modifier.size(h * 0.6f, h * 0.3f))
                                }
                            } else TimeText(tr("Зарядка", "Charging"), Tints.Green, 13)
                        }
                    },
                )
            }
        }

        is Act.LiveA -> LiveCompact(act.l, s)

        is Act.AlarmA -> AlarmCompact(act.a, s)

        is Act.NoticeA -> NoticeCompact(act.n, s, wideWidth, belowStatusBar)

        is Act.PayA -> PayReady(tr("Оплата", "Pay"), tr("К терминалу", "Hold near reader"), act.p.icon, s, wideWidth)

        // «История уведомлений»: значки приложений, от которых что-то ждёт, и сколько всего
        is Act.InboxA -> CompactRow(s, h, gap, side * 1.4f,
            left = {
                val context = LocalContext.current
                val badges = act.badges
                Box(if (badges.isNotEmpty() && !LocalIslandPreview.current)
                    Modifier.clickable(onClickLabel = tr("Открыть последнее уведомление", "Open latest notification")) {
                        openBadge(context, act)
                    } else Modifier) {
                    AppStack(badges.ifEmpty { act.items }, h * 0.6f, islandFill(s), s.notificationShape)
                }
            },
            right = { TimeText(act.badges.ifEmpty { act.items }.size.toString(), Tints.Blue, 16) },
        )

    }
}

@Composable
private fun TimeText(text: String, color: Color, size: Int = 16, weight: FontWeight = FontWeight.SemiBold.island) {
    Text(text, color = color, fontSize = size.sp, style = Digits.copy(fontWeight = weight), maxLines = 1, softWrap = false)
}

/** Мягко светящаяся точка — признак того, что фонарик горит. Свечение только перерисовывается. */
@Composable
private fun GlowDot(color: Color, size: Dp, animate: Boolean) {
    // Фонарик и навигатор горят долго — свечение идёт с частотой из «Эффектов» (по умолчанию 60 кадров), а не до 120
    val time = rememberFxClock(animate)
    Canvas(Modifier.size(size * 1.8f)) {
        val k = if (animate) 0.55f + 0.45f * pingPong(time.value, 1100) else 1f
        val r = this.size.minDimension / 2
        drawCircle(color.copy(alpha = 0.25f * k), radius = r * k)
        drawCircle(color, radius = r / 1.8f)
    }
}

/**
 * Левая и правая части свёрнутой капсулы, как на iPhone: значок у левого края, текст или время
 * у правого, посередине камера. Капсула шире пустой на «Ширину с активностью»; если содержимое
 * не помещается, оно чуть уменьшается, а если и так длиннее — капсула расширяется ровно настолько,
 * чтобы не заходить на камеру.
 * Отступ от края равен отступу сверху — содержимое вписано в скругление, как требует Apple.
 */
@Composable
fun CompactRow(
    s: IslandSettings,
    h: Dp,
    gap: Dp,
    side: Dp,
    left: @Composable BoxScope.() -> Unit,
    right: @Composable BoxScope.() -> Unit,
    shrink: Boolean = true,
    restrictWidth: Boolean = false,
    minimal: Boolean = false,
    startInset: Dp = h * 0.3f,
) {
    // Капсула с активностью шире спокойной на «Ширину с активностью»; длинный текст раздвинет её сам
    val baseWidth = if (minimal) gap + h * 2 else s.widthDp.dp + s.activeWidth.dp
    val density = LocalDensity.current
    SubcomposeLayout { constraints ->
        val hPx = h.roundToPx()
        val start = startInset.roundToPx()
        val end = (h * 0.3f).roundToPx()
        val gapPx = gap.roundToPx()
        // Даже на узком экране обе половины оставляют место под камеру.
        val limit = ((constraints.maxWidth - gapPx) / 2 - maxOf(start, end)).coerceAtLeast(1)
        val loose = Constraints(maxWidth = side.roundToPx().coerceIn(1, limit), maxHeight = hPx)
        var l = subcompose("l") { Box(contentAlignment = Alignment.Center, content = left) }.first().measure(loose)
        var r = subcompose("r") { Box(contentAlignment = Alignment.Center, content = right) }.first().measure(loose)
        val base = baseWidth.roundToPx()
        val sideNeed = maxOf(l.width, r.width)
        // В узкой капсуле содержимое сначала уменьшается (до 70%) — как будто нарисовано мельче, —
        // и только если и так не помещается, капсулу раздвигает
        val sideRoom = (base - gapPx) / 2 - maxOf(start, end)
        val k = if (shrink && sideNeed > sideRoom && sideRoom > 0) (sideRoom.toFloat() / sideNeed).coerceIn(0.7f, 1f) else 1f
        if (k < 1f) {
            val small = Density(density.density * k, density.fontScale)
            l = subcompose("ls") {
                CompositionLocalProvider(LocalDensity provides small) { Box(contentAlignment = Alignment.Center, content = left) }
            }.first().measure(loose)
            r = subcompose("rs") {
                CompositionLocalProvider(LocalDensity provides small) { Box(contentAlignment = Alignment.Center, content = right) }
            }.first().measure(loose)
        }
        val needed = 2 * maxOf(start + l.width, end + r.width) + gapPx
        val w = maxOf(needed, base).let { if (restrictWidth || s.notch) it.coerceAtMost(constraints.maxWidth) else it }
        layout(w, hPx) {
            l.place(start, (hPx - l.height) / 2)
            r.place(w - end - r.width, (hPx - r.height) / 2)
        }
    }
}

@Composable
private fun MediaCompact(m: MediaInfo, s: IslandSettings) {
    val h = activeHeight(s)
    val art = h * 0.62f
    val accent by animateColorAsState(m.accent, tween(400), label = "accent")
    val info = s.compactTrackInfo
    if (info == CompactTrackInfo.NONE) {
        CompactRow(s, h, compactGap(s), sideMax(s), startInset = (h - art) / 2,
            left = { Crossfade(m.art, animationSpec = tween(300), label = "art") { Art(it, art, art * 0.22f) } },
            right = { PlayerIndicator(m, s, Modifier.size(h * 0.62f, h * 0.52f), accent) },
        )
        return
    }

    val gap = compactGap(s)
    val scroll = !s.reduceEffects && (LocalIslandPreview.current || IslandBus.screenOn.collectAsState().value)
    BoxWithConstraints {
        val artworkAndGap = gap + h * 1.8f
        val minimum = maxOf(artworkAndGap, s.widthDp.dp + s.activeWidth.dp)
        val requested = if (s.compactMediaMaxWidth > 0) s.compactMediaMaxWidth.dp else artworkAndGap + (6.dp + h * 2.6f) * 2
        val limit = maxOf(requested, minimum).coerceAtMost(maxWidth)
        val side = ((limit - gap) / 2 - h * 0.3f).coerceAtLeast(1.dp)
        val textMax = (side - maxOf(art, h * 0.62f) - 6.dp).coerceIn(0.dp, h * 2.6f)
        CompactRow(s, h, gap, side, shrink = false, restrictWidth = true, startInset = (h - art) / 2,
            left = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Crossfade(m.art, animationSpec = tween(300), label = "art") { Art(it, art, art * 0.22f) }
                    if (textMax > 0.dp) {
                        Spacer(Modifier.width(6.dp))
                        CompactTrackText(m.title, Color.White, h, textMax, scroll)
                    }
                }
            },
            right = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (textMax > 0.dp && info == CompactTrackInfo.TITLE_ARTIST && m.artist.isNotBlank()) {
                        CompactTrackText(m.artist, Color.White.copy(alpha = 0.6f), h, textMax, scroll)
                        Spacer(Modifier.width(6.dp))
                    }
                    PlayerIndicator(m, s, Modifier.size(h * 0.62f, h * 0.52f), accent)
                }
            },
        )
    }
}

/** Строка о песне в капсуле: не шире [max], длинная — бежит. */
@Composable
private fun CompactTrackText(text: String, color: Color, h: Dp, max: Dp, scroll: Boolean) {
    val fit = if (scroll) rememberMarqueeOverflow(text) else null
    val width = Modifier.widthIn(max = max)
    Text(text, color = color, fontSize = (h.value * 0.39f).sp, fontWeight = FontWeight.SemiBold.island, maxLines = 1,
        overflow = if (fit == null) TextOverflow.Ellipsis else TextOverflow.Clip,
        onTextLayout = fit?.onTextLayout ?: {},
        modifier = if (fit == null) width else width.marqueeFade(fit).basicMarquee(iterations = Int.MAX_VALUE))
}

/**
 * Событие как на iPhone. Широкое — остров разворачивается почти на всю ширину экрана:
 * слева значок и подпись, справа состояние, батарейка или кольцо. Пилюля — короткое
 * переключение (режим звука), значок качается. Сообщение — аватар, имя и текст.
 */
@Composable
private fun NoticeCompact(n: Notice, s: IslandSettings, wideWidth: Dp, belowStatusBar: Boolean) {
    val requestedDetail by IslandBus.messageDetail.collectAsState()
    val preview = LocalIslandPreview.current
    val detail = requestedDetail && !preview
    when {
        n.message != null && detail -> MessageCard(n, n.message, s, wideWidth, detail = true, preview = preview, belowStatusBar = belowStatusBar)
        n.style == NoticeStyle.MESSAGE && n.message != null && s.messageStyle == MessageStyle.ICON -> MessageIcon(n.message, s)
        n.style == NoticeStyle.MESSAGE && n.message != null && s.messageStyle == MessageStyle.PILL -> MessagePill(n, n.message, s, wideWidth)
        n.style == NoticeStyle.MESSAGE && n.message != null -> MessageCard(n, n.message, s, wideWidth, preview = preview, belowStatusBar = belowStatusBar)
        n.earbuds != null -> EarbudBanner(n, n.earbuds, s, wideWidth)
        n.style == NoticeStyle.PAY_DONE -> PayDone(n, s, wideWidth)
        n.style == NoticeStyle.LIVE && n.live != null -> LiveBanner(n, n.live, s, wideWidth)
        n.style == NoticeStyle.ALARM && n.alarm != null -> AlarmBanner(n, n.alarm, s, wideWidth)
        n.style == NoticeStyle.EGG -> EggBanner(n, s)
        n.style == NoticeStyle.SENT -> SentBanner(n, s, wideWidth)
        n.style == NoticeStyle.UPDATE -> UpdateCard(n, s, wideWidth)
        n.style == NoticeStyle.PILL || n.title.isBlank() && n.state == null -> PillNotice(n, s)
        else -> WideNotice(n, s, wideWidth)
    }
}

@Composable
private fun EarbudBanner(n: Notice, levels: com.akira.island.service.EarbudLevels, s: IslandSettings, width: Dp) {
    val h = noticeHeight(s)
    Row(Modifier.width(width).height(h).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Icon(n.icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(6.dp))
            FitText("L ${levels.left}%  R ${levels.right}%", Color.White, 15.sp, 10.sp, FontWeight.SemiBold.island,
                Modifier.weight(1f), style = Digits)
        }
        Spacer(Modifier.width(compactGap(s)))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            levels.case?.let { value ->
                val color = if (value <= 15) Tints.Red else Tints.Green
                FitText(tr("Кейс ", "Case ") + value + "%", color, 15.sp, 10.sp, FontWeight.SemiBold.island,
                    Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(6.dp))
                ProgressRing(value / 100f, color, Modifier.size(20.dp), stroke = 2.5.dp)
            } ?: FitText(n.title, Color.White, 15.sp, 10.sp, FontWeight.SemiBold.island)
        }
    }
}

@Composable
private fun WideNotice(n: Notice, s: IslandSettings, wideWidth: Dp) {
    val animate = !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT
    val level = n.ring ?: n.battery?.let { it / 100f } ?: 0f
    // Keep an updated battery reading continuous while the same device is still visible.
    val pop = remember(n.icon, animate) { Animatable(if (animate) .76f else 1f) }
    val fill = remember(n.icon, n.title, animate) { Animatable(if (animate) 0f else level) }
    LaunchedEffect(pop) {
        if (animate) pop.animateTo(1f, spring(dampingRatio = .78f, stiffness = 520f))
    }
    LaunchedEffect(fill, level) {
        if (animate) fill.animateTo(level, tween(340, easing = FastOutSlowInEasing))
    }
    val height = noticeHeight(s)
    // Как в ролике: слева значок и что случилось, справа — значение цветом события и батарейка или кольцо.
    // У наушников с известным зарядом значение — проценты, иначе — подпись («Подключено»)
    val value = when {
        n.ring != null -> "${(n.ring * 100).toInt()}%"
        else -> n.state ?: n.caption
    }
    Row(
        Modifier.width(wideWidth).height(height).padding(horizontal = height * 0.32f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Icon(n.icon, null, tint = n.tint, modifier = Modifier.size(height * .40f).graphicsLayer { scaleX = pop.value; scaleY = pop.value })
            Spacer(Modifier.width(9.dp))
            // «Не беспокоить», «Режим полёта» не влезают до камеры — шрифт чуть меньше, а не многоточие
            FitText(n.title, Color.White, 17.sp, 13.sp, FontWeight.SemiBold.island, Modifier.weight(1f, fill = false))
        }
        Spacer(Modifier.width(compactGap(s)))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically) {
            if (value != null) {
                FitText(value, n.tint, if (value.length <= 5) 17.sp else 16.sp, 12.sp, FontWeight.SemiBold.island,
                    Modifier.weight(1f, fill = false), style = Digits)
            }
            if (n.battery != null) {
                Spacer(Modifier.width(8.dp))
                BatteryGlyph(if (animate) (fill.value * 100).roundToInt() else n.battery, n.tint, Modifier.size(29.dp, 14.dp))
            }
            if (n.ring != null) {
                Spacer(Modifier.width(8.dp))
                ProgressRing(if (animate) fill.value else n.ring, n.tint, Modifier.size(21.dp), stroke = 2.5.dp)
            }
        }
    }
}

/** Пилюля режима звука: значок слева качается, как колокольчик на iPhone, состояние справа. */
@Composable
private fun PillNotice(n: Notice, s: IslandSettings) {
    val h = activeHeight(s)
    val swing = remember(n.id) { Animatable(0f) }
    val shake = n.state != null && !s.reduceEffects && s.fxShake && s.expandStyle != ExpandStyle.INSTANT
    LaunchedEffect(n.id, shake) {
        if (!shake) {
            swing.snapTo(0f)
            return@LaunchedEffect
        }
        // Затухающее покачивание: 22° → -16° → 12° → … → 0
        var amp = 22f
        repeat(6) {
            swing.animateTo(amp, tween(70))
            amp = -amp * 0.75f
        }
        swing.animateTo(0f, spring(dampingRatio = 0.5f))
    }
    CompactRow(s, h, compactGap(s), h * 2.4f,
        left = {
            Icon(
                n.icon, null, tint = n.tint,
                modifier = Modifier.size(h * 0.5f).graphicsLayer {
                    rotationZ = swing.value
                    transformOrigin = TransformOrigin(0.5f, 0.1f)
                },
            )
        },
        right = {
            if (n.state != null) {
                FitText(n.state, n.tint, 17.sp, 11.sp, FontWeight.SemiBold.island, Modifier)
            }
        },
        // Как в ролике: подпись в полный размер, пилюля для неё чуть шире
        shrink = false,
    )
}

/**
 * Смахнуть уведомление вниз — как лист iOS: тянем карточку вниз, и она уходит. Работает поверх прокрутки —
 * перехватывает движение только от самого верха списка, чтобы чтение длинного сообщения не путалось
 * с удалением. На отпускании за порогом вызывается [onDismiss], иначе карточка возвращается на место.
 */
@Composable
private fun Modifier.swipeDownToDismiss(
    delivery: Long,
    scroll: ScrollState?,
    enabled: Boolean,
    onDismiss: () -> Unit,
): Modifier {
    if (!enabled) return this
    val offset = remember(delivery) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val maxPull = with(density) { 180.dp.toPx() }
    val threshold = with(density) { 96.dp.toPx() }
    return this
        .graphicsLayer { translationY = offset.value }
        .nestedScroll(remember(delivery, scroll, maxPull) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    // An upward drag scrolls the text. Only consume an existing pull first.
                    if (source != NestedScrollSource.UserInput || available.y >= 0f || offset.value <= 0f) return Offset.Zero
                    val delta = maxOf(available.y, -offset.value)
                    scope.launch { offset.snapTo((offset.value + delta).coerceAtLeast(0f)) }
                    return Offset(0f, delta)
                }
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (source != NestedScrollSource.UserInput || available.y <= 0f || (scroll?.value ?: 0) > 0 ||
                        consumed.y != 0f) return Offset.Zero
                    scope.launch { offset.snapTo((offset.value + available.y).coerceAtMost(maxPull)) }
                    return Offset(0f, available.y)
                }
            }
        })
        .pointerInput(enabled, delivery, threshold) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var down = true
                while (down) {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                    down = event.changes.any { it.pressed }
                }
                if (offset.value >= threshold) onDismiss()
                if (offset.value > 0f) {
                    scope.launch { offset.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 500f)) }
                }
            }
        }
}

/**
 * Уведомление приложения — как развёрнутый остров iPhone, но по меркам всплывающего уведомления Android:
 * та же ширина (по 16 dp от краёв), аватар 40 dp, имя 15 sp, текст 14 sp, кнопки 14 sp. Сверху, по бокам
 * от камеры, — значок и название приложения и «сейчас»; само уведомление начинается под строкой
 * состояния, там же, где системное. Ниже — кнопки из уведомления («Ответить», «Пометить прочитанным»).
 * Все размеры в sp растут вместе с размером шрифта Android, ширина и отступы — с настройками острова.
 */
@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
internal fun MessageCard(n: Notice, m: AppMessage, s: IslandSettings, wideWidth: Dp, detail: Boolean = false, preview: Boolean = false, belowStatusBar: Boolean = false) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val iconSize = if (wideWidth < 300.dp) 36.dp else 42.dp
    val reply by IslandBus.reply.collectAsState()
    val locked by IslandBus.locked.collectAsState()
    // На заблокированном телефоне — как в шторке: без кнопок, а скрытые уведомления без имени и текста
    val hidden = locked && m.sensitive
    val iconPosition = s.notificationIconPosition
    val showIcon = s.messageIconMode != MessageIconMode.NONE
    val iconMessage = if (hidden || s.messageIconMode == MessageIconMode.APP) m.copy(avatar = null) else m
    val replyAction = reply?.takeIf { it.noticeId == n.id && !locked && s.msgActions }?.action
    LaunchedEffect(s.msgActions, n.id, preview) {
        if (!preview && !s.msgActions) {
            val current = IslandBus.reply.value
            if (current?.noticeId == n.id) IslandBus.reply.compareAndSet(current, null)
        }
    }
    val accent = rememberAccent(s, m.accent)
    var historyOpen by remember(n.id, detail) { mutableStateOf(detail) }
    val hasHistory = m.history.size > 1
    val showHistory = hasHistory && historyOpen && !hidden
    val earlier = remember(m.history, m.text) { m.earlierMessages() }
    val historyDuration = if (s.expandStyle == ExpandStyle.INSTANT) 0 else (animDurationMs(s) * 2 / 3).coerceIn(140, 340)
    val dim = Color.White.copy(alpha = 0.55f)
    val scrollState = remember(n.deliveryId) { ScrollState(0) }
    val dismissible = detail && !locked && !preview && m.clearable && reply == null
    fun dismissCurrent() {
        if (IslandBus.notice.value?.deliveryId == n.deliveryId && IslandBus.reply.value == null &&
            !IslandBus.locked.value && !IslandBus.keyguard.value) NotifListener.dismiss(m.key)
    }

    // Пока отвечают или листают переписку, плашка не уходит по таймеру
    val automatic = detail && !preview && IslandBus.automaticMessage.collectAsState().value == n.id
    val hold = replyAction != null || !automatic && (detail || showHistory)
    // A scrollable conversation can take the down event before the outer pill.
    // Handle the selected open action inside the scroll container. Nested controls
    // (message count, reply, dismiss) retain first refusal on their own touches.
    val holdHaptic = rememberHaptic(HapticKind.HOLD)
    val openBody = if (preview || locked || reply != null || s.tapAction != TapAction.OPEN_APP) Modifier
        else Modifier.pointerInput(n.deliveryId, s.tapAction, s.doubleTapAction, s.longPressAction) {
            detectTapGestures(
                onTap = { haptic(); handleMessageTap(context, n, TapAction.OPEN_APP) },
                onLongPress = if (s.longPressAction == TapAction.NOTHING) null else { _ ->
                    holdHaptic()
                    handleMessageTap(context, n, s.longPressAction)
                },
                onDoubleTap = if (s.doubleTapAction == TapAction.NOTHING) null else { _ ->
                    haptic()
                    handleMessageTap(context, n, s.doubleTapAction)
                },
            )
        }
    SideEffect {
        if (!preview && IslandBus.notice.value?.id == n.id) IslandBus.noticeHold.value = hold
    }
    DisposableEffect(n.id, preview) {
        onDispose {
            if (!preview && IslandBus.notice.value?.id == n.id) IslandBus.noticeHold.value = false
        }
    }
    // Плашка ушла — ввод закрывается, окну возвращается «неактивный» режим
    DisposableEffect(n.id) {
        onDispose { if (!preview && IslandBus.reply.value?.noticeId == n.id) IslandBus.reply.value = null }
    }

    Column(
        Modifier
            .claimMessageOnTouch(n, automatic)
            .swipeDownToDismiss(
                delivery = n.deliveryId,
                scroll = if (detail) scrollState else null,
                enabled = detail && dismissible,
                onDismiss = {
                    // Pulling down in a conversation must never clear Android's notification.
                    if (swipeNotice(n, s.copy(swipeDismissSystem = false))) haptic()
                },
            )
            // Grouped messages take their height from the history transition itself.
            .then(if (hasHistory) Modifier else Modifier.animateContentSize(islandSpec(s)))
            .width(wideWidth)
            .heightIn(max = s.expandedMaxHeight.dp)
            .then(if (detail || hasHistory) Modifier.verticalScroll(scrollState, enabled = detail || scrollState.maxValue > 0) else Modifier)
            .padding(bottom = 12.dp),
    ) {
        // Шапка на уровне камеры: слева приложение, справа время — как боковые части острова iPhone
        Row(
            Modifier.fillMaxWidth().height(s.heightDp.dp).padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).then(
                    if (locked || preview || reply != null || s.tapAction == TapAction.NOTHING) Modifier
                    else Modifier.clickable(onClickLabel = if (detail && s.tapAction == TapAction.EXPAND)
                        TapAction.OPEN_APP.title else s.tapAction.title) {
                        handleMessageTap(context, n, s.tapAction)
                    }
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (m.appIcon != null && s.messageIconMode != MessageIconMode.NONE) {
                    Image(forShape(m.appIcon, s.notificationShape), null, Modifier.size(15.dp).clip(notificationShape(s.notificationShape)))
                    Spacer(Modifier.width(6.dp))
                }
                Text(m.appName, color = dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!belowStatusBar) Spacer(Modifier.width(compactGap(s)))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text(tr("сейчас", "now"), color = dim, fontSize = 12.sp, maxLines = 1, softWrap = false)
                Spacer(Modifier.width(4.dp))
                if (s.messageIconMode != MessageIconMode.NONE) Icon(Ios.bell, null, tint = dim, modifier = Modifier.size(12.dp))
                // Кнопка смахнуть/закрыть уведомление — сразу в шапке, чтобы длинное сообщение не заслоняло экран
                if (detail && dismissible) {
                    Spacer(Modifier.width(8.dp))
                    RoundButton(Ios.close, size = minOf(30.dp, s.heightDp.dp), iconScale = 0.5f, bg = Color.White.copy(alpha = 0.12f), label = TapAction.DISMISS_NOTIFICATION.title) {
                        dismissCurrent()
                    }
                }
            }
        }
        Spacer(Modifier.height(if (belowStatusBar) 4.dp else (messageTop(s) - s.heightDp.dp).coerceAtLeast(4.dp)))
        // Ниже шапки — крупнее или мельче по «Размеру содержимого»; шапка у камеры остаётся как есть
        Scaled(s.contentScale) {
            Column {
                if (showIcon && iconPosition == MessageIconPosition.CENTER) {
                    Box(Modifier.fillMaxWidth().padding(bottom = 10.dp), contentAlignment = Alignment.Center) {
                        NotifIcon(iconMessage, n, iconSize, Color(s.color), s.notificationShape)
                    }
                }
                Row(Modifier.then(openBody).padding(horizontal = 20.dp), verticalAlignment = Alignment.Top) {
                    if (showIcon && iconPosition == MessageIconPosition.LEFT) {
                        NotifIcon(iconMessage, n, iconSize, Color(s.color), s.notificationShape)
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (hidden) m.appName else n.title, color = Color.White, fontSize = 16.sp, lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold.island, maxLines = if (detail) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                            )
                            if (hasHistory && !hidden) {
                                Spacer(Modifier.width(8.dp))
                                CountPill(m.history.size, historyOpen, accent, historyDuration) {
                                    haptic()
                                    historyOpen = !historyOpen
                                    if (!preview && IslandBus.notice.value?.id == n.id) {
                                        IslandBus.noticeHold.value = historyOpen || replyAction != null || detail
                                    }
                                }
                            }
                        }
                        if (hidden) {
                            Text(tr("Содержимое скрыто", "Content hidden"), color = dim, fontSize = 14.sp, lineHeight = 19.sp, maxLines = 1)
                        } else {
                            if (hasHistory) MessageHistory(earlier, showHistory, detail, historyDuration)
                            val latest = m.text.ifEmpty { if (hasHistory) m.history.last() else "" }
                            if (latest.isNotEmpty()) Text(
                                latest, color = Color.White.copy(alpha = 0.88f), fontSize = 15.sp, lineHeight = 20.sp,
                                maxLines = if (detail) Int.MAX_VALUE else s.msgLines.coerceIn(1, 8), overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (showIcon && iconPosition == MessageIconPosition.RIGHT) {
                        Spacer(Modifier.width(12.dp))
                        NotifIcon(iconMessage, n, iconSize, Color(s.color), s.notificationShape)
                    }
                }
                if (replyAction != null) {
                    // Строка ответа стоит под текстом, как кнопки, — на одной линии с ним
                    Box(Modifier.padding(start = 16.dp + (if (showIcon && iconPosition == MessageIconPosition.LEFT) iconSize + 12.dp else 0.dp), end = 16.dp)) {
                        ReplyField(replyAction, accent) { text ->
                            if (text.isBlank()) return@ReplyField
                            if (Controls.sendReply(context, replyAction, text)) {
                                IslandBus.reply.value = null
                                IslandBus.notice.value = null
                                // Как в ролике: на миг «Отправлено» с галочкой и кому
                                IslandBus.post(
                                    Notice(
                                        title = tr("Отправлено", "Sent"),
                                        state = n.title,
                                        icon = n.icon,
                                        tint = accent,
                                        style = NoticeStyle.SENT,
                                        extraMs = -SettingsRepo.current.noticeDurationMs / 2L,
                                    ),
                                )
                            } else {
                                // Поле остаётся открытым с текстом — можно попробовать ещё раз или ответить в приложении
                                Toast.makeText(context, tr("Не удалось отправить ответ", "Couldn't send the reply"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                } else if (preview && s.msgActions) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        TextAction(tr("Ответить", "Reply"), accent) {}
                        TextAction(tr("Пометить прочитанным", "Mark as read"), accent) {}
                    }
                } else if (s.msgActions && m.actions.isNotEmpty() && !locked) {
                    // Полные подписи; при крупном шрифте следующая кнопка переходит на новую строку.
                    FlowRow(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        m.actions.forEach { a ->
                            TextAction(a.title, accent, size = 14.sp) {
                                if (a.isReply) {
                                    IslandBus.reply.value = ReplyState(n.id, a)
                                } else {
                                    Controls.send(context, a.intent)
                                    IslandBus.notice.value = null
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageHistory(lines: List<String>, visible: Boolean, detail: Boolean, durationMs: Int) {
    AnimatedVisibility(
        visible = visible,
        enter = if (durationMs == 0) EnterTransition.None else
            expandVertically(tween(durationMs, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) + fadeIn(tween(durationMs * 2 / 3)),
        exit = if (durationMs == 0) ExitTransition.None else
            shrinkVertically(tween(durationMs, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) + fadeOut(tween(durationMs * 2 / 3)),
        label = "message history",
    ) {
        Column {
            for (line in lines) Text(line, color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp, lineHeight = 19.sp,
                maxLines = if (detail) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 2.dp))
        }
    }
}

/**
 * Уведомление пилюлей («Вид уведомлений → Пилюля»): у камеры слева аватар и кто пишет, справа приложение,
 * под ними текст с выбранным ограничением строк. Занимает меньше места, чем карточка; нажатие раскрывает сообщение внутри острова.
 */
@Composable
private fun MessagePill(n: Notice, m: AppMessage, s: IslandSettings, wideWidth: Dp) {
    val locked by IslandBus.locked.collectAsState()
    val hidden = locked && m.sensitive
    val iconPosition = s.notificationIconPosition
    val showIcon = s.messageIconMode != MessageIconMode.NONE
    val dim = Color.White.copy(alpha = 0.6f)
    Column(Modifier.width(wideWidth).padding(bottom = 10.dp)) {
        Row(
            Modifier.fillMaxWidth().height(s.heightDp.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                val face = if (hidden || s.messageIconMode == MessageIconMode.APP) m.appIcon else m.avatar ?: m.appIcon
                if (face != null && showIcon && iconPosition == MessageIconPosition.LEFT) {
                    Image(if (face === m.avatar) face else forShape(face, s.notificationShape), null, Modifier.size(20.dp).clip(if (face === m.avatar) CircleShape else notificationShape(s.notificationShape)), contentScale = if (face === m.avatar) ContentScale.Crop else ContentScale.Fit)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    if (hidden) m.appName else n.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold.island,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(compactGap(s)))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text(m.appName, color = dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false))
                if (showIcon && iconPosition == MessageIconPosition.RIGHT) {
                    val icon = if (hidden || s.messageIconMode == MessageIconMode.APP) m.appIcon else m.avatar ?: m.appIcon
                    if (icon != null) {
                        Spacer(Modifier.width(5.dp))
                        Image(forShape(icon, s.notificationShape), null, Modifier.size(18.dp).clip(if (icon === m.avatar) CircleShape else notificationShape(s.notificationShape)))
                    }
                }
            }
        }
        Scaled(s.contentScale) {
            Column {
                if (showIcon && iconPosition == MessageIconPosition.CENTER) {
                    Box(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
                        NotifIcon(if (hidden || s.messageIconMode == MessageIconMode.APP) m.copy(avatar = null) else m,
                            n, 24.dp, Color(s.color), s.notificationShape)
                    }
                }
                Text(
                    if (hidden) tr("Содержимое скрыто", "Content hidden") else m.text.ifEmpty { m.appName },
                    color = Color.White.copy(alpha = 0.88f), fontSize = 14.sp, lineHeight = 18.sp, maxLines = s.msgLines.coerceIn(1, 6),
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp),
                )
            }
        }
    }
}

/** Значки приложений внахлёст, новое — сверху и слева; у каждого ободок цвета острова. */
@Composable
private fun AppStack(items: List<InboxItem>, size: Dp, ring: Color, shape: String) {
    val apps = items.asReversed().distinctBy { it.pkg }.take(3)
    val step = size * 0.55f
    Box(Modifier.size(width = size + step * (apps.size - 1).coerceAtLeast(0), height = size)) {
        for (k in apps.indices.reversed()) {
            val icon = apps[k].appIcon?.let { forShape(it, shape) }
            Box(
                Modifier.offset(x = step * k).size(size).clip(notificationShape(shape)).background(ring).padding(1.5.dp).clip(notificationShape(shape)),
                contentAlignment = Alignment.Center,
            ) {
                if (icon != null) {
                    Image(icon, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Icon(Ios.chatbubble, null, tint = Tints.Blue, modifier = Modifier.fillMaxSize().padding(3.dp))
                }
            }
        }
    }
}

@Composable
fun messageWidth(s: IslandSettings): Dp = expandedWidth(LocalConfiguration.current.screenWidthDp.dp, s)

/**
 * Откуда в плашке начинается само уведомление: под строкой состояния, на той же высоте, что у системного
 * уведомления, — с учётом того, на сколько остров опущен в настройках. Не выше шапки у камеры.
 */
@Composable
fun messageTop(s: IslandSettings): Dp {
    val status = statusBarHeight()
    return maxOf(s.heightDp.dp + 6.dp, status + 24.dp - s.topOffsetDp.dp)
}

/** Высота строки состояния — из ресурсов системы: окну острова отступы строки состояния не приходят. */
@Composable
internal fun statusBarHeight(): Dp {
    val res = LocalContext.current.resources
    val density = LocalDensity.current
    return remember(res, density) {
        @Suppress("DiscouragedApi", "InternalInsetResource")
        val id = res.getIdentifier("status_bar_height", "dimen", "android")
        if (id > 0) with(density) { res.getDimensionPixelSize(id).toDp() } else 24.dp
    }
}

/** Notification history may already include the latest line, with or without a sender prefix. */
internal fun AppMessage.earlierMessages(): List<String> {
    val last = history.lastOrNull() ?: return emptyList()
    return if (text.isEmpty() || last == text || last.endsWith(": " + text)) history.dropLast(1) else history
}

internal fun notificationShape(name: String): androidx.compose.ui.graphics.Shape = when (name) {
    "square" -> IslandAppIconShape
    "original" -> androidx.compose.ui.graphics.RectangleShape
    else -> CircleShape
}

/** Круглый аватар (или значок приложения) со значком приложения в углу. */
@Composable
internal fun NotifIcon(m: AppMessage, n: Notice, size: Dp, ring: Color, shape: String) {
    Box(Modifier.size(size + 4.dp).semantics { contentDescription = tr("Значок уведомления", "Notification icon") }) {
        val big = m.avatar ?: m.appIcon
        if (big != null) {
            Image(if (m.avatar != null) big else forShape(big, shape), null, Modifier.size(size).clip(if (m.avatar != null) CircleShape else notificationShape(shape)), contentScale = if (m.avatar != null) ContentScale.Crop else ContentScale.Fit)
        } else {
            Box(Modifier.size(size).clip(notificationShape(shape)).background(Color(0xFF2C2C2E)), contentAlignment = Alignment.Center) {
                Icon(n.icon, null, tint = Color.White, modifier = Modifier.size(size * 0.5f))
            }
        }
        if (m.avatar != null && m.appIcon != null) {
            Image(
                forShape(m.appIcon, shape), null,
                Modifier.align(Alignment.BottomEnd).size(size * 0.44f).clip(notificationShape(shape)).background(ring).padding(2.dp).clip(notificationShape(shape)),
            )
        }
    }
}

/** Счётчик непрочитанных со стрелкой: нажатие раскрывает всю переписку. */
@Composable
private fun CountPill(count: Int, open: Boolean, accent: Color, durationMs: Int, onClick: () -> Unit) {
    val ink = onAccent(accent)
    val rotation by animateFloatAsState(if (open) 180f else 0f,
        if (durationMs == 0) snap() else tween(durationMs, easing = FastOutSlowInEasing), label = "chevron")
    val label = if (open) tr("Свернуть", "Collapse") else tr("Раскрыть", "Expand")
    Row(
        Modifier.height(24.dp).clip(CircleShape).background(accent)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick).padding(start = 9.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$count", color = ink, fontSize = 13.sp, style = Digits, maxLines = 1, customizable = false)
        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = ink, modifier = Modifier.size(17.dp).graphicsLayer { rotationZ = rotation })
    }
}

/** Кнопка под текстом: просто жирная подпись цвета [accent], чуть тускнеет под пальцем. */
@Composable
private fun TextAction(title: String, accent: Color, modifier: Modifier = Modifier, size: TextUnit = 16.sp, onClick: () -> Unit) {
    val haptic = rememberHaptic()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(interaction, indication = null) {
                haptic()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title, color = accent.copy(alpha = if (pressed) 0.55f else 1f), fontSize = size, fontWeight = FontWeight.SemiBold.island,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Строка ответа как в ролике и в быстром ответе iOS: поле со скруглением, а справа от него — круглая
 * кнопка со стрелкой вверх цвета [accent]. Окну острова на это время выдаётся фокус (см. IslandService),
 * поэтому клавиатура покажется.
 */
@Composable
private fun ReplyField(action: MsgAction, accent: Color, onSend: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        // Окно получает фокус не сразу, поэтому просим клавиатуру несколько раз
        repeat(3) {
            delay(180)
            runCatching { focus.requestFocus() }
            keyboard?.show()
        }
    }
    val ready = text.isNotBlank()
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .weight(1f)
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.1f))
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 15.sp, fontFamily = IslandType.family),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend(text) }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (text.isEmpty()) {
                            Text("${action.title.ifBlank { "Ответ" }}…", color = Tints.Gray, fontSize = 15.sp, maxLines = 1)
                        }
                        inner()
                    }
                },
            )
        }
        Spacer(Modifier.width(8.dp))
        RoundButton(
            Ios.arrowUp, size = 40.dp,
            bg = if (ready) accent else accent.copy(alpha = 0.35f), fg = onAccent(accent), iconScale = 0.5f,
        ) { onSend(text) }
    }
}

/**
 * Оплата, как Apple Pay и как в ролике: слева знак бесконтактной оплаты, дуги которого загораются
 * по очереди, и «Оплата»; справа «К терминалу» и значок банка. Посередине — место под камеру.
 */
@Composable
private fun PayReady(title: String, caption: String?, appIcon: ImageBitmap?, s: IslandSettings, wideWidth: Dp) {
    val height = noticeHeight(s)
    Row(
        Modifier.width(wideWidth).height(height).padding(horizontal = height * 0.29f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            ContactlessWaves(Tints.Lavender, !s.reduceEffects, Modifier.size(height * 0.42f))
            Spacer(Modifier.width(10.dp))
            Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold.island, maxLines = 1)
        }
        Spacer(Modifier.width(compactGap(s)))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (caption != null) {
                // «Hold near reader» длиннее «К терминалу» — чуть уменьшается, а не обрезается
                FitText(caption, Tints.Gray, 14.sp, 11.sp, FontWeight.Normal.island, Modifier.weight(1f, fill = false))
            }
            if (appIcon != null) {
                Spacer(Modifier.width(9.dp))
                Image(appIcon, null, Modifier.size(26.dp).clip(IslandAppIconShape))
            }
        }
    }
}

/** Оплата прошла: зелёный круг выпрыгивает, галочка прорисовывается, справа сумма — как «Готово» в Apple Pay. */
@Composable
private fun PayDone(n: Notice, s: IslandSettings, wideWidth: Dp) {
    val haptic = rememberHaptic()
    LaunchedEffect(n.id) { haptic() }
    val height = noticeHeight(s)
    Row(
        Modifier.width(wideWidth).height(height).padding(horizontal = height * 0.29f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            CheckBadge(n.tint, !s.reduceEffects, Modifier.size(height * 0.42f))
            Spacer(Modifier.width(10.dp))
            Text(n.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold.island, maxLines = 1)
        }
        Spacer(Modifier.width(compactGap(s)))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (n.state != null) {
                FitText(n.state, n.tint, 18.sp, 12.sp, FontWeight.SemiBold.island, style = Digits)
            }
        }
    }
}

/** Цвет «живой активности»: навигатор зелёный, такси жёлтое, доставка оранжевая. */
fun liveTint(kind: LiveKind): Color = when (kind) {
    LiveKind.NAV -> Tints.Green
    LiveKind.RIDE -> Tints.Yellow
    LiveKind.DELIVERY -> Tints.Orange
    LiveKind.FLIGHT -> Color(0xff70c8ff)
    LiveKind.GAME -> Color(0xff7be5b6)
    LiveKind.SHARE -> Color(0xff62acff)
}

/**
 * Главное из уведомления для узкой капсулы: расстояние до манёвра; у навигатора без расстояния —
 * время в пути, у такси и доставки — заголовок. Если показывать нечего, возвращает null.
 */
fun liveShort(l: LiveInfo): String? = l.distance
    ?: if (l.kind == LiveKind.NAV) {
        l.eta?.substringAfterLast(" · ")?.takeIf { it.isNotBlank() }
    } else {
        l.eta?.takeIf { it.isNotBlank() } ?: l.title.ifBlank { l.text }.take(18).takeIf { it.isNotBlank() }
    }

/** Источник может повторить расстояние или статус в заголовке и в тексте. */
internal fun LiveInfo.secondaryLine(): String? {
    val headline = distance ?: title
    fun distinct(value: String) = value.isNotBlank() && !value.trim().equals(headline.trim(), ignoreCase = true)
    return text.takeIf(::distinct) ?: title.takeIf(::distinct)
}

/** Значок «живой активности»: стрелка манёвра, если известно куда ехать, иначе картинка из уведомления или значок приложения. */
@Composable
fun LiveGlyph(l: LiveInfo, size: Dp, tint: Color) {
    when {
        l.followed != null -> FollowGlyph(l.followed, size, tint)
        l.turn != null -> TurnArrow(l.turn, tint, Modifier.size(size))
        l.art != null -> Image(l.art, null, Modifier.size(size).clip(CircleShape))
        else -> AppIcon(l.icon, size, when (l.kind) {
            LiveKind.RIDE -> Icons.Rounded.DirectionsCar
            LiveKind.DELIVERY -> Icons.Rounded.ShoppingBag
            else -> Ios.navigate
        }, tint)
    }
}

/** Навигатор, такси или доставка в капсуле: значок приложения у левого края, главное — у правого. */
@Composable
private fun LiveCompact(l: LiveInfo, s: IslandSettings) {
    if (l.followed != null) return FollowCompact(l.followed, s, liveTint(l.kind), l)
    val h = activeHeight(s)
    val tint = liveTint(l.kind)
    CompactRow(s, h, compactGap(s), sideMax(s) * 1.5f,
        left = { LiveGlyph(l, if (l.turn != null) h * 0.51f else h * 0.56f, tint) },
        right = {
            val short = liveShort(l)
            if (short != null) {
                Text(short, color = tint, fontSize = 17.sp, style = Digits.copy(fontWeight = FontWeight.Bold.island), maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            } else {
                GlowDot(tint, h * 0.22f, !s.reduceEffects)
            }
        },
    )
}

/**
 * Широкая плашка при запуске навигатора, такси или доставки — как у iPhone и в ролике: стрелка и расстояние
 * слева, улица и время прибытия справа; потом остров сжимается в капсулу.
 */
@Composable
private fun LiveBanner(n: Notice, l: LiveInfo, s: IslandSettings, wideWidth: Dp) {
    val height = noticeHeight(s)
    val tint = liveTint(l.kind)
    val pop = remember(n.id) { Animatable(if (s.reduceEffects) 1f else 0.3f) }
    LaunchedEffect(n.id) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 320f)) }
    Row(
        Modifier.width(wideWidth).height(height).padding(horizontal = height * 0.32f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.scale(pop.value)) { LiveGlyph(l, height * 0.39f, tint) }
            Spacer(Modifier.width(10.dp))
            Text(
                l.distance ?: l.title, color = Color.White, fontSize = if (l.distance != null) 19.sp else 16.sp,
                style = Digits.copy(fontWeight = FontWeight.Bold.island), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(compactGap(s)))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Center) {
            val detail = l.secondaryLine()
            if (detail != null) {
                Text(detail, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, lineHeight = 16.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
            }
            // На узкой плашке — коротко: «12:31 · 19 ч»; полностью — в раскрытом виде
            val arrive = trf("Прибытие в {0}", "Arrive {0}", "")
            val shortEta = l.eta?.removePrefix(arrive)?.removePrefix("Прибытие в ")?.removePrefix("Arrive ")?.split(" · ")?.take(2)
                ?.joinToString(" · ")
            if (shortEta != null && shortEta != detail && shortEta != (l.distance ?: l.title)) {
                Text(shortEta, color = tint, fontSize = 13.sp, style = Digits, maxLines = 1)
            }
        }
    }
}

/** Один и тот же контакт до и после ответа на звонок. */
@Composable
internal fun CallAvatar(c: CallInfo) {
    val background = remember { Brush.verticalGradient(listOf(Color(0xFFA3ACBA), Color(0xFF687789))) }
    Box(Modifier.size(50.dp).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
        if (c.avatar != null) {
            Image(c.avatar, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(c.name.take(1).uppercase(), color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Medium.island)
        }
    }
}

@Composable
private fun IncomingCall(c: CallInfo, s: IslandSettings, wideWidth: Dp) {
    val context = LocalContext.current
    // В уменьшенной карточке оставляем место имени и обеим кнопкам вызова.
    val narrow = wideWidth < 290.dp
    val buttonSize = if (narrow) 44.dp else 48.dp
    val breath = rememberInfiniteTransition(label = "answer")
    val wave = if (s.reduceEffects) null else breath.animateFloat(0f, 1f, infiniteRepeatable(tween(500, easing = LinearEasing)), label = "w")
    val pulse = Modifier.graphicsLayer {
        val k = wave?.let { 1f + 0.06f * kotlin.math.sin(it.value * 2 * Math.PI).toFloat().coerceAtLeast(0f) } ?: 1f
        scaleX = k
        scaleY = k
    }
    Row(
        Modifier.width(wideWidth).height(callHeight(s)).padding(horizontal = if (narrow) 14.dp else 17.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!narrow) {
            CallAvatar(c)
            Spacer(Modifier.width(11.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            FitText(tr("Входящий вызов", "Incoming call"), Color.White.copy(alpha = 0.6f), 13.sp, 11.sp,
                FontWeight.Medium.island, style = TextStyle(lineHeight = 16.sp))
            Text(c.name, color = Color.White, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold.island, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        RoundButton(Ios.call, size = buttonSize, bg = Tints.Red, iconScale = 0.55f, iconRotation = 135f) {
            Controls.endCall(context, c)
        }
        Spacer(Modifier.width(if (narrow) 8.dp else 11.dp))
        RoundButton(Ios.call, pulse, size = buttonSize, bg = Tints.Green, iconScale = 0.55f) {
            Controls.answerCall(context, c)
        }
    }
}


/** Small notification indicator: text stays hidden until the user opens the card. */
@Composable
private fun MessageIcon(m: AppMessage, s: IslandSettings) {
    val h = activeHeight(s)
    val inbox by IslandBus.inbox.collectAsState()
    val count = if (LocalIslandPreview.current) m.history.size.coerceAtLeast(1)
        else retainedNotificationCount(m.key, inbox.map { it.key })
    CompactRow(s, h, compactGap(s), sideMax(s),
        left = {
            if (s.messageIconMode != MessageIconMode.NONE) {
                val privateScreen = IslandBus.locked.collectAsState().value || IslandBus.keyguard.collectAsState().value
                val avatar = m.avatar.takeIf { !privateScreen && s.messageIconMode == MessageIconMode.DEFAULT }
                AppIcon(avatar ?: m.appIcon?.let { forShape(it, s.notificationShape) },
                    h * 0.55f, Ios.chatbubble, Tints.Blue,
                    shape = if (avatar != null) CircleShape else notificationShape(s.notificationShape))
            }
        },
        right = { Text(count.toString(), color = Color.White, fontSize = 15.sp, style = Digits,
            maxLines = 1, softWrap = false) },
    )
}
