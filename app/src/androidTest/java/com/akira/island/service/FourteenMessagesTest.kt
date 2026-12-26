package com.akira.island.service

import android.app.Notification
import android.os.Bundle
import android.os.Process
import android.service.notification.StatusBarNotification
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FourteenMessagesTest {
    private fun line(time: Long, text: String) = Bundle().apply {
        putLong("time", time)
        putCharSequence("text", text)
        putCharSequence("sender", "A")
    }

    @Test fun conversationUsesHistoricAndLiveMessagesOnce() {
        val extras = Bundle().apply {
            putBoolean("android.isGroupConversation", true)
            putParcelableArray(Notification.EXTRA_HISTORIC_MESSAGES, arrayOf(line(1, "one"), line(2, "two")))
            putParcelableArray(Notification.EXTRA_MESSAGES, arrayOf(line(2, "two"), line(3, "three")))
        }
        assertEquals(listOf("A: one", "A: two", "A: three"), Messages.history(extras))
    }

    @Suppress("DEPRECATION")
    @Test fun standaloneChatSummaryMustNotDuplicateChildrenOrCountOtherGroups() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pkg = context.packageName
        fun posted(id: Int, group: String, summary: Boolean): StatusBarNotification {
            val n = Notification.Builder(context, "fixture").setGroup(group).setGroupSummary(summary)
                .setCategory(Notification.CATEGORY_MESSAGE).build()
            n.extras.putParcelableArray(Notification.EXTRA_MESSAGES, arrayOf(line(1, "one"), line(2, "two")))
            return StatusBarNotification(pkg, pkg, id, null, Process.myUid(), 0, 0, n, Process.myUserHandle(), 1L)
        }
        val parent = posted(1, "chat", true)
        val child = posted(2, "chat", false)
        val other = posted(3, "other", false)
        assertTrue(Messages.standaloneChat(parent, arrayOf(parent, other)))
        assertFalse(Messages.standaloneChat(parent, arrayOf(parent, child)))
        assertFalse(Messages.standaloneChat(child, arrayOf(child)))
        parent.notification.extras.remove(Notification.EXTRA_MESSAGES)
        assertFalse(Messages.standaloneChat(parent, arrayOf(parent)))
    }
}
