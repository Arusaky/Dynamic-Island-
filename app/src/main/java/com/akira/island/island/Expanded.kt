@file:OptIn(ExperimentalFoundationApi::class)

package com.akira.island.island

import com.akira.island.service.NotificationIcons.forShape

import androidx.compose.ui.layout.onSizeChanged
import com.akira.island.data.VinylStyle
import com.akira.island.data.PlayerStyle
import androidx.compose.ui.platform.testTag

import android.content.Context
import android.media.AudioManager
import android.text.format.DateFormat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import com.akira.island.service.SPOTIFY_PACKAGE
import com.akira.island.service.NotifListener
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs
import kotlin.math.sin
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.HeartBroken
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.BatteryInfo
import com.akira.island.core.CallInfo
import com.akira.island.core.ChronoInfo
import com.akira.island.core.RecordingKind
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.Lang
import com.akira.island.core.LiveInfo
import com.akira.island.core.LiveKind
import com.akira.island.core.Lyrics
import com.akira.island.core.LyricsStatus
import com.akira.island.core.MediaInfo
import com.akira.island.core.PlayerAction
import com.akira.island.core.ProgressInfo
import com.akira.island.core.StopwatchState
import com.akira.island.core.Tints
import com.akira.island.core.TimerState
import com.akira.island.core.formatDuration
import com.akira.island.core.tr
import com.akira.island.core.trf
import com.akira.island.core.InboxItem
import com.akira.island.data.IslandSettings
import com.akira.island.service.Inbox
import com.akira.island.data.QuickAction
import com.akira.island.data.SettingsRepo
import com.akira.island.service.ClockApps
import com.akira.island.service.ClockControl
import com.akira.island.service.ClockScreenReader
import java.text.SimpleDateFormat
import java.util.Date

private val Dim = Color.White.copy(alpha = 0.55f)

@Composable
fun ExpandedContent(act: Act, s: IslandSettings, lyrics: Lyrics?, battery: BatteryInfo, width: Dp, sideCamera: Boolean = false) {
    IslandTextTheme(s) { ExpandedContentBody(act, s, lyrics, battery, width, sideCamera) }
}

@Composable
private fun ExpandedContentBody(act: Act, s: IslandSettings, lyrics: Lyrics?, battery: BatteryInfo, width: Dp, sideCamera: Boolean) {
    // Фонарик, как в iOS 18, — не широкая плашка, а высокая карточка с лучом
    if (act is Act.TorchA) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (s.activityQueue && LocalActivities.current.size > 1) {
                Box(Modifier.width(width).padding(top = cameraInset(s), start = 16.dp, end = 16.dp)) {
                    ActivityStrip(act, true)
                }
            }
            TorchCard(act.t, s)
        }
        return
    }
    val singleRow = act is Act.CallA || act is Act.StopwatchA ||
        (act is Act.TimerA && !act.t.ringing && act.t.name.isEmpty())
    val inset = if (s.activityQueue) 16.dp else 20.dp
    val top = when {
        sideCamera -> 16.dp
        s.activityQueue -> cameraInset(s)
        singleRow -> (cameraInset(s) - 13.dp).coerceAtLeast(17.dp)
        act is Act.MediaA -> (cameraInset(s) - 7.dp).coerceAtLeast(21.dp)
        else -> cameraInset(s)
    }
    val bottom = when {
        s.activityQueue -> 16.dp
        singleRow -> 17.dp
        act is Act.MediaA -> 10.dp
        else -> 20.dp
    }
    Box(Modifier.width(width).heightIn(max = s.expandedMaxHeight.dp)
        .padding(start = inset, end = inset, top = top, bottom = bottom)) {
        Column {
            val pair = LocalActivities.current.filter { it is Act.MediaA || it is Act.ChronoA && it.c.isRecording }
            val swap = pair.firstOrNull {
                act is Act.MediaA && it is Act.ChronoA || act is Act.ChronoA && act.c.isRecording && it is Act.MediaA
            }
            if (swap != null && (s.messageStyle == com.akira.island.data.MessageStyle.MILK || s.activityQueue) &&
                !IslandBus.keyguard.collectAsState().value && !IslandBus.locked.collectAsState().value &&
                !LocalIslandPreview.current && (!s.activityQueue || LocalActivities.current.size == 2)) {
                RecordingMediaSlot(swap, s)
            } else ActivityStrip(act, s.activityQueue)
            Scaled(s.contentScale) {
                ActivityBody(act, s, lyrics, battery)
            }
        }
    }
}

@Composable
private fun ActivityBody(act: Act, s: IslandSettings, lyrics: Lyrics?, battery: BatteryInfo) {
    when (act) {
        is Act.HotspotA -> HotspotDetails(act.status)
        is Act.MediaA -> MediaExpanded(act.m, s, lyrics, battery)
        is Act.TimerA -> TimerExpanded(act.t, s)
        is Act.StopwatchA -> StopwatchExpanded(act.w)
        is Act.TorchA -> Unit
        is Act.ChronoA -> ChronoExpanded(act.c, s)
        is Act.ProgressA -> ProgressExpanded(act.p, s)
        is Act.LiveA -> LiveExpanded(act.l, s.reduceEffects)
        is Act.CallA -> CallExpanded(act.c)
        is Act.AlarmA -> AlarmExpanded(act.a, s)
        is Act.InboxA -> InboxExpanded(act.items.ifEmpty { act.badges }, act.items.isEmpty(), s.notificationShape)
        // Зарядка раскрывается как пустой остров: часы, заряд и кнопки — зарядка не закрывает их собой
        else -> IdleExpanded(s, battery)
    }
}

/**
 * «История уведомлений» раскрытой: последние уведомления, новое сверху. Нажатие открывает уведомление,
 * «Очистить» убирает все. На заблокированном телефоне — как в шторке: скрытые без имени и текста.
 */
