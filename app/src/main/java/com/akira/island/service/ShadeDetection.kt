package com.akira.island.service

/** A panel swap can briefly leave SystemUI without an active root. Confirm a
 * disappearance on the next throttled sample. Opening never waits for a retry. */
internal class ShadeVisibility {
    var confirmingClose = false
        private set

    fun sample(wasOpen: Boolean, detected: Boolean): Boolean {
        confirmingClose = wasOpen && !detected && !confirmingClose
        return detected || confirmingClose
    }
}

internal object ShadeDetection {
    private val panelIds = setOf(
        "notification_panel", "notification_shade", "notification_panel_view",
        "quick_settings_panel", "qs_panel", "qs_panel_container", "qs_expanded_panel",
        "expanded_qs_scroll_view", "quick_settings_container", "qs_detail",
    )
    private val panelClasses = setOf("notificationshadewindowview", "notificationpanelview",
        "qspanel", "secqspanel", "quicksettingspanel")

    fun isPanel(viewId: String, className: String): Boolean {
        val id = viewId.substringAfterLast('/').lowercase()
        val cls = className.substringAfterLast('.').lowercase()
        return id in panelIds || cls in panelClasses
    }
}
