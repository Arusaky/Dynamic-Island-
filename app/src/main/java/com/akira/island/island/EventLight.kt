package com.akira.island.island

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.akira.island.data.EventLight
import com.akira.island.data.IslandSettings

internal val LocalEventSample = staticCompositionLocalOf<String?> { null }

internal fun IslandSettings.eventColor(key: String) = when (key) {
    "torch" -> torchGlowColor
    "download" -> downloadGlowColor
    "charging" -> chargingGlowColor
    "vpn" -> vpnGlowColor
    "app" -> appGlowColor
    else -> null
}

internal fun IslandSettings.glowingEvent(modes: Map<String, EventLight>, torch: Boolean,
    download: Boolean, charging: Boolean, vpn: Boolean, app: String?): String? =
    glowPriority.firstOrNull { key ->
        modes[key] != EventLight.OFF && when (key) {
            "torch" -> torch
            "download" -> download
            "charging" -> charging
            "vpn" -> vpn && vpnGlow
            "app" -> app in glowApps
            else -> false
        }
    }

internal val EventLight.moves get() = this == EventLight.FLOW || this == EventLight.RAINBOW

/** Reuse the same gradient and path for every ring. Non-uniform scaling carries
 * the light across the long edges of the pill as well as around its ends. */
internal class MovingLight(mode: EventLight, tint: Color) {
    val path = Path()
    private val colors = if (mode == EventLight.RAINBOW)
        listOf(0xffff4267, 0xffffb33e, 0xff5ce083, 0xff35ceff, 0xff8375ff, 0xffec57ca, 0xffff4267)
            .map { it.toInt() }.toIntArray()
    else intArrayOf(tint.toArgb(), lerp(tint, Color.White, .68f).toArgb(),
        tint.toArgb(), lerp(tint, Color.Black, .62f).toArgb(), tint.toArgb())
    private val shader = SweepGradient(0f, 0f, colors, null)
    private val matrix = Matrix()
    val brush = object : ShaderBrush() {
        override fun createShader(size: Size) = shader
    }
    fun position(size: Size, ms: Long) {
        matrix.setRotate((ms % 5200L) * (360f / 5200f))
        matrix.postScale(size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
        matrix.postTranslate(size.width / 2, size.height / 2)
        shader.setLocalMatrix(matrix)
    }
}