@Composable
private fun InboxExpanded(items: List<InboxItem>, badgesOnly: Boolean, shape: String) {
    val context = LocalContext.current
    val locked by IslandBus.locked.collectAsState()
    val now = rememberWallNow(30_000)
    val keyguard by IslandBus.keyguard.collectAsState()
    val restricted = locked || keyguard || LocalIslandPreview.current
    var selected by remember(restricted) { mutableStateOf<String?>(null) }
    val thread = items.firstOrNull { !restricted && it.key == selected && it.conversation.size > 1 }
    val scroll = rememberScrollState()
    if (thread != null) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PillButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, tr("Все", "All")) { selected = null }
                Spacer(Modifier.width(10.dp))
                Text(thread.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold.island,
                    modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(thread.conversation.size.toString(), color = Dim, fontSize = 13.sp)
            }
            Spacer(Modifier.height(8.dp))
            Column(Modifier.weight(1f, fill = false).fillMaxWidth()
                .verticalScroll(rememberScrollState(), reverseScrolling = true),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                thread.conversation.forEach { line ->
                    Text(line, color = Color.White, fontSize = 15.sp, lineHeight = 19.sp,
                        modifier = Modifier.clip(RoundedCornerShape(17.dp)).background(Color.White.copy(alpha = .12f))
                            .padding(horizontal = 12.dp, vertical = 7.dp))
                }
            }
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val narrow = maxWidth < 318.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        val clearWidth = maxWidth * .6f
        val clearLabel = if (badgesOnly) tr("Убрать из острова", "Clear island") else tr("Очистить историю", "Clear history")
        val clear = {
            Inbox.clearVisible(items)
            Controls.collapse()
        }
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FitText(tr("Уведомления", "Notifications"), Color.White, 17.sp, 13.sp, FontWeight.SemiBold.island,
                    Modifier.weight(1f))
                if (!restricted) {
                    Spacer(Modifier.width(6.dp))
                    if (narrow) RoundButton(Ios.close, size = 40.dp, label = clearLabel, onClick = clear)
                    else PillButton(Ios.close, clearLabel, Modifier.widthIn(max = clearWidth), onClick = clear)
                }
            }
            Spacer(Modifier.height(8.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(scroll)) {
                if (!restricted) {
                    val hint = when {
                        badgesOnly -> tr("Только значки. Для текста включите «Историю уведомлений» до получения сообщений.",
                            "Icons only. Turn on Notification history before messages arrive to see text.")
                        items.any { it.partialHistory } -> tr("Здесь видна часть сообщений. Нажмите на строку, чтобы открыть приложение.",
                            "Only some messages are available here. Tap a row to open the app.")
                        items.any { it.conversation.size > 1 } -> tr("Нажмите на число, чтобы прочитать сообщения.",
                            "Tap a count to read the messages.")
                        else -> null
                    }
                    if (hint != null) Text(hint, color = Dim, fontSize = 12.sp, lineHeight = 16.sp,
                        modifier = Modifier.padding(bottom = 5.dp))
                }
                items.asReversed().forEach { item ->
                    val hidden = (locked || keyguard) && item.sensitive
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !restricted) {
                                if (Controls.openNotificationTarget(context, item.intent, item.pkg)) {
                                    Inbox.clearVisible(listOf(item))
                                    Controls.collapse()
                                }
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val face = if (hidden) item.appIcon else item.avatar ?: item.appIcon
                        if (face != null) {
                            Image(if (face === item.avatar) face else forShape(face, shape), null, Modifier.size(38.dp).clip(if (face === item.avatar) CircleShape else notificationShape(shape)),
                                contentScale = if (face === item.avatar) ContentScale.Crop else ContentScale.Fit)
                        } else {
                            Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF2C2C2E)), contentAlignment = Alignment.Center) {
                                Icon(Ios.chatbubble, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (hidden) item.appName else item.title, color = Color.White, fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold.island, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (!narrow || restricted || item.conversation.size < 2) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(ago(now - item.time), color = Dim, fontSize = 12.sp, maxLines = 1)
                                }
                            }
                            val text = if (hidden) tr("Содержимое скрыто", "Content hidden") else item.text
                            if (text.isNotEmpty()) {
                                Text(text, color = Dim, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (!restricted && item.conversation.size > 1) {
                            PillButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, item.conversation.size.toString(), compact = narrow) { selected = item.key }
                        }
                        if (!restricted && item.clearable) {
                            RoundButton(Ios.close, size = 32.dp, iconScale = 0.45f) { NotifListener.dismiss(item.key) }
                        }
                    }
                }
            }
        }
    }
}

/** «сейчас», «5 мин», «2 ч». */
private fun ago(ms: Long): String {
    val min = ms / 60_000
    return when {
        min < 1 -> tr("сейчас", "now")
        min < 60 -> trf("{0} мин", "{0} min", min)
        else -> trf("{0} ч", "{0} h", min / 60)
    }
}

/**
 * Плеер — как в ролике: обложка 60, название 18 и исполнитель, справа волна; строка текста песни
 * заливается белым по мере пения; время по краям тонкой полосы и три кнопки посередине.
 */
@Composable
private fun MediaExpanded(m: MediaInfo, s: IslandSettings, lyrics: Lyrics?, battery: BatteryInfo) {
    val context = LocalContext.current
    val restricted = LocalIslandPreview.current || IslandBus.locked.collectAsState().value ||
        IslandBus.keyguard.collectAsState().value
    var tools by remember(m.instance, restricted) { mutableStateOf(false) }
    if (tools) {
        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PillButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, tr("Плеер", "Player")) { tools = false }
                Spacer(Modifier.width(10.dp))
                Text(m.title, Modifier.weight(1f), color = Dim, fontSize = 14.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (m.canStop && m.sessionToken != null) {
                    Spacer(Modifier.width(6.dp))
                    RoundButton(Ios.stop, Modifier.testTag("stop-player"), size = 38.dp,
                        bg = Tints.Red.copy(alpha = .18f), fg = Tints.Red,
                        label = tr("Остановить воспроизведение", "Stop playback")) { Controls.stopPlayer(m) }
                }
            }
            Spacer(Modifier.height(8.dp))
            IdleExpanded(s, battery)
        }
        return
    }
    val secondaryText = if (s.playerGradient) Color.White.copy(alpha = 0.80f) else Tints.Gray
    Column {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val narrow = maxWidth < 260.dp
            Column {
                if (narrow && s.showPlayerBattery && battery.level in 0..100) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.End) {
                        PlayerBattery(battery, percentOnly = false)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayerArt(m, s, if (narrow) 44.dp else 52.dp, Modifier
                        .clickable(onClickLabel = tr("Открыть плеер", "Open player")) { Controls.openApp(context, m.pkg) })
                    Spacer(Modifier.width(if (narrow) 8.dp else 12.dp))
                    Column(Modifier.weight(1f)) {
                        val titleFit = rememberMarqueeOverflow(m.title)
                        Text(m.title, color = Color.White, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold.island, maxLines = 1,
                            onTextLayout = titleFit.onTextLayout, modifier = Modifier.marqueeFade(titleFit).basicMarquee(iterations = Int.MAX_VALUE))
                        if (m.artist.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(m.artist, color = secondaryText, fontSize = 15.sp, lineHeight = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.width(if (narrow) 6.dp else 10.dp))
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!narrow && s.showPlayerBattery && battery.level in 0..100) {
                            PlayerBattery(battery, percentOnly = false)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!restricted && m.sourceCount > 1 && m.sessionToken != null) {
                                RoundButton(Icons.Rounded.SwapHoriz, size = 32.dp, iconScale = .6f,
                                    label = tr("Сменить плеер", "Switch player")) {
                                    Controls.switchPlayer?.invoke(m.sessionToken)
                                }
                            } else if (!narrow || restricted) {
                                PlayerIndicator(m, s, Modifier.size(if (narrow) 20.dp else 30.dp, 24.dp))
                            }
                            if (!restricted) {
                                Spacer(Modifier.width(6.dp))
                                RoundButton(Icons.Rounded.MoreHoriz, size = 32.dp, iconScale = .64f,
                                    label = tr("Быстрые действия", "Quick actions")) { tools = true }
                            }
                        }
                    }
                }
            }
        }

        // Child controls get the first chance at taps. A miss in the transport row
        // or a disabled seek bar must not fall through to the card's collapse action.
        Column(Modifier.fillMaxWidth().pointerInput(Unit) { detectTapGestures(onTap = {}) }) {
            MediaTimeline(m, s, lyrics, secondaryText)
            MediaControls(m, s.playerGradient)
        }
    }
}

