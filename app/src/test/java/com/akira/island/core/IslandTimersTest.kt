package com.akira.island.core

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class IslandTimersTest {
    private val a = TimerState(1000, 1000, name = "Кофе")
    private val b = TimerState(1001, 1001, name = "Coffee")
    @Test fun nearSimultaneousSignalsAndStaleActions() {
        val ringing = listOf(b,a).advanceTimers(1000)
        assertEquals(a.id, ringing.first().id)
        assertEquals(ringing,ringing.command(a.id, TimerCommand.STOP,1000))
        val both = ringing.advanceTimers(1001)
        assertTrue(both.all { it.ringing })
        val next = both.command(a.id, TimerCommand.ACK,1002)
        assertEquals(b.id,next.single().id)
        assertEquals(next,next.command(a.id,TimerCommand.ACK,1003))
        assertEquals(next, both.advanceTimers(61000))
        assertTrue(both.advanceTimers(61001).isEmpty())
    }
    @Test fun pauseResumeAndOrder() {
        val paused = listOf(a,b).command(a.id,TimerCommand.PAUSE,500)
        assertEquals(b, paused.first())
        assertEquals(500L,paused.last().left(30000))
        val resumed = paused.command(a.id, TimerCommand.RESUME,900)
        assertEquals(1400L,resumed.last().endAt)
        assertEquals(resumed,resumed.command(a.id,TimerCommand.RESUME,950))
        assertEquals(listOf(b),resumed.command(a.id,TimerCommand.STOP,950))
    }
    @Test fun restoreOnlyLiveDeadlinesFromSameBootAndPreservePausedAndLegacy() {
        val saved = listOf(a,b.copy(pausedLeft = 111))
        val persisted = Json.decodeFromString<List<TimerState>>(Json.encodeToString(saved))
        assertEquals(saved,restoreTimers(persisted,1,1,500,a))
        assertEquals(saved.last(),restoreTimers(persisted,1,2,500,null).single())
        assertEquals(saved.last(),restoreTimers(persisted,1,1,1000,null).single())
        assertEquals(a,restoreTimers(emptyList(),-1,-1,100,a).single())
    }
}
