package com.akira.island.core

import java.util.Locale

/** Only allow-listed status fragments reach the island, never the full ticket or a file name. */
sealed interface Followed {
    data class Share(val sending: Boolean, val fraction: Double?, val complete: Boolean) : Followed
    data class Flight(val code: String, val gate: String?, val status: String?, val localTime: String?,
        val gateChangedAt: Long = 0) : Followed
    data class Game(val home: String, val away: String, val left: Int, val right: Int,
        val stage: String, val finished: Boolean, val event: String? = null) : Followed
}

internal object FollowParser {
    private val flight = Regex("""([A-Z0-9]{2})\s?(\d{1,4}[A-Z]?)""")
    private val teams = Regex("""([A-ZА-ЯЁІЇЄ]{2,5})\s+([A-ZА-ЯЁІЇЄ]{2,5})""")
    private val otherFlight = Regex("""(?i)\b([A-Z][A-Z0-9]|[0-9][A-Z])\s?\d{1,4}[A-Z]?\b""")
    private val gate = Regex("""(?iu)\b(?:gate|выход|гейт|вихід)\s*[:№]?\s*([a-zа-я]?\d{1,3}[a-zа-я]?)\b""")
    private val phase = Regex("""(?iu)\b(boarding closed|boarding|delayed|cancelled|canceled|departed|landed|посадка|задержан|вылетел|отменён|скасовано|затримано)\b""")
    // Display provider-local time verbatim only when explicitly labelled as local.
    private val time = Regex("""(?iu)\b([01]\d|2[0-3]):[0-5]\d\s*(?:local|местн|місц)\b""")
    private val scoreboard = Regex("""(?iu)\b([A-ZА-ЯЁІЇЄ]{2,5})\s+\d{1,3}\s*[:–—-]\s*\d{1,3}\s+([A-ZА-ЯЁІЇЄ]{2,5})\b""")
    private val separator = Regex("""[·•|,;\n]+""")
    private val gameStage = Regex("""(?iu)\b(full time|ft|final|завершён|завершен|кінець матчу|live|ht|half[- ]time|перерыв|перерва|\d{1,3}(?:\+\d{1,2})?['’′])(?=\W|$)""")
    private val matchEvent = Regex("""(?iu)\b(goal disallowed|goal|red card|yellow card|penalty|гол отменён|гол|красная карточка|ж[ёе]лтая карточка|пенальти|червона картка|жовта картка)\b""")
    private val end = Regex("(?iu)full time|ft|final|завершён|завершен|кінець матчу")
    private val outgoing = Regex("""(?iu)\b(sending|отправка|отправляем|надсилання)\b""")
    private val incoming = Regex("""(?iu)\b(receiving|получение|приём|получаем|отримання)\b""")
    private val success = Regex("""(?iu)^(?:quick share[: •-]+)?(?:\d+ )?(?:files? |файл(?:ы)? )?(sent|received|отправлен[ыо]?|получен[ыо]?)(?: successfully)?[.!]?$""")
    private val failure = Regex("(?iu)failed|cancel|error|declined|couldn.t|ошиб|отмен|отклон|не удалось|скасов")

    fun code(input: String): String? {
        val parts = flight.matchEntire(input.trim().uppercase(Locale.ROOT)) ?: return null
        if (parts.groupValues[1].none { it.isLetter() }) return null
        return parts.groupValues[1] + " " + parts.groupValues[2]
    }

    fun clubs(input: String): String? {
        val (_, a, b) = teams.matchEntire(input.trim().uppercase(Locale.ROOT))?.groupValues ?: return null
        return if (a == b) null else "$a $b"
    }

    fun detectFlight(text: String, old: Followed.Flight?, posted: Long): Followed.Flight? {
        val fields = gate.replace(time.replace(text, " "), " ")
        val candidate = otherFlight.findAll(fields).mapNotNull { code(it.value) }.distinct().singleOrNull() ?: return null
        return flight(candidate, text, old, posted)
    }

    fun detectGame(text: String): Followed.Game? {
        val (home, away) = scoreboard.find(text)?.destructured ?: return null
        return game("$home $away", text)
    }

