package com.akira.island.service

import org.junit.Assert.*
import org.junit.Test

class ConnectionWatchTest {
    @Test fun stopsWhenDisabledOrScreenOff() {
        assertNull(connectionWatch(false, true, true, false))
        assertNull(connectionWatch(true, false, false, false))
    }

    @Test fun disabledChangesDoNotReplayOnReenable() {
        val vpn = ConnectionBaseline<Boolean>()
        assertNull(vpn.sample(false, true))
        vpn.clear()
        assertNull(vpn.sample(false, false))
        // A transition while disabled was never delivered by the OS.
        assertFalse(eventChanged(vpn.sample(true, true), true))
        assertTrue(eventChanged(vpn.sample(false, true), false))
        vpn.clear()
        assertNull(vpn.sample(true, true))
    }

    @Test fun missingCallbacksStillAllowShortConnectionsToBeObserved() {
        val watch = connectionWatch(true, true, false, false)!!
        assertEquals(ConnectionWatch(true, false, 2000), watch)
        val readings = (0L..8000L step watch.intervalMs).map { it in 1000L until 6000L }
        assertEquals(2, readings.zipWithNext().count { (before, after) -> eventChanged(before, after) })
        assertEquals(ConnectionWatch(false, true, 10000), connectionWatch(true, false, true, true))
    }
}
