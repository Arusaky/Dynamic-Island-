package androidx.compose.material.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

internal class IconPathSpec(val d: String, val alpha: Float = 1f, val evenOdd: Boolean = false)

internal fun buildIslandMaterialIcon(
    name: String,
    autoMirror: Boolean,
    vararg paths: IconPathSpec,
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
    autoMirror = autoMirror,
).apply {
    val fill = SolidColor(Color.Black)
    for (spec in paths) {
        addPath(
            pathData = addPathNodes(spec.d),
            fill = fill,
            fillAlpha = spec.alpha,
            pathFillType = if (spec.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
        )
    }
}.build()
