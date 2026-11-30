package com.akira.island.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import android.os.SystemClock
import android.view.Display
import androidx.core.content.ContextCompat
import com.akira.island.core.IslandBus
import com.akira.island.data.SettingsRepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.ln1p
import kotlin.math.sqrt

internal object PlayerSpectrum {
    data class Frame(val track: String, val levels: List<Float>)

    val frame = MutableStateFlow<Frame?>(null)
    private val capture = Mutex()

    suspend fun monitor(context: Context) {
        val settings = combine(SettingsRepo.state, IslandBus.powerSave) { settings, saving ->
            settings.audioReactiveEqualizer && settings.forPowerSave(saving).liveEqualizer
        }
        val player = IslandBus.media.map { it?.takeIf { media -> media.playing && !media.loading && media.localPlayback }?.key }
        val visible = combine(IslandBus.overlayVisible, IslandBus.screenOn, IslandBus.displayState, IslandBus.keyguard, IslandBus.calls) {
            overlay, screen, display, keyguard, calls -> overlay && screen && display != Display.STATE_OFF && !keyguard && calls.isEmpty()
        }
        combine(settings, player, visible, frame.subscriptionCount) { enabled, track, shown, listeners ->
            track?.takeIf { enabled && shown && listeners > 0 }
        }.distinctUntilChanged().collectLatest { track ->
            if (track != null && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                withContext(Dispatchers.IO) { capture.withLock { sample(track) } }
            }
        }
    }

    private suspend fun sample(track: String) {
        val visualizer = runCatching { Visualizer(0) }.getOrNull() ?: return
        try {
            val size = runCatching {
                val range = Visualizer.getCaptureSizeRange()
                val captureSize = 1024.coerceIn(range[0], range[1])
                check(visualizer.setCaptureSize(captureSize) == Visualizer.SUCCESS)
                check(visualizer.setEnabled(true) == Visualizer.SUCCESS)
                captureSize
            }.getOrNull() ?: return
            val fft = ByteArray(size)
            var previous = List(5) { 0.18f }
            var lastSignalAt = SystemClock.elapsedRealtime()
            while (currentCoroutineContext().isActive) {
                val levels = runCatching {
                    if (visualizer.getFft(fft) != Visualizer.SUCCESS) return@runCatching null
                    spectrumLevels(fft, visualizer.samplingRate / 1000)
                }.getOrNull() ?: break
                previous = levels.mapIndexed { i, target ->
                    val old = previous[i]
                    old + (target - old) * if (target > old) 0.72f else 0.34f
                }
                val now = SystemClock.elapsedRealtime()
                if (fft.any { it != 0.toByte() }) lastSignalAt = now
                frame.value = if (now - lastSignalAt < 3_000) Frame(track, previous) else null
                val fps = SettingsRepo.current.fxRate.fps.takeIf { it > 0 } ?: 60
                delay(1000L / fps)
            }
        } finally {
            runCatching { visualizer.release() }
            frame.value = null
        }
    }
}

private val bandEdges = intArrayOf(35, 150, 400, 1100, 3200, 8500)

/** Android supplies signed real/imaginary FFT bytes, with DC and Nyquist packed in the first pair. */
internal fun spectrumLevels(fft: ByteArray, sampleRateHz: Int): List<Float> {
    if (fft.size < 4 || sampleRateHz <= 0) return List(5) { 0.15f }
    val binWidth = sampleRateHz.toFloat() / fft.size
    return (0 until bandEdges.lastIndex).map { band ->
        val first = kotlin.math.ceil(bandEdges[band] / binWidth).toInt().coerceAtLeast(1)
        val end = kotlin.math.ceil(bandEdges[band + 1] / binWidth).toInt().coerceAtMost(fft.size / 2)
        var power = 0f
        for (bin in first until end) {
            val real = fft[2 * bin].toInt()
            val imag = fft[2 * bin + 1].toInt()
            power += real * real + imag * imag
        }
        val magnitude = sqrt(power / (end - first).coerceAtLeast(1))
        0.15f + 0.85f * (ln1p(magnitude * 0.18f) / ln1p(24f)).coerceIn(0f, 1f)
    }
}