/** Only the lyric/timeline subtree ticks; artwork, title and playback controls stay outside it. */
@Composable
private fun MediaTimeline(m: MediaInfo, s: IslandSettings, lyrics: Lyrics?, secondaryText: Color) {
    val timedLyrics = s.lyricsEnabled && lyrics != null && lyrics.key == m.key && lyrics.lines.isNotEmpty()
    // Motion reduction should not quantize synchronized lyrics to whole seconds.
    val clock = rememberNowState(if (timedLyrics && lyrics?.synced == true) 80 else if (s.reduceEffects) 1_000 else 100,
        active = m.playing && m.hasPlaybackPosition && (m.durationMs > 0 || timedLyrics))
    MediaLyrics(m, s, lyrics, clock)
    if (m.durationMs > 0) androidx.compose.runtime.key(m.sessionToken, m.key) {
        MediaSeek(m, clock, secondaryText, s)
    }
}

@Composable
private fun MediaLyrics(m: MediaInfo, s: IslandSettings, lyrics: Lyrics?, clock: State<Long>) {
    val lines = lyrics?.takeIf { it.key == m.key && s.lyricsEnabled && it.lines.isNotEmpty() }
    val status = if (LocalGallery.current) m.key to LyricsStatus.MISSING else IslandBus.lyricsStatus.collectAsState().value
    if (lines != null) {
        Spacer(Modifier.height(14.dp))
        KaraokeLine(lines, m.positionAt(clock.value), s, m.playing, m.durationMs)
    } else if (s.lyricsEnabled && status?.first == m.key &&
        (!s.lyricsHideNotFound || status?.second == LyricsStatus.LOADING)) {
        Spacer(Modifier.height(12.dp))
        Text(if (status?.second == LyricsStatus.LOADING) tr("Ищу текст песни…", "Looking for lyrics…") else tr("Текст песни не найден", "No lyrics found"),
            color = Color.White.copy(alpha = 0.35f), fontSize = 13.sp)
    }
}

@Composable
private fun MediaSeek(m: MediaInfo, clock: State<Long>, secondaryText: Color, s: IslandSettings) {
    val waves = s.playerStyle == PlayerStyle.WAVES
    val waveTime = rememberFxClock(waves && m.playing && !s.reduceEffects)
    val pos = m.positionAt(rememberNow(1_000, active = m.playing))
    Spacer(Modifier.height(if (waves) 10.dp else 6.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(formatDuration(pos), color = secondaryText, fontSize = 12.sp, style = Digits.copy(fontWeight = FontWeight.Medium.island),
            maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = 34.dp))
        SeekBar(
            fraction = { m.positionAt(clock.value).toFloat() / m.durationMs },
            accessibleFraction = (pos.toFloat() / m.durationMs).coerceIn(0f, 1f),
            color = if (waves) androidx.compose.ui.graphics.lerp(m.accent, Color.White, 0.4f) else Color.White,
            enabled = com.akira.island.core.canSeekTrack(m.canSeek, s.preferMediaKeys, m.durationMs),
            waveTime = if (waves) waveTime else null,
            onSeek = { f -> Controls.seekTo((f * m.durationMs).toLong(), m.pkg, m.sessionToken) },
            modifier = Modifier.weight(1f),
        )
        Text(
            "−" + formatDuration(m.durationMs - pos),
            color = secondaryText, fontSize = 12.sp, style = Digits.copy(fontWeight = FontWeight.Medium.island), textAlign = TextAlign.End,
            maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = 38.dp),
        )
    }
}

/**
 * Кнопки плеера сразу под полосой. Отдельно от полосы и времени: те обновляются 10 раз в секунду,
 * а кнопки при этом не перерисовываются.
 */
@Composable
private fun MediaControls(media: MediaInfo, gradient: Boolean) {
    val context = LocalContext.current
    val pause = media.playing || media.loading
    val controlDim = if (gradient) Color.White.copy(alpha = 0.78f) else Dim
    val spotify = media.pkg == SPOTIFY_PACKAGE
    val spotifyLocked = spotify && IslandBus.locked.collectAsState().value
    val ratings: @Composable () -> Unit = {
        media.like?.takeUnless { spotifyLocked }?.let { a ->
            RoundButton(if (a.on) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, size = 30.dp, bg = Color.Transparent,
                fg = if (a.on) Tints.Red else controlDim, iconScale = 0.66f,
                label = if (a.on) tr("Убрать отметку «Нравится»", "Unlike") else tr("Нравится", "Like")) {
                Controls.playerAction(context, a, media)
            }
        }
        if (spotify && !spotifyLocked && media.like == null) {
            RoundButton(Icons.Rounded.FavoriteBorder, size = 30.dp, bg = Color.Transparent, fg = controlDim,
                iconScale = 0.66f, label = tr("Открыть Spotify, чтобы сохранить трек", "Open Spotify to save the track")) {
                Controls.openSpotifyForSaving(context, media)
            }
        }
        media.dislike?.let { a ->
            RoundButton(Icons.Rounded.HeartBroken, size = 30.dp, bg = Color.Transparent, fg = controlDim, iconScale = 0.62f, label = tr("Не нравится", "Dislike")) {
                Controls.playerAction(context, a, media)
            }
        }
    }
    val output: @Composable () -> Unit = {
        RoundButton(Ios.airplay, size = 36.dp, bg = Color.Transparent, fg = controlDim,
            iconScale = 0.6f, label = tr("Вывод звука", "Audio output")) { Controls.openOutput(context) }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val narrow = maxWidth < 260.dp
        val transport: @Composable () -> Unit = {
            Row(horizontalArrangement = Arrangement.spacedBy(if (narrow) 8.dp else 18.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundButton(Ios.back, size = if (narrow) 36.dp else 44.dp,
                    bg = Color.Transparent, iconScale = 0.74f, label = tr("Предыдущий трек", "Previous track")) { Controls.prev(media.pkg, media.sessionToken) }
                RoundButton(if (pause) Ios.pause else Ios.play, size = if (narrow) 44.dp else 48.dp,
                    bg = Color.Transparent, iconScale = if (pause) 0.68f else 0.71f,
                    label = if (pause) tr("Приостановить", "Pause") else tr("Воспроизвести", "Play")) { Controls.playPause(media.pkg, media.sessionToken) }
                RoundButton(Ios.forward, size = if (narrow) 36.dp else 44.dp,
                    bg = Color.Transparent, iconScale = 0.74f, label = tr("Следующий трек", "Next track")) { Controls.next(media.pkg, media.sessionToken) }
            }
        }
        if (narrow) Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { transport() }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ratings(); Spacer(Modifier.weight(1f)); output()
            }
        } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { ratings() }
            transport()
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { output() }
        }
    }
}

