package com.akira.island.island

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.Notice
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

internal const val AUTO_ACTIVITY_MS = 5_000L

/** Only an arrival from the service can open a card. Recomposition, resuming
 * an old session, rotating or returning from the source app cannot replay it. */
internal fun Act.matchesArrival(instance: Long): Boolean = instance > 0 && when (this) {
    is Act.MediaA -> m.instance == instance && m.playing
    is Act.LiveA -> l.instance == instance
    is Act.ProgressA -> p.instance == instance
    else -> false
}

@Composable
internal fun ActivityArrivals(activities: List<Act>, allowed: Boolean) {
    val latest by rememberUpdatedState(activities)
    val automatic by IslandBus.automaticActivity.collectAsState()
    LaunchedEffect(allowed) {
        if (!allowed) return@LaunchedEffect
        IslandBus.arrivals.collectLatest { instance ->
            // The source flow and the composed list may be one frame apart.
            val target = withTimeoutOrNull(450L) {
                snapshotFlow { latest.firstOrNull { it.matchesArrival(instance) } }.first { it != null }
            } ?: return@collectLatest
            if (IslandBus.canAutoOpen() && !IslandBus.expanded.value && IslandBus.notice.value == null &&
                latest.none { it.urgent || it.transient }) {
                Controls.expand(target.id, automatic = true)
            }
        }
    }
    LaunchedEffect(automatic, allowed) {
        val id = automatic ?: return@LaunchedEffect
        if (allowed) delay(AUTO_ACTIVITY_MS)
        // Touch or a manual change of focus transfers control to the user.
        if (IslandBus.automaticActivity.value == id && IslandBus.focus.value == id) Controls.collapse()
    }
}

// Automatic detail uses the normal notification timeout until the user starts reading.
internal fun Modifier.claimMessageOnTouch(n: Notice, automatic: Boolean): Modifier =
    if (!automatic) this else pointerInput(n.id) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.any { it.pressed } && IslandBus.notice.value?.id == n.id) {
                    if (IslandBus.automaticMessage.compareAndSet(n.id, null)) IslandBus.noticeHold.value = true
                    break
                }
            }
        }
    }
