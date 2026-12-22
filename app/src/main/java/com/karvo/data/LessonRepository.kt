package com.karvo.data

import com.karvo.domain.MAX_DURATION_MINUTES
import com.karvo.domain.properName
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

interface LessonRepository {
    fun observeLessons(): Flow<List<Lesson>>
    fun observeStudentNames(): Flow<List<String>>
    suspend fun get(id: Long): Lesson?
    suspend fun save(lesson: Lesson): Long
    suspend fun delete(lesson: Lesson)
    suspend fun restore(lesson: Lesson)
    suspend fun allLessons(): List<Lesson>

    /** Replaces every lesson with [lessons] (validated first; ids are reassigned). Nothing changes on failure. */
    suspend fun replaceAll(lessons: List<Lesson>)

    /** Adds [lessons] as new rows (validated first; ids are reassigned, paidOn kept). Nothing is added on failure. */
    suspend fun addAll(lessons: List<Lesson>)

    /** Adds the new lessons (id 0) of a day and stores the day in this [order], the top of the list first. Returns the new ids. */
    suspend fun saveDay(order: List<Lesson>): List<Long>

    /** Marks the unpaid lessons of [month] as paid on [paidOn]; lessons already paid keep their date. */
    suspend fun markMonthPaid(month: YearMonth, paidOn: LocalDate)

    suspend fun markMonthUnpaid(month: YearMonth)
}

/** Trims student/notes (blank notes become null), writes a name in capitals normally and validates; shared by all repository implementations. */
fun normalizeForSave(lesson: Lesson): Lesson {
    val student = properName(lesson.student.trim())
    require(student.isNotEmpty()) { "Student must not be blank" }
    require(lesson.durationMinutes in 1..MAX_DURATION_MINUTES) {
        "Duration must be in 1..$MAX_DURATION_MINUTES minutes"
    }
    return lesson.copy(student = student, notes = lesson.notes?.trim()?.ifEmpty { null })
}

class RoomLessonRepository(private val dao: LessonDao) : LessonRepository {
    override fun observeLessons(): Flow<List<Lesson>> = dao.observeAll()
    override fun observeStudentNames(): Flow<List<String>> = dao.observeStudentNames()
    override suspend fun get(id: Long): Lesson? = dao.getById(id)

    override suspend fun save(lesson: Lesson): Long {
        val clean = normalizeForSave(lesson)
        return if (clean.id == 0L) {
            dao.insert(clean)
        } else {
            dao.update(clean)
            clean.id
        }
    }

    override suspend fun delete(lesson: Lesson) = dao.delete(lesson)
    override suspend fun restore(lesson: Lesson) {
        dao.insert(lesson)
    }
    override suspend fun allLessons(): List<Lesson> = dao.getAll()

    override suspend fun replaceAll(lessons: List<Lesson>) {
        dao.replaceAll(lessons.map { normalizeForSave(it.copy(id = 0)) })
    }

    override suspend fun addAll(lessons: List<Lesson>) {
        dao.insertAll(lessons.map { normalizeForSave(it.copy(id = 0)) })
    }

    override suspend fun saveDay(order: List<Lesson>): List<Long> =
        dao.saveDay(order.map { if (it.id == 0L) normalizeForSave(it) else it })

    override suspend fun markMonthPaid(month: YearMonth, paidOn: LocalDate) =
        dao.markPaid(month.atDay(1), month.atEndOfMonth(), paidOn)

    override suspend fun markMonthUnpaid(month: YearMonth) =
        dao.markUnpaid(month.atDay(1), month.atEndOfMonth())
}
