package com.akira.island.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import com.akira.island.core.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Immutable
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

@Immutable
@Serializable
data class ExtraSettings(
    val controls: Boolean = false,
    val steps: Boolean = false,
    val analogClock: Boolean = false,
    val apps: List<String> = emptyList(),
    val contacts: List<ContactShortcut> = emptyList(),
    val weatherEnabled: Boolean = false,
    val weatherCity: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val briefEnabled: Boolean = false,
    val briefClockStyle: BriefClockStyle = BriefClockStyle.DIGITAL,
)

/** Optional panel preferences are separate from the island layout migration. */
object ExtrasRepo {
    private const val KEY = "settings"
    val state = MutableStateFlow(ExtraSettings())
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    @OptIn(ExperimentalCoroutinesApi::class)
    private val saveDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val saveScope = CoroutineScope(SupervisorJob() + saveDispatcher)
    private val writeLock = Any()
    private var prefs: SharedPreferences? = null
    private var dirtySnapshot: ExtraSettings? = null
    private var persistJob: Job? = null

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.applicationContext.getSharedPreferences("island_extras", Context.MODE_PRIVATE)
        prefs?.getString(KEY, null)?.let { raw ->
            runCatching { json.decodeFromString<ExtraSettings>(raw) }.onSuccess { state.value = it }
        }
    }

    fun update(block: ExtraSettings.() -> ExtraSettings) {
        val next = state.value.block()
        state.value = next
        synchronized(writeLock) {
            if (prefs == null) return
            dirtySnapshot = next
            persistJob?.cancel()
            persistJob = saveScope.launch {
                delay(250)
                writePending()
            }
        }
    }

    private fun writePending() {
        val snapshot: ExtraSettings
        val target: SharedPreferences
        synchronized(writeLock) {
            snapshot = dirtySnapshot ?: return
            target = prefs ?: return
            dirtySnapshot = null
        }
        target.edit().putString(KEY, json.encodeToString(ExtraSettings.serializer(), snapshot)).apply()
    }

    fun flush() {
        val snapshot: ExtraSettings
        val target: SharedPreferences
        synchronized(writeLock) {
            persistJob?.cancel()
            persistJob = null
            snapshot = dirtySnapshot ?: return
            target = prefs ?: return
            dirtySnapshot = null
        }
        target.edit().putString(KEY, json.encodeToString(ExtraSettings.serializer(), snapshot)).apply()
    }
}
