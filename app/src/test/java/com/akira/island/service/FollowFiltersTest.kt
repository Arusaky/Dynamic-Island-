package com.akira.island.service

import com.akira.island.data.IslandSettings
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class FollowFiltersTest {
    @Test fun recognitionIsOptInAndSourcesAreIndependent() {
        val disabled = IslandSettings()
        assertFalse(disabled.followFilters().accepts("airline"))
        val filters = disabled.copy(autoFlights = true, autoScores = true, matchApp = "sport").followFilters()
        assertTrue(filters.flight("airline"))
        assertFalse(filters.game("airline"))
        assertTrue(filters.game("sport"))
        assertFalse(disabled.copy(flightApp = "airline", autoFlights = false).followFilters().flight("airline"))
    }

    @Test fun upgradingRetainsExistingSourceRestrictionsAndIgnoresManualCodes() {
        val json = Json { ignoreUnknownKeys = true }
        val s = json.decodeFromString<IslandSettings>(
            """{"flightApp":"airline","flightNumber":"SU 100","matchApp":"sport","matchTeams":"ARS CHE","matchStartedAt":1}""")
        assertTrue(s.followFilters().flight("airline"))
        assertTrue(s.followFilters().game("sport"))
        assertFalse(s.followFilters().accepts("other"))
    }
}
