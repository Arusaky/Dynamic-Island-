package com.akira.island.island

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.akira.island.core.GlassTilt
import com.akira.island.core.IslandBus
import com.akira.island.core.glassBodyDensity
import com.akira.island.data.IslandMaterial
import com.akira.island.data.IslandSettings

internal fun milkBase(s: IslandSettings): Color =
    Color(if (s.expandedColorEnabled) s.expandedColor else s.color)

// Keep the selected hue where possible, including on pale custom surfaces.
internal fun milkAccent(base: Color, requested: Color): Color {
    val bg = base.luminance() + .05f
    val fallback = milkInk(base)
    for (step in 0..10) {
        val candidate = if (step == 0) requested else lerp(requested, fallback, step / 10f)
        val fg = candidate.luminance() + .05f
        if (maxOf(bg, fg) >= 4.5f * minOf(bg, fg)) return candidate
    }
    return fallback
}

// Pick the higher-contrast foreground even for a custom mid-grey glass tint.
internal fun milkInk(base: Color): Color {
    val ink = Color(0xff17171b)
    val lightness = base.luminance() + .05f
    return if (lightness / (ink.luminance() + .05f) > 1.05f / lightness) ink else Color.White
}

private fun Modifier.milkMaterial(s: IslandSettings, shape: Shape, tilt: () -> GlassTilt, custom: Boolean): Modifier {
    val base = milkBase(s)
    val opacity = s.glassOpacity / 100f
    return when (s.material) {
        IslandMaterial.PLAIN -> background(if (custom) base.copy(alpha = base.alpha * s.islandOpacity / 100f) else base, shape)
        IslandMaterial.GLASS -> glassSurface(shape, base, opacity, tilt)
        IslandMaterial.FROSTED -> frostedSurface(shape, base, opacity)
    }
}

private fun LayoutCoordinates.windowRect(r: Rect): Rect {
    if (!isAttached || r.isEmpty) return Rect.Zero
    // IslandService can turn its entire Compose root by +/-90 degrees.
    val a = localToWindow(r.topLeft)
    val b = localToWindow(r.bottomRight)
    return Rect(minOf(a.x, b.x), minOf(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y))
}

