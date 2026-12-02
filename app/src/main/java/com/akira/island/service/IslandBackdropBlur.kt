package com.akira.island.service

import android.app.Dialog
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.widget.FrameLayout
import com.akira.island.R
import java.util.function.Consumer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal fun backdropAllowed(requested: Boolean, enabled: Boolean, visible: Boolean,
    screenOn: Boolean, locked: Boolean, saving: Boolean, reduced: Boolean, shape: Boolean): Boolean =
    requested && enabled && visible && screenOn && !locked && !saving && !reduced && shape

internal fun backdropTransmits(s: com.akira.island.data.IslandSettings, card: Boolean = true): Boolean {
    val color = if (card && s.expandedColorEnabled) s.expandedColor else s.color
    val alpha = ((color ushr 24) and 255).toFloat() / 255f
    val density = if (s.usesBackdropBlur) com.akira.island.core.glassBodyDensity(s.glassOpacity / 100f)
        else s.islandOpacity.coerceIn(20, 100) / 100f
    return alpha * density < 1f
}

/** Public attached sub-window: its negative media sub-layer keeps it below its parent. */
@SuppressLint("RtlHardcoded") // Bounds are physical parent-window coordinates, not leading-edge offsets.
internal class IslandBackdropBlur(private val context: Context, private val parent: View) : AutoCloseable {
    companion object {
        private val rejection = MutableStateFlow(false)
        val windowRejected = rejection.asStateFlow()
    }
    private val manager = context.getSystemService(WindowManager::class.java)
    private var dialog: Dialog? = null
    private val background = GradientDrawable().apply { setColor(Color.argb(1, 255, 255, 255)) }
    private var bounds = Rect()
    private var corner = 0f
    private var topCorner = 0f
    private var blurStrength = 50
    private fun requestedBlurRadius(): Int =
        (glassBlurRadiusDp(blurStrength) * context.resources.displayMetrics.density).toInt()
    private var wanted = false
    private var failed = false
    private var closed = false
    private var listening = false
    private var corrections = 0
    private var appliedBlurRadius = -1
    private var appliedCorner = -1f
    private var content: View? = null
    private var inlineView: InlineBlurView? = null
    private var positionBiasX = 0
    private var positionBiasY = 0
    private var alignedOnce = false
    private var lastResizeMs = 0L
    private val finalSync = Runnable { render() }
    /** Стандартное размытие Android между окнами; на многих Samsung оно выключено. */
    private var platformBlur: Boolean = Build.VERSION.SDK_INT >= 31 &&
        runCatching { manager.isCrossWindowBlurEnabled }.getOrDefault(false)

    /**
     * В One UI SemBlurInfo работает прямо на дочерней View внутри окна острова — без отдельного
     * Dialog-окна, перекладок WindowManager и рассинхронизации кадров при анимации и жестах.
     */
    val isInline: Boolean get() = !platformBlur && SamsungBlur.available && parent is ViewGroup

    private class InlineBlurView(context: Context) : View(context) {
        private val target = Rect()
        init {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            visibility = GONE
            isClickable = false
            isFocusable = false
        }
        fun setTargetBounds(r: Rect) {
            if (target == r && left == r.left && top == r.top && right == r.right && bottom == r.bottom) return
            target.set(r)
            super.layout(r.left, r.top, r.right, r.bottom)
        }
        override fun layout(l: Int, t: Int, r: Int, b: Int) {
            if (!target.isEmpty) super.layout(target.left, target.top, target.right, target.bottom)
            else super.layout(l, t, r, b)
        }
    }

    private fun ensureInlineView(): InlineBlurView? {
        val group = parent as? ViewGroup ?: return null
        return inlineView ?: InlineBlurView(context).also { view ->
            group.addView(view, 0, FrameLayout.LayoutParams(0, 0))
            inlineView = view
        }
    }

