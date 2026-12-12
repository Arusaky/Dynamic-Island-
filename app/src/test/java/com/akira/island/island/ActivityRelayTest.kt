package com.akira.island.island

import com.akira.island.core.*
import org.junit.Assert.*
import org.junit.Test

class ActivityRelayTest {
    private val a = Act.ProgressA(ProgressInfo("a","pkg","A",null,2,10,false,42, instance = 1))
    private val b = Act.LiveA(LiveInfo("b","pkg",LiveKind.NAV,"B","","",null,null,1,null))
    private val call = Act.CallA(CallInfo("c","pkg","",null,true,0,1,null,null,null,null))
    private val ring = Act.TimerA(TimerState(1000, 1000, ringing = true))
    private fun run(old: Relay, vararg acts: Act, choice: String? = null, mode: ContextMode = ContextMode.NORMAL) =
        relay(old, acts.toList(), choice, null, mode, true)

    @Test fun nestedInterruptionsAndManualOverride() {
        val first = run(Relay(), b,a).first
        val second = run(first, call,ring,a,b)
        assertEquals(call, second.second.first())
        val third = run(second.first, ring,a,b, choice = a.id)
        assertEquals(ring, third.second.first())
        assertEquals(a, run(third.first,b,a).second.first())
        assertEquals(b, run(second.first,a,b).second.first())
        assertEquals(a, run(second.first,a).second.first())
    }
    @Test fun quietSurvivesOnlySameInstance() {
        val first = Relay(quiet = setOf(a.id))
        val update = Act.ProgressA(a.p.copy(postTime = 500, progress = 4, title = "Other"))
        assertEquals(a.id,update.id)
        assertEquals(first.quiet, run(first,update,b).first.quiet)
        assertTrue(run(first, Act.ProgressA(a.p.copy(instance = 2))).first.quiet.isEmpty())
        assertTrue(run(first).first.quiet.isEmpty())
        assertEquals(2,run(first,a,a,b).second.size)
    }
    @Test fun swipeOrderDoesNotFollowTheSelectedHead() {
        val c = Act.ProgressA(a.p.copy(key = "c", instance = 3))
        val first = run(Relay(),a,b,c)
        val second = run(first.first,b,a,c,choice = b.id)
        assertEquals(listOf(a,b,c),cycleOrder(second.second,second.first.order))
        assertEquals(b,second.second.first())
    }
    @Test fun lockRedactsWithoutLosingQuietAndDeadlineOrderChangesWithoutManualSelection() {
        val quiet = Relay(quiet = setOf(a.id))
        val locked = relay(quiet,listOf(a,b),null,null,ContextMode.NORMAL,true,locked = true)
        assertTrue(locked.second.isEmpty())
        assertEquals(quiet.quiet,locked.first.quiet)
        val far = Act.TimerA(TimerState(60000,60000))
        val near = Act.TimerA(TimerState(1000,1000))
        val initial = run(Relay(),far)
        assertEquals(near,run(initial.first,near,far).second.first())
        assertEquals(far,run(initial.first,near,far,choice=far.id).second.first())
    }
    @Test fun musicReturnsAfterRingingAndManualPinWins() {
        val music = Act.MediaA(MediaInfo("track","player","Song","Artist",null,null,
            androidx.compose.ui.graphics.Color.White,100000,100,100,1f,true,true, instance = 10))
        val first = run(Relay(),music,b)
        val alarm = run(first.first,ring,b,music)
        assertEquals(ring,alarm.second.first())
        assertEquals(music,run(alarm.first,b,music).second.first())
        assertEquals(b,relay(alarm.first,listOf(music,b),null,b.id,ContextMode.NORMAL,true).second.first())
        assertEquals(ring,relay(Relay(),listOf(music,ring),null,null,ContextMode.NORMAL,false).second.first())
    }

    @Test fun foregroundPolicyIsLocal() {
        assertEquals(ContextMode.NORMAL,contextMode(null,setOf("pkg"),emptySet()))
        assertEquals(ContextMode.GAME,contextMode("pkg",setOf("pkg"),emptySet()))
        assertEquals(listOf(ring),run(Relay(),a,ring,mode=ContextMode.GAME).second)
        assertEquals(b,run(Relay(),a,b,mode=ContextMode.MAP).second.first())
    }
}
