package com.akira.island.service

/** Only labelled component levels. No vendor Bluetooth APIs, no guesses from the combined value. */
data class EarbudLevels(val left: Int, val right: Int, val case: Int?)

private val component = Regex(
    """(?iu)(?<![\p{L}\d])(left|right|case|l|r|левый|правый|лев|прав|кейс|футляр|л|п)(?:\s+(?:earbud|наушник))?[\s:·–-]*(\d{1,3})\s*%"""
)

internal fun earbudLevels(text: String): EarbudLevels? {
    val readings = mutableMapOf<Char, Int>()
    for (match in component.findAll(text.take(512))) {
        val key = when (match.groupValues[1].lowercase().first()) {
            'l', 'л' -> 'L'
            'r', 'п' -> 'R'
            else -> 'C'
        }
        val value = match.groupValues[2].toInt()
        if (value !in 0..100 || readings.put(key, value)?.let { it != value } == true) return null
    }
    return EarbudLevels(readings['L'] ?: return null, readings['R'] ?: return null, readings['C'])
}
