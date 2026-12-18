package com.akira.island.island

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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

internal fun milkBase(s: IslandSettings): Color = when {
    s.material == IslandMaterial.PLAIN -> Color.Black
    s.expandedColorEnabled -> Color(s.expandedColor)
    else -> Color(s.color)
}

// Pick the higher-contrast foreground even for a custom mid-grey glass tint.
internal fun milkInk(base: Color): Color {
    val ink = Color(0xff17171b)
    val lightness = base.luminance() + .05f
    return if (lightness / (ink.luminance() + .05f) > 1.05f / lightness) ink else Color.White
}

private fun Modifier.milkMaterial(s: IslandSettings, shape: Shape, tilt: () -> GlassTilt): Modifier {
    val base = milkBase(s)
    val opacity = s.glassOpacity / 100f
    return when (s.material) {
        IslandMaterial.PLAIN -> background(Color.Black, shape)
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
    onBannerSampler: (((() -> Rect)?) -> Unit)?,
) {
    val local = LocalGlassTilt.current
    val tilt: () -> GlassTilt = when {
        s.reduceEffects || !s.liquidGlass -> { -> GlassTilt.Zero }
        local != null -> { -> local }
        else -> {
            val motion = IslandBus.glassTilt.collectAsState()
            ({ motion.value })
        }
    }
    val shape = RoundedCornerShape(30.dp)
    val base = milkBase(s)
    val glass = s.usesBackdropBlur
    val fluid = if (glass) base.copy(alpha = base.alpha * glassBodyDensity(s.glassOpacity / 100f)) else Color.Black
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
        val wave = Path()
        val radius = 30.dp.toPx()
        val rim = Stroke(.7.dp.toPx())
        val shadow = List(3) { Stroke((it + 1) * 4.dp.toPx()) }
        val aim = neckTarget(origin, size.width * .5f, size.width, radius)
        onDrawWithContent {
            val t = rise()
            if (t <= 0f || size.minDimension <= 0f) return@onDrawWithContent
            val pose = milkPose(t, size.width, size.height, origin, gap, unit)
            val r = pose.bounds
            if (r.isEmpty) return@onDrawWithContent
            val hit = milkImpact(swap())
            val corner = minOf(r.minDimension / 2, radius)
            shapePath.reset()
            shapePath.addRoundRect(RoundRect(r, CornerRadius(corner)))
            if (pose.neck > 0f) {
                val neck = minOf(10.dp.toPx() * pose.neck, r.width / 2)
                drawNeck(wave, origin, -gap, r.center.y, neck, fluid)
            }
            if (hit.wave != 0f) {
                val reach = minOf((22f + 48f * hit.drop) * unit, size.width / 2 - corner)
                val center = neckTarget(aim, size.width / 2, size.width, corner + reach)
                val y = -hit.wave * 7.dp.toPx()
                wave.reset()
                wave.moveTo(center - reach, 0f)
                wave.cubicTo(center - reach * .35f, 0f, center - reach * .25f, y, center, y)
                wave.cubicTo(center + reach * .25f, y, center + reach * .35f, 0f, center + reach, 0f)
                wave.close()
                if (y < 0f) drawPath(wave, fluid)
                else shapePath.op(shapePath, wave, PathOperation.Difference)
                if (glass) drawPath(wave, Color.White.copy(alpha = .18f * kotlin.math.abs(hit.wave)), style = rim)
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
            if (glass && t < .72f) drawPath(shapePath, Color.White.copy(alpha = .22f * (1f - t.phase(.4f, .72f))), style = rim)
        }
    }.milkMaterial(s, shape, tilt))

    // A replacement falls into the existing card. Never re-open the whole banner.
    Spacer(Modifier.size(20.dp).align(androidx.compose.ui.AbsoluteAlignment.TopLeft)
        .drawWithCache {
            val neck = Path()
            onDrawWithContent {
                val hit = milkImpact(swap())
                if (hit.bead <= 0f) return@onDrawWithContent
                val y = -gap * (1f - hit.drop)
                if (hit.neck > 0f) drawNeck(neck, origin, -gap, y, 8.dp.toPx() * hit.neck, fluid)
                translate(origin - center.x, y - center.y) {
                    scale(hit.bead, hit.bead * (1f + .3f * hit.neck), pivot = center) {
                        this@onDrawWithContent.drawContent()
                    }
                }
            }
        }.milkMaterial(s, CircleShape, tilt))
}

private fun DrawScope.drawNeck(p: Path, x: Float, top: Float, end: Float, radius: Float, fill: Color) {
    if (end <= top || radius <= 0f) return
    val mid = (top + end) / 2
    p.reset()
    p.moveTo(x - radius * 1.5f, top - 1f)
    p.cubicTo(x - radius * .28f, mid, x - radius * .32f, mid, x - radius * .86f, end)
    p.lineTo(x + radius * .86f, end)
    p.cubicTo(x + radius * .32f, mid, x + radius * .28f, mid, x + radius * 1.5f, top - 1f)
    p.close()
    drawPath(p, fill)
}
