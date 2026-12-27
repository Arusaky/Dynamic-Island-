package com.akira.island.service

import android.app.Notification
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.asImageBitmap
import android.service.notification.StatusBarNotification
import com.akira.island.core.*
import com.akira.island.data.*

internal data class FollowFilters(val quick: Boolean, val flights: Boolean, val flightApp: String,
    val scores: Boolean, val matchApp: String) {
    fun flight(pkg: String) = flights && (flightApp.isBlank() || flightApp == pkg)
    fun game(pkg: String) = scores && (matchApp.isBlank() || matchApp == pkg)
    fun accepts(pkg: String) = flight(pkg) || game(pkg) ||
        quick && (pkg == "com.google.android.gms" || pkg == "com.samsung.android.app.sharelive")
}

internal fun IslandSettings.followFilters() = FollowFilters(quickShare, autoFlights, flightApp, autoScores, matchApp)
internal fun LiveInfo.isFollowedBy(s: IslandSettings): Boolean = s.msgAppRules[pkg] != AppRule.NEVER &&
    when (followed) {
        is Followed.Share -> s.quickShare
        is Followed.Flight -> s.followFilters().flight(pkg)
        is Followed.Game -> s.followFilters().game(pkg)
        null -> false
    }

internal fun followActivity(sbn: StatusBarNotification, ongoing: Boolean, value: Int?, max: Int,
    indefinite: Boolean): LiveInfo? {
    val f = SettingsRepo.current.followFilters()
    val pkg = sbn.packageName
    if (!f.accepts(pkg)) return null
    val n = sbn.notification
    if (n.category == Notification.CATEGORY_MESSAGE || n.category == Notification.CATEGORY_EMAIL ||
        n.extras.containsKey(Notification.EXTRA_MESSAGES)) return null
    fun part(key: String) = n.extras.getCharSequence(key)?.take(256)?.toString().orEmpty()
    val title = part(Notification.EXTRA_TITLE)
    val text = listOf(title, part(Notification.EXTRA_TEXT), part(Notification.EXTRA_BIG_TEXT),
        part(Notification.EXTRA_SUB_TEXT)).distinct().joinToString(" · ")
    val all = IslandBus.live.value
    val previous = all[sbn.key]
    val posted = sbn.postTime
    val share = if (f.quick) FollowParser.share(pkg, n.channelId,
        title, text, ongoing || (max > 0 && value != null && value in 0 until max) || indefinite,
        value, max, indefinite, previous?.followed as? Followed.Share) else null
    val oldFlight = all.values.firstOrNull { it.kind == LiveKind.FLIGHT && it.pkg == pkg }
    fun score(): Followed.Game? {
        if (!f.game(pkg)) return null
        FollowParser.detectGame(text)?.let { return it }
        if (pkg != GOOGLE_SCORES) return null
        val lines = n.extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES).orEmpty().take(8)
            .map { it.take(100).toString() }
        return GoogleScore.parse(listOf(text) + lines, identified = false)
    }
    val card = share ?: (if (f.flight(pkg)) FollowParser.detectFlight(text,
        oldFlight?.followed as? Followed.Flight, posted) else null) ?: score() ?: return null
    val kind = when (card) {
        is Followed.Share -> LiveKind.SHARE
        is Followed.Flight -> LiveKind.FLIGHT
        is Followed.Game -> LiveKind.GAME
    }
    val old = if (kind == LiveKind.SHARE) previous else all.values.firstOrNull { it.kind == kind }
    if (old != null && old.postTime > posted) return old.takeIf { it.key == sbn.key }
    val expires = when (card) {
        is Followed.Share -> if (card.complete) posted + 3000 else 0L
        is Followed.Game -> {
            val sameGame = previous?.takeIf {
                val game = it.followed as? Followed.Game
                game?.home == card.home && game.away == card.away && posted - it.postTime in 0..6 * 3_600_000L
            }
            // A correction must not restart the eight-second display of the final score.
            val finalUntil = sameGame?.takeIf { (it.followed as? Followed.Game)?.finished == true }?.expiresAt
            FollowParser.matchExpiry(sameGame?.postTime ?: posted, posted, card.finished, finalUntil) ?: return previous
        }
        is Followed.Flight -> posted + 24 * 3600000L
    }
    return LiveInfo(sbn.key, pkg, kind, "", "", "", null, null, posted, null, expiresAt = expires, followed = card)
}


/** Do not reuse the app badge or an arbitrary notification photo as a team logo. */
internal fun LiveInfo.teamLogos(context: android.content.Context, n: Notification): LiveInfo {
    val game = followed as? Followed.Game ?: return this
    if (android.os.Build.VERSION.SDK_INT < 28) return this
    return runCatching {
        @Suppress("DEPRECATION")
        val participants = n.extras.getParcelableArrayList<android.app.Person>(Notification.EXTRA_PEOPLE_LIST)
            ?.take(16) ?: return this
        fun logo(team: String) = participants.singleOrNull { it.name?.toString()?.trim().equals(team, true) }
            ?.icon?.takeIf { it.type == android.graphics.drawable.Icon.TYPE_BITMAP ||
                it.type == android.graphics.drawable.Icon.TYPE_ADAPTIVE_BITMAP }
            ?.loadDrawable(context)?.toBitmap(72, 72)?.asImageBitmap()
        copy(homeLogo = logo(game.home), awayLogo = logo(game.away))
    }.getOrDefault(this)
}
