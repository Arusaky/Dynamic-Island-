package com.akira.island.island

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.akira.island.core.*
import com.akira.island.data.IslandSettings
import kotlinx.coroutines.delay

internal fun followIcon(card: Followed) = when (card) {
    is Followed.Flight -> Icons.Rounded.FlightTakeoff
    is Followed.Game -> Icons.Rounded.SportsSoccer
    is Followed.Share -> when {
        card.complete -> Icons.Rounded.Check
        card.sending -> Icons.Rounded.ArrowUpward
        else -> Icons.Rounded.ArrowDownward
    }
}

internal fun followLabel(card: Followed): String = when (card) {
    is Followed.Flight -> card.gate?.let { tr("Выход ", "Gate ") + it } ?: card.status ?: card.code
    is Followed.Game -> "\u2066${card.home} ${card.left}–${card.right} ${card.away}\u2069"
    is Followed.Share -> when {
        card.complete -> tr("Готово", "Done")
        card.sending -> tr("Отправка", "Sending")
        else -> tr("Приём", "Receiving")
    }
}

@Composable
internal fun FollowGlyph(card: Followed, size: Dp, tint: Color) {
    Icon(followIcon(card), followLabel(card), Modifier.size(size), tint)
}

@Composable
internal fun FollowCompact(card: Followed, s: IslandSettings, tint: Color, live: LiveInfo? = null) {
    val h = activeHeight(s)
    CompactRow(s, h, compactGap(s), sideMax(s), restrictWidth = true, left = {
        if (card is Followed.Game) TeamSide(card, live?.homeLogo, true, Color.White, s)
        else FollowGlyph(card, h * 0.58f, tint)
    }, right = {
        when {
            card is Followed.Game -> TeamSide(card, live?.awayLogo, false, tint, s)
            card is Followed.Share && card.fraction != null -> {
                val pct by animateFloatAsState(card.fraction.toFloat(), tween(if (s.reduceEffects) 0 else 210), label = "Share")
                Canvas(Modifier.size(h * 0.53f)) {
                    val stroke = Stroke(width = size.width * 0.16f, cap = StrokeCap.Round)
                    drawCircle(tint.copy(alpha = 0.26f), style = stroke)
                    drawArc(tint, -90f, pct * 360, false, style = stroke)
                }
            }
            else -> ScoreSide(followLabel(card), tint)
        }
    })
}

internal fun matchAccent(event: String?) = when (event?.lowercase()) {
    "yellow card", "жёлтая карточка", "желтая карточка", "жовта картка" -> Color(0xFFFFD60A)
    "red card", "красная карточка", "червона картка" -> Tints.Red
    "goal", "гол" -> Tints.Green
    else -> null
}

@Composable
private fun TeamSide(game: Followed.Game, logo: androidx.compose.ui.graphics.ImageBitmap?,
    home: Boolean, tint: Color, s: IslandSettings) {
    val team = if (home) game.home else game.away
    val score = if (home) game.left else game.right
    val accent = matchAccent(game.event)
    val pulse = remember(team) { androidx.compose.animation.core.Animatable(0f) }
    var previous by remember(team) { mutableIntStateOf(score) }
    LaunchedEffect(score, game.event, s.reduceEffects) {
        val increased = score > previous
        previous = score
        if (!s.reduceEffects && (increased || accent != null)) {
            pulse.snapTo(1f)
            pulse.animateTo(0f, tween(850))
        } else pulse.snapTo(0f)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        @Composable fun badge() {
            if (logo != null) Image(logo, team, Modifier.size(activeHeight(s) * .52f))
            else FitText(team, tint, 13.sp, 9.sp, FontWeight.SemiBold.island, Modifier.weight(1f, fill = false))
        }
        if (home) badge()
        Text(score.toString(), color = androidx.compose.ui.graphics.lerp(tint, accent ?: Tints.Green, pulse.value),
            style = Digits, fontWeight = FontWeight.Bold.island, fontSize = 16.sp,
            modifier = Modifier.graphicsLayer {
                scaleX = 1f + .12f * pulse.value
                scaleY = scaleX
            })
        if (!home) badge()
    }
}

@Composable
private fun ScoreSide(text: String, tint: Color) {
    FitText(text, tint, 15.sp, 11.sp, FontWeight.SemiBold.island, style = Digits)
}

@Composable
internal fun FollowExpanded(l: LiveInfo, card: Followed, reduce: Boolean) {
    val tint = liveTint(l.kind)
    val changed = (card as? Followed.Flight)?.gateChangedAt ?: 0L
    var now by remember(l.postTime) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(l.postTime, changed) {
        for (t in listOf(changed + 8000, l.postTime + 120000).sorted()) {
            delay((t - System.currentTimeMillis()).coerceAtLeast(0))
            now = System.currentTimeMillis()
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FollowGlyph(card, 22.dp, tint)
            Text(when (card) {
                is Followed.Share -> "Quick Share"
                is Followed.Flight -> card.code
                is Followed.Game -> card.stage
            }, fontSize = 15.sp, fontWeight = FontWeight.SemiBold.island, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            l.homeLogo?.let { Image(it, null, Modifier.size(26.dp)) }
            FitText(followLabel(card), Color.White, 28.sp, 15.sp, FontWeight.SemiBold.island,
                Modifier.weight(1f, fill = false), style = Digits)
            l.awayLogo?.let { Image(it, null, Modifier.size(26.dp)) }
        }
        if (card is Followed.Share && !card.complete) {
            val p = card.fraction
            if (p != null) Text(java.text.NumberFormat.getPercentInstance().format(p),
                color = tint, fontSize = 17.sp, style = Digits)
            TransferTrack(p?.toFloat(), tint, reduce)
        }
        if (card is Followed.Flight && card.gate != null && changed > 0 && now - changed in 0..7999)
            Text(tr("Выход изменён", "Gate changed"), color = tint)
        val info = listOfNotNull((card as? Followed.Game)?.event, (card as? Followed.Flight)?.takeIf { it.gate != null }?.status,
            (card as? Followed.Flight)?.localTime,
            if (staleSample(l.postTime, now) && (card as? Followed.Game)?.finished != true)
                tr("Данные устарели", "Out of date") else null).joinToString(" · ")
        if (info.isNotEmpty()) Text(info, fontSize = 15.sp, lineHeight = 20.sp, color = matchAccent(info) ?: Color(0xffc7c7cc),
            maxLines = 3, overflow = TextOverflow.Ellipsis)
        SourceButton(l.source, tint)
    }
}
