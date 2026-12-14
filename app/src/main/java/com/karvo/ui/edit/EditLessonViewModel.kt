package com.karvo.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.karvo.KarvoApp
import com.karvo.data.DEFAULT_TIME_ZONE
import com.karvo.data.MAX_QUICK_PICKS
import com.karvo.data.Lesson
import com.karvo.data.LessonRepository
import com.karvo.data.Rate
import com.karvo.data.SettingsRepository
import com.karvo.domain.LessonError
import com.karvo.domain.MAX_DURATION_MINUTES
import com.karvo.domain.PaidStatus
import com.karvo.domain.paidStatus
import com.karvo.domain.validateLesson
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val MAX_SUGGESTIONS = 5

data class EditLessonUiState(
    val isNew: Boolean = true,
    val date: LocalDate,
    val hoursText: String = "",
    val minutesText: String = "",
    val student: String = "",
    val notes: String = "",
    val errors: Set<LessonError>,
    val suggestions: List<String> = emptyList(),
    /** Fields the user has edited; inline errors are shown only for these. */
    val studentTouched: Boolean = false,
    val durationTouched: Boolean = false,
    /** The lesson's month when it's already marked paid; this lesson would make it partly paid. */
    val paidMonthNote: YearMonth? = null,
    /** Default first; the editor shows the rate flags only when there is a choice. */
    val rates: List<Rate> = emptyList(),
    /** The rate picked, or the lesson's own; null = the default. */
    val rateId: Long? = null,
    /** Hour shortcuts, in minutes, in the user's order; null until loaded, so the defaults never flash first. */
    val quickPicks: List<Int>? = null,
    /** An existing lesson's paid day; null = unpaid (or new). */
    val paidOn: LocalDate? = null,
    /** All lessons with this student (this one included): how many, and how long in all. */
    val studentLessons: Int = 0,
    val studentMinutes: Long = 0,
) {
    /** The rate the lesson will be saved with: [rateId] while it exists, else the default. */
    val selectedRateId: Long? get() = (rates.firstOrNull { it.id == rateId } ?: rates.firstOrNull { it.isDefault } ?: rates.firstOrNull())?.id

    val isValid get() = errors.isEmpty()
}

