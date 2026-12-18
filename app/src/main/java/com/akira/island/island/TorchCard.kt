package com.akira.island.island

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.TorchState
import com.akira.island.core.tr
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun TorchCard(t: TorchState, s: IslandSettings) {
    val preview = LocalIslandPreview.current
    val haptic = rememberHaptic()
    val max = t.maxLevel.coerceAtLeast(1)
    val motion = !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT
    var spread by remember(t.cameraId) { mutableFloatStateOf(1f) }
    var dragging by remember(t.cameraId, max) { mutableStateOf<TorchBeam?>(null) }
    val actual by rememberUpdatedState(t.level.coerceIn(1, max).toFloat() / max)
    var samplePower by remember { mutableFloatStateOf(1f) }
    // A single, hardware-free demonstration. No animation clock runs while the beam is steady.
    LaunchedEffect(preview, motion) {
        if (!preview) return@LaunchedEffect
        spread = 1f
        samplePower = 1f
        if (!motion) return@LaunchedEffect
        delay(700)
        spread = 0f
        delay(650)
        spread = 1f
        delay(650)
        samplePower = 0f
        delay(450)
        samplePower = 1f
    }
    // An outgoing animated scene retains its last TorchState. Extinguish it when the LED turns off.
    val on = if (preview) t.on else IslandBus.torch.collectAsState().value.on
    val target = when {
        !on -> 0f
        preview -> samplePower
        else -> dragging?.power ?: actual
    }
    val spec = if (motion) spring<Float>(dampingRatio = .88f, stiffness = 520f) else snap()
    val width = animateFloatAsState(spread, spec, label = "beamWidth")
    val intensity = animateFloatAsState(target, spec, label = "beamPower")
    fun turnOff() {
        haptic()
        Controls.torchOff()
    }

    val gestures = if (preview) Modifier else Modifier
        .pointerInput(t.cameraId, max) {
            detectDragGestures(
                onDragStart = { dragging = TorchBeam(spread, actual) },
                onDragCancel = { dragging = null },
                onDragEnd = { dragging = null },
            ) { change, delta ->
                change.consume()
                val old = dragging ?: return@detectDragGestures
                val next = old.drag(delta.x / size.width, delta.y / size.height, max)
                spread = next.spread
                dragging = next
                if (old.level(max) != next.level(max)) {
                    haptic()
                    Controls.torchLevel(next.level(max))
                }
            }
        }
        .pointerInput(Unit) { detectTapGestures { turnOff() } }
        .semantics {
            contentDescription = tr("Фонарик", "Flashlight")
            onClick(tr("Выключить", "Turn off")) { turnOff(); true }
            if (max > 1) {
                progressBarRangeInfo = ProgressBarRangeInfo(t.level.coerceIn(1, max).toFloat(), 1f..max.toFloat(), max - 2)
                setProgress { value ->
                    Controls.torchLevel(value.roundToInt().coerceIn(1, max))
                    true
                }
            }
        }
    Canvas(Modifier.size(164.dp, 218.dp).then(gestures)) {
        val beam = TorchBeam(width.value.coerceIn(0f, 1f), intensity.value.coerceIn(0f, 1f))
        withTransform({
            translate(size.width / 2f, size.height * (206f / 326f))
            scale(size.width / 246f, size.height / 326f, pivot = Offset.Zero)
        }) {
            drawLight(beam)
            drawGauge(beam)
            val white = lerp(Color(0xff75728d), Color(0xfffffbff), beam.power)
            drawRoundRect(white, Offset(-15f, 14f), Size(30f, 7f), CornerRadius(3f))
            drawPath(torchHandle, white)
        }
    }
}

private val torchHandle = Path().apply {
    moveTo(-15f, 25f)
    lineTo(15f, 25f)
    cubicTo(15f, 35f, 9f, 34f, 9f, 43f)
    lineTo(9f, 75f)
    quadraticTo(9f, 79f, 5f, 79f)
    lineTo(-5f, 79f)
    quadraticTo(-9f, 79f, -9f, 75f)
    lineTo(-9f, 43f)
    cubicTo(-9f, 34f, -15f, 35f, -15f, 25f)
    close()
}

