package com.akira.island.core

import org.junit.Assert.*
import org.junit.Test

class FollowParserTest {
    private val gms = "com.google.android.gms"
    private val channel = "nearby_sharing"
    private fun share(pkg: String = gms, id: String? = channel, title: String = "Sending 2 files",
        active: Boolean = true, old: Followed.Share? = null, max: Int = 100) =
        FollowParser.share(pkg, id, title, "", active, 35, max, false, old)

    @Test fun automaticFlightsUseOneCodeAndKeepGateChangesOnTheSameFlight() {
        val first = FollowParser.detectFlight("SU100 · Выход B12", null, 10)!!
        assertEquals("SU 100", first.code)
        val change = FollowParser.detectFlight("SU 100 Boarding Gate D8 09:00 local", first, 20)!!
        assertEquals("D8", change.gate)
        assertEquals(20L, change.gateChangedAt)
        assertEquals(0L, FollowParser.detectFlight("BA 215 · Gate D2", change, 30)!!.gateChangedAt)
        assertNull(FollowParser.detectFlight("SU100 delayed · SU200 Gate B12", null, 40))
        assertNull(FollowParser.detectFlight("SU 100 · Boarding pass available", null, 40))
        assertNull(FollowParser.detectFlight("Gate B12", null, 40))
    }

    @Test fun automaticScoresNeedOneFixtureAndExplicitStage() {
        assertEquals(Followed.Game("ARS", "CHE", 2, 1, "LIVE", false, "Goal"),
            FollowParser.detectGame("ARS 2–1 CHE · LIVE · Goal"))
        assertTrue(FollowParser.detectGame("FT · ARS 2:1 CHE")!!.finished)
        assertNull(FollowParser.detectGame("ARS 2:1 CHE"))
        assertNull(FollowParser.detectGame("ARS 2:1 CHE · LIVE · FT"))
        assertNull(FollowParser.detectGame("ARS 2:1 CHE · LIVE · MU 2:1 FCB"))
        assertNull(FollowParser.detectGame("ARS 1:1 ARS · FT"))
    }

    @Test fun ordinaryDownloadsAndInvitationsAreNotQuickShare() {
        assertNull(share("com.android.providers.downloads"))
        assertNull(share("org.browser"))
        assertNull(share(id = "updates"))
        assertNull(share(title = "Quick Share"))
        assertNull(share(title = "Sending and receiving"))
        assertNull(share(title = "Sending failed"))
        assertNull(share(title = "Files sent", active = false))
    }

    @Test fun shareSupportsIndeterminateProgressAndExplicitCompletionOnly() {
        val receiving = share("com.samsung.android.app.sharelive", null, "Получение", max = 0)!!
        assertFalse(receiving.sending)
        assertNull(receiving.fraction)
        val sending = share()!!
        assertEquals(.35, sending.fraction!!, .00001)
        assertNull(share(active = false, old = sending, title = "Cancelled"))
        assertNull(share(active = false, old = sending, title = "Files received"))
        assertTrue(share(active = false, old = sending, title = "2 files sent")!!.complete)
        assertFalse(share(max = 35)!!.complete)
    }

    @Test fun rejectAmbiguousBulletinsAndRespectBoardingClosed() {
        assertNull(FollowParser.flight("SU100", "SU100 delayed · SU200 Gate B12", null, 1))
        assertEquals("Boarding closed", FollowParser.flight("SU100", "SU100 Boarding closed Gate B12", null, 1)?.status)
        assertNull(FollowParser.game("ARS CHE", "ARS 1–1 CHE LIVE · MU 2–3 FCB FT"))
        assertNull(FollowParser.game("ARS CHE", "ARS 1–1 CHE · MU 2–3 FCB LIVE"))
    }

    @Test fun flightIsSelectedAndTimeIsNeverInferred() {
        assertNull(FollowParser.code("1234"))
        assertNull(FollowParser.flight("SU100", "SU 1000 Gate B14", null, 0))
        assertNull(FollowParser.flight("SU100", "SU 100 seat 14B", null, 0))
        val a = FollowParser.flight("su100", "SU 100 Выход B12 10:50", null, 1)!!
        assertEquals("B12", a.gate)
        assertNull(a.localTime)
        val b = FollowParser.flight(a.code, "SU100 Boarding Gate D8 09:00 local", a, 2)!!
        assertEquals("09:00 local", b.localTime)
        assertEquals(2L, b.gateChangedAt)
        assertEquals(2L, FollowParser.flight(a.code, "SU100 Gate D8", b, 3)!!.gateChangedAt)
    }

    @Test fun commentaryIsNotAConfirmedEventOrFinal() {
        val noGoal = FollowParser.game("ARS CHE", "ARS 1–1 CHE LIVE · No goal")!!
        assertNull(noGoal.event)
        assertFalse(noGoal.finished)
        assertNull(FollowParser.game("ARS CHE", "ARS 1–1 CHE · Semi-final"))
        assertEquals("Goal disallowed", FollowParser.game("ARS CHE", "ARS 1–1 CHE · 85′ · Goal disallowed")?.event)
        assertTrue(FollowParser.game("ARS CHE", "FT · ARS 1–1 CHE")!!.finished)
    }

    @Test fun historicalFinalCannotEndANewSelection() {
        assertFalse(FollowParser.acceptsMatch(1000, 999, true))
        assertTrue(FollowParser.acceptsMatch(1000, 999, false))
        assertTrue(FollowParser.acceptsMatch(1000, 1001, true))
        assertFalse(FollowParser.acceptsMatch(1000, 1000 + 24 * 3600000L, false))
    }

    @Test fun correctedFinalKeepsItsOriginalDeadline() {
        val deadline = FollowParser.matchExpiry(1000, 2000, true, null)
        assertEquals(10000L, deadline)
        assertEquals(deadline, FollowParser.matchExpiry(1000, 3000, true, deadline))
        assertNull(FollowParser.matchExpiry(1000, 3000, false, deadline))
        assertNull(FollowParser.matchExpiry(1000, 15000, true, deadline))
    }

    @Test fun boardingPassAndNegationsAreNotFlightPhases() {
        assertNull(FollowParser.flight("SU100", "SU 100 · Boarding pass available", null, 1))
        assertNull(FollowParser.flight("SU100", "SU 100 · Not delayed", null, 1))
        assertNull(FollowParser.flight("SU100", "SU 100 · Not delayed · Gate C2", null, 1)?.status)
        assertEquals("Boarding", FollowParser.flight("SU100", "SU100 Boarding Gate D8 09:00 local", null, 2)?.status)
    }

    @Test fun matchNeedsBothClubsAndStageAndAcceptsScoreCorrections() {
        assertNull(FollowParser.clubs("ARS ARS"))
        assertNull(FollowParser.game("ARS CHE", "ARS 2–1 CHE"))
        assertNull(FollowParser.game("ARS CHE", "BARS 2–1 CHE FT"))
        assertNull(FollowParser.game("ARS CHE", "ARS 2–1 ABC LIVE"))
        assertEquals(2, FollowParser.game("ars che", "ARS 2–1 CHE · LIVE")!!.left)
        val updated = FollowParser.game("ARS CHE", "ARS 1 : 1 CHE 75′")!!
        assertEquals(1, updated.left)
        assertFalse(updated.finished)
        assertTrue(FollowParser.game("ARS CHE", "ARS 1-1 CHE FT")!!.finished)
    }
}
