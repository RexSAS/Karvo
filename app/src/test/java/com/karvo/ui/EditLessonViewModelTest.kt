package com.karvo.ui

import com.karvo.data.Lesson
import com.karvo.domain.LessonError
import com.karvo.testing.FakeLessonRepository
import com.karvo.testing.FakeSettingsRepository
import com.karvo.testing.GatedLessonRepository
import com.karvo.testing.MainDispatcherRule
import com.karvo.ui.edit.EditLessonViewModel
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EditLessonViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    private val repo = FakeLessonRepository()

    /** The editor on a lesson saved for it, with nothing else on its day. */
    private suspend fun newVm(date: LocalDate = LocalDate.of(2025, 5, 5)) =
        EditLessonViewModel(repo, FakeSettingsRepository(), repo.save(Lesson(date = date, durationMinutes = 60, student = "Zoe")))

    @Test fun quickPickSetsFields() = runTest {
        val vm = newVm(); vm.onQuickPick(90)
        assertEquals("1", vm.uiState.value.hoursText); assertEquals("30", vm.uiState.value.minutesText)
    }
    @Test fun nonDigitsIgnored() = runTest {
        val vm = newVm(); vm.onHoursChange("2a"); assertEquals("1", vm.uiState.value.hoursText)
        vm.onHoursChange("2"); assertEquals("2", vm.uiState.value.hoursText)
    }
    @Test fun editLoadsAndUpdates() = runTest {
        val id = repo.save(Lesson(date = LocalDate.of(2026, 1, 1), durationMinutes = 120, student = "Bob"))
        val vm = EditLessonViewModel(repo, FakeSettingsRepository(), id)
        assertEquals("Bob", vm.uiState.value.student); assertEquals("2", vm.uiState.value.hoursText)
        vm.onStudentChange("Bobby"); vm.save {}
        assertEquals(listOf("Bobby"), repo.allLessons().map { it.student })
    }
    @Test fun invalidSaveDoesNothing() = runTest {
        val vm = newVm(); vm.onStudentChange(" "); var done = false; vm.save { done = true }
        assertFalse(done); assertEquals("Zoe", repo.allLessons().single().student)
    }
    @Test fun suggestionsFilterByPrefix() = runTest {
        repo.save(Lesson(date = LocalDate.of(2026, 1, 1), durationMinutes = 60, student = "Anna"))
        repo.save(Lesson(date = LocalDate.of(2026, 1, 2), durationMinutes = 60, student = "Bob"))
        val vm = newVm(); vm.onStudentChange("an")
        assertEquals(listOf("Anna"), vm.uiState.value.suggestions)
    }
    @Test fun deleteRemovesEditedLesson() = runTest {
        val id = repo.save(Lesson(date = LocalDate.of(2026, 1, 1), durationMinutes = 60, student = "Bob"))
        val vm = EditLessonViewModel(repo, FakeSettingsRepository(), id)
        var done = false; vm.delete { done = true }
        assertTrue(done); assertTrue(repo.allLessons().isEmpty())
    }
    @Test fun errorsTrackInput() = runTest {
        val vm = newVm(); vm.onStudentChange(""); vm.onHoursChange("0")
        assertEquals(setOf(LessonError.StudentBlank, LessonError.DurationZero), vm.uiState.value.errors)
        vm.onMinutesChange("75")
        assertTrue(LessonError.MinutesOver59 in vm.uiState.value.errors)
    }
    @Test fun aDayHoldsAtMost24Hours() = runTest {
        val day = LocalDate.of(2026, 1, 1)
        repo.save(Lesson(date = day, durationMinutes = 23 * 60, student = "Bob"))
        val vm = newVm(day); assertTrue(vm.uiState.value.isValid)
        vm.onQuickPick(61); assertEquals(setOf(LessonError.DayTooLong), vm.uiState.value.errors)
        vm.onDateChange(day.plusDays(1)); assertTrue(vm.uiState.value.isValid)
    }
    @Test fun aDayAlreadyOver24HoursCanBeCorrected() = runTest {
        val day = LocalDate.of(2026, 1, 1)
        repo.save(Lesson(date = day, durationMinutes = 24 * 60, student = "Bob"))
        val vm = newVm(day); vm.onNotesChange("x"); assertTrue(vm.uiState.value.isValid)
        vm.onQuickPick(30); assertTrue(vm.uiState.value.isValid)
        vm.onQuickPick(90); assertFalse(vm.uiState.value.isValid)
    }
    @Test fun doubleSaveCallsDoneOnce() = runTest {
        val gated = GatedLessonRepository(repo)
        val vm = EditLessonViewModel(gated, FakeSettingsRepository(), repo.save(Lesson(date = LocalDate.of(2026, 1, 1), durationMinutes = 60, student = "Bob")))
        vm.onStudentChange("Anna"); vm.onQuickPick(60)
        var doneCount = 0
        vm.save { doneCount++ }; vm.save { doneCount++ }
        gated.gate.complete(Unit)
        assertEquals(1, repo.allLessons().size); assertEquals(1, doneCount)
    }
    @Test fun doubleDeleteCallsDoneOnce() = runTest {
        val id = repo.save(Lesson(date = LocalDate.of(2026, 1, 1), durationMinutes = 60, student = "Bob"))
        val gated = GatedLessonRepository(repo)
        val vm = EditLessonViewModel(gated, FakeSettingsRepository(), id)
        var doneCount = 0
        vm.delete { doneCount++ }; vm.delete { doneCount++ }
        gated.gate.complete(Unit)
        assertTrue(repo.allLessons().isEmpty()); assertEquals(1, doneCount)
    }

    @Test fun editKeepsPaidOn() = runTest {
        val paid = LocalDate.of(2027, 1, 15)
        val id = repo.save(Lesson(date = LocalDate.of(2026, 12, 3), durationMinutes = 60, student = "Rossi", paidOn = paid))
        val vm = EditLessonViewModel(repo, FakeSettingsRepository(), id)
        vm.onStudentChange("Rossi Anna"); vm.save {}
        assertEquals(paid, repo.get(id)!!.paidOn)
    }
    @Test fun editMovingDateKeepsPaidOn() = runTest {
        val paid = LocalDate.of(2027, 1, 15)
        val id = repo.save(Lesson(date = LocalDate.of(2026, 12, 3), durationMinutes = 60, student = "Rossi", paidOn = paid))
        val vm = EditLessonViewModel(repo, FakeSettingsRepository(), id)
        vm.onDateChange(LocalDate.of(2027, 2, 1)); vm.save {}
        assertEquals(LocalDate.of(2027, 2, 1), repo.get(id)!!.date)
        assertEquals(paid, repo.get(id)!!.paidOn)
    }

    private val paidDate = LocalDate.of(2027, 1, 15)
    private suspend fun paidDecember() {
        repo.save(Lesson(date = LocalDate.of(2026, 12, 3), durationMinutes = 60, student = "A", paidOn = paidDate))
        repo.save(Lesson(date = LocalDate.of(2026, 12, 4), durationMinutes = 60, student = "B", paidOn = paidDate))
    }

    @Test fun newLessonInPaidMonthShowsNote() = runTest {
        paidDecember()
        val vm = newVm(); vm.onDateChange(LocalDate.of(2026, 12, 10))
        assertEquals(YearMonth.of(2026, 12), vm.uiState.value.paidMonthNote)
    }
    @Test fun noNoteForUnpaidOrPartlyPaidMonth() = runTest {
        repo.save(Lesson(date = LocalDate.of(2026, 12, 3), durationMinutes = 60, student = "A", paidOn = paidDate))
        repo.save(Lesson(date = LocalDate.of(2026, 12, 4), durationMinutes = 60, student = "B"))
        repo.save(Lesson(date = LocalDate.of(2027, 1, 4), durationMinutes = 60, student = "C"))
        val vm = newVm()
        vm.onDateChange(LocalDate.of(2026, 12, 10)); assertEquals(null, vm.uiState.value.paidMonthNote)
        vm.onDateChange(LocalDate.of(2027, 1, 10)); assertEquals(null, vm.uiState.value.paidMonthNote)
        vm.onDateChange(LocalDate.of(2027, 3, 10)); assertEquals(null, vm.uiState.value.paidMonthNote)
    }
    @Test fun noNoteWhenEditingAPaidLesson() = runTest {
        paidDecember()
        val id = repo.allLessons().first().id
        val vm = EditLessonViewModel(repo, FakeSettingsRepository(), id)
        assertEquals(null, vm.uiState.value.paidMonthNote)
    }
    @Test fun noteFollowsDateChange() = runTest {
        paidDecember()
        val vm = newVm()
        vm.onDateChange(LocalDate.of(2027, 1, 10)); assertEquals(null, vm.uiState.value.paidMonthNote)
        vm.onDateChange(LocalDate.of(2026, 12, 10)); assertEquals(YearMonth.of(2026, 12), vm.uiState.value.paidMonthNote)
    }
}
