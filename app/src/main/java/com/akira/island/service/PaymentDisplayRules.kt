package com.akira.island.service

/** Empty expanded notification text must not hide its populated normal text. */
internal fun paymentNotificationBody(bigText: String?, text: String?): String =
    bigText?.takeIf(String::isNotBlank) ?: text.orEmpty()

/** Preserve settling for ordinary UI changes, but never absorb a new explicit success into baseline. */
internal fun paymentBaselinePending(elapsedMs: Long, baseline: Set<String>, texts: Set<String>): Boolean =
    elapsedMs < 500 && texts.none { it !in baseline && PayScreenParser.paid(it) }

private val inProgress = Regex("pending|processing payment|payment in progress|authori[sz]ation required|в обработке|обрабатывается|ожидает подтверждения|подтвердите оплату", RegexOption.IGNORE_CASE)

internal fun paymentPending(text: String): Boolean = inProgress.containsMatchIn(text)

internal fun suppressStalePaymentHint(elapsedMs: Long, sameWallet: Boolean, confirmed: Boolean) =
    elapsedMs in 0L..2500L && (sameWallet || !confirmed)
