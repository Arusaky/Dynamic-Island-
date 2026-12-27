package com.akira.island.data

import android.content.Context
import com.akira.island.core.tr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ContactShortcut(val name: String, val uri: String)

@Serializable
enum class BriefClockStyle {
    DIGITAL, SPLIT, ANALOG;

    val title: String get() = when (this) {
        DIGITAL -> tr("Цифровые", "Digital")
        SPLIT -> tr("Раздельные цифры", "Split digits")
        ANALOG -> tr("Аналоговые", "Analog")
    }
}

@Serializable
data class ExtraSettings(
    val fahrenheit: Boolean = false,
    val vpnPackage: String = "",
    val controls: Boolean = false,
    val steps: Boolean = false,
    val analogClock: Boolean = false,
    val apps: List<String> = emptyList(),
    val contacts: List<ContactShortcut> = emptyList(),
    val weatherEnabled: Boolean = false,
    val compactWeather: Boolean = false,
    val vpnAction: Boolean = false,
    val weatherCity: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val briefEnabled: Boolean = false,
    val briefClockStyle: BriefClockStyle = BriefClockStyle.DIGITAL,
    val alarmIconSeconds: Int = 0,
    val autoExpandActivities: Boolean = false,
    val autoExpandMessages: Boolean = false,
    val oppositeBubbles: Boolean = false,
    val followVocals: Boolean = false,
    /** Local opt-in only. Never import an authorization to read the Google score window. */
    val pinnedGoogleScore: Boolean = false,
    val vocalSensitivity: Int = 50,
    val cardLooks: Map<String, CardLook> = emptyMap(),
    val eventLights: Map<String, EventLight> = emptyMap(),
)

/** Optional panel preferences are separate from the island layout migration. */
object ExtrasRepo {
    val state = MutableStateFlow(ExtraSettings())
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var prefs: android.content.SharedPreferences? = null
    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.applicationContext.getSharedPreferences("island_extras", Context.MODE_PRIVATE)
        runCatching { prefs?.getString("settings", null) }.getOrNull()?.let { raw ->
            runCatching { json.decodeFromString<ExtraSettings>(raw) }.onSuccess { state.value = it }
        }
    }
    private val writer = PreferenceWriter<ExtraSettings>({ json.encodeToString(ExtraSettings.serializer(), it) }) { text ->
        prefs?.edit()?.putString("settings", text)?.apply()
    }
    fun flush() = writer.flush()
    @Synchronized fun update(block: ExtraSettings.() -> ExtraSettings) {
        val next = state.value.block()
        if (next == state.value) return
        writer.submit(next)
        state.value = next
    }
}
