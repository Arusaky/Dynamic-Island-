package com.akira.island.core

import java.time.Instant
import java.util.Locale
import java.text.SimpleDateFormat
import org.junit.Assert.*
import org.junit.Test

class ActivitySamplesTest {
    @Test fun noDirectionOrCompletionFromTitlesOrAmounts() {
        assertNull(transferSnapshot(null,0,false,true,0)?.fraction)
        assertNull(transferSnapshot(-1,20,false,true,0)?.fraction)
        assertNull(transferSnapshot(10,20,true,true,0)?.fraction)
        assertEquals(0.5,transferSnapshot(10,20,false,true,0)!!.fraction!!,0.0)
        assertEquals(TransferStage.GENERIC,transferSnapshot(20,20,false,true,0)?.stage)
        assertEquals(TransferStage.SENDING,transferSnapshot(20,20,false,true,0,TransferDirection.UP)?.stage)
        assertNull(transferSnapshot(20,20,false,false,0,TransferDirection.UP))
        assertEquals(TransferStage.CONFIRMED,transferSnapshot(null,0,true,true,100,TransferDirection.DOWN,100)?.stage)
        assertNull(transferSnapshot(null,0,true,true,3100,TransferDirection.DOWN,100))
    }
    private val flight = FlightSnapshot("a","DI 104","B12","Einsteigevorgang beginnt am neuen Flugsteig",
        Instant.parse("2026-03-29T00:50:00Z").toEpochMilli(),"Europe/Paris",1)
    private val score = MatchSnapshot("one","AAA","BBB",2,3,null,100)
    @Test fun airportTimeFollowsDstAndSystemClockPattern() {
        val format = SimpleDateFormat("HH:mm", Locale.US)
        assertEquals("01:50",flight.departure(Locale.US,format))
        val next = flight.copy(departureUtc = flight.departureUtc+1200000)
        assertEquals("03:10",next.departure(Locale.US,format))
        assertEquals("3:10 AM",next.departure(Locale.US,SimpleDateFormat("h:mm a",Locale.US)))
        assertNull(next.copy(zoneId = "Mars").departure(Locale.US))
        val gate = next.copy(gate="A1",updated=2)
        assertTrue(gate.gateChanged(flight))
        assertFalse(gate.gateChanged(gate))
        assertFalse(gate.gateChanged(flight.copy(id = "b")))
    }
    @Test fun localizedScoresAndAirportTime() {
        for (tag in listOf("en","ru","es","pt-BR","id","tr","ar","ja","de")) {
            val language = Locale.forLanguageTag(tag)
            assertTrue(score.score(language).startsWith("\u2066AAA"))
            assertTrue(score.score(language).endsWith("BBB\u2069"))
            assertFalse(flight.departure(language).isNullOrBlank())
        }
    }
    @Test fun noInventedGoalsAndNoRevivalAfterFinal() {
        val corrected = score.copy(left=1,updated=200)
        assertEquals(corrected,selectedMatch("one",score,corrected))
        assertEquals(corrected,selectedMatch("one",corrected,score))
        assertEquals(corrected,selectedMatch("one",corrected,score.copy(id="two",updated=300)))
        val final = corrected.copy(updated=400,final=true)
        assertEquals(final,selectedMatch("one",final,score.copy(updated=500)))
        assertNull(selectedMatch(null,final,score))
        assertTrue(staleSample(0,120000))
        assertFalse(staleSample(1000,1001))
    }
}
