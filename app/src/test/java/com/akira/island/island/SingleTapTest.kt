package com.akira.island.island

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.ui.graphics.Color
import com.akira.island.core.*
import com.akira.island.data.IslandSettings
import com.akira.island.data.TapAction
import org.junit.Assert.*
import org.junit.Test

class SingleTapTest {
    private val player = Act.MediaA(MediaInfo("track", "app.music", "Track", "Artist", null, null,
        Color.White, 180_000, 20_000, 42, 1f, true, true))
    private val message = Act.NoticeA(Notice("Alex", icon = Icons.Rounded.ChatBubble, tint = Color.Blue,
        style = NoticeStyle.MESSAGE, message = AppMessage("chat", "app.chat", "Messages", "Hello", null, null, null)))

    @Test fun onlyMessagesFollowNotificationBindings() {
        for (phone in listOf(false, true)) for (binding in TapAction.entries) {
            val settings = IslandSettings(phoneGestures = phone, tapAction = binding, idleExpand = true)
            assertEquals(binding, message.singleTapAction(settings))
            assertEquals(TapAction.EXPAND, player.singleTapAction(settings))
            assertEquals(TapAction.EXPAND, Act.Idle.singleTapAction(settings))
            assertEquals(TapAction.NOTHING, Act.Idle.singleTapAction(settings.copy(idleExpand = false)))
        }
    }

    @Test fun ringingTimersAndIncomingCallsKeepTheirDedicatedActions() {
        val settings = IslandSettings(tapAction = TapAction.OPEN_APP, phoneGestures = true)
        val call = CallInfo("call", "app.phone", "Sam", null, true, 0, 1, null, null, null, null)
        val timer = TimerState(1000, 1000, ringing = true, id = "test")
        assertNull(Act.CallA(call).singleTapAction(settings))
        assertNull(Act.TimerA(timer).singleTapAction(settings))
        assertEquals(TapAction.EXPAND, Act.CallA(call.copy(incoming = false)).singleTapAction(settings))
        assertEquals(TapAction.EXPAND, Act.TimerA(timer.copy(ringing = false)).singleTapAction(settings))
    }
}