    fun flight(selection: String, text: String, old: Followed.Flight?, posted: Long): Followed.Flight? {
        val code = code(selection) ?: return null
        val selected = Regex("(?i)\\b" + code.replace(" ", "\\s?") + "\\b")
        if (!selected.containsMatchIn(text)) return null
        if (otherFlight.findAll(gate.replace(time.replace(text, " "), " ")).any { code(it.value) != code }) return null
        val gates = gate.findAll(text).map { it.groupValues[1].uppercase(Locale.ROOT) }.distinct().toList()
        if (gates.size > 1) return null
        val g = gates.singleOrNull()
        // Strip other verified fields first. A boarding pass or a negated status is not a phase.
        val rest = selected.replace(gate.replace(time.replace(text, " · "), " · "), " · ")
        val stages = separator.split(rest).map { it.trim(' ', ':', '-', '–', '—') }.filter { phase.matches(it) }.distinct()
        if (stages.size > 1 || time.findAll(text).map { it.value }.distinct().count() > 1) return null
        val stage = stages.singleOrNull()
        if (g == null && stage == null) return null
        val changed = when {
            g == null || old?.code != code || old.gate == null -> 0L
            old.gate != g -> posted
            else -> old.gateChangedAt
        }
        return Followed.Flight(code, g, stage, time.find(text)?.value, changed)
    }

    fun game(selection: String, text: String): Followed.Game? {
        val (home, away) = clubs(selection)?.split(" ") ?: return null
        if (scoreboard.findAll(text).map { it.value }.distinct().count() != 1) return null
        // Interpret status fields, not arbitrary commentary ("semi-final", "no goal").
        val fields = separator.split(scoreboard.replace(text, " · ")).map { it.trim() }
        val stages = fields.filter { gameStage.matches(it) }.distinct()
        if (stages.any { end.matches(it) } && stages.any { !end.matches(it) }) return null
        val stage = stages.firstOrNull { !it.equals("live", true) } ?: stages.firstOrNull() ?: return null
        val score = Regex("""(?iu)\b$home\s+(\d{1,3})\s*[:–—-]\s*(\d{1,3})\s+$away\b""").find(text) ?: return null
        return Followed.Game(home, away, score.groupValues[1].toInt(), score.groupValues[2].toInt(),
            stage, end.matches(stage), fields.filter { matchEvent.matches(it) }.distinct().singleOrNull())
    }

    fun acceptsMatch(started: Long, posted: Long, finished: Boolean): Boolean {
        // An existing live score may seed the card. Old results must never end a new selection.
        val hour = 3_600_000L
        return started > 0 && posted - started in (if (finished) 0L else -6 * hour)..12 * hour
    }

    fun matchExpiry(started: Long, posted: Long, finished: Boolean, priorFinalUntil: Long?): Long? {
        if (!acceptsMatch(started, posted, finished)) return null
        if (priorFinalUntil != null) return priorFinalUntil.takeIf { finished && posted < it }
        return posted + if (finished) 8000L else 6 * 3_600_000L
    }

    fun share(pkg: String, channel: String?, title: String, text: String, active: Boolean,
        value: Int?, max: Int, indefinite: Boolean, old: Followed.Share?): Followed.Share? {
        if (pkg != "com.samsung.android.app.sharelive" && !(pkg == "com.google.android.gms" &&
            channel?.lowercase(Locale.ROOT) in setOf("nearby_sharing", "nearby_share", "quick_share"))) return null
        if (failure.containsMatchIn("$title $text")) return null
        if (!active && old != null && !old.complete) {
            val result = success.matchEntire(title.trim())?.groupValues?.get(1) ?: return null
            val sent = result.equals("sent", true) || result.startsWith("отправ", true)
            return if (sent == old.sending) old.copy(complete = true, fraction = null) else null
        }
        if (!active) return null
        val send = outgoing.containsMatchIn(title)
        if (send == incoming.containsMatchIn(title)) return null
        val progress = transferSnapshot(value, max, indefinite, true, 0)
        return Followed.Share(send, progress?.fraction, false)
    }
}
