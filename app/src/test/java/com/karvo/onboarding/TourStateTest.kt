package com.karvo.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TourStateTest {
    @Test fun walksEveryStepThenEnds() {
        val t = TourState()
        assertNull(t.current)
        t.start()
        val seen = mutableListOf<TourTarget>()
        while (t.current != null) { seen += t.current!!.target; t.next() }
        assertEquals(TOUR.map { it.target }, seen)
    }

    @Test fun everyTargetBelongsToATour() {
        assertEquals(TourTarget.entries.toSet(), (TOUR + RACERS_TOUR).map { it.target }.toSet())
    }

    @Test fun racersTourWalksItsOwnStepsOnTheRacersPage() {
        val t = TourState()
        t.start(RACERS_TOUR)
        val seen = mutableListOf<TourStep>()
        while (t.current != null) { seen += t.current!!; t.next() }
        assertEquals(RACERS_TOUR, seen)
        assertEquals(true, seen.all { it.page == 3 })
        t.start() // the main tour afterwards is the main tour again
        assertEquals(TOUR.first(), t.current)
    }

    @Test fun skipEndsAtOnce() {
        val t = TourState().apply { start(); next(); stop() }
        assertNull(t.current)
    }

    @Test fun stepsGoLessonsThenOverviewThenSettings() {
        assertEquals(listOf(0, 0, 0, 0, 1, 1, 1, 2, 2, 2, 2), TOUR.map { it.page })
    }
}
