// From somedev277, Dynamic Island PR #77 (7bc3ec4).
package com.akira.island.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceAnalyzerTest {
    private val rate = 48_000f
    private val size = 1024

    /** Спектр с энергией [mag] на частотах [hz] (в формате Visualizer.getFft). */
    private fun fft(mag: Int, vararg hz: Float): ByteArray {
        val out = ByteArray(size)
        val binHz = rate / size
        for (f in hz) {
            val k = (f / binHz).toInt().coerceIn(1, size / 2 - 1)
            out[2 * k] = mag.toByte()
        }
        return out
    }

    private fun settle(a: VoiceAnalyzer, frame: ByteArray, times: Int = 40): VoiceAnalyzer.Frame {
        var last = a.analyze(frame, rate)
        repeat(times) { last = a.analyze(frame, rate) }
        return last
    }

    @Test fun ignoresBassAndKick() {
        assertEquals(0f, VoiceAnalyzer.vocalWeight(60f), 0f)
        assertEquals(0f, VoiceAnalyzer.vocalWeight(120f), 0f)
        assertEquals(1f, VoiceAnalyzer.vocalWeight(1500f), 0f)
    }

    @Test fun vocalsLiftTheLevelMoreThanBass() {
        val quiet = fft(4, 500f, 1500f)
        val bass = VoiceAnalyzer().also { settle(it, quiet) }
        val bassLevel = settle(bass, fft(120, 50f, 80f, 100f), times = 3).level
        val vocal = VoiceAnalyzer().also { settle(it, quiet) }
        val vocalLevel = settle(vocal, fft(120, 400f, 900f, 1800f, 2600f), times = 3).level
        assertTrue("vocal=$vocalLevel bass=$bassLevel", vocalLevel > bassLevel + 0.3f)
    }

    @Test fun silenceIsReported() {
        val a = VoiceAnalyzer()
        repeat(80) { a.analyze(ByteArray(size), rate, dtMs = 50f) }
        assertTrue(a.silent)
        a.analyze(fft(50, 1000f), rate)
        assertTrue(!a.silent)
    }

    @Test fun levelStaysInRange() {
        val a = VoiceAnalyzer { 1f }
        for (i in 0 until 200) {
            val f = a.analyze(fft(if (i % 7 < 3) 127 else 10, 300f + i * 10f, 2000f), rate)
            assertTrue(f.level in 0f..1f)
            assertTrue(f.bands.all { it in 0f..1f })
        }
    }

    /** Голос: тон со своими гармониками (чёткие пики). */
    private fun voice(mag: Int, f0: Float) = fft(mag, *FloatArray(8) { f0 * (it + 1) })

    /** Шум: та же энергия поровну по всей полосе голоса (как тарелки или малый барабан). */
    private fun noise(mag: Int): ByteArray {
        val out = ByteArray(size)
        val binHz = rate / size
        for (k in (300f / binHz).toInt()..(4000f / binHz).toInt()) out[2 * k] = mag.toByte()
        return out
    }

    @Test fun levelFollowsSingingInsteadOfStayingPinned() {
        val a = VoiceAnalyzer()
        val levels = mutableListOf<Float>()
        // 8 с: полсекунды пения (с меняющимися нотами), полсекунды тихого проигрыша
        for (i in 0 until 500) {
            val singing = (i / 31) % 2 == 0
            val frame = if (singing) voice(110, 220f + (i % 31) * 9f) else fft(6, 500f, 1500f)
            levels += a.analyze(frame, rate, dtMs = 16f).level
        }
        val late = levels.drop(250)
        assertTrue("max=${late.max()}", late.max() > 0.8f)
        assertTrue("min=${late.min()}", late.min() < 0.2f)
    }

    @Test fun harmonicSoundWeighsMoreThanNoise() {
        // Одинаковая общая энергия в полосе голоса: голос (гармоники) и шум (тарелки, малый барабан) чередуются
        val binHz = rate / size
        val noiseBins = (4000f / binHz).toInt() - (300f / binHz).toInt() + 1
        val voiceMag = 60
        val noiseMag = (voiceMag * kotlin.math.sqrt(8f / noiseBins)).toInt().coerceAtLeast(1)
        val a = VoiceAnalyzer()
        val voicePeaks = mutableListOf<Float>()
        val noisePeaks = mutableListOf<Float>()
        for (cycle in 0 until 12) {
            repeat(20) { a.analyze(fft(4, 500f, 1500f), rate, dtMs = 16f) }
            var p = 0f
            repeat(12) { p = maxOf(p, a.analyze(voice(voiceMag, 250f + cycle * 17f), rate, dtMs = 16f).level) }
            if (cycle >= 4) voicePeaks += p
            repeat(20) { a.analyze(fft(4, 500f, 1500f), rate, dtMs = 16f) }
            p = 0f
            repeat(12) { p = maxOf(p, a.analyze(noise(noiseMag), rate, dtMs = 16f).level) }
            if (cycle >= 4) noisePeaks += p
        }
        val v = voicePeaks.average()
        val n = noisePeaks.average()
        assertTrue("voice=$v noise=$n", v > n + 0.03)
    }

    @Test fun sustainedBackgroundFades() {
        val a = VoiceAnalyzer()
        repeat(120) { a.analyze(fft(6, 500f, 1500f), rate, dtMs = 16f) }
        val pad = voice(90, 330f)
        var onset = 0f
        repeat(8) { onset = maxOf(onset, a.analyze(pad, rate, dtMs = 16f).level) }
        var last = 0f
        repeat(180) { last = a.analyze(pad, rate, dtMs = 16f).level } // ещё ~3 с того же аккорда
        assertTrue("onset=$onset last=$last", last < onset * 0.5f)
    }
}