private fun lightBrush(color: Color) = Brush.radialGradient(
    0f to color, .30f to color.copy(alpha = .73f), .62f to color.copy(alpha = .22f),
    1f to color.copy(alpha = 0f), center = Offset.Zero, radius = 100f,
)

private val whiteBeam = lightBrush(Color(0xfffcf9ff))
private val blueBeam = lightBrush(Color(0xffa3afff))
private val greenBeam = lightBrush(Color(0xffbfffea))
private val goldBeam = lightBrush(Color(0xffffbf89))

private fun DrawScope.bloom(brush: Brush, x: Float, y: Float, rx: Float, ry: Float, alpha: Float, angle: Float = 0f) {
    withTransform({
        translate(x, y)
        if (angle != 0f) rotate(angle, Offset.Zero)
        scale(rx / 100f, ry / 100f, Offset.Zero)
    }) { drawCircle(brush, radius = 100f, center = Offset.Zero, alpha = alpha) }
}

/** At a narrow angle the hot centre stretches up to the distant arc. Widening reveals a split-colour rim. */
private fun DrawScope.drawLight(b: TorchBeam) {
    val p = b.power
    if (p <= 0f) return
    val w = b.spread
    val distance = b.litRadius
    bloom(blueBeam, 0f, -4f, 85f + 45f * w, 130f, .29f * p)
    bloom(whiteBeam, 0f, 0f, 84f + 35f * w, 105f, .25f * p)
    val fan = w * distance
    bloom(whiteBeam, 0f, -distance * .44f, 53f + fan * .60f, distance * .79f, (.50f - .21f * w) * p)
    bloom(blueBeam, 0f, -distance * .33f, 36f + fan * .48f, distance * .53f, (.32f - .12f * w) * p)
    if (w > .12f) {
        for (edge in -1..1 step 2) {
            val side = edge.toFloat()
            val x = side * fan * .46f
            val y = -distance * .31f
            val angle = -side * 34f
            bloom(blueBeam, x, y - 10f, 52f, 17f, .26f * w * p, angle)
            bloom(greenBeam, x, y, 52f, 14f, .17f * w * p, angle)
            bloom(goldBeam, x, y + 8f, 46f, 12f, .13f * w * p, angle)
        }
    }
    bloom(whiteBeam, 0f, -distance * .30f, 24f + fan * .26f, distance * (.88f - .36f * w), (.77f - .22f * w) * p)
    bloom(whiteBeam, 0f, -distance * .13f, 17f + fan * .31f, 36f + (1f - w) * distance * .32f, .85f * p)
    bloom(whiteBeam, 0f, -4f, 15f + 6f * w, 19f + (1f - w) * 17f, p)
}

private fun DrawScope.drawGauge(b: TorchBeam) {
    val radius = b.litRadius
    val half = b.halfAngle
    fun point(degrees: Float, r: Float): Offset {
        val angle = Math.toRadians(degrees.toDouble())
        return Offset(sin(angle).toFloat() * r, -cos(angle).toFloat() * r)
    }
    val ink = Color(0xffd5d3e2)
    if (b.power < .99f) {
        val count = (half / 3.5f).roundToInt()
        for (i in -count..count) drawCircle(ink.copy(alpha = .28f * (1f - b.power)),
            1.25f, point(i * 3.5f, b.throwRadius))
    }
    drawArc(ink.copy(alpha = .48f), -90f - half, 2f * half, useCenter = false,
        topLeft = Offset(-radius, -radius), size = Size(2f * radius, 2f * radius), style = Stroke(2f, cap = StrokeCap.Round))
    val sun = point(half, radius) + Offset(29f - 15f * b.spread, 6f)
    val tint = ink.copy(alpha = .48f * b.power)
    drawCircle(tint, 5f, sun, style = Stroke(1.7f))
    for (i in 0..7) drawCircle(tint, 1.1f, sun + point(i * 45f, 9f))
}
