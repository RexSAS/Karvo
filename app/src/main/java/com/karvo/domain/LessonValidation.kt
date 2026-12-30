package com.karvo.domain

import com.karvo.data.Lesson
import java.time.LocalDate

enum class LessonError { StudentBlank, DurationZero, DurationTooLong, DayTooLong, MinutesOver59 }

const val MAX_DURATION_MINUTES = 1440

/** [dayMinutes]: how long the other lessons of its day are, in all. */
fun validateLesson(student: String, hours: Int, minutes: Int, dayMinutes: Int = 0): Set<LessonError> {
    val total = hours * 60 + minutes
    return buildSet {
        if (minutes > 59) add(LessonError.MinutesOver59)
        if (total == 0) add(LessonError.DurationZero)
        if (total > MAX_DURATION_MINUTES) add(LessonError.DurationTooLong)
        else if (total > 0 && total + dayMinutes > MAX_DURATION_MINUTES) add(LessonError.DayTooLong)
        if (student.isBlank()) add(LessonError.StudentBlank)
    }
}

/**
 * The [validateLesson] dayMinutes of a lesson of [minutes] on [date]; [old] is the lesson it changes. 0 when it adds
 * nothing to its day, so a lesson of a day already over 24 hours can still be corrected or shortened.
 */
fun otherMinutes(all: List<Lesson>, date: LocalDate, minutes: Int, old: Lesson?): Int =
    if (old != null && old.date == date && minutes <= old.durationMinutes) 0
    else all.filter { it.date == date && it.id != old?.id }.sumOf { it.durationMinutes }
