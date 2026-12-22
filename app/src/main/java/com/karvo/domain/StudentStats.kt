package com.karvo.domain

import com.karvo.data.Lesson
import java.time.LocalDate
import java.time.YearMonth

/** How a student is matched across lessons: ignoring case and surrounding spaces (as the Overview's student count does). */
fun studentKey(name: String): String = name.trim().lowercase()

private val nameWord = Regex("""[\p{L}\p{M}]+""")

/**
 * A name in capitals as it's normally written: "ROSSI MARIA D'ANGELO" → "Rossi Maria D'Angelo", "ROSSI Mario" → "Rossi Mario".
 * Words in mixed case stay ("McDonald"), and so do names whose capitals are only one or two letters ("JP", "Anna MB").
 */
fun properName(name: String): String {
    fun caps(word: String) = word == word.uppercase()
    if (nameWord.findAll(name).none { it.value.length > 2 && caps(it.value) }) return name
    return nameWord.replace(name) { if (caps(it.value)) it.value.lowercase().replaceFirstChar(Char::titlecase) else it.value }
}

/**
 * [properName] while the field changes from [old] to [new]: at once for pasted text, at the end of the word for typed text
 * (fixing half a word would turn a typed "MARIO" into "MarIO").
 */
fun liveName(old: String, new: String): String {
    val rest = new.drop(new.commonPrefixWith(old).length)
    val added = rest.dropLast(rest.commonSuffixWith(old.drop(new.length - rest.length)).length)
    return if (added.length > 1 || added.any { !it.isLetter() }) properName(new) else new
}

data class StudentMonth(val month: YearMonth, val minutes: Long, val lessons: List<Lesson>)

data class StudentDetail(
    /** The spelling used most recently. */
    val name: String,
    val totalMinutes: Long,
    val lessonCount: Int,
    /** Rounded half-up; 0 when there are no lessons. */
    val averageMinutes: Long,
    val firstLesson: LocalDate?,
    val lastLesson: LocalDate?,
    /** Null when no rate is set. */
    val earningsCents: Long?,
    /** Exactly 6, oldest first, ending at today's month; empty months are 0. */
    val lastSixMonths: List<MonthBar>,
    val season: Season,
    val thisSeasonMinutes: Long,
    val lastSeasonMinutes: Long,
    /** Months with lessons, newest first; each month's lessons newest first. */
    val months: List<StudentMonth>,
)

/** Everything about the student matching [key] (see [studentKey]); null when they have no lessons. */
fun computeStudent(lessons: List<Lesson>, key: String, today: LocalDate, seasonStartMonth: Int, pay: Pay): StudentDetail? {
    val theirs = lessons.filter { studentKey(it.student) == key }
    if (theirs.isEmpty()) return null
    val total = theirs.sumOf { it.durationMinutes.toLong() }
    val n = theirs.size.toLong()
    val byMonth = theirs.groupBy { YearMonth.from(it.date) }
    val currentMonth = YearMonth.from(today)
    val season = seasonOf(today, seasonStartMonth)
    val lastSeason = Season(season.startYear - 1, seasonStartMonth)
    fun minutesIn(s: Season) = theirs.filter { it.date in s.range() }.sumOf { it.durationMinutes.toLong() }
    val newestFirst = compareByDescending<Lesson> { it.date }.thenByDescending { it.id }
    return StudentDetail(
        name = theirs.maxWith(compareBy<Lesson> { it.date }.thenBy { it.id }).student.trim(),
        totalMinutes = total,
        lessonCount = theirs.size,
        averageMinutes = (total * 2 + n) / (2 * n),
        firstLesson = theirs.minOf { it.date },
        lastLesson = theirs.maxOf { it.date },
        earningsCents = pay.earnings(theirs),
        lastSixMonths = (5 downTo 0).map { back ->
            val month = currentMonth.minusMonths(back.toLong())
            val items = byMonth[month].orEmpty()
            MonthBar(month, items.sumOf { it.durationMinutes.toLong() }, pay.earnings(items))
        },
        season = season,
        thisSeasonMinutes = minutesIn(season),
        lastSeasonMinutes = minutesIn(lastSeason),
        months = byMonth.entries.sortedByDescending { it.key }.map { (month, items) ->
            StudentMonth(month, items.sumOf { it.durationMinutes.toLong() }, items.sortedWith(newestFirst))
        },
    )
}
