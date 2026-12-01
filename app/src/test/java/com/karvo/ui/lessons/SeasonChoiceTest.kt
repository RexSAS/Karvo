package com.karvo.ui.lessons

import com.karvo.data.Lesson
import com.karvo.domain.Season
import com.karvo.ui.overview.OverviewScope
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SeasonChoiceTest {
    // Seasons start in November: today (1 Dec 2026) is in 2026/27.
    private val today = LocalDate.of(2026, 12, 1)
    private fun lesson(date: LocalDate) = Lesson(date = date, durationMinutes = 60, student = "A")
    private val all = listOf(
        lesson(LocalDate.of(2026, 12, 1)),  // 2026/27
        lesson(LocalDate.of(2026, 2, 1)),   // 2025/26
        lesson(LocalDate.of(2024, 12, 1)),  // 2024/25
    )
    private val now = Season(2026, 11)

    @Test fun defaultIsThisSeason() {
        val c = seasonChoice(all, today, 11, OverviewScope.ThisSeason)
        assertEquals(now, c.shown)
        assertEquals(listOf(Season(2025, 11), Season(2024, 11)), c.pastSeasons)
    }

    @Test fun pastSeasonIsShown() =
        assertEquals(Season(2024, 11), seasonChoice(all, today, 11, OverviewScope.Past(Season(2024, 11))).shown)

    @Test fun lifetimeShowsEverySeason() = assertNull(seasonChoice(all, today, 11, OverviewScope.Lifetime).shown)

    @Test fun pastSeasonWithoutLessonsFallsBackToThisSeason() {
        val c = seasonChoice(all, today, 11, OverviewScope.Past(Season(2020, 11)))
        assertEquals(OverviewScope.ThisSeason, c.scope)
        assertEquals(now, c.shown)
    }
}
