package com.akira.island.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import com.akira.island.core.IslandBus
import com.akira.island.data.FxRate
import com.akira.island.data.SettingsRepo

/** Что сейчас с «Следовать за голосом» — для подсказки в настройках. */
enum class VoiceStatus { OFF, LISTENING, NO_PERMISSION, UNAVAILABLE, NO_SIGNAL }

/**
 * Слушает звук, который играет телефон, через Visualizer Android (общий выход, сессия 0) и пропускает его
 * через [VoiceAnalyzer]. Микрофон не трогает, звук не хранит и никуда не отправляет: только читает спектр и
 * кладёт число в [IslandBus.voice]. Разрешение на запись звука Android требует для Visualizer общего выхода.
 * Работает, только пока играет музыка, экран включён и опция включена.
 *
 * - Звук читается так, как играет (SCALING_MODE_AS_PLAYED). В «нормализованном» режиме Android выравнивает
 *   громкость каждого блока, и тихое с громким выходило почти одинаковым — уровню не за чем было следить.
 * - Читается ~60 раз в секунду в своём потоке (getFft всегда отдаёт последнее прозвучавшее), а не 20, как
 *   позволяет колбэк Visualizer: остров отзывается на каждый слог, а не рывками.
 */
internal class VoiceMeter(private val context: Context) {
    private val analyzer = VoiceAnalyzer { SettingsRepo.current.audioSensitivity / 100f }
    /** Всё с Visualizer — в этом потоке: создать, читать и отпустить. */
    private var thread: HandlerThread? = null
    @Volatile private var handler: Handler? = null
    private var visualizer: Visualizer? = null
    private var buffer = ByteArray(0)
    private var rateHz = 0f
    private var lastRead = 0L

    private fun pollMs(): Long = if (SettingsRepo.current.fxRate == FxRate.ECO) ECO_POLL_MS else POLL_MS

    private val poll = object : Runnable {
        override fun run() {
            read()
            handler?.postDelayed(this, pollMs())
        }
    }

    fun setActive(on: Boolean) = if (on) start() else stop()

    private fun start() {
        if (thread != null) return
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            IslandBus.voiceStatus.value = VoiceStatus.NO_PERMISSION
            return
        }
        val t = HandlerThread("IslandVoice").also { it.start() }
        val h = Handler(t.looper)
        thread = t
        handler = h
        h.post {
            runCatching {
                val v = Visualizer(0)
                v.enabled = false
                val range = Visualizer.getCaptureSizeRange()
                v.captureSize = CAPTURE_SIZE.coerceIn(range[0], range[1])
                v.scalingMode = Visualizer.SCALING_MODE_AS_PLAYED
                v.enabled = true
                buffer = ByteArray(v.captureSize)
                rateHz = v.samplingRate / 1000f
                visualizer = v
                lastRead = 0L
                IslandBus.voiceStatus.value = VoiceStatus.LISTENING
                h.post(poll)
            }.onFailure {
                android.util.Log.w("IslandVoice", "Visualizer unavailable: ${it.javaClass.simpleName}")
                runCatching { visualizer?.release() }
                visualizer = null
                IslandBus.voice.value = null
                IslandBus.voiceStatus.value = VoiceStatus.UNAVAILABLE
            }
        }
    }

    /** Один замер: спектр последнего прозвучавшего — в анализатор и на остров. */
    private fun read() {
        val v = visualizer ?: return
        val now = SystemClock.uptimeMillis()
        val dt = if (lastRead == 0L) pollMs().toFloat() else (now - lastRead).toFloat()
        lastRead = now
        if (runCatching { v.getFft(buffer) }.getOrDefault(Visualizer.ERROR) != Visualizer.SUCCESS) return
        val frame = analyzer.analyze(buffer, rateHz, dt)
        if (analyzer.silent) {
            IslandBus.voice.value = null
            IslandBus.voiceStatus.value = VoiceStatus.NO_SIGNAL
        } else {
            IslandBus.voice.value = frame
            IslandBus.voiceStatus.value = VoiceStatus.LISTENING
        }
    }

    fun stop() {
        val t = thread ?: run {
            if (IslandBus.voiceStatus.value != VoiceStatus.NO_PERMISSION) IslandBus.voiceStatus.value = VoiceStatus.OFF
            return
        }
        val h = handler
        thread = null
        handler = null
        h?.removeCallbacks(poll)
        h?.post {
            visualizer?.let { v -> runCatching { v.enabled = false }; runCatching { v.release() } }
            visualizer = null
            analyzer.reset()
            IslandBus.voice.value = null
            if (IslandBus.voiceStatus.value != VoiceStatus.NO_PERMISSION) IslandBus.voiceStatus.value = VoiceStatus.OFF
        }
        t.quitSafely()
    }

    private companion object {
        const val CAPTURE_SIZE = 1024
        /** ~60 замеров в секунду (SMOOTH / MAX) и ~30 в экономном режиме (ECO). */
        const val POLL_MS = 16L
        const val ECO_POLL_MS = 33L
    }
}
