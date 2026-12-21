package com.akira.island.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

/** Retain the launcher mask for Original. The square must be made before applying that mask. */
internal object NotificationIcons {
    private val cache = android.util.LruCache<String, ImageBitmap>(48)
    private val squares = java.util.WeakHashMap<ImageBitmap, ImageBitmap>()

    @Synchronized fun trim() = cache.evictAll()

    @Synchronized fun load(context: Context, pkg: String): ImageBitmap? {
        cache.get(pkg)?.let { return it }
        return runCatching {
            val icon = context.packageManager.getApplicationIcon(pkg).mutate()
            val original = icon.toBitmap(96, 96, Bitmap.Config.ARGB_8888)
            val image = original.asImageBitmap()
            squares[image] = square(original, icon as? AdaptiveIconDrawable).asImageBitmap()
            cache.put(pkg, image)
            image
        }.getOrNull() ?: NotificationParser.icon(context, pkg)
    }

    internal fun square(original: Bitmap, adaptive: AdaptiveIconDrawable?): Bitmap {
        val w = original.width
        val h = original.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        // Legacy launchers sometimes provide a transparent PNG with a circle baked in.
        // Extend its most common rim colour behind the mark, without zooming or cropping it.
        val rim = listOf(w/2 to h/8, w/2 to 7*h/8, w/8 to h/2, 7*w/8 to h/2)
            .map { (x,y) -> original.getPixel(x,y) }.filter { it ushr 24 == 255 }
        canvas.drawColor(rim.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: 0xff35353c.toInt())
        if (adaptive?.foreground != null) {
            adaptive.setBounds(0, 0, w, h)
            adaptive.background?.draw(canvas)
            adaptive.foreground.draw(canvas)
        } else canvas.drawBitmap(original, 0f, 0f, null)
        return out
    }

    @Synchronized fun forShape(icon: ImageBitmap, shape: String) =
        if (shape == "square") squares[icon] ?: icon else icon
}
