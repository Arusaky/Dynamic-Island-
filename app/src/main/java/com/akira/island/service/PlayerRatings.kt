package com.akira.island.service

import com.akira.island.core.PlayerAction

/**
 * «Нравится» и «Не нравится» среди своих кнопок плеера (YouTube Music, Spotify, Яндекс Музыка…
 * кладут их в медиасессию рядом с паузой) и отмечены ли они уже.
 *
 * Подпись кнопки зависит от языка плеера («Me gusta» / «Deshacer "me gusta"», «Like» / «Unlike»…),
 * поэтому смотрим ещё и имя значка — оно от языка не зависит: у YouTube Music
 * `yt_outline_…_thumb_up` — не отмечено, `yt_fill_…_thumb_up` — отмечено.
 */
internal object PlayerRatings {
    /** Своя кнопка плеера: её действие, видимая подпись и имя ресурса значка ("", если неизвестно). */
    data class Button(val action: String, val name: String, val icon: String = "")

    fun classify(buttons: List<Button>): Pair<PlayerAction?, PlayerAction?> {
        var like: PlayerAction? = null
        var dislike: PlayerAction? = null
        for (b in buttons) {
            val label = "${b.action} ${b.name}".lowercase()
            val icon = b.icon.lowercase()
            val all = "$label $icon"
            val on = Undo.containsMatchIn(label) || Filled.containsMatchIn(icon) && !Outline.containsMatchIn(icon)
            when {
                Dislike.containsMatchIn(all) -> if (dislike == null) dislike = PlayerAction(b.action, on)
                Like.containsMatchIn(all) -> if (like == null) like = PlayerAction(b.action, on)
            }
        }
        return like to dislike
    }

    // «Ya no me gusta» — это отмена «нравится», а не «не нравится»
    private val Dislike = Regex(
        "dislike|не нрав|thumbs?.?down|(?<!ya )no me gusta|n[aã]o gost|n[aã]o curt|je n'aime pas|gefällt mir nicht|non mi piace|ban|block",
    )
    private val Like = Regex(
        "like|нрав|favou?rite|favorit|heart|thumbs?.?up|любим|избран|me gusta|gostei|curti|j'aime|gefällt|mi piace",
    )
    private val Undo = Regex(
        "unlike|un_like|undo|remove|убрать|удалить|отмен|deshacer|quitar|eliminar|ya no me gusta|desfazer|remover|" +
            "annuler|retirer|rückgängig|entfernen|annulla|rimuovi",
    )
    /** Залитый или выбранный значок — отмечено; контурный — нет. */
    private val Filled = Regex("(^|[_.])(fill|filled|solid|selected|active|checked|on)([_.]|$)")
    private val Outline = Regex("outline|border|empty|unselected|inactive|unchecked|(^|[_.])off([_.]|$)")
}
