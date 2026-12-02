package com.akira.island.island

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.akira.island.core.MediaInfo
import com.akira.island.data.IslandSettings
import com.akira.island.data.PlayerStyle
import kotlin.math.sqrt

/*
 * Цвет музыки в стиле One UI (перенесён из OpenIsland).
 *
 * С плеером «Как в One UI» во всём острове один цвет: полоски и свечение свёрнутого острова,
 * обводка и волны полосы в раскрытом. Так свёрнутый и раскрытый остров говорят на одном языке,
 * а не каждый своим оттенком.
 */

/** Оттенки одного цвета, от самого глубокого к самому светлому, — для слоёв волн. */
internal data class OneUiPalette(val deep: Color, val primary: Color, val secondary: Color, val highlight: Color) {
    companion object {
        fun fromAccent(accent: Color) = OneUiPalette(
            deep = lerp(accent, Color.Black, 0.3f),
            primary = accent,
            secondary = lerp(accent, Color.White, 0.25f),
            highlight = lerp(accent, Color.White, 0.7f),
        )
    }
}

/**
 * Цвет музыки таким, каким он ложится на чёрный остров. В стиле One UI — как в One UI; очень тёмный
 * оттенок (тёмно-синяя или бесцветная обложка) осветляется, чтобы полоски и свечение оставались видны.
 * В стиле iPhone — прежний.
 */
internal fun MediaInfo.tone(s: IslandSettings): Color =
    if (s.playerStyle == PlayerStyle.ONE_UI) oneUiAccent?.visibleOnBlack() ?: accent else accent

/** Волны берут точный цвет One UI: их светлые слои и так видны поверх обложки. */
internal fun MediaInfo.oneUiPalette(): OneUiPalette = OneUiPalette.fromAccent(oneUiAccent ?: OneUiDefaultAccent)

private fun Color.visibleOnBlack(): Color = if (luminance() < 0.08f) lerp(this, Color.White, 0.35f) else this

/**
 * Акцент, который музыкальная карточка One UI берёт из обложки для полосы: самый яркий цвет, даже
 * если это мелкая деталь, а не тот, что занимает больше всего места, приведённый к постоянной яркости
 * по оттенку. Тёмный цвет остаётся тёмным. Бесцветные обложки — серо-голубой.
 * Правило выведено сравнением полосы One UI с обложками нескольких десятков треков.
 */
fun oneUiAccent(art: Bitmap?): Color {
    if (art == null || art.width == 0 || art.height == 0 || art.isRecycled) return OneUiDefaultAccent
    val readable = if (art.config == Bitmap.Config.HARDWARE) art.copy(Bitmap.Config.ARGB_8888, false) ?: return OneUiDefaultAccent else art
    val sample = runCatching { Bitmap.createScaledBitmap(readable, ACCENT_SAMPLE, ACCENT_SAMPLE, true) }.getOrNull()
        ?: return OneUiDefaultAccent
    val count = IntArray(HUE_BINS)
    val chromaSum = FloatArray(HUE_BINS)
    val rgbSum = Array(HUE_BINS) { FloatArray(3) }
    val hsv = FloatArray(3)
    val total = sample.width * sample.height
    for (y in 0 until sample.height) {
        for (x in 0 until sample.width) {
            val pixel = sample.getPixel(x, y)
            android.graphics.Color.colorToHSV(pixel, hsv)
            val chroma = hsv[1] * hsv[2]
            if (chroma < ACCENT_MIN_CHROMA || hsv[2] < 0.2f) continue
            val bin = (hsv[0] / 360f * HUE_BINS).toInt().coerceIn(0, HUE_BINS - 1)
            count[bin]++
            chromaSum[bin] += chroma
            rgbSum[bin][0] += android.graphics.Color.red(pixel) * chroma
            rgbSum[bin][1] += android.graphics.Color.green(pixel) * chroma
            rgbSum[bin][2] += android.graphics.Color.blue(pixel) * chroma
        }
    }

    // Яркость весит больше площади. Каждый оттенок оценивается вместе с соседями, чтобы цвет,
    // разделённый между двумя ячейками, не проигрывал тому, что целиком попал в одну.
    fun window(bin: Int) = listOf(bin - 1, bin, bin + 1).map { Math.floorMod(it, HUE_BINS) }
    val best = (0 until HUE_BINS)
        .filter { bin -> window(bin).sumOf { count[it] } >= total * ACCENT_MIN_SHARE && count[bin] > 0 }
        .maxByOrNull { bin ->
            val n = window(bin).sumOf { count[it] }
            (window(bin).sumOf { chromaSum[it].toDouble() }.toFloat() / n) * sqrt(n.toFloat() / total)
        }
        ?: return OneUiDefaultAccent
    val near = window(best)
    val weight = near.sumOf { chromaSum[it].toDouble() }.toFloat()
    val seed = android.graphics.Color.rgb(
        (near.sumOf { rgbSum[it][0].toDouble() }.toFloat() / weight).toInt().coerceIn(0, 255),
        (near.sumOf { rgbSum[it][1].toDouble() }.toFloat() / weight).toInt().coerceIn(0, 255),
        (near.sumOf { rgbSum[it][2].toDouble() }.toFloat() / weight).toInt().coerceIn(0, 255),
    )
    android.graphics.Color.colorToHSV(seed, hsv)
    val hue = hsv[0]
    return when {
        // Тёмный цвет остаётся тёмным — как One UI оставляет тёмно-синюю обложку тёмно-синей.
        hsv[2] < ACCENT_DARK_BELOW -> hsv(hue, hsv[1].coerceAtMost(0.85f), hsv[2].coerceIn(0.25f, 0.45f))
        // Глубокие красные и розовые выходят чуть мягче оранжевых.
        hue < 6f || hue >= 330f -> hsv(hue, 0.73f, 0.91f)
        hue < 40f -> hsv(hue, 1f, 0.9f)
        else -> hsv(hue, 0.815f, 1f)
    }
}

internal val OneUiDefaultAccent = Color(0xFF2C3855)
private const val HUE_BINS = 24
private const val ACCENT_SAMPLE = 48
private const val ACCENT_MIN_CHROMA = 0.12f
private const val ACCENT_MIN_SHARE = 0.004f
private const val ACCENT_DARK_BELOW = 0.42f

private fun hsv(hue: Float, saturation: Float, value: Float): Color {
    val wrapped = ((hue % 360f) + 360f) % 360f
    return Color(android.graphics.Color.HSVToColor(floatArrayOf(wrapped, saturation, value)))
}
