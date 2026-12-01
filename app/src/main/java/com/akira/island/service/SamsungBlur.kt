package com.akira.island.service

import android.graphics.Color
import android.os.Build
import android.view.View
import java.lang.reflect.Constructor
import java.lang.reflect.Method

/**
 * Размытие в реальном времени из One UI (SemBlurInfo) — для Samsung, где стандартное размытие
 * между окнами Android выключено («Blur supported on device: false»). Его One UI использует в
 * своих же панелях. Ищется через рефлексию: на других телефонах или если система не даёт,
 * его просто нет, и стекло остаётся как было.
 */
internal object SamsungBlur {
    private class Api(
        val mode: Int,
        val builder: Constructor<*>,
        val radius: Method,
        val color: Method,
        val corner: Method,
        val build: Method,
        val apply: Method,
    )

    private val api: Api? by lazy {
        if (Build.VERSION.SDK_INT < 31) return@lazy null
        runCatching {
            val info = Class.forName("android.view.SemBlurInfo")
            val builder = Class.forName("android.view.SemBlurInfo\$Builder")
            Api(
                mode = info.getField("BLUR_MODE_WINDOW").getInt(null),
                builder = builder.getConstructor(Int::class.javaPrimitiveType),
                radius = builder.getMethod("setRadius", Int::class.javaPrimitiveType),
                color = builder.getMethod("setBackgroundColor", Int::class.javaPrimitiveType),
                corner = builder.getMethod("setBackgroundCornerRadius", Float::class.javaPrimitiveType),
                build = builder.getMethod("build"),
                apply = View::class.java.getMethod("semSetBlurInfo", info),
            )
        }.onFailure { android.util.Log.i("IslandBlur", "One UI blur unavailable: ${it.javaClass.simpleName}") }
            .onSuccess { android.util.Log.i("IslandBlur", "One UI blur available") }
            .getOrNull()
    }

    val available: Boolean get() = api != null

    /** Размывает то, что за [view], на [radiusPx]; 0 — убирает. false, если система отказала. */
    fun apply(view: View, radiusPx: Int, cornerPx: Float): Boolean {
        val a = api ?: return false
        return runCatching {
            if (radiusPx <= 0) {
                a.apply.invoke(view, null)
            } else {
                val b = a.builder.newInstance(a.mode)
                a.radius.invoke(b, radiusPx)
                // Почти прозрачное: оттенок даёт само стекло острова
                a.color.invoke(b, Color.argb(1, 255, 255, 255))
                a.corner.invoke(b, cornerPx)
                a.apply.invoke(view, a.build.invoke(b))
            }
            true
        }.onFailure { android.util.Log.w("IslandBlur", "One UI blur rejected: ${it.javaClass.simpleName}") }.getOrDefault(false)
    }
}
