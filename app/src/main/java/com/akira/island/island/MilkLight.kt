package com.akira.island.island

import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.hypot

// Gradients are compiled once per banner. Only their matrices move on each frame.
private fun radial(vararg stops: Pair<Float, Color>) = GlassGradient(
    RadialGradient(0f, 0f, 1f, IntArray(stops.size) { stops[it].second.toArgb() },
        FloatArray(stops.size) { stops[it].first }, Shader.TileMode.CLAMP)
)

/** The card, including its text, reacts without intercepting reply, swipe or tap gestures. */
internal class MilkTouch(private val scope: CoroutineScope) {
    var point by mutableStateOf(Offset.Zero)
        private set
    val pulse = Animatable(1f)
    val pressure = Animatable(0f)
    private var start = Offset.Zero
    val travel get() = point - start

    fun down(at: Offset) {
        start = at
        point = at
        scope.launch { pressure.animateTo(1f, tween(90)) }
        scope.launch {
            pulse.snapTo(0f)
            pulse.animateTo(1f, tween(480, easing = LinearOutSlowInEasing))
        }
    }

    fun move(at: Offset) { point = at }
    fun release() { scope.launch { pressure.animateTo(0f, tween(195)) } }
}

internal fun Modifier.observeMilkTouch(touch: MilkTouch?, enabled: Boolean, deliveryId: Long,
    previewBounds: (() -> Rect)? = null): Modifier {
    if (touch == null) return this
    return pointerInput(enabled, deliveryId, touch) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val bounds = previewBounds?.invoke()
            if (bounds != null && !bounds.contains(down.position)) return@awaitEachGesture
            val offset = bounds?.topLeft ?: Offset.Zero
            touch.down(down.position - offset)
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    touch.move(change.position - offset)
                    if (!change.pressed) break
                }
            } finally { touch.release() }
        }
    }
}

internal fun Modifier.milkPress(touch: MilkTouch?): Modifier {
    if (touch == null) return this
    return graphicsLayer {
        val p = touch.pressure.value
        scaleX = 1f - .016f * p
        scaleY = 1f - .024f * p
        translationY = (touch.travel.y * .21f).coerceIn(-12.dp.toPx(), 5.dp.toPx()) * p
        translationX = (touch.travel.x * .06f).coerceIn(-4.dp.toPx(), 4.dp.toPx()) * p
    }
}

/** Specular crest, trailing light and a short glint on the rim, all below the text. */
internal class MilkLight {
    private val crest = radial(
        0f to Color.Transparent, .44f to Color.Transparent, .54f to Color(0x10c0d0ff),
        .63f to Color.Transparent, .73f to Color(0x23000000), .80f to Color(0x1ac4d5ff),
        MILK_CREST to Color(0x55ffffff), .89f to Color(0x24e6eaff),
        .95f to Color(0x0dc7deff), 1f to Color.Transparent,
    )
    private val highlight = radial(
        0f to Color(0x99ffffff), .28f to Color(0x68f7faff), .65f to Color(0x26c7d4ff), 1f to Color.Transparent,
    )

    fun DrawScope.rim(path: Path, center: Offset, rx: Float, ry: Float, strength: Float) {
        if (strength <= 0f || rx <= 0f || ry <= 0f) return
        highlight.radial(center.x, center.y, rx, ry)
        drawPath(path, highlight, alpha = strength, style = Stroke(5.dp.toPx()))
        drawPath(path, highlight, alpha = strength, style = Stroke(1.25.dp.toPx()))
    }

    fun DrawScope.wave(path: Path, center: Offset, radius: Float, aspect: Float, alpha: Float) {
        if (alpha <= 0f || radius < 1f) return
        crest.radial(center.x, center.y, radius, radius * aspect)
        drawPath(path, crest, alpha = alpha)
        drawPath(path, crest, alpha = alpha, style = Stroke(3.dp.toPx()))
    }

    fun DrawScope.contact(path: Path, touch: MilkTouch) {
        val press = touch.pressure.value
        val t = touch.pulse.value
        if (press == 0f && t >= 1f) return
        val p = touch.point
        val radius = hypot(maxOf(p.x, size.width - p.x), maxOf(p.y, size.height - p.y))
        val reach = 95.dp.toPx()
        highlight.radial(p.x, p.y, reach, reach * .8f)
        drawPath(path, highlight, alpha = .20f * press)
        rim(path, p, reach * 1.4f, reach, .45f * press)
        wave(path, p, radius * t, 1f, .65f * (1f - t))
    }
}

/**
 * The old and new messages share one moving contact line. Clear the old ink just
 * ahead of the reflection, then expose the new ink in its wake. The soft masks
 * only need temporary layers during the handoff, never when the banner is idle.
 */
internal fun Modifier.milkReveal(origin: Float, gap: Float, enter: () -> Float, change: () -> Float,
    old: Boolean, switching: Boolean) = drawWithCache {
    val mask = if (!switching) null else if (old) radial(
        0f to Color.White, .81f to Color.White, MILK_CREST to Color(0xe0ffffff), .98f to Color.Transparent
    ) else radial(
        0f to Color.White, MILK_CLEAR to Color.White, .76f to Color(0xbcffffff), .88f to Color.Transparent
    )
    val paint = if (switching) Paint() else null
    val bounds = Rect(Offset.Zero, size)
    val x = milkImpactX(origin, size.width, density)
    fun ContentDrawScope.drawInk(progress: Float) {
        if (mask != null && paint != null && progress < .96f) {
            val radius = milkWaveRadius(progress, size.width, size.height, x)
            if (radius < 1f) {
                if (old) drawContent()
                return
            }
            mask.radial(x, 0f, radius, radius * MILK_ASPECT)
            val reveal = milkImpact(progress).reveal
            val bend = if (old) reveal else reveal - 1f
            drawContext.canvas.withSaveLayer(bounds, paint) {
                scale(1f + bend * .035f, 1f + bend * .075f, Offset(x, 0f)) {
                    this@drawInk.drawContent()
                }
                drawRect(mask, blendMode = if (old) BlendMode.DstOut else BlendMode.DstIn)
            }
        } else if (!old) drawContent()
    }
    onDrawWithContent {
        val t = enter()
        if (size.minDimension <= 0f || t <= .4f) return@onDrawWithContent
        val progress = change()
        if (t < 1f) {
            val r = milkPose(t, size.width, size.height, origin, gap, density).bounds
            // The liquid stretches in two axes. Keep glyphs and avatars proportional.
            val fit = minOf(r.width / size.width, r.height / size.height)
            translate(r.center.x - size.width * fit / 2f, r.center.y - size.height * fit / 2f) {
                scale(fit, fit, Offset.Zero) {
                    this@onDrawWithContent.drawInk(progress)
                }
            }
        } else drawInk(progress)
    }
}
