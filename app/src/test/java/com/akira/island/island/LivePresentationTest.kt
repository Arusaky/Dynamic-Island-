package com.akira.island.island

import com.akira.island.core.LiveInfo
import com.akira.island.core.LiveKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LivePresentationTest {
    private val taxi = LiveInfo("ride", "", LiveKind.RIDE, "Такси", "4 мин", "", null, null, 0L, null, distance = "4 мин")

    @Test fun repeatedStatusFallsBackToTheActivityName() {
        assertEquals("Такси", taxi.secondaryLine())
        assertEquals("Доставка", taxi.copy(kind = LiveKind.DELIVERY, title = "Доставка",
            text = " У двери ", distance = "У двери").secondaryLine())
    }

    @Test fun aDistinctInstructionIsKeptAndRepeatedTitlesAreOmitted() {
        assertEquals("Направо", taxi.copy(kind = LiveKind.NAV, distance = "300 м", text = "Направо").secondaryLine())
        assertNull(taxi.copy(distance = null, text = "такси").secondaryLine())
    }
}
