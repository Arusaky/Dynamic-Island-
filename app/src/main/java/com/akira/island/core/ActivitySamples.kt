package com.akira.island.core

import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** The platform does not identify a generic transfer as Quick Share. Only a verified
 * provider may supply direction/completion. Losing the source always drops the card. */
internal enum class TransferStage { GENERIC, RECEIVING, SENDING, CONFIRMED }
internal data class TransferSnapshot(val stage: TransferStage, val fraction: Double?, val expires: Long?)

internal fun transferSnapshot(value: Int?, max: Int, indefinite: Boolean, active: Boolean, now: Long,
    verifiedDirection: TransferDirection? = null, confirmedAt: Long? = null): TransferSnapshot? {
    if (!active) return null
    val known = value?.takeIf { !indefinite && max > 0 && it in 0..max }?.toDouble()?.div(max)
    if (verifiedDirection == null) return TransferSnapshot(TransferStage.GENERIC, known, null)
    if (confirmedAt != null) return if (now - confirmedAt in 0 until 3000L)
        TransferSnapshot(TransferStage.CONFIRMED, known, confirmedAt + 3000L) else null
    return TransferSnapshot(if (verifiedDirection == TransferDirection.DOWN) TransferStage.RECEIVING
        else TransferStage.SENDING, known, null)
}

internal data class FlightSnapshot(val id: String, val code: String, val gate: String?, val stage: String,
    val departureUtc: Long, val zoneId: String, val updated: Long) {
    fun departure(locale: Locale, systemFormat: DateFormat? = null): String? {
        if (zoneId !in TimeZone.getAvailableIDs() || departureUtc <= 0) return null
        val format = systemFormat?.clone() as? DateFormat ?: DateFormat.getTimeInstance(DateFormat.SHORT, locale)
        format.timeZone = TimeZone.getTimeZone(zoneId)
        return format.format(Date(departureUtc))
    }
    fun gateChanged(old: FlightSnapshot?) = old != null && id == old.id && updated > old.updated &&
        !gate.isNullOrBlank() && !old.gate.isNullOrBlank() && gate != old.gate
}

internal data class MatchSnapshot(val id: String, val home: String, val away: String, val left: Int,
    val right: Int, val event: String?, val updated: Long, val final: Boolean = false) {
    fun score(locale: Locale): String {
        val n = NumberFormat.getIntegerInstance(locale)
        return "\u2066$home  ${n.format(left)} – ${n.format(right)}  $away\u2069"
    }
}

internal fun selectedMatch(id: String?, old: MatchSnapshot?, next: MatchSnapshot?): MatchSnapshot? {
    if (id.isNullOrBlank() || next == null) return null
    val previous = old?.takeIf { it.id == id }
    if (next.id != id || next.left < 0 || next.right < 0 || next.home.isBlank() || next.away.isBlank() ||
        next.updated < 0 || previous != null && (previous.final || previous.updated >= next.updated)) return previous
    return next
}

internal fun staleSample(updated: Long, now: Long) = updated < 0 || now < updated || now - updated >= 120_000L
