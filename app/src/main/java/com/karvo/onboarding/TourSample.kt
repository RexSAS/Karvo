package com.karvo.onboarding

import com.karvo.data.Lesson
import com.karvo.domain.seasonOf
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Example lessons shown during the quick tour when there are none yet, so Lessons and Overview look as they will.
 * Never saved: they live only in the tour's view of the lessons. All in this season, up to [today]; the older half
 * is paid. Negative ids keep them apart from real lessons.
 */
fun tourSampleLessons(today: LocalDate, seasonStartMonth: Int, note: String): List<Lesson> {
    val seasonStart = seasonOf(today, seasonStartMonth).range().start
    val from = maxOf(seasonStart, today.minusDays(60))
    val span = ChronoUnit.DAYS.between(from, today)
    val plan = listOf(
        "Anna" to 120, "Rossi family" to 90, "Luca" to 60, "Anna" to 120, "Marta" to 180, "Luca" to 60,
        "Rossi family" to 120, "Anna" to 90, "Giorgio" to 60, "Marta" to 120, "Anna" to 60, "Luca" to 90,
    )
    return plan.mapIndexed { i, (student, minutes) ->
        // Spread from today (i = 0) back to the start of the window.
        val date = today.minusDays(span * i / (plan.size - 1))
        Lesson(
            id = -(i + 1L), date = date, durationMinutes = minutes, student = student, notes = note,
            paidOn = if (i >= plan.size / 2) date.plusDays(1).coerceAtMost(today) else null,
        )
    }
}
