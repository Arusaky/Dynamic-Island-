package com.akira.island.data

import com.akira.island.core.tr
import kotlinx.serialization.Serializable

/** Stable keys are shared with the overlay and backup files. */
internal enum class CardKind(private val ru: String, private val en: String) {
    MUSIC("Музыка", "Music"),
    MESSAGE("Уведомления", "Notifications"),
    TIMER("Таймер", "Timer"),
    CLOCK("Часы и быстрые действия", "Clock and shortcuts"),
    ALARM("Будильник", "Alarm"),
    STOPWATCH("Секундомер", "Stopwatch"),
    FLASH("Фонарик", "Flashlight"),
    CALL("Звонок", "Call"),
    CHARGE("Зарядка", "Charging"),
    DOWNLOAD("Загрузка", "Download"),
    LIVE("Живые активности", "Live activities"),
    EVENT("Другие события", "Other events");

    val title get() = tr(ru, en)
}

@Serializable
data class CardLook(
    val fill: Long,
    val opacity: Int,
    val density: Int,
    val edge: Long,
    val width: Float,
    val edgeOpacity: Int,
) {
    internal fun valid() = fill in 0L..0xffffffffL && edge in 0L..0xffffffffL &&
        opacity in 20..100 && density in 40..100 && width in 0f..6f && edgeOpacity in 0..100

    companion object {
        internal fun from(s: IslandSettings): CardLook {
            val line = s.resolveOutline(true)
            return CardLook(if (s.expandedColorEnabled) s.expandedColor else s.color,
                s.islandOpacity.coerceIn(20, 100), s.glassOpacity.coerceIn(40, 100), line.color,
                if (line.visible) line.edges.max() else 0f, line.opacity)
        }
    }
}

internal fun IslandSettings.withCardLook(look: CardLook?): IslandSettings =
    if (look == null || !look.valid()) this else copy(
        expandedColorEnabled = true, expandedColor = look.fill,
        islandOpacity = look.opacity, glassOpacity = look.density,
        expandedOutlineColor = look.edge, expandedOutlineWidth = look.width,
        expandedOutlineOpacity = look.edgeOpacity, expandedOutlineTopWidth = -1f,
        expandedOutlineRightWidth = -1f, expandedOutlineBottomWidth = -1f, expandedOutlineLeftWidth = -1f,
    )

@Serializable
enum class EventLight(private val ru: String, private val en: String) {
    DEFAULT("Общие настройки", "Use defaults"),
    STILL("Постоянное", "Steady"),
    BREATHE("Дыхание", "Breathing"),
    FLOW("Перелив", "Flow"),
    RAINBOW("Радуга", "Rainbow"),
    OFF("Выключено", "Off");
    val title get() = tr(ru, en)
}

internal fun ExtraSettings.validAppearance() =
    vocalSensitivity in 0..100 &&
        cardLooks.all { (key, look) -> CardKind.entries.any { it.name == key } && look.valid() } &&
        eventLights.keys.all { it in setOf("torch", "download", "charging", "vpn", "app") }
