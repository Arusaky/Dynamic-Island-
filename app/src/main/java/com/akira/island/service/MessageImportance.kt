package com.akira.island.service

/** Minimized channels are silent too. A blocked (0) channel stays blocked even with Always. */
internal fun allowsMessageImportance(importance: Int, quiet: Boolean, always: Boolean): Boolean =
    importance >= if (quiet || always) 1 else 3

/** Importance is a channel policy. Never assume that SystemUI actually showed a heads-up. */
internal fun useSystemBannerOnly(enabled: Boolean, importance: Int?, always: Boolean): Boolean =
    enabled && !always && importance != null && importance >= android.app.NotificationManager.IMPORTANCE_HIGH
