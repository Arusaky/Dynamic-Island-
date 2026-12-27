package com.akira.island.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.audiofx.Visualizer
import android.os.SystemClock
import com.akira.island.core.IslandBus
import com.akira.island.data.ExtrasRepo
import com.akira.island.data.SettingsRepo
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal enum class VoiceStatus { IDLE, ACTIVE, DENIED, UNSUPPORTED, SILENT }

internal fun canMeasureVoice(optedIn: Boolean, visible: Boolean, playing: Boolean, locked: Boolean,
                             call: Boolean, reduced: Boolean, consumers: Int): Boolean =
    optedIn && visible && playing && !locked && !call && !reduced && consumers > 0

/** Output spectrum only. Inspired by somedev277's VoiceMeter in #77.
 * Only real player indicators subscribe. Switching player, lock, a call or last
 * subscriber leaving cancels the IO loop and releases the effect before reuse. */
internal object VoiceMeter {
    private val samples = MutableStateFlow<VoiceAnalyzer.Frame?>(null)
    val frames = samples.asStateFlow()
    private val state = MutableStateFlow(VoiceStatus.IDLE)
    val status = state.asStateFlow()
    private val session = Mutex()

    suspend fun monitor(context: Context) {
        val display = combine(IslandBus.screenOn, IslandBus.overlayVisible, IslandBus.shadeOpen,
            IslandBus.locked, IslandBus.keyguard) { screen, overlay, shade, locked, keyguard ->
            screen && overlay && !shade && !locked && !keyguard
        }.distinctUntilChanged()
        val preferences = combine(ExtrasRepo.state, SettingsRepo.state, IslandBus.powerSave) { x, s, saving ->
            x.followVocals && s.enabled && s.liveEqualizer && !saving
        }.distinctUntilChanged()
        combine(display, preferences, IslandBus.media, IslandBus.calls, samples.subscriptionCount) {
            visible, optedIn, media, calls, count ->
            media?.takeIf {
                canMeasureVoice(optedIn, visible, it.playing && !it.loading,
                    IslandBus.keyguard.value, calls.isNotEmpty(), SettingsRepo.current.reduceEffects, count)
            }?.key
        }.distinctUntilChanged().collectLatest { key ->
            if (key != null) session.withLock {
                try {
                    withContext(Dispatchers.IO) {
                        // A VoIP call might not expose a call notification. Pause the
                        // output effect even then. Check only while the bars are visible.
                        val audio = context.getSystemService(AudioManager::class.java)
                        flow {
                            while (currentCoroutineContext().isActive) {
                                emit(runCatching { audio.mode == AudioManager.MODE_NORMAL }.getOrDefault(false))
                                delay(500)
                            }
                        }.distinctUntilChanged().collectLatest { normal ->
                            if (normal) readOutput(context) else state.value = VoiceStatus.IDLE
                        }
                    }
                } finally {
                    samples.value = null
                    state.value = VoiceStatus.IDLE
                }
            }
        }
    }

    private suspend fun readOutput(context: Context) {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            state.value = VoiceStatus.DENIED
            awaitCancellation()
        }
        var effect: Visualizer? = null
        try {
            val v = Visualizer(0)
            effect = v
            val sizes = Visualizer.getCaptureSizeRange()
            check(v.setEnabled(false) == Visualizer.SUCCESS)
            check(v.setCaptureSize(1024.coerceIn(sizes.first(), sizes.last())) == Visualizer.SUCCESS)
            v.setScalingMode(Visualizer.SCALING_MODE_AS_PLAYED)
            check(v.setEnabled(true) == Visualizer.SUCCESS)
            val buffer = ByteArray(v.captureSize)
            val hz = v.samplingRate / 1000f
            check(hz > 0 && buffer.size >= 8)
            val analyzer = VoiceAnalyzer { ExtrasRepo.state.value.vocalSensitivity / 100f }
            var last = SystemClock.elapsedRealtime()
            while (currentCoroutineContext().isActive) {
                val tick = SystemClock.elapsedRealtime()
                check(v.getFft(buffer) == Visualizer.SUCCESS)
                val frame = analyzer.analyze(buffer, hz, (tick - last).toFloat())
                last = tick
                samples.value = frame.takeUnless { analyzer.silent }
                state.value = if (analyzer.silent) VoiceStatus.SILENT else VoiceStatus.ACTIVE
                delay(if (SettingsRepo.current.fxRate.fps == 30) 33L else 17L)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            state.value = VoiceStatus.DENIED
        } catch (_: RuntimeException) {
            state.value = VoiceStatus.UNSUPPORTED
        } catch (_: LinkageError) {
            state.value = VoiceStatus.UNSUPPORTED
        } finally {
            samples.value = null
            runCatching { effect?.release() }
        }
        // Keep the reason visible until the session or user preference changes.
        awaitCancellation()
    }
}