/** Идущий разговор: аватар, имя, длительность и кнопка «завершить». */
@Composable
private fun CallExpanded(c: CallInfo) {
    val context = LocalContext.current
    val now = rememberWallNow(500)
    Row(verticalAlignment = Alignment.CenterVertically) {
        CallAvatar(c)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).clickable { Controls.openCall(context, c) }) {
            Text(c.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold.island, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
            Text(formatDuration(now - c.base), color = Tints.Green, fontSize = 15.sp, style = Digits)
        }
        RoundButton(Ios.call, size = 48.dp, bg = Tints.Red, iconScale = 0.55f, iconRotation = 135f) {
            Controls.endCall(context, c)
        }
    }
}

/**
 * Мягкая непрерывная подсветка внутри строки и плавная смена по настоящим LRC-меткам.
 */
@Composable
private fun KaraokeLine(lyrics: Lyrics, pos: Long, s: IslandSettings, playing: Boolean, durationMs: Long) {
    if (!lyrics.synced) {
        Text(tr("Текст без синхронизации", "Unsynced lyrics"), color = Dim, fontSize = 11.sp)
        val plain = remember(lyrics) { lyrics.lines.joinToString("\n") { it.text } }
        Text(plain, color = Color.White.copy(alpha = 0.8f),
            fontSize = 14.sp, lineHeight = 19.sp,
            modifier = Modifier.fillMaxWidth().heightIn(max = 120.dp).verticalScroll(rememberScrollState()))
        return
    }
    val index = lyrics.indexAt(pos)
    val text = lyrics.lines.getOrNull(index)?.text?.ifBlank { null } ?: "• • •"
    AnimatedContent(
        // Snapshot the outgoing text too: a new track can have the same line index.
        targetState = Triple(lyrics.key, index, text),
        transitionSpec = {
            val duration = if (s.reduceEffects) 0 else 160
            val transition = if (s.reduceEffects) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                (slideInVertically(tween(duration)) { it / 4 } + fadeIn(tween(duration))) togetherWith
                    (slideOutVertically(tween(duration)) { -it / 4 } + fadeOut(tween(180)))
            }
            transition.using(SizeTransform { _, _ -> tween(duration) })
        },
        label = "lyrics",
    ) { line ->
        val interval = remember(line) {
            val start = lyrics.lines.getOrNull(line.second)?.timeMs ?: 0L
            val end = if (line.second < 0) start else lyrics.lines.getOrNull(line.second + 1)?.timeMs ?: durationMs
            start to end
        }
        SmoothKaraokeText(line.third, pos, interval.first, interval.second, playing,
            current = line.first == lyrics.key && line.second == index, settings = s)
    }
}

