package com.akira.island.island

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.IslandBus
import com.akira.island.core.Tints
import com.akira.island.core.tr
import com.akira.island.core.trf
import com.akira.island.data.IslandSettings
import com.akira.island.data.QuickAction
import com.akira.island.data.SettingsRepo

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

internal fun List<QuickAction>.moveButton(action: QuickAction, by: Int): List<QuickAction> {
    val from = indexOf(action)
    if (from < 0 || from + by !in indices) return this
    return toMutableList().apply { add(from + by, removeAt(from)) }
}

/** Local draft only. Leaving the card, locking or cancelling discards it. */
@Composable
internal fun QuickActionEditor(s: IslandSettings, close: () -> Unit) {
    if (LocalIslandPreview.current || IslandBus.locked.collectAsState().value ||
        IslandBus.keyguard.collectAsState().value) return
    var chosen by remember(s.quickActions) { mutableStateOf(s.quickActions) }
    Column(Modifier.fillMaxWidth().testTag("quick-editor")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoundButton(Ios.close, Modifier.testTag("cancel-buttons"), size = 38.dp,
                label = tr("Отмена", "Cancel"), onClick = close)
            Text(tr("Кнопки", "Buttons"), Modifier.weight(1f), color = Color.White, fontSize = 17.sp)
            RoundButton(Icons.Rounded.Check, Modifier.testTag("save-buttons"), size = 38.dp,
                bg = Tints.Green, fg = Color.Black, label = tr("Готово", "Done")) {
                if (!IslandBus.locked.value && !IslandBus.keyguard.value) {
                    SettingsRepo.update { if (quickActions == s.quickActions) copy(quickActions = chosen) else this }
                }
                close()
            }
        }
        val scroll = rememberScrollState()
        // Leave the heading and save button fixed. Fade only the edge with more rows.
        Column(Modifier.fillMaxWidth()
            .drawWithCache {
                val edge = (24.dp.toPx() / size.height.coerceAtLeast(1f)).coerceAtMost(.2f)
                val mask = Brush.verticalGradient(
                    0f to if (scroll.canScrollBackward) Color.Transparent else Color.White,
                    edge to Color.White, 1f - edge to Color.White,
                    1f to if (scroll.canScrollForward) Color.Transparent else Color.White,
                )
                val bounds = Rect(Offset.Zero, size)
                val paint = Paint()
                onDrawWithContent {
                    if (scroll.maxValue == 0) drawContent()
                    else drawContext.canvas.withSaveLayer(bounds, paint) {
                        this@onDrawWithContent.drawContent()
                        drawRect(mask, blendMode = BlendMode.DstIn)
                    }
                }
            }
            .verticalScroll(scroll).padding(top = 8.dp, bottom = 4.dp)) {
            val available = QuickAction.entries.filterNot { it in chosen }
            (chosen + available).forEachIndexed { index, action ->
                if (index == chosen.size) {
                    Text(tr("Можно добавить", "Available"), color = Tints.Lavender, fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 8.dp))
                }
                key(action) {
                    val active = index < chosen.size
                    val name = action.title
                    Row(Modifier.fillMaxWidth().heightIn(min = 46.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        RoundButton(if (active) Ios.remove else Ios.add, Modifier.testTag("toggle-${action.name}"),
                            size = 34.dp, bg = (if (active) Tints.Red else Tints.Green).copy(alpha = .21f),
                            fg = if (active) Tints.Red else Tints.Green,
                            label = if (active) trf("Убрать {0}", "Remove {0}", name) else trf("Добавить {0}", "Add {0}", name)) {
                            chosen = if (active) chosen - action else (chosen + action).distinct()
                        }
                        Text(name, Modifier.weight(1f), fontSize = 14.sp, lineHeight = 17.sp, color = Color.White)
                        if (active && chosen.size > 1) {
                            if (index > 0) RoundButton(Icons.Rounded.KeyboardArrowUp, Modifier.testTag("up-${action.name}"),
                                size = 34.dp, label = trf("Выше — {0}", "Move {0} up", name)) {
                                chosen = chosen.moveButton(action, -1)
                            } else Spacer(Modifier.size(34.dp))
                            if (index < chosen.lastIndex) RoundButton(Icons.Rounded.KeyboardArrowDown,
                                Modifier.testTag("down-${action.name}"), size = 34.dp,
                                label = trf("Ниже — {0}", "Move {0} down", name)) {
                                chosen = chosen.moveButton(action, 1)
                            } else Spacer(Modifier.size(34.dp))
                        }
                    }
                }
            }
        }
    }
}
