package com.akira.island.ui.screens

import org.junit.Assert.*
import org.junit.Test

class ExamplesTest {
    @Test fun everyScenarioHasOneEntryAndLabeledStates() {
        val sections = exampleSections()
        val cards = sections.flatMap { it.tiles }
        assertEquals(Example.entries.size, cards.size)
        assertEquals(Example.entries.toSet(), cards.map { it.id }.toSet())
        for (card in cards) {
            assertTrue(card.title.isNotBlank())
            assertTrue(card.hint.isNotBlank())
            val states = card.id.states()
            assertTrue(states.isNotEmpty())
            assertTrue(states.none { it.isBlank() })
            assertEquals(states.size, states.distinct().size)
        }
    }

    @Test fun preserveExplicitLiveTestsAndKeepTheNewSamplesLocal() {
        assertEquals(setOf(Example.CHARGE, Example.SOUND, Example.MESSAGE, Example.CALL, Example.TIMER,
            Example.ALARM, Example.PAY, Example.ROUTE, Example.UPDATE), liveExamples)
        assertEquals(3, Example.SHARE.states().size)
        assertEquals(3, Example.FLIGHT.states().size)
        assertEquals(4, Example.SCORE.states().size)
        assertEquals(3, Example.SHAPE.states().size)
    }
}