@Composable
private fun SeekBar(
    fraction: () -> Float,
    accessibleFraction: Float,
    color: Color,
    enabled: Boolean,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    waveTime: State<Long>? = null,
) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val seek by rememberUpdatedState(onSeek)
    val dragging by remember { derivedStateOf { drag != null } }
    val thick by animateDpAsState(if (dragging) 10.dp else 6.dp, label = "thick")
    Box(
        modifier
            .fillMaxWidth()
            .height(22.dp)
            .semantics {
                contentDescription = tr("Позиция воспроизведения", "Playback position")
                progressBarRangeInfo = ProgressBarRangeInfo(accessibleFraction, 0f..1f)
                if (enabled) setProgress { value ->
                    seek(value.coerceIn(0f, 1f))
                    true
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { o -> drag = (o.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = {
                        drag?.let(seek)
                        drag = null
                    },
                    onDragCancel = { drag = null },
                ) { change, _ ->
                    change.consume()
                    drag = (change.position.x / size.width).coerceIn(0f, 1f)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { o -> seek((o.x / size.width).coerceIn(0f, 1f)) }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val wavePath = remember { androidx.compose.ui.graphics.Path() }
        Box(Modifier.fillMaxWidth().height(if (waveTime != null) 16.dp else thick).drawBehind {
            val shown = (drag ?: fraction()).coerceIn(0f, 1f)
            if (waveTime != null) {
                drawPlayerWave(shown, if (enabled) color else color.copy(alpha = 0.55f), dragging, waveTime.value, wavePath)
                return@drawBehind
            }
            val radius = CornerRadius(size.height / 2)
            drawRoundRect(Color.White.copy(alpha = 0.2f), cornerRadius = radius)
            if (shown > 0f) drawRoundRect(if (enabled) color else color.copy(alpha = 0.6f),
                size = Size(size.width * shown, size.height), cornerRadius = radius)
        })
    }
}

/** Таймер как на iPhone: слева оранжевая «пауза» и серый крестик, справа «Таймер» и крупное время. */
@Composable
private fun TimerExpanded(t: TimerState, s: IslandSettings) {
    val hidden = IslandBus.keyguard.collectAsState().value || IslandBus.locked.collectAsState().value
    val canManage = !hidden && !LocalIslandPreview.current && !t.ringing
    var managing by remember(t.id, canManage) { mutableStateOf(false) }
    if (managing && canManage) {
        TimerEditor(s) { managing = false }
        return
    }
    val name = t.name.takeUnless { hidden }
        .orEmpty().ifBlank { tr("Таймер", "Timer") }
    val now = rememberNow(1_000, active = t.pausedLeft == null && !t.ringing)
    if (t.ringing) {
        val wobble = rememberInfiniteTransition(label = "bell")
        val angle = if (s.reduceEffects || !s.fxShake) null
        else wobble.animateFloat(-16f, 16f, infiniteRepeatable(tween(110), RepeatMode.Reverse), label = "a")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(50.dp).clip(CircleShape).background(Tints.Orange.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                Icon(Ios.bell, null, tint = Tints.Orange,
                    modifier = Modifier.size(28.dp).graphicsLayer { rotationZ = angle?.value ?: 0f })
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Tints.Orange, fontSize = 15.sp)
                Text(tr("Время вышло", "Time's up"), color = Tints.Orange, fontSize = 24.sp, fontWeight = FontWeight.SemiBold.island)
            }
            PillButton(Ios.stop, tr("Стоп", "Stop"), bg = Tints.Orange, fg = Color.Black) { Controls.cancelTimer(t) }
        }
        return
    }
    val left = t.left(now)
    val color = if (left <= 10_000 && !t.paused) Tints.Red else Tints.Orange
    val named = t.name.isNotEmpty()
    val label = when {
        !t.paused -> name
        named -> name + " · " + tr("Пауза", "Paused")
        else -> tr("Пауза", "Paused")
    }
    val manage = if (canManage) Modifier.clip(CircleShape).clickable(
        onClickLabel = tr("Мои таймеры", "My timers")) { managing = true }
        .testTag("timer-manage").padding(vertical = 6.dp) else Modifier
    ClockRow(formatDuration(left + 999), color, if (canManage) "$label ›" else label, named, manage) {
        RoundButton(if (t.paused) Ios.play else Ios.pause, size = 50.dp,
            bg = color.copy(alpha = 0.22f), fg = color, iconScale = 0.56f) {
            if (t.paused) Controls.resumeTimer(t) else Controls.pauseTimer(t)
        }
        RoundButton(Ios.close, size = 50.dp, bg = Color.White.copy(alpha = 0.18f), iconScale = 0.64f) { Controls.cancelTimer(t) }
    }
}

/** На узкой карточке переносим кнопки целиком, чтобы все разряды времени оставались видны. */
@Composable
private fun ClockRow(value: String, color: Color, label: String? = null, named: Boolean = false, labelModifier: Modifier = Modifier, controls: @Composable () -> Unit) {
    val buttons: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { controls() }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val narrow = named || maxWidth < 260.dp
        val time: @Composable () -> Unit = {
            FitText(value, color, if (label == null) 40.sp else 44.sp, 16.sp, FontWeight.Normal.island,
                style = Digits.copy(letterSpacing = (-1).sp))
        }
        if (narrow) {
            Column(Modifier.fillMaxWidth().padding(top = if (named) 0.dp else 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (label != null) Text(label, labelModifier, color = color, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                time()
                Spacer(Modifier.height(8.dp))
                buttons()
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                buttons()
                Spacer(Modifier.width(10.dp))
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    if (label != null) {
                        Text(label, color = color, fontSize = 15.sp, maxLines = 1, modifier = Modifier.padding(top = 14.dp).then(labelModifier))
                        Spacer(Modifier.width(8.dp))
                    }
                    time()
                }
            }
        }
    }
}

@Composable
private fun StopwatchExpanded(w: StopwatchState) {
    val now = rememberNow(100, active = w.running)
    val elapsed = w.elapsed(now)
    ClockRow(formatDuration(elapsed) + ",%d".format((elapsed % 1000) / 100), Tints.Orange) {
        RoundButton(if (w.running) Ios.pause else Ios.play, size = 50.dp,
            bg = Tints.Orange.copy(alpha = 0.22f), fg = Tints.Orange, iconScale = 0.56f) { Controls.toggleStopwatch() }
        if (w.running) {
            RoundButton(Ios.close, size = 50.dp, bg = Color.White.copy(alpha = 0.18f), iconScale = 0.64f) { Controls.stopStopwatch() }
        } else {
            RoundButton(Ios.refresh, size = 50.dp, bg = Color.White.copy(alpha = 0.2f), iconScale = 0.46f) {
                Controls.startStopwatch()
                Controls.toggleStopwatch()
            }
        }
    }
}

/** Таймеры Часов и подтверждённая запись: звуковая волна только у диктофона. */
@Composable
private fun ChronoExpanded(c: ChronoInfo, s: IslandSettings) {
    val context = LocalContext.current
    if (c.isRecording) {
        val now = rememberWallNow(1_000, active = c.pausedMs == null)
        val kind = c.recordingKind!!
        fun openRecording() { if (!Controls.send(context, c.open)) Controls.openApp(context, c.pkg) }
        val controls: @Composable () -> Unit = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                val action = if (c.pausedMs == null) c.pause else c.resume
                if (action != null) {
                    val label = if (c.pausedMs == null) tr("Приостановить запись", "Pause recording") else tr("Продолжить запись", "Resume recording")
                    RoundButton(if (c.pausedMs == null) Ios.pause else Ios.play,
                        size = 44.dp, bg = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.semantics { contentDescription = label }) {
                        if (!Controls.send(context, action)) android.widget.Toast.makeText(context,
                            if (c.pausedMs == null) tr("Не удалось приостановить запись", "Couldn't pause recording")
                            else tr("Не удалось продолжить запись", "Couldn't resume recording"), android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
                if (c.stop != null) {
                    val label = tr("Остановить запись", "Stop recording")
                    Box(Modifier.size(44.dp).clip(CircleShape).border(2.5.dp, Tints.Red, CircleShape)
                        .semantics { contentDescription = label }
                        .clickable {
                            if (!Controls.send(context, c.stop)) android.widget.Toast.makeText(context,
                                tr("Не удалось остановить запись", "Couldn't stop recording"), android.widget.Toast.LENGTH_SHORT).show()
                        }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(20.dp).clip(RoundedCornerShape(5.dp)).background(Tints.Red))
                    }
                } else {
                    val label = tr("Открыть приложение", "Open app")
                    RoundButton(Icons.Rounded.OpenInNew, modifier = Modifier.semantics { contentDescription = label }) {
                        openRecording()
                    }
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val narrow = maxWidth < 266.dp
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (kind != RecordingKind.VOICE && !narrow) {
                        Icon(kind.icon, kind.title, tint = Tints.Red, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(Modifier.weight(1f).clickable { openRecording() }) {
                        Text(if (c.pausedMs != null) "${kind.title} · ${tr("Пауза", "Paused")}" else kind.title,
                        color = Color.White, fontWeight = FontWeight.SemiBold.island, fontSize = 15.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        FitText(formatDuration(c.elapsed(now)), Tints.Red, 26.sp, 14.sp,
                            FontWeight.Medium.island, style = Digits)
                    }
                    if (!narrow) {
                        Spacer(Modifier.width(8.dp))
                        controls()
                    }
                }
                if (kind == RecordingKind.VOICE) {
                    Spacer(Modifier.height(10.dp))
                    RecordingWave(Modifier.fillMaxWidth().height(28.dp).semantics { contentDescription = kind.title },
                        !s.reduceEffects && c.pausedMs == null)
                }
                if (narrow) Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.CenterEnd) {
                    controls()
                }
            }
        }
        return
    }
    // «Часы» — с кнопками, как свой таймер; другие приложения с отсчётом — просто время, нажатие открывает их
    if (c.key.startsWith(ClockScreenReader.KEY_PREFIX) || c.pause != null || c.resume != null || ClockApps.isClock(context, c.pkg)) {
        ClockChrono(c)
        return
    }
    val now = rememberWallNow(1_000, active = c.pausedMs == null)
    Row(Modifier.clickable { Controls.openApp(context, c.pkg) }, verticalAlignment = Alignment.CenterVertically) {
        AppIcon(c.icon, 46.dp, Ios.timer, Tints.Orange)
        Spacer(Modifier.width(14.dp))
        Text(c.title, color = Tints.Orange, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(top = 12.dp))
        Spacer(Modifier.width(8.dp))
        Text(formatDuration(c.elapsed(now)), color = Tints.Orange, fontSize = 40.sp,
            style = Digits.copy(fontWeight = FontWeight.Normal.island), maxLines = 1)
    }
}

/**
 * Таймер и секундомер «Часов» — с теми же кнопками, что свои: пауза или продолжить и сброс.
 * Кнопки нажимают кнопки «Часов» (см. ClockControl); нажатие на время открывает приложение.
 */
@Composable
private fun ClockChrono(c: ChronoInfo) {
    val context = LocalContext.current
    val paused = c.pausedMs != null
    val now = rememberWallNow(if (c.countDown) 250 else 100, active = !paused)
    val value = c.elapsed(now)
    val color = if (c.countDown && !paused && value <= 10_000) Tints.Red else Tints.Orange
    Row(verticalAlignment = Alignment.CenterVertically) {
        RoundButton(if (paused) Ios.play else Ios.pause, size = 50.dp, bg = color.copy(alpha = 0.25f), fg = color, iconScale = 0.5f) {
            ClockControl.toggle(context, c)
        }
        Spacer(Modifier.width(12.dp))
        RoundButton(if (c.countDown) Ios.close else Ios.refresh, size = 50.dp, bg = Color.White.copy(alpha = 0.2f),
            iconScale = if (c.countDown) 0.44f else 0.46f) {
            ClockControl.reset(context, c)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).clickable { Controls.openApp(context, c.pkg) }, horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(c.icon, 16.dp, Ios.timer, color)
                Spacer(Modifier.width(5.dp))
                Text(if (paused) tr("Пауза", "Paused") else if (c.countDown) tr("Таймер", "Timer") else tr("Секундомер", "Stopwatch"),
                    color = color, fontSize = 14.sp, maxLines = 1)
            }
            val text = if (c.countDown) formatDuration(value + 999) else formatDuration(value) + ",%d".format((value % 1000) / 100)
            FitText(text, color, 40.sp, 16.sp, FontWeight.Normal.island, style = Digits)
        }
    }
}

/** Волна записи: слева идут красные столбики, справа ждёт пунктир — как у диктофона в острове. */
@Composable
private fun RecordingWave(modifier: Modifier, animate: Boolean) {
    val clock = rememberFxClock(animate)
    Canvas(modifier) {
        val phase = if (animate) (clock.value % 2400L) * (2 * Math.PI / 2400) else 0.0
        val step = 4.dp.toPx()
        val n = (size.width / step).toInt()
        val active = (n * 0.55f).toInt()
        for (i in 0 until n) {
            val x = i * step + step / 2
            if (i < active) {
                val envelope = 0.5 + 0.5 * sin(i * 0.29 + phase)
                val k = (0.08 + 0.88 * envelope * abs(sin(i * 1.21 - phase * 3))).toFloat()
                val h = size.height * k
                drawLine(Tints.Red, Offset(x, (size.height - h) / 2), Offset(x, (size.height + h) / 2),
                    strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            } else {
                drawCircle(Tints.Red.copy(alpha = 0.45f), radius = 1.dp.toPx(), center = Offset(x, size.height / 2))
            }
        }
    }
}

@Composable
private fun ProgressExpanded(p: ProgressInfo, s: IslandSettings) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(p.icon, 44.dp, p.transferIcon, Tints.Blue)
            Spacer(Modifier.width(14.dp))
            Text(p.title, color = Color.White, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold.island, maxLines = 2,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (!p.indeterminate) {
                Spacer(Modifier.width(8.dp))
                Text(java.text.NumberFormat.getPercentInstance().format(p.fraction), color = Tints.Blue, fontSize = 18.sp, style = Digits)
            }
        }
        Spacer(Modifier.height(14.dp))
        TransferTrack(p.fraction.takeUnless { p.indeterminate }, Tints.Blue, s.reduceEffects)
        TransferRateDetails(p.transferDetails, s.showNetworkRate)
        SourceButton(p.source, Tints.Blue)
    }
}

