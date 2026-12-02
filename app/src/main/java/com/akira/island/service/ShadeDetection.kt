package com.akira.island.service

internal object ShadeDetection {
    /**
     * Шторка как окно: One UI не отдаёт имена вью чистого Android, но при открытии
     * (уведомления или быстрая панель) появляется активное системное окно SystemUI во весь
     * экран; в закрытом виде остаётся только строка состояния высотой в несколько dp.
     * [packageName] null — корень прочитать не удалось; хватает типа и размера.
     */
    fun isShadeWindow(system: Boolean, active: Boolean, packageName: String?, width: Int, height: Int, screenWidth: Int, screenHeight: Int): Boolean =
        system && active && (packageName == null || packageName == "com.android.systemui") &&
            screenWidth > 0 && screenHeight > 0 && width >= screenWidth * 0.9f && height >= screenHeight * 0.8f

    fun isPanel(viewId: String, className: String): Boolean {
        val id = viewId.substringAfterLast('/').lowercase()
        val cls = className.substringAfterLast('.').lowercase()
        return id in setOf("notification_panel", "notification_shade", "quick_settings_panel", "qs_panel") ||
            cls == "notificationshadewindowview" || cls == "notificationpanelview"
    }
}