class EditLessonViewModel(
    private val repo: LessonRepository,
    private val settings: SettingsRepository,
    private val lessonId: Long?,
    private val clock: Clock = Clock.systemUTC(),
    rates: Flow<List<Rate>> = flowOf(emptyList()),
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        EditLessonUiState(
            isNew = lessonId == null,
            date = LocalDate.now(clock.withZone(ZoneId.of(DEFAULT_TIME_ZONE))),
            errors = validateLesson("", 0, 0),
        ),
    )
    val uiState: StateFlow<EditLessonUiState> = _uiState.asStateFlow()

    private var original: Lesson? = null
    private var dateChosen = false
    private var studentNames: List<String> = emptyList()
    private var allLessons: List<Lesson> = emptyList()

    /** Set once a save or delete starts; further taps are ignored so onDone fires once. */
    private var busy = false

    init {
        viewModelScope.launch {
            repo.observeStudentNames().collect { names ->
                studentNames = names
                update { it }
            }
        }
        viewModelScope.launch {
            settings.quickPicks.collect { list -> update { it.copy(quickPicks = list) } }
        }
        viewModelScope.launch {
            rates.collect { list -> update { it.copy(rates = list) } }
        }
        viewModelScope.launch {
            repo.observeLessons().collect { lessons ->
                allLessons = lessons
                update { it }
            }
        }
        viewModelScope.launch {
            if (lessonId == null) {
                val zone = ZoneId.of(settings.timeZoneId.first())
                if (!dateChosen) update { it.copy(date = LocalDate.now(clock.withZone(zone))) }
            } else {
                repo.get(lessonId)?.let { lesson ->
                    original = lesson
                    dateChosen = true
                    update {
                        it.copy(
                            date = lesson.date,
                            hoursText = (lesson.durationMinutes / 60).toString(),
                            minutesText = (lesson.durationMinutes % 60).toString(),
                            student = lesson.student,
                            notes = lesson.notes.orEmpty(),
                            rateId = lesson.rateId,
                            paidOn = lesson.paidOn,
                        )
                    }
                }
            }
        }
    }

    /** Applies [change], then recomputes errors and suggestions from the resulting fields. */
    private fun update(change: (EditLessonUiState) -> EditLessonUiState) {
        _uiState.value = change(_uiState.value).let { s ->
            s.copy(
                errors = validateLesson(s.student, s.hoursText.toIntOrNull() ?: 0, s.minutesText.toIntOrNull() ?: 0),
                suggestions = suggestionsFor(s.student),
                paidMonthNote = paidMonthNoteFor(s.date),
                studentLessons = withStudent(s.student).size,
                studentMinutes = withStudent(s.student).sumOf { it.durationMinutes.toLong() },
            )
        }
    }

    private fun suggestionsFor(input: String): List<String> {
        val prefix = input.trim()
        if (prefix.isEmpty()) return emptyList()
        return studentNames
            .filter { it.startsWith(prefix, ignoreCase = true) && !it.equals(prefix, ignoreCase = true) }
            .take(MAX_SUGGESTIONS)
    }

    private fun withStudent(name: String) = allLessons.filter { it.student.trim().equals(name.trim(), ignoreCase = true) }

    private fun paidMonthNoteFor(date: LocalDate): YearMonth? {
        if (original?.paidOn != null) return null
        val month = YearMonth.from(date)
        val others = allLessons.filter { YearMonth.from(it.date) == month && it.id != original?.id }
        return month.takeIf { others.isNotEmpty() && paidStatus(others) == PaidStatus.PAID }
    }

    private fun isTwoDigits(text: String) = text.length <= 2 && text.all { it.isDigit() }

    fun onDateChange(date: LocalDate) {
        dateChosen = true
        update { it.copy(date = date) }
    }

    fun onHoursChange(text: String) {
        if (isTwoDigits(text)) update { it.copy(hoursText = text, durationTouched = true) }
    }

    fun onMinutesChange(text: String) {
        if (isTwoDigits(text)) update { it.copy(minutesText = text, durationTouched = true) }
    }

    fun onQuickPick(minutes: Int) {
        update { it.copy(hoursText = (minutes / 60).toString(), minutesText = (minutes % 60).toString(), durationTouched = true) }
    }

    /** Adds a shortcut unless it's empty, over 24h, already there, or there are [MAX_QUICK_PICKS]. */
    fun addQuickPick(minutes: Int) {
        val current = _uiState.value.quickPicks ?: return
        if (minutes !in 1..MAX_DURATION_MINUTES || minutes in current || current.size >= MAX_QUICK_PICKS) return
        viewModelScope.launch { settings.setQuickPicks(current + minutes) }
    }

    fun removeQuickPick(minutes: Int) {
        viewModelScope.launch { settings.setQuickPicks((_uiState.value.quickPicks ?: return@launch) - minutes) }
    }

    /** Saves a new order of the same shortcuts (anything else is ignored). */
    fun reorderQuickPicks(order: List<Int>) {
        if (order.sorted() == _uiState.value.quickPicks?.sorted()) viewModelScope.launch { settings.setQuickPicks(order) }
    }

    fun onStudentChange(text: String) = update { it.copy(student = text, studentTouched = true) }

    fun onNotesChange(text: String) = update { it.copy(notes = text) }

    fun onRateChange(id: Long) = update { it.copy(rateId = id) }

    fun save(onDone: () -> Unit) {
        val s = _uiState.value
        if (!s.isValid || busy) return
        busy = true
        val minutes = (s.hoursText.toIntOrNull() ?: 0) * 60 + (s.minutesText.toIntOrNull() ?: 0)
        viewModelScope.launch {
            // Copying the original keeps fields the form doesn't edit, such as paidOn.
            val lesson = original?.copy(date = s.date, durationMinutes = minutes, student = s.student, notes = s.notes, rateId = s.selectedRateId)
                ?: Lesson(date = s.date, durationMinutes = minutes, student = s.student, notes = s.notes, rateId = s.selectedRateId)
            repo.save(lesson)
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        val lesson = original ?: return
        if (busy) return
        busy = true
        viewModelScope.launch {
            repo.delete(lesson)
            onDone()
        }
    }

    companion object {
        fun factory(lessonId: Long?): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as KarvoApp).container
                EditLessonViewModel(container.lessonRepository, container.settingsRepository, lessonId, rates = container.rateRepository.observe())
            }
        }
    }
}
