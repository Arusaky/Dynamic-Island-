package com.akira.island.island

import com.akira.island.core.LiveKind

internal enum class ContextMode { NORMAL, GAME, MAP }

internal fun contextMode(pkg: String?, games: Set<String>, maps: Set<String>) = when {
    pkg.isNullOrBlank() -> ContextMode.NORMAL
    pkg in games -> ContextMode.GAME
    pkg in maps -> ContextMode.MAP
    else -> ContextMode.NORMAL
}

internal val Act.urgent get() = this is Act.CallA || this is Act.PayA || this is Act.TimerA && t.ringing
internal val Act.canQuiet get() = this is Act.ProgressA || this is Act.MediaA ||
    this is Act.LiveA && l.kind != LiveKind.NAV

// Keep just the last ordinary task through any number of overlapping interruptions.
// A stable order prevents notification reposts from stealing focus or shuffling the slots.
internal data class Relay(val anchor: String? = null, val order: List<String> = emptyList(),
    val interrupted: Boolean = false, val quiet: Set<String> = emptySet())

internal fun relay(previous: Relay, items: List<Act>, choice: String?, pin: String?,
    mode: ContextMode, enabled: Boolean, locked: Boolean = false, preferMusic: Boolean = false): Pair<Relay, List<Act>> {
    if (!enabled && mode == ContextMode.NORMAL) {
        val urgent = items.filter { it is Act.CallA && it.c.incoming || it is Act.TimerA && it.t.ringing }
        return Relay() to if (urgent.isEmpty()) items else (urgent + items).distinctBy { it.id }
    }
    val byId = items.associateBy { it.id }
    val quiet = previous.quiet.filterTo(mutableSetOf()) { byId[it]?.canQuiet == true && it != choice }
    val stable = (previous.order.filter { it in byId } + byId.keys).distinct()
    val shown = stable.mapNotNull { byId[it] }.filterNot {
        locked && (it is Act.ProgressA || it is Act.LiveA) ||
            mode == ContextMode.GAME && (it is Act.MediaA || it is Act.InboxA || it is Act.ProgressA)
    }
    val priority = items.filter { it.urgent }
    val ordinary = shown.filterNot { it.urgent || it.transient || it is Act.AlarmA || it.id in quiet }
    val available = ordinary.map { it.id }
    val navigation = ordinary.firstOrNull { it is Act.LiveA && it.l.kind == LiveKind.NAV }
    val resume = if (byId[previous.anchor] is Act.TimerA && previous.anchor != choice && previous.anchor != pin)
        items.firstOrNull { it is Act.TimerA && it.id in available }?.id
        else previous.anchor?.takeIf { it in available }
    val selected = choice?.takeIf { it in available } ?: pin?.takeIf { it in available }
    val preferred = ordinary.firstOrNull { it is Act.MediaA && (it.m.playing || it.m.loading) && preferMusic }
    val target = selected ?: if (mode == ContextMode.MAP && navigation != null) navigation.id
        else (if (previous.interrupted || priority.isNotEmpty()) resume else preferred?.id) ?: resume ?: items.firstOrNull { it.id in available }?.id
    val next = Relay(if (!locked && mode == ContextMode.NORMAL || selected != null) target else previous.anchor,
        stable, priority.isNotEmpty(), quiet)
    val transient = items.filter { it.transient && !it.urgent }
    val main = byId[choice]?.takeIf { it is Act.AlarmA } ?: byId[target]
    val ordered = (priority + transient + listOfNotNull(main) +
        shown.filterNot { it.id in quiet } + shown.filter { it.id in quiet }).distinctBy { it.id }
    return next to ordered
}

internal fun cycleOrder(items: List<Act>, order: List<String>): List<Act> {
    val live = items.filterNot { it.transient || it is Act.AlarmA }
    val indexed = live.associateBy { it.id }
    return if (order.isEmpty()) live else order.mapNotNull(indexed::get)
}
