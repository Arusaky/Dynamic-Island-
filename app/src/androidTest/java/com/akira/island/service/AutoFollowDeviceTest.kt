package com.akira.island.service

import android.app.Notification
import android.os.Process
import android.service.notification.StatusBarNotification
import androidx.test.platform.app.InstrumentationRegistry
import com.akira.island.core.Followed
import com.akira.island.core.IslandBus
import com.akira.island.data.AppRule
import com.akira.island.data.SettingsRepo
import org.junit.Assert.*
import org.junit.Test

class AutoFollowDeviceTest {
    @Suppress("DEPRECATION")
    @Test fun onlyAllowedStatusNotificationsUpdateAutomaticCards() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val pkg = "example.scoreboard"
        val now = System.currentTimeMillis()
        instrumentation.runOnMainSync {
            SettingsRepo.init(context)
            val saved = SettingsRepo.current
            val live = IslandBus.live.value
            fun post(text: String, delta: Long, category: String = Notification.CATEGORY_STATUS,
                visibility: Int = Notification.VISIBILITY_PUBLIC): Followed? {
                val n = Notification.Builder(context, "events").setContentTitle(text).setCategory(category)
                    .setVisibility(visibility).build()
                val sbn = StatusBarNotification(pkg, pkg, 1, "fixture", Process.myUid(), 0, 0,
                    n, Process.myUserHandle(), now + delta)
                NotificationParser.onPosted(context, sbn, initial = true)
                return IslandBus.live.value[sbn.key]?.followed
            }
            try {
                IslandBus.live.value = emptyMap()
                SettingsRepo.update { copy(autoFlights = true, autoScores = true, flightApp = pkg, matchApp = pkg,
                    msgAppRules = mapOf(pkg to AppRule.NEVER)) }
                assertNull(post("SU 100 · Gate B12", 0))
                SettingsRepo.update { copy(msgAppRules = emptyMap()) }
                assertNull(post("SU 100 · Gate B12", 1, Notification.CATEGORY_MESSAGE))
                assertNull(post("SU 100 · Gate B12", 2, Notification.CATEGORY_EMAIL))
                assertNull(post("SU 100 · Gate B12", 3, visibility = Notification.VISIBILITY_SECRET))
                assertEquals("B12", (post("SU 100 · Gate B12", 4) as Followed.Flight).gate)
                assertEquals(now + 5, (post("SU 100 · Gate B18", 5) as Followed.Flight).gateChangedAt)
                assertEquals(2, (post("ARS 2–1 CHE · LIVE", 6) as Followed.Game).left)
                assertTrue((post("ARS 2–1 CHE · FT", 7) as Followed.Game).finished)
                val until = IslandBus.live.value.values.single().expiresAt
                assertTrue((post("ARS 1–1 CHE · FT", 8) as Followed.Game).finished)
                assertEquals(until, IslandBus.live.value.values.single().expiresAt)
                assertFalse((post("FCB 0–0 MU · LIVE", 9) as Followed.Game).finished)
                assertTrue(SettingsRepo.current.autoScores)
            } finally {
                IslandBus.live.value = live
                SettingsRepo.update { saved }
            }
        }
    }
}
