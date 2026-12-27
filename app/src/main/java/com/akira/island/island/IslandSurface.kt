package com.akira.island.island

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.akira.island.core.GlassTilt
import com.akira.island.core.glassBodyDensity
import com.akira.island.data.IslandSettings
import com.akira.island.data.resolveOutline

internal val ExpandedIslandCorner = 44.dp

/** Shared by the overlay and local previews: fill, glass, gradient, border and shadow. */
fun Modifier.islandSurface(
    s: IslandSettings,
    card: Boolean,
    shape: Shape,
    accent: Color? = null,
    tilt: () -> GlassTilt = { GlassTilt.Zero },
    sheen: () -> Float = { -1f },
    artworkBackdrop: Modifier = Modifier,
    touchHighlight: Modifier = Modifier,
    rotation: Int = 0,
): Modifier {
    val outline = s.resolveOutline(card)
    val base = Color(if (card && s.expandedColorEnabled) s.expandedColor else s.color)
    val fill = base.copy(alpha = base.alpha * s.islandOpacity.coerceIn(20, 100) / 100f)
    val balance = if (outline.fromActivity && accent != null && s.glowBalance) glowBalance(accent, compact = !card) else 1f
    val color = (if (outline.fromActivity) accent ?: Color(outline.color) else Color(outline.color)).let {
        it.copy(alpha = it.alpha * outline.opacity / 100f * balance)
    }
    val edgeShift = when (rotation) {
        -90 -> 3
        90 -> 1
        else -> 0
    }
    fun widthAt(edge: Int) = outline.edges[(edge + edgeShift) % 4].dp
    // A native outline cannot express the inward corners. On older Android
    // versions keep the resizing surface out of the platform outline layer too.
    val canvasClip = (shape is AnimatedIslandShape && shape.notch) ||
        (android.os.Build.VERSION.SDK_INT <= 30 && shape is AnimatedIslandShape)
    val shadow = if ((s.shadow || s.usesBackdropBlur) && !s.reduceEffects) {
        val elevation = if (s.usesBackdropBlur) 6.dp else 10.dp
        val alpha = if (s.usesBackdropBlur) base.alpha * glassBodyDensity(s.glassOpacity / 100f) else fill.alpha
        if (alpha < 1f || canvasClip) Modifier.outsideSurfaceShadow(shape, elevation)
        else Modifier.shadow(elevation, shape, clip = false)
    } else Modifier
    return this
        .then(shadow)
        .then(if (canvasClip) Modifier.drawWithCache {
            val path = when (val outline = shape.createOutline(size, layoutDirection, this)) {
                is Outline.Generic -> outline.path
                is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
                is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
            }
            onDrawWithContent { clipPath(path) { this@onDrawWithContent.drawContent() } }
        } else Modifier.clip(shape))
        .then(when (s.material) {
            com.akira.island.data.IslandMaterial.GLASS -> Modifier.glassSurface(shape, base, s.glassOpacity / 100f,
                tilt = { if (s.reduceEffects) GlassTilt.Zero else tilt() },
                sheen = { if (s.reduceEffects) -1f else sheen() })
            com.akira.island.data.IslandMaterial.FROSTED -> Modifier.frostedSurface(shape, base, s.glassOpacity / 100f)
            com.akira.island.data.IslandMaterial.PLAIN -> Modifier.background(fill)
        })
        .then(artworkBackdrop)
        .then(if (s.bottomGradient > 0) Modifier.background(screenVerticalGradient(rotation,
            0f to Color.Transparent, 1f to Color.Black.copy(alpha = s.bottomGradient.coerceIn(0, 80) / 100f))) else Modifier)
        .then(touchHighlight)
        .then(if (outline.visible) Modifier.islandEdgeOutline(shape, color, widthAt(0), widthAt(1), widthAt(2), widthAt(3)) else Modifier)
}
