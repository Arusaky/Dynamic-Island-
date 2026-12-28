package com.akira.island.service

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.akira.island.core.Followed
import com.akira.island.core.IslandBus
import com.akira.island.core.LiveInfo
import com.akira.island.core.LiveKind
import com.akira.island.data.AppRule
import com.akira.island.data.ExtrasRepo
import com.akira.island.data.IslandSettings
import com.akira.island.data.SettingsRepo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val GOOGLE_SCORES = "com.google.android.googlequicksearchbox"

internal fun canReadScore(s: IslandSettings, consent: Boolean, unlocked: Boolean, hasScore: Boolean) =
    consent && unlocked && !hasScore && s.enabled && s.followFilters().game(GOOGLE_SCORES) &&
        s.msgAppRules[GOOGLE_SCORES] != AppRule.NEVER

/** Accept a single compact fixture. Do not retain arbitrary Google text or infer a sport from a time. */
internal object GoogleScore {
    private val marker = Regex("""(?iu)\b(?:pinned (?:live )?score|unpin (?:live )?score|закрепл[её]нный сч[её]т|открепить сч[её]т)\b""")
    private val stage = Regex("""(?iu)^(?:live|ht|перерыв|half time|[0-9]{1,3}(?:\+[0-9]{1,2})?['’′])$""")
    private val team = Regex("""[\p{L}]{2,16}(?: [\p{L}]{2,12})?""")
    private val digits = Regex("""\d{1,3}""")
    private val row = Regex("""([\p{L} ]{2,25})\s+(\d{1,3})\s+(?:[-–—]\s+)?(\d{1,3})\s+([\p{L} ]{2,25})""")
    private val scoreDash = Regex("""\s*[-–—]\s*""")
    private val gaps = Regex("""\s+""")

    fun parse(parts: List<String>, identified: Boolean): Followed.Game? {
        val fields = parts.take(32).flatMap { it.take(100).split('·', '•', '\n', ',', '|') }
            .map { it.trim() }.filter { it.isNotBlank() }
        val tagged = identified || fields.any { marker.containsMatchIn(it) }
        val phases = fields.filter { stage.matches(it) }.distinct()
        if (phases.size > 1 || (!tagged && phases.isEmpty())) return null
        val tokens = fields.filterNot { stage.matches(it) || marker.matches(it) }
        val values = when {
            tokens.size == 4 && digits.matches(tokens[1]) && digits.matches(tokens[3]) ->
                listOf(tokens[0], tokens[1], tokens[3], tokens[2])
            else -> {
                val line = gaps.replace(tokens.joinToString(" ").replace(scoreDash, " - "), " ")
                row.matchEntire(line)?.groupValues?.drop(1) ?: return null
            }
        }
        val (home, left, right, away) = values
        if (!team.matches(home) || !team.matches(away) || home.equals(away, true)) return null
        if (!tagged && (home.length > 5 || away.length > 5 ||
                home != home.uppercase() || away != away.uppercase())) return null
        return Followed.Game(home, away, left.toInt(), right.toInt(), phases.singleOrNull() ?: "—", false)
    }
}

/** Only small, visible Google overlays are eligible. No application windows,
 * screenshots, user input, file writes or network calls. Recycle even on early returns. */
@Suppress("DEPRECATION")
internal fun readScoreWindow(window: AccessibilityWindowInfo, screenWidth: Int, screenHeight: Int): Followed.Game? {
    if (window.type != AccessibilityWindowInfo.TYPE_SYSTEM) return null
    val rect = Rect().also { window.getBoundsInScreen(it) }
    if (rect.isEmpty || rect.width() > screenWidth * .85 || rect.height() > screenHeight * .35 ||
        !rect.intersect(0, 0, screenWidth, screenHeight)) return null
    val root = window.root ?: return null
    val nodes = java.util.ArrayDeque<AccessibilityNodeInfo>()
    nodes.add(root)
    val fields = mutableListOf<String>()
    var identified = false
    var remaining = 32
    try {
        while (nodes.isNotEmpty()) {
            val node = nodes.removeFirst()
            remaining--
            try {
                if (node.packageName?.toString() != GOOGLE_SCORES || node.isPassword || node.isEditable) return null
                if (!node.isVisibleToUser) continue
                val id = node.viewIdResourceName.orEmpty().substringAfterLast('/')
                if (id.startsWith("pinned_score") || id.startsWith("sports_score")) identified = true
                val label = node.text ?: node.contentDescription
                if (label != null && label.length in 1..100) fields += label.toString()
                val limit = minOf(node.childCount, remaining - nodes.size)
                for (i in 0 until limit) node.getChild(i)?.let(nodes::add)
            } finally {
                node.recycle()
            }
        }
        return GoogleScore.parse(fields, identified)
    } finally {
        nodes.forEach { it.recycle() }
    }
}

internal fun scorePollMs(showing: Boolean, misses: Int, saving: Boolean): Long = when {
    showing -> if (saving) 5_000L else 2_500L
    saving -> 30_000L
    misses > 5 -> 15_000L
    else -> 6_000L
}

internal fun CoroutineScope.watchPinnedScore(read: () -> Followed.Game?) = launch {
    val unlocked = combine(IslandBus.screenOn, IslandBus.keyguard, IslandBus.locked, IslandBus.overlayVisible) {
            on, keyguard, locked, visible -> on && !keyguard && !locked && visible
    }
    combine(SettingsRepo.state, ExtrasRepo.state, unlocked, IslandBus.live) { s, x, active, notifications ->
        canReadScore(s, x.pinnedGoogleScore, active, notifications.values.any {
            it.followed is Followed.Game && it.isFollowedBy(s) && (it.expiresAt == 0L || it.expiresAt > System.currentTimeMillis())
        })
    }.distinctUntilChanged().collectLatest { allowed ->
        if (!allowed) return@collectLatest
        var misses = 0
        try {
            while (isActive) {
                val result = withContext(Dispatchers.IO) { runCatching { read() }.getOrNull() }
                if (result != null) {
                    misses = 0
                    if (IslandBus.pinnedScore.value?.followed != result) {
                        IslandBus.pinnedScore.value = LiveInfo("google:pinned-score", GOOGLE_SCORES, LiveKind.GAME,
                            "", "", "", null, null, System.currentTimeMillis(), null, followed = result)
                    }
                } else if (++misses >= 2) IslandBus.pinnedScore.value = null
                delay(scorePollMs(IslandBus.pinnedScore.value != null, misses, IslandBus.powerSave.value))
            }
        } finally {
            IslandBus.pinnedScore.value = null
        }
    }
}
