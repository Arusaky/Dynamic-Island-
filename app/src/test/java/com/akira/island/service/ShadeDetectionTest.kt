package com.akira.island.service

import org.junit.Assert.*
import org.junit.Test

class ShadeDetectionTest {
    @Test fun acceptsKnownVisiblePanelIdentifiers() {
        assertTrue(ShadeDetection.isPanel("com.android.systemui:id/notification_panel", "android.widget.FrameLayout"))
        assertTrue(ShadeDetection.isPanel("", "com.android.systemui.shade.NotificationShadeWindowView"))
    }
    @Test fun unrelatedSystemWindowsAreNotTheShade() {
        assertFalse(ShadeDetection.isPanel("com.android.systemui:id/navigation_bar_view", "android.widget.FrameLayout"))
        assertFalse(ShadeDetection.isPanel("com.android.systemui:id/keyguard_status_view", "android.widget.FrameLayout"))
        assertFalse(ShadeDetection.isPanel("", "android.inputmethodservice.SoftInputWindow"))
    }
    // Замерено на Galaxy S25 Ultra (One UI): открытая шторка — 1440×3120, строка состояния — 1440×128
    @Test fun oneUiShadeIsAFullScreenActiveSystemUiWindow() {
        assertTrue(ShadeDetection.isShadeWindow(true, true, "com.android.systemui", 1440, 3120, 1440, 3120))
        assertTrue(ShadeDetection.isShadeWindow(true, true, null, 1440, 3120, 1440, 3120))
    }
    @Test fun statusBarSideWindowsAndAppsAreNotTheShade() {
        assertFalse(ShadeDetection.isShadeWindow(true, false, "com.android.systemui", 1440, 128, 1440, 3120))
        assertFalse(ShadeDetection.isShadeWindow(true, true, "com.android.systemui", 1440, 128, 1440, 3120))
        assertFalse(ShadeDetection.isShadeWindow(true, false, "com.android.systemui", 1440, 3120, 1440, 3120))
        assertFalse(ShadeDetection.isShadeWindow(true, true, "com.android.systemui", 63, 457, 1440, 3120))
        assertFalse(ShadeDetection.isShadeWindow(false, true, "com.termux", 1440, 3120, 1440, 3120))
        assertFalse(ShadeDetection.isShadeWindow(true, true, "com.other.app", 1440, 3120, 1440, 3120))
    }
}
