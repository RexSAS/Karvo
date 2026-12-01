package com.karvo.onboarding

import com.karvo.domain.seasonOf
import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Test

class TourSampleTest {
    private fun check(today: LocalDate, start: Int) {
        val lessons = tourSampleLessons(today, start, "Example")
        val season = seasonOf(today, start).range()
        assertTrue(lessons.isNotEmpty())
        assertTrue("all in this season, not after today", lessons.all { it.date in season && it.date <= today })
        assertTrue("never collide with real ids", lessons.all { it.id < 0 })
        assertTrue("some paid, some not", lessons.any { it.paidOn != null } && lessons.any { it.paidOn == null })
        assertTrue("paid never after today", lessons.all { (it.paidOn ?: today) <= today })
    }

    @Test fun midSeason() = check(LocalDate.of(2026, 12, 2), 11)
    @Test fun seasonStartedToday() = check(LocalDate.of(2026, 11, 1), 11)
    @Test fun januarySeason() = check(LocalDate.of(2027, 3, 15), 1)
}
