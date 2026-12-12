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
    @Test fun foregroundPolicyIsLocal() {
        assertEquals(ContextMode.NORMAL,contextMode(null,setOf("pkg"),emptySet()))
        assertEquals(ContextMode.GAME,contextMode("pkg",setOf("pkg"),emptySet()))
        assertEquals(listOf(ring),run(Relay(),a,ring,mode=ContextMode.GAME).second)
        assertEquals(b,run(Relay(),a,b,mode=ContextMode.MAP).second.first())
    }
}
