// Adapted from somedev277, PR #77 (7bc3ec4).
package com.akira.island.service

import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Насколько громко сейчас «поёт» песня — по спектру (FFT) того, что играет.
 *
 * Голос по-настоящему не выделяет (в реальном времени с тем, что даёт Android, это невозможно), но получается близко:
 *  - Слушает только частоты голоса (~250–4500 Гц, больше всего 1–3 кГц, где разбираются слова):
 *    бас и бочка не в счёт.
 *  - Вычитает протяжный фон каждой частоты (аккорды гитары, синтезаторные подложки): остаётся только то, что
 *    появилось только что, а голос всё время меняет ноту и гласную.
 *  - Ценит гармоническое: у голоса чёткие пики (его гармоники), а тарелки, малый барабан и шум размазывают
 *    энергию поровну («плоский» спектр), поэтому весят гораздо меньше.
 *  - Подстраивает уровень под громкость песни по перцентилям последних секунд: работает с первого мгновения
 *    и за секунды привыкает, когда песня переходит в другую часть (раньше раскачивался полминуты, а уровень
 *    почти всё время стоял на максимуме).
 *  - Взлетает очень быстро и опускается плавно, как ощущается голос; сглаживание идёт по времени, а не по числу замеров.
 *
 * [level] — от 0 до 1; [bands] — пять полос голоса, от низкой к высокой, для столбиков.
 */
class VoiceAnalyzer(private val sensitivity: () -> Float = { 0.5f }) {
    class Frame(val level: Float, val bands: FloatArray)

    private var background = FloatArray(0)
    private val history = FloatArray(HISTORY)
    private var historyCount = 0
    private var historyNext = 0
    private val sorted = FloatArray(HISTORY)
    private var level = 0f
    private val bands = FloatArray(BAND_EDGES.size - 1)
    private val bandPeak = FloatArray(BAND_EDGES.size - 1) { 1f }
    private var silentMs = 0f

    /** Несколько секунд подряд без сигнала (пауза, или система не даёт читать этот звук). */
    val silent: Boolean get() = silentMs > SILENT_MS

    fun reset() {
        background = FloatArray(0)
        historyCount = 0; historyNext = 0
        level = 0f
        bands.fill(0f); bandPeak.fill(1f); silentMs = 0f
    }