/** Один индикатор для локальных загрузок и передачи файлов. */
@Composable
internal fun TransferTrack(progress: Float?, tint: Color, reduce: Boolean) {
    val clock = rememberFxClock(progress == null && !reduce)
    val fraction by androidx.compose.animation.core.animateFloatAsState(
        progress?.coerceIn(0f, 1f) ?: 0.32f, tween(if (reduce) 0 else 210), label = "transfer",
    )
    Canvas(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).semantics {
        progressBarRangeInfo = if (progress == null) ProgressBarRangeInfo.Indeterminate
            else ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
    }) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(Color.White.copy(alpha = 0.19f), cornerRadius = radius)
        val width = size.width * fraction
        val offset = if (progress != null) 0f else (size.width - width) * if (reduce) 0.5f else pingPong(clock.value, 1_000)
        if (width > 0f) drawRoundRect(tint, topLeft = Offset(offset, 0f),
            size = Size(width, size.height), cornerRadius = radius)
    }
}

@Composable
internal fun SourceButton(source: com.akira.island.core.SourceAction?, tint: Color) {
    if (source == null || LocalIslandPreview.current || IslandBus.locked.collectAsState().value ||
        IslandBus.keyguard.collectAsState().value) return
    Row(Modifier.padding(top = 6.dp).heightIn(min = 48.dp).clip(CircleShape).background(tint)
        .clickable {
            if (com.akira.island.service.NotifListener.openSource(source)) Controls.collapse()
        }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(tr("Открыть", "Open"), color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.SemiBold.island)
    }
}

