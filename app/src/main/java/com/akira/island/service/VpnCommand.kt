package com.akira.island.service

/** Never guess at a toggle, remote input, subscription or unrelated notification action. */
internal fun vpnCommandMatches(label: String?, active: Boolean): Boolean = when (label?.trim()?.lowercase()) {
    "connect", "connect vpn", "подключить", "подключить vpn", "включить vpn" -> !active
    "disconnect", "disconnect vpn", "отключить", "отключить vpn", "выключить vpn" -> active
    else -> false
}
