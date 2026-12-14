package com.karvo.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RacerProfileTest {
    private fun r(race: Long, name: String, year: Int, pos: Int?, pts: Int?) = CircuitResult(race, "Baby F", name, year, "SC", pts, pos)

    // Two races: Anna (2018) 2nd then 1st; Bea (2017) 1st then 3rd; Cleo (2018) 3rd then 2nd.
    private val results = listOf(
        r(1, "Bea Rossi", 2017, 1, 100), r(1, "Anna Verdi", 2018, 2, 80), r(1, "Cleo Neri", 2018, 3, 60),
        r(2, "Anna Verdi", 2018, 1, 100), r(2, "Cleo Neri", 2018, 2, 80), r(2, "Bea Rossi", 2017, 3, 60),
    )

    @Test
    fun racesCarryTheYearRankAndCupPoints() {
        val races = racerRaces(results, racerKey("Anna Verdi", 2018))
        assertEquals(listOf(1L, 2L), races.map { it.raceId })
        assertEquals(listOf(2, 1), races.map { it.position })
        // Among 2018 only, Anna is first both times: 100 cup points each.
        assertEquals(listOf(1, 1), races.map { it.yearRank })
        assertEquals(listOf(100, 100), races.map { it.yearPoints })
    }

    @Test
    fun circuitPlaceOverallAndInTheYear() {
        val place = circuitPlaces(mapOf("Cup" to results), racerKey("Cleo Neri", 2018)).single()
        // Overall: Anna 180, Bea 160, Cleo 140 → 3rd of 3. Among 2018: Anna 200, Cleo 160 → 2nd of 2.
        assertEquals(3, place.rank); assertEquals(3, place.of); assertEquals(140, place.points)
        assertEquals(2, place.yearRank); assertEquals(2, place.yearOf); assertEquals(160, place.yearPoints)
    }

    @Test
    fun aCircuitTheyNeverRacedIsLeftOut() {
        assertEquals(emptyList<CircuitPlace>(), circuitPlaces(mapOf("Other" to listOf(r(3, "Bea Rossi", 2017, 1, 100))), racerKey("Anna Verdi", 2018)))
    }
}