@Composable
private fun LiveExpanded(l: LiveInfo, reduce: Boolean) {
    if (l.followed != null) return FollowExpanded(l, l.followed, reduce)
    val tint = liveTint(l.kind)
    Row(verticalAlignment = Alignment.Top) {
        val navigation = l.kind == LiveKind.NAV
        Box(Modifier.padding(top = 4.dp).size(54.dp).clip(CircleShape)
            .background(if (navigation) tint else tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            LiveGlyph(l, 32.dp, if (navigation) Color.Black else tint)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (l.distance != null) {
                FitText(l.distance, Color.White, 29.sp, 17.sp, FontWeight.SemiBold.island, style = Digits)
            } else {
                Text(l.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold.island, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            val detail = l.secondaryLine()
            if (detail != null) {
                Text(detail, color = Color.White.copy(alpha = 0.82f), fontSize = 16.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            val line = listOfNotNull(l.eta, l.sub).firstOrNull {
                it.isNotBlank() && it != detail && it != (l.distance ?: l.title)
            }
            if (line != null) {
                Text(line, color = tint, fontSize = 15.sp, style = Digits, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SourceButton(l.source, tint)
        }
    }
}

/**
 * Раскрытый пустой остров: часы, заряд и кнопки, которые выбрали в «Поведении» (по умолчанию таймер,
 * секундомер и фонарик). Кнопок нет — только часы и заряд, остров компактный.
 */
@Composable
private fun IdleExpanded(s: IslandSettings, battery: BatteryInfo) {
    val context = LocalContext.current
    val extras by com.akira.island.data.ExtrasRepo.state.collectAsState()
    val locked by IslandBus.locked.collectAsState()
    val unlocked = !locked && !IslandBus.keyguard.collectAsState().value
    val editable = unlocked && !LocalIslandPreview.current
    val timersEnabled = QuickAction.MY_TIMERS in s.quickActions
    var editor by remember(editable, timersEnabled) { mutableStateOf<IdleEditor?>(null) }
    if (editable) when (editor) {
        IdleEditor.ALARM -> if (s.showAlarmCreator) {
            AlarmEditor { editor = null }
            return
        }
        IdleEditor.TIMERS -> if (timersEnabled) {
            TimerEditor(s) { editor = null }
            return
        }
        null -> Unit
    }
    val alarm by IslandBus.nextAlarm.collectAsState()
    // The analog dial and alarm countdown can change between wall-clock minute boundaries.
    val now = if (extras.briefEnabled || alarm != null) rememberWallNow(1000) else rememberClockMinute()
    val time = DateFormat.getTimeFormat(context).format(Date(now))
    // «Пятница, 24 октября» или «Friday, October 24» — на языке острова
    val pattern = when (Lang.code) {
        "en" -> "EEEE, MMMM d"
        "zh" -> "M月d日 EEEE"
        "pt" -> "EEEE, d 'de' MMMM"
        else -> "EEEE, d MMMM"
    }
    val date = SimpleDateFormat(pattern, Lang.locale).format(Date(now))
        .replaceFirstChar { it.titlecase(Lang.locale) }
    val weatherInMenu = !extras.briefEnabled && extras.weatherEnabled && extras.weatherCity.isNotBlank() && !locked
    val scroll = rememberScrollState()
    Column(Modifier.verticalScroll(scroll, enabled = scroll.maxValue > 0).testTag("expanded-idle-menu")) {
        if (extras.briefEnabled) {
            BriefPanel(s, extras, battery, now, time, date, alarm)
        } else Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(clockText(time, 36.sp), color = Color.White, fontSize = 36.sp, style = Digits)
                Text(date, color = Dim, fontSize = 14.sp)
                // Ближайший будильник в пределах суток — под датой, как на экране блокировки iPhone
                alarm?.takeIf { it.triggerAt - now in 1..86_400_000L }?.let { a ->
                    Row(
                        Modifier.padding(top = 3.dp).clickable(enabled = editable) { openAlarm(context, a) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Ios.alarm, null, tint = AlarmTint, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(trf("{0} · через {1}", "{0} · in {1}", wakeTime(context, a.triggerAt), durationWords(a.triggerAt - now)),
                            color = AlarmTint, fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
            if (battery.level >= 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BatteryGlyph(battery.level, when {
                        battery.charging -> Tints.Green
                        battery.level <= 15 -> Tints.Red
                        else -> Color.White
                    }, Modifier.size(26.dp, 13.dp).testTag("expanded-idle-battery-icon"))
                    Spacer(Modifier.width(4.dp))
                    Text("${battery.level}%", color = Color.White, fontSize = 16.sp, style = Digits)
                }
            }
        }
        if (!extras.briefEnabled) PinnedShortcutRow()
        if (battery.charging) {
            val measurements = listOfNotNull(
                battery.powerWatts?.let { trf("{0} Вт на батарее", "{0} W at battery", String.format(java.util.Locale.ROOT, "%.1f", it)) },
                battery.currentMa?.let { trf("{0} мА", "{0} mA", it.toInt()) },
                battery.remainingMs?.takeIf { it > 0 && (!battery.remainingApproximate || s.adaptiveChargeEta) }?.let {
                    if (battery.remainingApproximate) trf("Примерно до полного заряда: {0}", "Approximately until full: {0}", formatDuration(it))
                    else trf("До полного заряда: {0}", "Until full: {0}", formatDuration(it))
                },
            )
            if (measurements.isNotEmpty()) Text(measurements.joinToString(" · "), color = Dim, fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp))
        }
        if (weatherInMenu) PanelWeather(s, extras, now)
        IdleExtras(s)
        val actions = when {
            extras.briefEnabled && locked -> emptyList()
            !unlocked -> s.quickActions - QuickAction.MY_TIMERS
            else -> s.quickActions
        }
        val alarmCreator = s.showAlarmCreator && unlocked
        if (actions.isEmpty() && !alarmCreator) return@Column
        Spacer(Modifier.height(if (weatherInMenu) 8.dp else 16.dp))
        val spacing = if (weatherInMenu) 6.dp else 10.dp
        Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
            if (alarmCreator) PillButton(Ios.alarm, tr("Новый будильник", "New alarm"),
                bg = Tints.Orange.copy(alpha = 0.2f), fg = Tints.Orange, modifier = Modifier.fillMaxWidth(), compact = weatherInMenu) {
                if (editable) editor = IdleEditor.ALARM
            }
            remember(actions) { quickActionRows(actions) }.forEach { row ->
                if (row.first() == QuickAction.TIMER) IdleTimerPicker(s, compact = weatherInMenu)
                else Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                    row.forEach { action ->
                        QuickButton(action, context, Modifier.weight(1f), compact = weatherInMenu) {
                            if (editable) editor = IdleEditor.TIMERS
                        }
                    }
                }
            }
        }
    }
}

// A timer needs the entire row for the stepper. Respect its position in the list.
internal fun quickActionRows(actions: List<QuickAction>): List<List<QuickAction>> = buildList {
    val timer = actions.indexOf(QuickAction.TIMER)
    if (timer < 0) addAll(actions.chunked(2))
    else {
        addAll(actions.take(timer).chunked(2))
        add(listOf(QuickAction.TIMER))
        addAll(actions.drop(timer + 1).chunked(2))
    }
}

/** Narrow cards put the start button below the stepper instead of squeezing its text away. */
@Composable
internal fun IdleTimerPicker(s: IslandSettings, compact: Boolean = false) {
    val preview = LocalIslandPreview.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = maxWidth < (if (compact) 246.dp else 280.dp) * LocalDensity.current.fontScale.coerceAtLeast(1f)
        val buttonSize = if (compact) 34.dp else 38.dp
        val stepper: @Composable (Modifier) -> Unit = { modifier ->
            Row(modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).padding(if (compact) 4.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                RoundButton(Ios.remove, size = buttonSize, iconScale = 0.44f) {
                    if (!preview) SettingsRepo.update { copy(timerMinutes = (timerMinutes - 1).coerceAtLeast(1)) }
                }
                Text(trf("{0} мин", "{0} min", s.timerMinutes), color = Color.White, fontSize = 16.sp, style = Digits,
                    maxLines = 1, softWrap = false, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                RoundButton(Ios.add, size = buttonSize, iconScale = 0.44f) {
                    if (!preview) SettingsRepo.update { copy(timerMinutes = (timerMinutes + 1).coerceAtMost(99)) }
                }
            }
        }
        val start: @Composable (Modifier) -> Unit = { modifier ->
            PillButton(Ios.play, tr("Таймер", "Timer"), modifier = modifier, bg = Tints.Orange, fg = Color.Black, compact = compact) {
                if (!preview) Controls.expand(Controls.startTimer(s.timerMinutes).activityId)
            }
        }
        if (stacked) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            stepper(Modifier.fillMaxWidth())
            start(Modifier.fillMaxWidth())
        } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            stepper(Modifier.weight(1.4f))
            start(Modifier.weight(1f))
        }
    }
}

@Composable
private fun QuickButton(a: QuickAction, context: Context, modifier: Modifier, compact: Boolean, onTimers: () -> Unit) {
    val ringer by IslandBus.ringer.collectAsState()
    val dnd by IslandBus.dnd.collectAsState()
    val icon = when (a) {
        QuickAction.STOPWATCH -> Ios.stopwatch
        QuickAction.FLASHLIGHT -> Ios.flashlight
        QuickAction.SCREENSHOT -> Icons.Rounded.Screenshot
        QuickAction.CAMERA -> Icons.Rounded.PhotoCamera
        QuickAction.LOCK -> Ios.lock
        QuickAction.TIMER, QuickAction.MY_TIMERS -> Ios.timer
        QuickAction.RINGER -> when (ringer) {
            AudioManager.RINGER_MODE_SILENT -> Ios.bellOff
            AudioManager.RINGER_MODE_VIBRATE -> Ios.vibrate
            else -> Ios.bell
        }
        QuickAction.DND -> Ios.moon
    }
    // У «Режима звука» подпись — сам режим; «Не беспокоить» горит, пока включено
    val label = when (a) {
        QuickAction.RINGER -> when (ringer) {
            AudioManager.RINGER_MODE_SILENT -> tr("Без звука", "Silent")
            AudioManager.RINGER_MODE_VIBRATE -> tr("Вибрация", "Vibrate")
            else -> tr("Звонок", "Ring")
        }
        else -> a.short
    }
    val on = a == QuickAction.DND && dnd
    val preview = LocalIslandPreview.current
    val button = if (a == QuickAction.MY_TIMERS) modifier.testTag("open-timers") else modifier
    PillButton(icon, label, button, bg = if (on) Tints.Purple else Color.White.copy(alpha = 0.14f), compact = compact) {
        if (preview) return@PillButton
        when (a) {
            QuickAction.STOPWATCH -> {
                Controls.startStopwatch()
                Controls.expand("stopwatch")
            }
            QuickAction.FLASHLIGHT -> {
                Controls.torchOn()
                Controls.collapse()
            }
            QuickAction.SCREENSHOT -> Controls.screenshot()
            QuickAction.CAMERA -> {
                Controls.collapse()
                Controls.openCamera(context)
            }
            QuickAction.LOCK -> {
                Controls.collapse()
                Controls.lockScreen()
            }
            QuickAction.MY_TIMERS -> onTimers()
            QuickAction.TIMER -> Controls.startTimer(SettingsRepo.current.timerMinutes)
            QuickAction.RINGER -> Controls.cycleRinger(context)
            QuickAction.DND -> Controls.toggleDnd(context)
        }
    }
}


/** Disc rotation uses the shared screen-aware effects clock and stops on pause/reduced effects. */
@Composable
private fun PlayerArt(m: MediaInfo, s: IslandSettings, size: Dp, modifier: Modifier = Modifier) {
    if (s.vinylArt && s.vinylStyle == VinylStyle.RECORD) {
        BoxWithConstraints(modifier.size(size), contentAlignment = Alignment.Center) {
            VinylRecord(m, s, minOf(maxWidth, maxHeight))
        }
        return
    }
    val rotating = s.vinylArt && m.playing && !s.reduceEffects
    val clock = rememberFxClock(rotating)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Art(m.art, size, if (s.vinylArt) size / 2 else size * 0.22f,
            Modifier.graphicsLayer { if (s.vinylArt) rotationZ = clock.value % 20_000L / 20_000f * 360f })
        if (s.vinylArt) Box(Modifier.size(8.dp).clip(CircleShape).background(Color.Black))
    }
}

/**
 * Помещается ли текст с basicMarquee: [full] — его полная ширина (basicMarquee меряет без ограничения),
 * [box] — видимая ширина. Читается только при отрисовке, поэтому не вызывает рекомпозиции.
 */
@androidx.compose.runtime.Stable
internal class MarqueeOverflow {
    var full by androidx.compose.runtime.mutableIntStateOf(0)
    var box by androidx.compose.runtime.mutableIntStateOf(0)
    val overflowing: Boolean get() = box > 0 && full > box + 1
    val onTextLayout: (androidx.compose.ui.text.TextLayoutResult) -> Unit = { full = it.size.width }
}

/** Один на текст; сбрасывается при смене текста. */
@Composable
internal fun rememberMarqueeOverflow(text: String): MarqueeOverflow = remember(text) { MarqueeOverflow() }

/**
 * Растворяющиеся края — только когда текст не помещается и бежит строкой: название, которое помещается
 * целиком, видно чётко от края до края. Стоит перед basicMarquee, чтобы мерить видимую ширину.
 */
internal fun Modifier.marqueeFade(overflow: MarqueeOverflow): Modifier = this
    .onSizeChanged { overflow.box = it.width }
    .graphicsLayer { compositingStrategy = if (overflow.overflowing) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
    .drawWithContent {
        drawContent()
        if (overflow.overflowing) {
            drawRect(Brush.horizontalGradient(0f to Color.Transparent, 0.04f to Color.White,
                0.96f to Color.White, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
        }
    }