    private fun hideInline() {
        inlineView?.let { v ->
            if (appliedBlurRadius != 0) {
                SamsungBlur.apply(v, 0, 0f)
                appliedBlurRadius = 0
                appliedCorner = -1f
            }
            if (v.visibility != View.GONE) v.visibility = View.GONE
        }
    }
    private fun setBlurRadius(window: android.view.Window, radius: Int) {
        if (Build.VERSION.SDK_INT < 31) return
        if (platformBlur) {
            if (appliedBlurRadius != radius) {
                window.setBackgroundBlurRadius(radius)
                appliedBlurRadius = radius
            }
            return
        }
        // One UI: своё размытие в реальном времени, на вью во всё окно
        val view = content ?: return
        val cornerPx = maxOf(topCorner, corner)
        if (appliedBlurRadius == radius && appliedCorner == cornerPx) return
        if (SamsungBlur.apply(view, radius, cornerPx)) {
            appliedBlurRadius = radius
            appliedCorner = cornerPx
        }
    }
    private val preDrawScreen = IntArray(2)
    private val preDrawLocal = IntArray(2)
    private val preDrawActual = IntArray(2)
    // WindowManager may apply a different parent/content origin to an accessibility sub-window.
    // Keep native blur off until the *actual* frame agrees with the Compose card on screen.
    private val align = ViewTreeObserver.OnPreDrawListener {
        val w = dialog?.window
        if (w != null && wanted && !closed && Build.VERSION.SDK_INT >= 31) {
            parent.getLocationOnScreen(preDrawScreen); parent.getLocationInWindow(preDrawLocal)
            w.decorView.getLocationOnScreen(preDrawActual)
            positionBiasX = preDrawActual[0] - (preDrawScreen[0] - preDrawLocal[0]) - w.attributes.x
            positionBiasY = preDrawActual[1] - (preDrawScreen[1] - preDrawLocal[1]) - w.attributes.y
            val dx = preDrawScreen[0] - preDrawLocal[0] + bounds.left - preDrawActual[0]
            val dy = preDrawScreen[1] - preDrawLocal[1] + bounds.top - preDrawActual[1]
            val sized = w.decorView.width == bounds.width() && w.decorView.height == bounds.height()
            if (dx == 0 && dy == 0 && sized) {
                alignedOnce = true
                setBlurRadius(w, requestedBlurRadius())
            } else if (!alignedOnce) {
                // Suppress blur only until the first aligned frame; avoid toggling it mid-animation.
                setBlurRadius(w, 0)
                if (corrections++ < 2) w.attributes = w.attributes.apply {
                    x += dx; y += dy; width = bounds.width(); height = bounds.height()
                }
            }
        }
        true
    }
    private val listener = Consumer<Boolean> { enabled ->
        platformBlur = enabled
        render()
    }
    private val attach = object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) = render()
        override fun onViewDetachedFromWindow(v: View) {
            runCatching { dialog?.dismiss() }; dialog = null; content = null
        }
    }

    init {
        rejection.value = false
        parent.addOnAttachStateChangeListener(attach)
        if (Build.VERSION.SDK_INT >= 31) {
            runCatching { manager.addCrossWindowBlurEnabledListener(context.mainExecutor, listener) }
                .onSuccess { listening = true }
        }
    }

    val supported: Boolean get() = Build.VERSION.SDK_INT >= 31 && !failed && (platformBlur || SamsungBlur.available)
    val showing: Boolean get() = if (isInline) inlineView?.visibility == View.VISIBLE else (dialog?.isShowing == true && dialog?.window?.decorView?.visibility == View.VISIBLE)

    fun update(area: Rect, cornerPx: Float, enabled: Boolean, topCornerPx: Float = cornerPx, strengthPercent: Int = 50) {
        if (closed) return
        val bottom = cornerPx.coerceAtLeast(0f)
        val top = topCornerPx.coerceAtLeast(0f)
        val horizontalInset = backdropHorizontalInset(area.width(), area.height(), bottom, top)
        val target = Rect(area).apply { inset(horizontalInset, 0) }
        val clippedBottom = if (horizontalInset > 0) 0f else bottom
        val clippedTop = if (horizontalInset > 0) 0f else top
        val strength = strengthPercent.coerceIn(0, 100)
        if (bounds == target && corner == clippedBottom && topCorner == clippedTop && wanted == enabled && blurStrength == strength) return
        bounds.set(target); corner = clippedBottom; topCorner = clippedTop; wanted = enabled; blurStrength = strength
        render()
    }

    private fun render() {
        if (closed) return
        if (isInline) {
            if (!wanted || blurStrength == 0 || bounds.isEmpty || !supported || !parent.isAttachedToWindow) {
                hideInline(); return
            }
            val v = ensureInlineView() ?: return
            if (v.visibility != View.VISIBLE) v.visibility = View.VISIBLE
            v.setTargetBounds(bounds)
            val radius = maxOf(topCorner, corner)
            val blurPx = requestedBlurRadius()
            if (appliedBlurRadius != blurPx || appliedCorner != radius) {
                if (SamsungBlur.apply(v, blurPx, radius)) {
                    appliedBlurRadius = blurPx
                    appliedCorner = radius
                }
            }
            return
        }
        hideInline()
        if (!wanted || blurStrength == 0 || bounds.isEmpty || !supported || !parent.isAttachedToWindow) {
            dialog?.hide(); return
        }
        if (Build.VERSION.SDK_INT < 31) return
        runCatching {
            val d = dialog ?: Dialog(context, R.style.IslandBackdrop).also {
                appliedBlurRadius = -1
                appliedCorner = -1f
                val w = checkNotNull(it.window)
                w.setType(WindowManager.LayoutParams.TYPE_APPLICATION_MEDIA)
                w.setBackgroundDrawable(background)
                // Configure invariant window policy once, before its first visible frame.
                w.setDecorFitsSystemWindows(false)
                w.decorView.setPadding(0, 0, 0, 0)
                w.attributes = w.attributes.apply {
                    gravity = Gravity.TOP or Gravity.LEFT
                    format = PixelFormat.TRANSLUCENT
                    title = "DynamicIslandBackdrop"
                    setFitInsetsTypes(0)
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                }
                w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                w.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
                it.setContentView(View(context).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS }
                    .also { view -> content = view })
                w.decorView.viewTreeObserver.addOnPreDrawListener(align)
                dialog = it
            }
            val w = checkNotNull(d.window)
            // Public Android blur accepts only a round-rect outline. The larger corner
            // inscribes its blur in a notch's silhouette instead of spilling outside it.
            val radius = maxOf(topCorner, corner)
            if (background.cornerRadius != radius) background.cornerRadius = radius
            corrections = 0
            val attributes = w.attributes
            val targetX = bounds.left - positionBiasX
            val targetY = bounds.top - positionBiasY
            val needsLayout = attributes.token != parent.windowToken || attributes.width != bounds.width() ||
                attributes.height != bounds.height() || attributes.x != targetX || attributes.y != targetY
            if (needsLayout) {
                val now = android.os.SystemClock.uptimeMillis()
                // Coalesce rapid WindowManager relayouts while already visible so SurfaceFlinger
                // does not stall the GPU queue during 120Hz springs; always snap the final frame.
                if (!showing || attributes.token != parent.windowToken || now - lastResizeMs >= 24L) {
                    parent.removeCallbacks(finalSync)
                    lastResizeMs = now
                    w.attributes = attributes.apply {
                        token = parent.windowToken
                        width = bounds.width(); height = bounds.height(); x = targetX; y = targetY
                    }
                } else {
                    parent.removeCallbacks(finalSync)
                    parent.postDelayed(finalSync, 24L)
                }
            }
            // Blur is the initial material, not a second effect enabled after the glass appears.
            // The pre-draw alignment guard still suppresses it if the platform places a frame wrong.
            setBlurRadius(w, requestedBlurRadius())
            if (!showing) d.show()
        }.onFailure {
            failed = true
            rejection.value = true
            runCatching { dialog?.dismiss() }; dialog = null; content = null
        }
    }

    fun hide() {
        wanted = false
        parent.removeCallbacks(finalSync)
        if (isInline) {
            hideInline()
            return
        }
        dialog?.window?.let { setBlurRadius(it, 0) }
        dialog?.hide()
    }

    override fun close() {
        if (closed) return
        closed = true
        parent.removeCallbacks(finalSync)
        parent.removeOnAttachStateChangeListener(attach)
        if (Build.VERSION.SDK_INT >= 31 && listening) runCatching { manager.removeCrossWindowBlurEnabledListener(listener) }
        hideInline()
        inlineView?.let { v -> (parent as? ViewGroup)?.removeView(v) }; inlineView = null
        runCatching { dialog?.dismiss() }; dialog = null; content = null; alignedOnce = false
    }
}
