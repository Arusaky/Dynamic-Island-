package com.akira.island.island

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal val IslandSettings.cameraSwing: Boolean
    get() = expandStyle == ExpandStyle.SWING && !reduceEffects

internal fun cameraSwingDurationMs(s: IslandSettings): Int = (animDurationMs(s) * 0.88f).roundToInt()

internal const val CAMERA_SWING_GAP_DP = 8

internal data class CameraSwingPose(val offset: Offset, val angle: Float, val scale: Float, val bottom: Float)

/** Position in the same camera-relative axes used by Rotated. The panel levels out in screen axes. */
internal fun cameraSwingPose(
    progress: Float,
    rotation: Int,
    window: IntSize,
    card: IntSize,
    left: Int,
    cameraDepth: Float,
    gap: Float,
): CameraSwingPose {
    val phase = progress.coerceIn(0f, 1f)
    if (phase == 0f) return CameraSwingPose(Offset.Zero, 0f, 1f, card.height.toFloat())

    val travel = FastOutSlowInEasing.transform(phase)
    val arc = if (phase == 1f) 0f else sin(PI * travel).toFloat()
    val turn = FastOutSlowInEasing.transform((phase / 0.25f).coerceAtMost(1f))
    val angle = -rotation * turn + if (rotation > 0) 16f * arc else -16f * arc
    val width = card.width / 2f
    val height = card.height / 2f
    val start = Offset(left + width, height)
    val endX = when {
        rotation < 0 -> window.width - gap - height
        rotation > 0 -> gap + height
        else -> start.x
    }
    val clearance = cameraDepth + gap
    val endY = clearance + if (rotation == 0) height else width
    val x = start.x + (endX - start.x) * travel + if (rotation == 0) gap * arc else 0f
    val y = start.y + (endY - start.y) * travel

    val radians = angle * PI / 180.0
    val cosine = abs(cos(radians)).toFloat()
    val sine = abs(sin(radians)).toFloat()
    val halfX = cosine * width + sine * height
    val halfY = sine * width + cosine * height
    val roomInward = (window.height - clearance * travel).coerceAtLeast(0f)
    val scale = minOf(1f, window.width / (2f * halfX).coerceAtLeast(1f), roomInward / (2f * halfY).coerceAtLeast(1f))
    fun bound(center: Float, half: Float, extent: Int) =
        if (half * 2f > extent) extent / 2f else center.coerceIn(half, extent - half)
    val center = Offset(bound(x, halfX * scale, window.width), bound(y, halfY * scale, window.height))
    return CameraSwingPose(center - start, angle, scale, center.y + halfY * scale)
}
