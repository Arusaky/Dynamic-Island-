package com.akira.island.ui.screens

import com.akira.island.data.NewFeature
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.akira.island.core.tr
import com.akira.island.data.*
import com.akira.island.data.TapAction
import com.akira.island.ui.ChoiceDialog
import com.akira.island.ui.Group
import com.akira.island.ui.GroupItem
import com.akira.island.ui.GroupToggle
import com.akira.island.ui.Page
import com.akira.island.ui.Pos
import com.akira.island.ui.Tile
import com.akira.island.ui.SectionHeader

private enum class Feedback(val ru: String, val en: String) {
    TAP("Касание", "Touch"), HOLD("Удержание", "Hold"), SWIPE("Свайп", "Swipe");
    fun level(s: IslandSettings) = when (this) {
        TAP -> s.tapStrength
        HOLD -> s.holdStrength
        SWIPE -> s.swipeStrength
    }
}

private enum class Which { TAP, DOUBLE, LONG }

@Composable
fun GesturesScreen(onBack: () -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    var feedback by remember { mutableStateOf<Feedback?>(null) }
    var swipeDialog by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<Which?>(null) }

    Page(tr("Жесты", "Gestures"), onBack,
        subtitle = tr("Коснитесь острова, чтобы раскрыть его. Для уведомлений выберите действие ниже.",
            "Tap the island to expand it. Choose what tapping a notification does below.")) {
        SectionHeader(tr("Нажатия", "Taps"))
        Group {
            GroupItem(Pos.First, Icons.Rounded.TouchApp, tr("Нажатие на уведомление", "Notification tap"), s.tapAction.title,
                onClick = { dialog = Which.TAP }, color = Tile.Blue)
            GroupItem(Pos.Middle, Icons.Rounded.TouchApp, tr("Двойное нажатие", "Double tap"), s.doubleTapAction.title,
                onClick = { dialog = Which.DOUBLE }, color = Tile.Indigo)
            GroupItem(Pos.Last, Icons.Rounded.PanTool, tr("Долгое нажатие", "Long press"),
                if (s.phoneGestures) tr("Открыть приложение для активностей. Для остальных — ", "Open app for activities. Otherwise — ") + s.longPressAction.title
                else s.longPressAction.title,
                onClick = { dialog = Which.LONG }, color = Tile.Orange)
        }
        if (s.phoneGestures) SettingsHint(tr(
            "Чтобы изменить удержание активности, отключите «Жесты как на iPhone» в разделе «Поведение».",
            "Turn off iPhone gestures in Behavior to customize holding an activity."))
        if (s.tapAction == TapAction.SCROLL_TOP || s.doubleTapAction == TapAction.SCROLL_TOP || s.longPressAction == TapAction.SCROLL_TOP) {
            SettingsHint(tr("Работает только в приложениях, которые предоставляют прокрутку вертикальных списков. Для длинного списка может понадобиться повторить жест.",
                "Works only in apps that expose vertical list scrolling. Long lists may need the gesture again."))
        }
        SectionHeader(tr("Свайпы", "Swipes"))
        Group {
            GroupToggle(Pos.First, Icons.Rounded.KeyboardArrowDown, tr("Потянуть вниз", "Pull down"),
                tr("Раскрыть капсулу, вверх — свернуть", "Expand the capsule, up — collapse"),
                s.swipeExpand, color = Tile.Teal) { v ->
                SettingsRepo.update { copy(swipeExpand = v) }
            }
            GroupToggle(Pos.Middle, Icons.Rounded.KeyboardArrowUp, tr("Свайп вверх удаляет уведомление", "Swipe up to dismiss from Android"),
                tr("Выключено — сообщение остаётся в шторке", "When off, the message stays in the notification shade"),
                s.swipeDismissSystem, newFeature = NewFeature.DISMISS_SYSTEM, color = Tile.Orange) { v -> SettingsRepo.update { copy(swipeDismissSystem = v) } }
            GroupItem(Pos.Middle, Icons.Rounded.SwapHoriz, tr("Горизонтальный свайп", "Horizontal swipe"), swipeLabel(s.sideSwipe),
                color = Tile.Purple, onClick = { swipeDialog = true })
            GroupToggle(Pos.Last, Icons.Rounded.TouchApp, tr("Жесты второго кружка", "Activity bubble gestures"),
                tr("Свайп к центру закрепляет активность, вниз — раскрывает", "Swipe inward to pin the activity or down to expand"),
                s.bubbleGestures, color = Tile.Blue) { value -> SettingsRepo.update { copy(bubbleGestures = value) } }
        }
        if (s.haptics) {
            SectionHeader(tr("Сила виброотклика", "Haptic strength"))
            Group {
                Feedback.entries.forEach { action ->
                    val pos = when (action) { Feedback.TAP -> Pos.First; Feedback.HOLD -> Pos.Middle; Feedback.SWIPE -> Pos.Last }
                    GroupItem(pos, Icons.Rounded.TouchApp, tr(action.ru, action.en), action.level(s).title,
                        color = Tile.Indigo, newFeature = when (action) {
                            Feedback.TAP -> NewFeature.TAP_FEEDBACK
                            Feedback.HOLD -> NewFeature.HOLD_FEEDBACK
                            Feedback.SWIPE -> NewFeature.SWIPE_FEEDBACK
                        }, onClick = { feedback = action })
                }
            }
        }
    }

    feedback?.let { action ->
        ChoiceDialog(tr(action.ru, action.en), TouchStrength.entries, action.level(s), { it.title }, { v ->
            SettingsRepo.update {
                when (action) {
                    Feedback.TAP -> copy(tapStrength = v)
                    Feedback.HOLD -> copy(holdStrength = v)
                    Feedback.SWIPE -> copy(swipeStrength = v)
                }
            }
        }) { feedback = null }
    }

    if (swipeDialog) ChoiceDialog(tr("Горизонтальный свайп", "Horizontal swipe"), SideSwipe.entries, s.sideSwipe, ::swipeLabel,
        { mode -> SettingsRepo.update { withSideSwipe(mode) } }) { swipeDialog = false }
    when (dialog) {
        Which.TAP -> ChoiceDialog(tr("Нажатие на уведомление", "Notification tap"), TapAction.entries, s.tapAction, { it.title },
            { v -> SettingsRepo.update { copy(tapAction = v) } }) { dialog = null }
        Which.DOUBLE -> ChoiceDialog(tr("Двойное нажатие", "Double tap"), TapAction.entries, s.doubleTapAction, ::gestureLabel,
            { v -> SettingsRepo.update { copy(doubleTapAction = v) } }) { dialog = null }
        Which.LONG -> ChoiceDialog(tr("Долгое нажатие", "Long press"), TapAction.entries, s.longPressAction, ::gestureLabel,
            { v -> SettingsRepo.update { copy(longPressAction = v) } }) { dialog = null }
        null -> Unit
    }
}

private fun swipeLabel(mode: SideSwipe): String = when (mode) {
    SideSwipe.OFF -> tr("Выключен", "Off")
    SideSwipe.TRACKS -> tr("Переключать треки", "Change tracks")
    SideSwipe.ACTIVITIES -> tr("Листать карточки", "Switch cards")
}

private fun gestureLabel(action: TapAction): String =
    if (action == TapAction.DISMISS_NOTIFICATION) tr("Удалить уведомление · только для сообщений", "Dismiss notification · messages only")
    else action.title
