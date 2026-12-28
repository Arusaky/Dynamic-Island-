package com.akira.island.data

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NewFeature {
    PLAYER_TIMEOUT, ALARM_LEAD, ALARM_TIMEOUT, ALARM_OFFSET, TIMER_NOTIFICATION, STRUCTURED_CARDS, QUICK_SHARE, FLIGHTS, FLIGHT_SOURCE, SCORES, SCORE_SOURCE, GOOGLE_SCORE,
    FLUID_MILK, ICON_SHAPE, UNREAD, AUTO_MESSAGES, HIGH_PRIORITY, CONVERSATIONS,
    EARBUD_SOURCE, ALARM_BANNER,
    DISMISS_SYSTEM, TAP_FEEDBACK, HOLD_FEEDBACK, SWIPE_FEEDBACK,
    RECENTS, ACTIVITY_QUEUE, PHONE_GESTURES, MINIMAL, GAME_PROFILE, MAP_PROFILE, AUTO_ACTIVITY, THIRD_CIRCLE, THIRD_SIZE, OPPOSITE_SIDES, CAMERA_REVEAL, CAMERA_RETRACT, PLAYER_KEYS, MY_TIMERS, ALARM_EDITOR,
    BRIEF_GESTURES, VPN_SHORTCUT, VPN_ACTION, FAHRENHEIT, COMPACT_WEATHER,
    CHINESE, HUNGARIAN,
    BACKUP,
    NOTCH, CUTOUT_WIDTH,
    NOTCH_CORNERS,
    SENSOR_DOTS, SENSOR_LEFT, GPS,
    CARD_LOOK,
    HIDE_MISSING_LYRICS,
    FOLLOW_VOCALS, VOCAL_SENSITIVITY, ACTIVITY_GLOW, GLOW_TORCH, GLOW_DOWNLOAD, GLOW_CHARGING, GLOW_VPN, GLOW_APPS, GLOW_PRIORITY, GLOW_GRADIENT, GLOW_PULSE, GLOW_ANIMATION;

    /** A section badge should always lead to a visible setting. */
    fun available(s: IslandSettings, x: ExtraSettings): Boolean = when (this) {
        PLAYER_TIMEOUT -> s.cardMedia
        ALARM_LEAD, ALARM_TIMEOUT, ALARM_OFFSET -> s.cardAlarm
        FLIGHT_SOURCE -> s.autoFlights
        SCORE_SOURCE, GOOGLE_SCORE -> s.autoScores
        EARBUD_SOURCE -> s.evHeadset
        ALARM_BANNER -> s.evAlarmSet
        TAP_FEEDBACK, HOLD_FEEDBACK, SWIPE_FEEDBACK -> s.haptics
        THIRD_CIRCLE -> s.bubble
        THIRD_SIZE, OPPOSITE_SIDES -> s.bubble && s.thirdActivity
        CAMERA_REVEAL, CAMERA_RETRACT -> s.hideIdle || s.idleHideSec > 0
        MY_TIMERS -> s.idleExpand
        VPN_ACTION -> x.vpnPackage.isNotBlank()
        COMPACT_WEATHER -> x.weatherEnabled
        CUTOUT_WIDTH, NOTCH_CORNERS -> s.notch
        SENSOR_LEFT -> s.sensorStatus
        HIDE_MISSING_LYRICS -> s.lyricsEnabled
        VOCAL_SENSITIVITY -> x.followVocals
        GLOW_TORCH, GLOW_DOWNLOAD, GLOW_CHARGING, GLOW_VPN, GLOW_APPS, GLOW_PRIORITY,
        GLOW_GRADIENT, GLOW_PULSE, GLOW_ANIMATION -> s.stateGlow
        else -> true
    }

    companion object {
        val cards = setOf(PLAYER_TIMEOUT, ALARM_LEAD, ALARM_TIMEOUT, ALARM_OFFSET, TIMER_NOTIFICATION, STRUCTURED_CARDS, QUICK_SHARE, FLIGHTS, FLIGHT_SOURCE, SCORES, SCORE_SOURCE, GOOGLE_SCORE)
        val messages = setOf(FLUID_MILK, ICON_SHAPE, UNREAD, AUTO_MESSAGES, HIGH_PRIORITY, CONVERSATIONS)
        val events = setOf(EARBUD_SOURCE, ALARM_BANNER)
        val gestures = setOf(DISMISS_SYSTEM, TAP_FEEDBACK, HOLD_FEEDBACK, SWIPE_FEEDBACK)
        val behavior = setOf(RECENTS, ACTIVITY_QUEUE, PHONE_GESTURES, MINIMAL, GAME_PROFILE, MAP_PROFILE, AUTO_ACTIVITY, THIRD_CIRCLE, THIRD_SIZE, OPPOSITE_SIDES, CAMERA_REVEAL, CAMERA_RETRACT, PLAYER_KEYS, MY_TIMERS, ALARM_EDITOR)
        val extras = setOf(BRIEF_GESTURES, VPN_SHORTCUT, VPN_ACTION, FAHRENHEIT, COMPACT_WEATHER)
        val languages = setOf(CHINESE, HUNGARIAN)
        val general = setOf(BACKUP)
        val placement = setOf(NOTCH, CUTOUT_WIDTH)
        val shape = setOf(NOTCH_CORNERS)
        val expansion = setOf(SENSOR_DOTS, SENSOR_LEFT, GPS)
        val colors = setOf(CARD_LOOK)
        val player = setOf(HIDE_MISSING_LYRICS)
        val effects = setOf(FOLLOW_VOCALS, VOCAL_SENSITIVITY, ACTIVITY_GLOW, GLOW_TORCH, GLOW_DOWNLOAD, GLOW_CHARGING, GLOW_VPN, GLOW_APPS, GLOW_PRIORITY, GLOW_GRADIENT, GLOW_PULSE, GLOW_ANIMATION)
        val functions = cards + messages + events + gestures + behavior + extras + languages + general
        val appearance = placement + shape + expansion + colors + player + effects
    }
}

internal class FeatureDiscovery {
    private val seenIds = MutableStateFlow<Set<String>>(emptySet())
    val seen = seenIds.asStateFlow()
    private var preferences: SharedPreferences? = null

    fun load(preferences: SharedPreferences) {
        this.preferences = preferences
        seenIds.value = preferences.getStringSet(KEY, emptySet()).orEmpty().toSet()
    }

    fun acknowledge(feature: NewFeature) {
        // Enum names are persisted so adding a new item cannot shift existing acknowledgements.
        if (feature.name in seenIds.value) return
        val updated = seenIds.value + feature.name
        preferences?.edit()?.putStringSet(KEY, updated)?.apply()
        seenIds.value = updated
    }

    private companion object {
        const val KEY = "seen_new_features_1_7_5"
    }
}
