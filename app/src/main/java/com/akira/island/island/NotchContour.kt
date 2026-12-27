package com.akira.island.island

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import com.akira.island.data.IslandSettings

// The top corner in the reference flares OUT towards the screen edge. Keep its
// width constant as the bottom drops. In particular it must not track card height.
internal fun IslandSettings.notchShoulder() = when {
    !notch -> 0f
    notchTopRadius > 0 -> notchTopRadius.coerceAtMost(30).toFloat()
    else -> heightDp * .27f
}.coerceIn(0f, heightDp.coerceAtLeast(0f) * .5f).dp

private const val K = .55228475f // quarter circle

/** One continuous contour for the fill, optical layers, shadows and inset border.
 * The body has room for the original camera gap between the two shoulders. */
internal fun Path.notchContour(size: Size, shoulder: Float, bottom: Float,
    l: Float = 0f, t: Float = 0f, r: Float = 0f, b: Float = 0f) {
    val w = size.width
    val h = size.height
    val a = shoulder.coerceIn(0f, minOf(w * .25f, h * .5f))
    val x = a + l
    val end = w - a - r
    val base = h - b
    if (end <= x || base <= t) return
    val upper = (a - t).coerceIn(0f, base - t)
    val radius = bottom.coerceIn(0f, minOf(w * .5f - a, h - a))
    val y = (h - radius).coerceIn(t + upper, base)
    val left = (radius - l).coerceIn(0f, (end - x) * .5f)
    val right = (radius - r).coerceIn(0f, (end - x) * .5f)
    moveTo(l, t)
    lineTo(w - r, t)
    cubicTo(w - r - a * K, t, end, t + upper * (1f - K), end, t + upper)
    lineTo(end, y)
    cubicTo(end, y + (base - y) * K, end - right * (1f - K), base, end - right, base)
    lineTo(x + left, base)
    cubicTo(x + left * (1f - K), base, x, y + (base - y) * K, x, y)
    lineTo(x, t + upper)
    cubicTo(x, t + upper * (1f - K), l + a * K, t, l, t)
    close()
}