/** Background only. The system blur, this lens and the foreground share the same playhead. */
@Composable
internal fun BoxScope.MilkSurface(
    s: IslandSettings, origin: Float, gap: Float, rise: () -> Float, swap: () -> Float,
    onBannerSampler: (((() -> Rect)?) -> Unit)?, touch: MilkTouch?, custom: Boolean = false,
) {
    val light = remember { MilkLight() }
    val local = LocalGlassTilt.current
    val tilt: () -> GlassTilt = when {
        s.reduceEffects || !s.liquidGlass -> { -> GlassTilt.Zero }
        local != null -> { -> local }
        else -> {
            val motion = IslandBus.glassTilt.collectAsState()
            ({ motion.value })
        }
    }
    val shape = RoundedCornerShape(MILK_CORNER_DP.dp)
    val base = milkBase(s)
    val glass = s.usesBackdropBlur
    val fluid = if (glass) base.copy(alpha = base.alpha * glassBodyDensity(s.glassOpacity / 100f)) else if (custom) base.copy(alpha = base.alpha * s.islandOpacity / 100f) else base
    val coordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestSampler by rememberUpdatedState(onBannerSampler)
    val unit = androidx.compose.ui.platform.LocalDensity.current.density
    if (glass && !s.reduceEffects && onBannerSampler != null) {
        DisposableEffect(origin, gap, unit) {
            latestSampler?.invoke {
                val c = coordinates.value
                if (c == null || !c.isAttached) Rect.Zero
                else c.windowRect(milkPose(rise(), c.size.width.toFloat(), c.size.height.toFloat(), origin, gap, unit).bounds)
            }
            onDispose { latestSampler?.invoke(null) }
        }
    }
    Spacer(Modifier.matchParentSize().onGloballyPositioned { coordinates.value = it }.drawWithCache {
        val shapePath = Path()
        val meniscus = Path()
        val beadPath = Path()
        val radius = MILK_CORNER_DP.dp.toPx()
        val edge = Stroke(.7.dp.toPx())
        val shadow = List(3) { Stroke((it + 1) * 4.dp.toPx()) }
        val source = Offset(milkImpactX(origin, size.width, unit), 0f)
        onDrawWithContent {
            val t = rise()
            if (t <= 0f || size.minDimension <= 0f) return@onDrawWithContent
            val pose = milkPose(t, size.width, size.height, origin, gap, unit)
            val r = pose.bounds
            if (r.isEmpty) return@onDrawWithContent
            val change = if (t < 1f) 1f else swap()
            val hit = milkImpact(change)
            val corner = minOf(r.minDimension / 2, radius)
            shapePath.reset()
            shapePath.addRoundRect(RoundRect(r, CornerRadius(corner)))
            if (pose.neck > 0f) {
                val neck = minOf(10.dp.toPx() * pose.neck, r.width / 2)
                drawNeck(meniscus, origin, -gap, r.center.y, neck, fluid)
            }
            if (hit.wave != 0f && size.width > 2 * corner) {
                val reach = (14f + 52f * hit.drop) * unit
                val center = source.x
                val left = minOf(reach, center - corner)
                val right = minOf(reach, size.width - center - corner)
                val y = -hit.wave * 7.dp.toPx()
                meniscus.reset()
                meniscus.moveTo(center - left, 0f)
                meniscus.cubicTo(center - left * .35f, 0f, center - left * .25f, y, center, y)
                meniscus.cubicTo(center + right * .25f, y, center + right * .35f, 0f, center + right, 0f)
                if (y < 0f) drawPath(meniscus, fluid)
                else shapePath.op(shapePath, meniscus, PathOperation.Difference)
                drawPath(meniscus, Color.White.copy(alpha = .46f * kotlin.math.abs(hit.wave)), style = edge)
            }
            if (!s.reduceEffects && (glass || s.shadow)) {
                clipPath(shapePath, clipOp = ClipOp.Difference) {
                    translate(top = 2.dp.toPx()) {
                        shadow.forEach { drawPath(shapePath, Color.Black.copy(alpha = .04f * t), style = it) }
                    }
                }
            }
            clipPath(shapePath) {
                translate(left = r.left, top = r.top) {
                    scale(r.width / size.width, r.height / size.height, pivot = Offset.Zero) {
                        this@onDrawWithContent.drawContent()
                    }
                }
            }
            // A pinpoint on the bead opens into two travelling glints along the upper edge.
            with(light) {
                if (t < 1f) {
                    val flash = t.phase(0f, .15f) * (1f - t.phase(.52f, 1f))
                    val run = t.phase(.38f, .94f)
                    val half = r.width * .5f * run
                    val span = minOf(87.dp.toPx(), r.width * .65f)
                    val top = r.top + corner * .13f
                    rim(shapePath, Offset(r.center.x - half, top), span, 32.dp.toPx(), .72f * flash)
                    rim(shapePath, Offset(r.center.x + half, top), span, 32.dp.toPx(), .58f * flash)
                    wave(shapePath, r.center, r.width * .9f, .54f, .50f * flash)
                }
                if (change < 1f) {
                    val spread = milkWaveRadius(change, size.width, size.height, source.x)
                    val flash = change.phase(.24f, .40f) * (1f - change.phase(.75f, 1f))
                    val run = spread * MILK_CREST
                    rim(shapePath, Offset(source.x - run, 0f), 55.dp.toPx(), 29.dp.toPx(), .72f * flash)
                    rim(shapePath, Offset(source.x + run, 0f), 55.dp.toPx(), 29.dp.toPx(), .72f * flash)
                    wave(shapePath, source, spread, MILK_ASPECT, .78f * flash)
                    if (hit.bead > 0f) {
                        val cx = origin + (source.x - origin) * hit.drop
                        val cy = -gap * (1f - hit.drop)
                        val rx = 9.dp.toPx() * hit.bead
                        val ry = rx * (1f + .38f * hit.neck)
                        if (hit.neck > 0f) drawNeck(meniscus, origin, -gap, cy, 9.dp.toPx() * hit.neck, fluid, cx)
                        beadPath.reset()
                        beadPath.addOval(Rect(cx - rx, cy - ry, cx + rx, cy + ry))
                        // Sample the same selected material as the card, including the
                        // moving glass lens, instead of approximating it with a flat tint.
                        clipPath(beadPath) {
                            translate(cx - rx, cy - ry) {
                                scale(2 * rx / size.width, 2 * ry / size.height, Offset.Zero) {
                                    this@onDrawWithContent.drawContent()
                                }
                            }
                        }
                        rim(beadPath, Offset(cx - rx * .25f, cy + ry * .5f), rx * 1.8f, ry * 1.55f, hit.bead * .85f)
                    }
                }
                if (touch != null) contact(shapePath, touch)
            }
        }
    }.milkMaterial(s, shape, tilt, custom).then(
        if (custom && s.expandedOutlineWidth > 0) {
            val width = s.expandedOutlineWidth.dp
            Modifier.islandEdgeOutline(shape, Color(s.expandedOutlineColor).copy(alpha = s.expandedOutlineOpacity / 100f),
                width, width, width, width)
        } else Modifier
    ))
}

private fun DrawScope.drawNeck(p: Path, x: Float, top: Float, end: Float, radius: Float, fill: Color, endX: Float = x) {
    if (end <= top || radius <= 0f) return
    val mid = (top + end) / 2
    p.reset()
    p.moveTo(x - radius * 1.5f, top - 1f)
    p.cubicTo(x - radius * .28f, mid, endX - radius * .32f, mid, endX - radius * .86f, end)
    p.lineTo(endX + radius * .86f, end)
    p.cubicTo(endX + radius * .32f, mid, x + radius * .28f, mid, x + radius * 1.5f, top - 1f)
    p.close()
    drawPath(p, fill)
}
