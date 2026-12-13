package com.akira.island.service

import android.app.Notification
import android.service.notification.StatusBarNotification
import com.akira.island.core.*
import com.akira.island.data.*

internal data class FollowFilters(val quick: Boolean, val flightApp: String, val number: String,
    val matchApp: String, val teams: String, val startedAt: Long) {
    fun accepts(pkg: String) = pkg == flightApp || pkg == matchApp ||
        quick && (pkg == "com.google.android.gms" || pkg == "com.samsung.android.app.sharelive")
}

internal fun IslandSettings.followFilters() = FollowFilters(quickShare, flightApp, flightNumber, matchApp, matchTeams, matchStartedAt)
internal fun LiveInfo.isFollowedBy(s: IslandSettings): Boolean = s.msgAppRules[pkg] != AppRule.NEVER &&
    when (val card = followed) {
        is Followed.Share -> s.quickShare
        is Followed.Flight -> s.flightApp == pkg && s.flightNumber == card.code
        is Followed.Game -> s.matchApp == pkg && s.matchTeams == "${card.home} ${card.away}"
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
    val card = share ?: (if (f.flightApp == pkg) FollowParser.flight(f.number, text,
        oldFlight?.followed as? Followed.Flight, posted) else null)
        ?: (if (f.matchApp == pkg) FollowParser.game(f.teams, text) else null) ?: return null
    val kind = when (card) {
        is Followed.Share -> LiveKind.SHARE
        is Followed.Flight -> LiveKind.FLIGHT
        is Followed.Game -> LiveKind.GAME
    }
    val old = if (kind == LiveKind.SHARE) previous else all.values.firstOrNull { it.kind == kind }
    if (old != null && old.postTime > posted) return old.takeIf { it.key == sbn.key }
    val expires = when (card) {
        is Followed.Share -> if (card.complete) posted + 3000 else 0L
        is Followed.Game -> FollowParser.matchExpiry(f.startedAt, posted, card.finished,
            old?.takeIf { (it.followed as? Followed.Game)?.finished == true }?.expiresAt)
            ?: return old?.takeIf { it.key == sbn.key }
        is Followed.Flight -> posted + 24 * 3600000L
    }
    return LiveInfo(sbn.key, pkg, kind, "", "", "", null, null, posted, null, expiresAt = expires, followed = card)
}
