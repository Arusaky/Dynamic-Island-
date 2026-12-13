package com.akira.island.island

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import kotlin.math.roundToInt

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
internal fun FollowCompact(card: Followed, s: IslandSettings, tint: Color) {
    val h = activeHeight(s)
    CompactRow(h, compactGap(s), sideMax(s), restrictWidth = true, left = {
        if (card is Followed.Game) ScoreSide("${card.home}  ${card.left}", Color.White)
        else FollowGlyph(card, h * 0.58f, tint)
    }, right = {
        when {
            card is Followed.Game -> ScoreSide("${card.right}  ${card.away}", tint)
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

@Composable
private fun ScoreSide(text: String, tint: Color) {
    Text(text, color = tint, fontSize = 14.sp, fontWeight = FontWeight.Bold,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            }, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = tint)
        }
        Text(followLabel(card), fontWeight = FontWeight.Bold, color = Color.White, fontSize = 25.sp)
        if (card is Followed.Share && !card.complete) {
            val p = card.fraction
            if (p == null) {
                if (reduce) Text("•••", color = tint) else androidx.compose.material3.LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(), color = tint, trackColor = tint.copy(alpha = .22f))
            } else {
                Text("${(p * 100).roundToInt()}%", color = tint, fontSize = 16.sp)
                androidx.compose.material3.LinearProgressIndicator(progress = { p.toFloat() },
                    modifier = Modifier.fillMaxWidth(), color = tint, trackColor = tint.copy(alpha = .22f))
            }
        }
        if (card is Followed.Flight && card.gate != null && changed > 0 && now - changed in 0..7999)
            Text(tr("Выход изменён", "Gate changed"), color = tint)
        val info = listOfNotNull((card as? Followed.Game)?.event, (card as? Followed.Flight)?.takeIf { it.gate != null }?.status,
            (card as? Followed.Flight)?.localTime,
            if (staleSample(l.postTime, now) && (card as? Followed.Game)?.finished != true)
                tr("Данные устарели", "Out of date") else null).joinToString(" · ")
        if (info.isNotEmpty()) Text(info, fontSize = 14.sp, color = Color(0xffc7c7cc))
        SourceButton(l.source, tint)
    }
}