    /**
     * [fft] — в формате Visualizer.getFft; [samplingRateHz] — частота дискретизации в Гц;
     * [dtMs] — время с прошлого замера (чтобы сглаживание не зависело от того, сколько замеров приходит).
     */
    fun analyze(fft: ByteArray, samplingRateHz: Float, dtMs: Float = DEFAULT_DT_MS): Frame {
        val n = fft.size
        val bins = n / 2
        if (bins < 4 || samplingRateHz <= 0f) return Frame(0f, bands.copyOf())
        val dt = dtMs.coerceIn(1f, 200f)
        val binHz = samplingRateHz / n
        val first = background.size != bins
        if (first) background = FloatArray(bins)
        val rise = 1f - exp(-dt / BACKGROUND_RISE_MS)
        val fall = 1f - exp(-dt / BACKGROUND_FALL_MS)

        var vocal = 0f
        var weightSum = 0f
        // Плоскость спектра (среднее геометрическое / среднее арифметическое) того, что выступает в полосе голоса
        var logSum = 0.0
        var linSum = 0.0
        var count = 0
        var any = false
        val bandEnergy = FloatArray(bands.size)
        for (k in 1 until bins) {
            val mag = hypot(fft[2 * k].toFloat(), fft[2 * k + 1].toFloat())
            if (mag > 0.5f) any = true
            val bg = if (first) mag else background[k]
            // Фон медленно догоняет протяжный звук и быстро опускается, когда звук уходит
            background[k] = bg + (mag - bg) * (if (mag > bg) rise else fall)
            val fg = max(0f, mag - bg * BACKGROUND_MARGIN)
            val f = k * binHz
            val w = vocalWeight(f)
            if (w > 0f) {
                vocal += w * fg * fg
                weightSum += w
                val p = fg.toDouble() + 0.5
                logSum += ln(p)
                linSum += p
                count++
            }
            for (b in bands.indices) if (f >= BAND_EDGES[b] && f < BAND_EDGES[b + 1]) bandEnergy[b] += fg * fg
        }
        silentMs = if (any) 0f else silentMs + dt
        if (!any) {
            level += (0f - level) * (1f - exp(-dt / RELEASE_MS))
            return Frame(0f, bands.copyOf())
        }

        // Голос гармоничен (пики) → плоскость низкая; тарелки и шум → плоскость высокая, весят меньше
        val flatness = if (count > 0 && linSum > 0) (exp(logSum / count) / (linSum / count)).toFloat().coerceIn(0f, 1f) else 1f
        val tonal = (1f - flatness).coerceIn(0f, 1f).pow(TONAL_POWER)
        val energy = vocal / max(weightSum, 1f) * (TONAL_FLOOR + (1f - TONAL_FLOOR) * tonal)
        val db = 10f * log10(energy + 1e-4f)

        // Перцентили последних секунд: «пол» и «потолок» этой части песни
        history[historyNext] = db
        historyNext = (historyNext + 1) % HISTORY
        if (historyCount < HISTORY) historyCount++
        System.arraycopy(history, 0, sorted, 0, historyCount)
        java.util.Arrays.sort(sorted, 0, historyCount)
        val lo = sorted[((historyCount - 1) * LOW_PERCENTILE).toInt()]
        val hi = max(sorted[((historyCount - 1) * HIGH_PERCENTILE).toInt()], lo + MIN_RANGE_DB)
        val gamma = 1.6f - sensitivity().coerceIn(0f, 1f) * 1.1f // чувствительнее — кривая круче
        val target = ((db - lo) / (hi - lo)).coerceIn(0f, 1f).pow(gamma)
        level += (target - level) * (1f - exp(-dt / (if (target > level) ATTACK_MS else RELEASE_MS)))

        for (b in bands.indices) {
            val v = bandEnergy[b]
            bandPeak[b] = max(v, bandPeak[b] * exp(-dt / BAND_PEAK_DECAY_MS))
            val t = (v / max(bandPeak[b], 1f)).coerceIn(0f, 1f).pow(0.5f)
            bands[b] += (t - bands[b]) * (1f - exp(-dt / (if (t > bands[b]) ATTACK_MS else RELEASE_MS)))
        }
        return Frame(level, bands.copyOf())
    }

    companion object {
        /** Вес каждой частоты для голоса: ниже 150 Гц — ноль, в 1–3 кГц — полный, к 5 кГц сходит на нет. */
        fun vocalWeight(f: Float): Float = when {
            f < 150f -> 0f
            f < 300f -> (f - 150f) / 150f * 0.5f
            f < 1000f -> 0.5f + (f - 300f) / 700f * 0.5f
            f <= 3000f -> 1f
            f < 5000f -> 1f - (f - 3000f) / 2000f
            else -> 0f
        }

        /** Полосы столбиков (Гц), от низкого голоса к высокому. */
        val BAND_EDGES = floatArrayOf(180f, 330f, 600f, 1100f, 2000f, 4500f)

        private const val DEFAULT_DT_MS = 16f
        /** Фон каждой частоты догоняет протяжный звук за ~0,7 с и отпускает за ~0,1 с. */
        private const val BACKGROUND_RISE_MS = 700f
        private const val BACKGROUND_FALL_MS = 100f
        private const val BACKGROUND_MARGIN = 1f
        /** Сколько весит шумное (высокая плоскость) по сравнению с гармоническим. */
        private const val TONAL_FLOOR = 0.1f
        private const val TONAL_POWER = 1f
        /** ~4 с истории при 60 замерах в секунду. */
        private const val HISTORY = 240
        private const val LOW_PERCENTILE = 0.15f
        private const val HIGH_PERCENTILE = 0.97f
        private const val MIN_RANGE_DB = 10f
        private const val ATTACK_MS = 18f
        private const val RELEASE_MS = 140f
        private const val BAND_PEAK_DECAY_MS = 3000f
        private const val SILENT_MS = 3000f
    }
}

/** Показываемый уровень, сглаженный покадрово: вверх — быстро, вниз — плавно. */
fun followLevel(shown: Float, target: Float): Float = shown + (target - shown) * (if (target > shown) 0.6f else 0.2f)

/** Для столбиков: показываемое значение каждой полосы, сглаженное так же. */
fun followBands(shown: FloatArray, target: FloatArray) {
    for (i in 0 until min(shown.size, target.size)) shown[i] = followLevel(shown[i], target[i])
}
