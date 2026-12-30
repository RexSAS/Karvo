package com.karvo.ui

import androidx.lifecycle.SavedStateHandle
import com.karvo.data.Lesson
import com.karvo.data.LessonRepository
import com.karvo.data.Rate
import com.karvo.testing.FakeLessonRepository
import com.karvo.testing.FakeSettingsRepository
import com.karvo.testing.MainDispatcherRule
import com.karvo.ui.edit.NewLessonsViewModel
import com.karvo.ui.edit.Question
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NewLessonsViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    private val repo = FakeLessonRepository()
    private val clock = Clock.fixed(Instant.parse("2026-12-20T17:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 12, 20)
    private val twoRates = listOf(Rate(1, "Standard", 2500, 0, isDefault = true), Rate(2, "Group", 4000, 0))

    private fun vm(rates: List<Rate> = twoRates, handle: SavedStateHandle = SavedStateHandle(), r: LessonRepository = repo) =
        NewLessonsViewModel(r, FakeSettingsRepository(), handle, clock, flowOf(rates))
    private val NewLessonsViewModel.s get() = uiState.value
    private fun NewLessonsViewModel.names() = s.items.map { it.saved?.student ?: "+" + it.draft!!.student }
    private fun NewLessonsViewModel.add(name: String, minutes: Int = 60, rate: Long? = null) {
        startAsking(); changeAnswer { it.copy(student = name) }; next()
        changeAnswer { it.withMinutes(minutes) }; next()
        if (s.asking?.question == Question.Rate) { changeAnswer { it.copy(rateId = rate) }; next() }
        next()
    }
    private suspend fun saved(student: String, date: LocalDate = today, minutes: Int = 60, rateId: Long? = null, paidOn: LocalDate? = null) =
        repo.save(Lesson(date = date, durationMinutes = minutes, student = student, rateId = rateId, paidOn = paidOn))
    private suspend fun day(date: LocalDate = today) = repo.allLessons().filter { it.date == date }.map { it.student }

    @Test fun todayFollowsTheZone() = runTest {
        val late = Clock.fixed(Instant.parse("2026-10-19T22:30:00Z"), ZoneOffset.UTC) // 00:30 in Rome
        assertEquals(LocalDate.of(2026, 10, 20), NewLessonsViewModel(repo, FakeSettingsRepository(zone = "Europe/Rome"), clock = late).s.date)
        assertEquals(LocalDate.of(2026, 10, 19), NewLessonsViewModel(repo, FakeSettingsRepository(zone = "America/New_York"), clock = late).s.date)
    }

    @Test fun asksOneQuestionAtATime() = runTest {
        val vm = vm()
        vm.startAsking(); assertEquals(Question.Name, vm.s.asking!!.question)
        vm.next(); assertEquals(Question.Name, vm.s.asking!!.question) // no name yet
        vm.changeAnswer { it.copy(student = " Anna ") }; vm.next(); assertEquals(Question.Hours, vm.s.asking!!.question)
        vm.next(); assertEquals(Question.Hours, vm.s.asking!!.question) // no hours yet
        vm.changeAnswer { it.withHours("25") }; vm.next(); assertEquals(Question.Hours, vm.s.asking!!.question) // over 24h
        vm.changeAnswer { it.withMinutes(90) }; vm.next(); assertEquals(Question.Rate, vm.s.asking!!.question)
        vm.next(); assertEquals(Question.Notes, vm.s.asking!!.question)
        vm.previous(); vm.previous(); assertEquals("1", vm.s.asking!!.draft.hoursText); vm.next(); vm.next()
        assertFalse(vm.s.canSave)
        vm.next(); assertNull(vm.s.asking)
        assertEquals(listOf("+Anna"), vm.names()); assertTrue(vm.s.canSave); assertEquals(90, vm.s.totalMinutes)
    }

    @Test fun aDayHoldsAtMost24Hours() = runTest {
        saved("Zoe", minutes = 20 * 60)
        val vm = vm()
        vm.add("Anna", minutes = 3 * 60)
        vm.startAsking(); vm.changeAnswer { it.copy(student = "Bea") }; vm.next()
        vm.changeAnswer { it.withMinutes(61) }; vm.next(); assertEquals(Question.Hours, vm.s.asking!!.question) // 24h 01m
        vm.changeAnswer { it.withMinutes(60) }; vm.next(); assertEquals(Question.Rate, vm.s.asking!!.question)
        vm.next(); vm.next(); assertTrue(vm.s.canSave)
        val anna = vm.s.items.first { it.draft?.student == "Anna" }.key
        vm.changeDraft(anna) { it.withMinutes(4 * 60) }; assertFalse(vm.s.canSave)
        vm.setDate(today.plusDays(1)); assertFalse(vm.s.canSave) // still too long on its own day
        vm.add("Carl", minutes = 24 * 60); assertEquals("+Carl", vm.names().single()) // another day has its own 24h
        vm.setDate(today); vm.changeDraft(anna) { it.withMinutes(3 * 60) }; assertTrue(vm.s.canSave)
    }

    @Test fun rateIsAskedOnlyWithMoreThanOne() = runTest {
        val vm = vm(rates = twoRates.take(1))
        assertEquals(listOf(Question.Name, Question.Hours, Question.Notes), vm.s.questions)
        vm.add("Anna"); vm.save {}
        assertEquals(1L, repo.allLessons().single().rateId)
    }

    @Test fun lastHoursAndRateFoundWhateverTheCase() = runTest {
        saved("Anna", today.minusDays(3), 90, 2); saved("Anna", today.minusDays(9), 60, 1)
        val vm = vm(); vm.startAsking(); vm.changeAnswer { it.copy(student = "anna ") }
        assertEquals(90, vm.s.lastMinutes); assertEquals(2L, vm.s.lastRateId)
        vm.next(); assertEquals("Anna", vm.s.asking!!.draft.student)
        assertEquals(0, vm.s.asking!!.draft.minutes); assertNull(vm.s.asking!!.draft.rateId) // offered, not chosen
    }

    @Test fun aPastedNameInCapitalsIsFixedAtOnce() = runTest {
        val vm = vm()
        vm.startAsking(); vm.changeAnswer { it.copy(student = "ROSSI MARIO") }; vm.next()
        assertEquals("Rossi Mario", vm.s.asking!!.draft.student)
    }

    @Test fun savesAllOnTheSameDayInTheirOrder() = runTest {
        saved("Old")
        val vm = vm(); vm.add("A", 60, 2); vm.add("B", 45)
        val (old, a, b) = vm.s.items.map { it.key }
        vm.reorder(listOf(b, old, a))
        assertEquals(listOf("Old"), day()) // new ones wait for Save
        var ids = emptyList<Long>(); var done = 0
        vm.save { ids = it; done++ }; vm.save { done++ }
        assertEquals(1, done); assertEquals(listOf("B", "Old", "A"), day())
        assertEquals(listOf("B", "A"), ids.map { repo.get(it)!!.student })
        assertEquals(listOf(1L, 2L), ids.map { repo.get(it)!!.rateId })
        assertEquals(listOf("+B", "Old", "+A"), vm.names()) // still as it was while the page leaves
    }

    @Test fun aNewLessonStaysOnItsDayAndSaveStoresEveryDay() = runTest {
        val sat = today.minusDays(1)
        saved("Sofia", sat); saved("Old"); saved("Marco", sat)
        val vm = vm(); vm.add("New"); vm.reorder(vm.s.items.map { it.key }.reversed())
        vm.setDate(sat); assertEquals(listOf("Marco", "Sofia"), vm.names())
        assertEquals(setOf(sat, today), vm.s.daysWithLessons); assertEquals(1, vm.s.unsaved); assertTrue(vm.s.canSave)
        vm.add("Sat", 90); vm.remove(vm.s.items.first { it.saved?.student == "Marco" }.key)
        vm.setDate(today); assertEquals(listOf("+New", "Old"), vm.names()); assertEquals(150, vm.s.totalMinutes)
        var ids = emptyList<Long>()
        vm.save { ids = it }
        assertEquals(listOf("New", "Old"), day()); assertEquals(listOf("Sofia", "Sat"), day(sat))
        assertEquals(setOf("New", "Sat"), ids.map { repo.get(it)!!.student }.toSet())
    }

    @Test fun undoPutsANewLessonBackOnItsOwnDay() = runTest {
        val vm = vm(); vm.add("New"); val new = vm.s.items.single()
        vm.remove(new.key); vm.setDate(today.minusDays(1)); vm.putBack(new, 0, today)
        assertTrue(vm.names().isEmpty()); assertEquals(1, vm.s.unsaved)
        vm.setDate(today); assertEquals(listOf("+New"), vm.names())
    }

    @Test fun everyDaysNewLessonsComeBackAfterAndroidClosesTheApp() = runTest {
        val sat = today.minusDays(1); saved("Sofia", sat)
        val handle = SavedStateHandle()
        vm(handle = handle).apply { setDate(sat); add("Anna"); reorder(s.items.map { it.key }.reversed()); setDate(today); add("Luca") }
        val back = vm(handle = SavedStateHandle(mapOf("new_lessons" to handle.get<String>("new_lessons"))))
        assertEquals(listOf("+Luca"), back.names()); assertEquals(2, back.s.unsaved)
        back.setDate(sat); assertEquals(listOf("+Anna", "Sofia"), back.names())
    }

    @Test fun reorderOfSavedLessonsIsKeptAtOnceAndRowsKeepTheirKeys() = runTest {
        saved("A"); saved("B"); saved("C")
        val vm = vm(); val (c, b, a) = vm.s.items.map { it.key }
        vm.reorder(listOf(a, c, b)); vm.reorder(listOf(b, a, c))
        assertEquals(listOf("B", "A", "C"), day()); assertEquals(listOf("B", "A", "C"), vm.names())
        assertEquals(listOf(b, a, c), vm.s.items.map { it.key })
        vm.reorder(listOf(a, b)); assertEquals(listOf("B", "A", "C"), vm.names()) // not the same rows: ignored
    }

    @Test fun aSlowWriteDoesNotBringTheOldOrderBack() = runTest {
        saved("A"); saved("B")
        val gate = CompletableDeferred<Unit>()
        val slow = object : LessonRepository by repo { override suspend fun saveDay(order: List<Lesson>): List<Long> { gate.await(); return repo.saveDay(order) } }
        val vm = vm(r = slow); vm.reorder(vm.s.items.map { it.key }.reversed())
        saved("Elsewhere", today.minusDays(5)) // another change arrives first
        assertEquals(listOf("A", "B"), vm.names())
        gate.complete(Unit); assertEquals(listOf("A", "B"), vm.names()); assertEquals(listOf("A", "B"), day())
    }

    @Test fun removeAndUndo() = runTest {
        saved("A"); saved("B"); saved("C")
        val vm = vm(); vm.add("New"); vm.reorder(vm.s.items.map { it.key }.let { listOf(it[0], it[3], it[1], it[2]) })
        val b = vm.s.items.first { it.saved?.student == "B" }
        vm.remove(b.key); assertEquals(listOf("C", "A"), day())
        repo.restore(b.saved!!); assertEquals(listOf("C", "+New", "B", "A"), vm.names())
        val new = vm.s.items[1]; vm.remove(new.key); assertEquals(listOf("C", "B", "A"), vm.names()); assertFalse(vm.s.canSave)
        vm.putBack(new, 1, today); assertEquals(listOf("C", "+New", "B", "A"), vm.names())
    }

    @Test fun followsChangesMadeElsewhere() = runTest {
        val id = saved("A"); saved("B")
        val vm = vm(); vm.add("New")
        repo.save(repo.get(id)!!.copy(student = "A2")); saved("PC"); repo.delete(repo.allLessons().first { it.student == "B" })
        assertEquals(listOf("PC", "A2", "+New"), vm.names())
    }

    @Test fun anUnfinishedRowStopsSaving() = runTest {
        val vm = vm(); vm.add("A"); vm.add("B"); val key = vm.s.items[0].key
        vm.changeDraft(key) { it.copy(student = " ") }; assertFalse(vm.s.canSave)
        vm.changeDraft(key) { it.copy(student = "A") }; assertTrue(vm.s.canSave)
        vm.startAsking(); assertFalse(vm.s.canSave); assertEquals(2, vm.s.unsaved)
        vm.changeAnswer { it.copy(student = "C") }; assertEquals(3, vm.s.unsaved)
        vm.cancelAsking(); assertTrue(vm.s.canSave)
    }

    @Test fun comesBackAfterAndroidClosesTheApp() = runTest {
        val sat = today.minusDays(1); saved("Sofia", sat)
        val handle = SavedStateHandle()
        vm(handle = handle).apply {
            setDate(sat); add("Anna", 90, 2); reorder(s.items.map { it.key }.reversed())
            startAsking(); changeAnswer { it.copy(student = "Luca", notes = "n") }; next()
        }
        val back = vm(handle = SavedStateHandle(mapOf("new_lessons" to handle.get<String>("new_lessons"))))
        assertEquals(sat, back.s.date); assertEquals(listOf("+Anna", "Sofia"), back.names())
        assertEquals(90, back.s.drafts.single().minutes); assertEquals(2L, back.s.drafts.single().rateId)
        assertEquals(Question.Hours, back.s.asking!!.question); assertEquals("Luca", back.s.asking!!.draft.student)
    }

    @Test fun paidMonthNote() = runTest {
        saved("A", LocalDate.of(2026, 11, 3), paidOn = today); saved("B", LocalDate.of(2026, 10, 3))
        val vm = vm(); assertNull(vm.s.paidMonthNote)
        vm.setDate(LocalDate.of(2026, 11, 8)); assertEquals(YearMonth.of(2026, 11), vm.s.paidMonthNote)
        vm.setDate(LocalDate.of(2026, 10, 8)); assertNull(vm.s.paidMonthNote)
    }

    @Test fun suggestionsByPrefix() = runTest {
        saved("Anna"); saved("Bob")
        val vm = vm(); vm.startAsking(); assertTrue(vm.s.suggestions.isEmpty())
        vm.changeAnswer { it.copy(student = "an") }; assertEquals(listOf("Anna"), vm.s.suggestions)
        vm.changeAnswer { it.copy(student = "Anna") }; assertTrue(vm.s.suggestions.isEmpty())
    }

    @Test fun quickPickRules() = runTest {
        val vm = vm()
        vm.addQuickPick(45); vm.addQuickPick(240); assertEquals(listOf(60, 90, 120, 180, 45), vm.s.quickPicks) // five at most
        vm.removeQuickPick(90); vm.addQuickPick(60); vm.addQuickPick(0); vm.addQuickPick(25 * 60); assertEquals(listOf(60, 120, 180, 45), vm.s.quickPicks)
        vm.reorderQuickPicks(listOf(45, 180, 60, 120)); vm.reorderQuickPicks(listOf(45, 60)); assertEquals(listOf(45, 180, 60, 120), vm.s.quickPicks)
    }
}
