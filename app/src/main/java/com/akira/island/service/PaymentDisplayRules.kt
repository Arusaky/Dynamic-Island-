package com.akira.island.service

/** Empty expanded notification text must not hide its populated normal text. */
internal fun paymentNotificationBody(bigText: String?, text: String?): String =
    bigText?.takeIf(String::isNotBlank) ?: text.orEmpty()

/** Preserve settling for ordinary UI changes, but never absorb a new explicit success into baseline. */
internal fun paymentBaselinePending(elapsedMs: Long, baseline: Set<String>, texts: Set<String>): Boolean =
    elapsedMs < 500 && texts.none { it !in baseline && PayScreenParser.paid(it) }

private val inProgress = Regex("pending|processing payment|payment in progress|awaiting payment|waiting for payment|payment requested|ожидание оплаты|ожидает оплаты|ожидаем оплату|оплата обрабатывается|authori[sz]ation required|в обработке|обрабатывается|ожидает подтверждения|подтвердите оплату", RegexOption.IGNORE_CASE)

internal fun paymentPending(text: String): Boolean = inProgress.containsMatchIn(text)

private val completedDebit = Regex(
    """списано|списали|оплата произведена|покупка успешно|\b(?:charged|spent|debited)\b|purchase completed|payment received by merchant|transaksi berhasil|pago aprobado|pagamento efetuado|zahlung erfolgreich|achat effectué|paiement effectué|ödeme başarılı""",
    RegexOption.IGNORE_CASE,
)
private val futureDebit = Regex(
    """будет списан|ожидается списание|планируется|запланирован|will be charged|to be charged|may be charged|not charged|not debited|payment request|refund|возврат""",
    RegexOption.IGNORE_CASE,
)

internal fun confirmsPaymentNotification(text: String): Boolean =
    !futureDebit.containsMatchIn(text) && !PayScreenParser.failure(text) && !paymentPending(text) &&
        (PayScreenParser.paid(text) || completedDebit.containsMatchIn(text))

internal fun suppressStalePaymentHint(elapsedMs: Long, sameWallet: Boolean, confirmed: Boolean) =
    elapsedMs in 0L..2500L && (sameWallet || !confirmed)
