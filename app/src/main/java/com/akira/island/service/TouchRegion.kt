package com.akira.island.service

import android.graphics.Region
import android.os.Build
import android.view.View
import androidx.annotation.RequiresApi

/**
 * Окно, которое рисует остров, отвечает на касания только там, где остров виден в этом кадре.
 *
 * Android 14+ позволяет окну объявить свою сенсорную область (AttachedSurfaceControl.setTouchableRegion): за её
 * пределами касания уходят в приложение под ним, как в прозрачной части клавиатуры. Обновляется при каждой смене
 * размера или места острова, в том числе в каждом кадре анимации, и ни одно окно не двигается (двигать окно
 * каждый кадр — рывки; ждать, пока остров замрёт, — область отставала, и жесты уходили в приложение под
 * островом или терялись).
 *
 * В Android 13 и ниже такого нет: служба по-прежнему ловит касания отдельным окном.
 */
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
internal class TouchRegion(private val view: View) {
    private val next = Region()
    private var applied: Region? = null

    /** [fill] заполняет сенсорную область в координатах окна; пустая — окно касаний не получает. */
    fun update(fill: (Region) -> Unit) {
        next.setEmpty()
        fill(next)
        if (applied == next) return
        val surface = view.rootSurfaceControl ?: return
        val copy = Region(next)
        surface.setTouchableRegion(copy)
        applied = copy
    }

    companion object {
        val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    }
}
