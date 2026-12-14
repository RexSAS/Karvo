package com.karvo.onboarding

import com.karvo.data.Attendance
import com.karvo.data.Discipline
import com.karvo.data.Lesson
import com.karvo.data.Racer
import com.karvo.data.TrainingSummary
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

/** The Racers tour's example squad, sessions and who came: shown only while the tour runs with no sessions yet. */
data class RacersSample(val racers: List<Racer>, val sessions: List<TrainingSummary>, val attendance: List<Attendance>, val disciplines: List<Discipline> = emptyList())

/**
 * A squad of five and seven sessions: one planned in a few days (dashed, on top), the rest held over the last three
 * weeks across [disciplines]. Never saved; negative ids keep them apart from real ones.
 */
fun tourSampleRacers(today: LocalDate, disciplines: List<String>): RacersSample {
    val racers = listOf("Giulia", "Marco", "Sofia", "Luca", "Elena").mapIndexed { i, name -> Racer(id = -(i + 1L), name = name, birthYear = 2010 + i % 3) }
    val d = { i: Int -> disciplines.getOrElse(i % disciplines.size.coerceAtLeast(1)) { "" } }
    // (days from today, place, discipline, how many came); the first is planned.
    val plan = listOf(
        Triple(3, "Cervinia", 1) to 0, Triple(-2, "Pila", 0) to 5, Triple(-5, "Pila", 1) to 4, Triple(-9, "La Thuile", 0) to 5,
        Triple(-12, "Cervinia", 2) to 3, Triple(-16, "Pila", 1) to 4, Triple(-20, "La Thuile", 0) to 2,
    )
    val attendance = mutableListOf<Attendance>()
    val sessions = plan.mapIndexed { i, (s, present) ->
        val id = -(i + 1L)
        // A different few each time, so everyone's attendance differs.
        repeat(present) { k -> attendance += Attendance(id, racers[(i + k) % racers.size].id) }
        TrainingSummary(id, today.plusDays(s.first.toLong()), s.second, d(s.third), present, confirmed = s.first <= 0)
    }
    return RacersSample(racers, sessions, attendance, disciplines.mapIndexed { i, name -> Discipline(id = -(i + 1L), name = name) })
}
